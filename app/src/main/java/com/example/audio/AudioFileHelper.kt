package com.example.audio

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

object AudioFileHelper {
    private const val MAX_COVER_DATA_URI_CHARS = 340_000
    private const val MAX_AUDIO_BYTES = 6 * 1024 * 1024 // 6 MB
    private const val RAW_CHUNK_SIZE = 360 * 1024 // ~480 KB base64 (< 600 KB rule limit)

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    suspend fun compressCoverToDataUri(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val appContext = context.applicationContext
                val maxDim = 420
                val scaled: Bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = android.graphics.ImageDecoder.createSource(appContext.contentResolver, uri)
                    android.graphics.ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        val srcW = info.size.width.coerceAtLeast(1)
                        val srcH = info.size.height.coerceAtLeast(1)
                        val scale = minOf(maxDim.toFloat() / srcW, maxDim.toFloat() / srcH, 1f)
                        val targetW = (srcW * scale).toInt().coerceAtLeast(1)
                        val targetH = (srcH * scale).toInt().coerceAtLeast(1)
                        decoder.setTargetSize(targetW, targetH)
                        decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                } else {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    val boundsStream = appContext.contentResolver.openInputStream(uri)
                        ?: error("Unable to open selected cover image")
                    boundsStream.use { stream ->
                        BitmapFactory.decodeStream(stream, null, bounds)
                    }
                    require(bounds.outWidth > 0 && bounds.outHeight > 0) {
                        "Selected file is not a supported image."
                    }

                    var sampleSize = 1
                    while (bounds.outWidth / sampleSize > maxDim * 2 || bounds.outHeight / sampleSize > maxDim * 2) {
                        sampleSize *= 2
                    }

                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                    val decodeStream = appContext.contentResolver.openInputStream(uri)
                        ?: error("Unable to open selected cover image")
                    val decoded = decodeStream.use { stream ->
                        BitmapFactory.decodeStream(stream, null, decodeOpts)
                    } ?: error("Unable to decode selected cover image")

                    val scale = minOf(
                        maxDim.toFloat() / decoded.width.coerceAtLeast(1),
                        maxDim.toFloat() / decoded.height.coerceAtLeast(1),
                        1f
                    )
                    val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
                    val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
                    if (targetW != decoded.width || targetH != decoded.height) {
                        Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                            if (it !== decoded) decoded.recycle()
                        }
                    } else {
                        decoded
                    }
                }

                val out = ByteArrayOutputStream()
                var quality = 80
                var base64: String
                do {
                    out.reset()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    base64 = "data:image/jpeg;base64,$encoded"
                    quality -= 15
                } while (base64.length > MAX_COVER_DATA_URI_CHARS && quality >= 35)

                scaled.recycle()
                require(base64.length <= MAX_COVER_DATA_URI_CHARS) {
                    "Cover image is too large. Please choose a smaller image."
                }
                base64
            }
        }

    data class EncodedAudioPayload(
        val chunksBase64: List<String>,
        val durationLabel: String?
    )

    suspend fun readAndChunkAudio(context: Context, uri: Uri): Result<EncodedAudioPayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val appContext = context.applicationContext
                val bytes = appContext.contentResolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArrayOutputStream()
                    val data = ByteArray(16 * 1024)
                    var total = 0
                    while (true) {
                        val read = input.read(data)
                        if (read == -1) break
                        total += read
                        require(total <= MAX_AUDIO_BYTES) {
                            "Audio file exceeds 6 MB cloud upload limit. Use an Audio Stream URL for larger files."
                        }
                        buffer.write(data, 0, read)
                    }
                    buffer.toByteArray()
                } ?: error("Unable to open selected audio file")

                require(bytes.isNotEmpty()) { "Selected audio file is empty" }

                val durationLabel = extractDurationLabel(appContext, uri)
                val chunks = mutableListOf<String>()
                var offset = 0
                while (offset < bytes.size) {
                    val end = minOf(offset + RAW_CHUNK_SIZE, bytes.size)
                    val slice = bytes.copyOfRange(offset, end)
                    chunks.add(Base64.encodeToString(slice, Base64.NO_WRAP))
                    offset = end
                }
                require(chunks.size <= 24) { "Audio file has too many segments" }
                EncodedAudioPayload(chunksBase64 = chunks, durationLabel = durationLabel)
            }
        }

    private fun extractDurationLabel(context: Context, uri: Uri): String? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                ?: return null
            formatMillis(ms)
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
                // Ignore
            }
        }
    }

    suspend fun downloadUrlBytes(url: String): Result<ByteArray> =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder().url(url).build()
                httpClient.newCall(request).execute().use { response ->
                    require(response.isSuccessful) { "Download failed (HTTP ${response.code})" }
                    response.body?.bytes() ?: error("Empty audio response")
                }
            }
        }

    suspend fun writeBytesToCacheFile(context: Context, trackId: String, bytes: ByteArray): File =
        withContext(Dispatchers.IO) {
            val cacheDir = File(context.applicationContext.cacheDir, "tracks").apply { mkdirs() }
            val tempFile = File(cacheDir, "$trackId.audio.tmp")
            val outFile = File(cacheDir, "$trackId.audio")
            FileOutputStream(tempFile).use { stream ->
                stream.write(bytes)
                stream.fd.sync()
            }
            if (outFile.exists()) {
                outFile.delete()
            }
            if (!tempFile.renameTo(outFile)) {
                tempFile.copyTo(outFile, overwrite = true)
                tempFile.delete()
            }
            outFile
        }

    fun getCachedAudioSizeBytes(context: Context, trackId: String): Long {
        val file = File(context.applicationContext.cacheDir, "tracks/$trackId.audio")
        return if (file.exists() && file.length() > 0L) file.length() else 0L
    }

    fun removeCachedAudio(context: Context, trackId: String) {
        val file = File(context.applicationContext.cacheDir, "tracks/$trackId.audio")
        if (file.exists()) {
            file.delete()
        }
        val prefs = context.applicationContext.getSharedPreferences(DOWNLOADS_PREFS, Context.MODE_PRIVATE)
        prefs.edit().remove("path_$trackId").apply()
    }

    fun getTotalOfflineCacheSizeBytes(context: Context): Long {
        val dir = File(context.applicationContext.cacheDir, "tracks")
        if (!dir.exists() || !dir.isDirectory) return 0L
        return dir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
    }

    fun clearAllOfflineCache(context: Context) {
        val dir = File(context.applicationContext.cacheDir, "tracks")
        if (dir.exists() && dir.isDirectory) {
            dir.listFiles()?.forEach { it.delete() }
        }
        val prefs = context.applicationContext.getSharedPreferences(DOWNLOADS_PREFS, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }

    fun recordDownloadedTrack(context: Context, trackId: String, savedLocation: String) {
        val prefs = context.applicationContext.getSharedPreferences(DOWNLOADS_PREFS, Context.MODE_PRIVATE)
        prefs.edit().putString("path_$trackId", savedLocation).apply()
    }

    fun getRecordedDownloads(context: Context): Map<String, String> {
        val prefs = context.applicationContext.getSharedPreferences(DOWNLOADS_PREFS, Context.MODE_PRIVATE)
        return prefs.all.entries.mapNotNull { (key, value) ->
            if (key.startsWith("path_") && value is String && value.isNotBlank()) {
                key.removePrefix("path_") to value
            } else {
                null
            }
        }.toMap()
    }

    suspend fun saveAudioToDownloads(
        context: Context,
        title: String,
        artist: String,
        bytes: ByteArray
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val appContext = context.applicationContext
            val (ext, mimeType) = detectAudioFormat(bytes)
            val safeName = "${artist}_${title}"
                .replace(Regex("[^a-zA-Z0-9_\\- ]"), "")
                .trim()
                .replace(Regex("\\s+"), "_")
                .ifBlank { "southeastern_track" }
            val fileName = "$safeName.$ext"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SoutheasternBlog")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = appContext.contentResolver
                val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("Unable to create file in Downloads")
                resolver.openOutputStream(itemUri)?.use { it.write(bytes) }
                    ?: error("Unable to write downloaded track")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                "Downloads/SoutheasternBlog/$fileName"
            } else {
                val musicDir = appContext.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
                    ?: File(appContext.filesDir, "downloads").apply { mkdirs() }
                if (!musicDir.exists()) musicDir.mkdirs()
                val file = File(musicDir, fileName)
                FileOutputStream(file).use { it.write(bytes) }
                file.name
            }
        }
    }

    private fun detectAudioFormat(bytes: ByteArray): Pair<String, String> {
        if (bytes.size >= 12) {
            // RIFF....WAVE
            if (bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
                bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte()
            ) {
                return "wav" to "audio/wav"
            }
            // MP4 / M4A ftyp box at offset 4
            if (bytes[4] == 'f'.code.toByte() && bytes[5] == 't'.code.toByte() &&
                bytes[6] == 'y'.code.toByte() && bytes[7] == 'p'.code.toByte()
            ) {
                return "m4a" to "audio/mp4"
            }
            // OggS
            if (bytes[0] == 'O'.code.toByte() && bytes[1] == 'g'.code.toByte() &&
                bytes[2] == 'g'.code.toByte() && bytes[3] == 'S'.code.toByte()
            ) {
                return "ogg" to "audio/ogg"
            }
            // fLaC
            if (bytes[0] == 'f'.code.toByte() && bytes[1] == 'L'.code.toByte() &&
                bytes[2] == 'a'.code.toByte() && bytes[3] == 'C'.code.toByte()
            ) {
                return "flac" to "audio/flac"
            }
        }
        return "mp3" to "audio/mpeg"
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "HQ Audio"
        val kb = bytes / 1024.0
        return if (kb < 1024.0) {
            String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
        } else {
            String.format(Locale.US, "%.1f MB", kb / 1024.0)
        }
    }

    fun formatMillis(ms: Long): String {
        val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    private const val DOWNLOADS_PREFS = "southeastern_downloads"
}
