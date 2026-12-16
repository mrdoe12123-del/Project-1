package com.example.audio

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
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
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.Locale
import java.util.concurrent.TimeUnit

object AudioFileHelper {
    private const val MAX_COVER_DATA_URI_CHARS = 340_000
    private const val RAW_CHUNK_SIZE = 360 * 1024 // ~480 KB base64 (< 600 KB Firestore doc rule limit)

    const val MAX_SHORT_VIDEO_DURATION_MS = 60_000L // 1 minute
    private const val MAX_SHORT_VIDEO_TOLERANCE_MS = 60_999L

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build()
    }

    data class MediaUploadPrep(
        val totalBytes: Long,
        val chunkCount: Int,
        val durationLabel: String?,
        val durationMs: Long?
    )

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

    suspend fun prepareAudioForStreamingUpload(context: Context, uri: Uri): Result<MediaUploadPrep> =
        withContext(Dispatchers.IO) {
            runCatching {
                val appContext = context.applicationContext
                val totalBytes = measureUriBytes(appContext, uri)
                require(totalBytes > 0L) { "Selected audio file is empty" }
                val durationMs = extractDurationMillis(appContext, uri)
                val durationLabel = durationMs?.let(::formatMillis)
                val chunkCount = ((totalBytes + RAW_CHUNK_SIZE - 1L) / RAW_CHUNK_SIZE).toInt().coerceAtLeast(1)
                MediaUploadPrep(
                    totalBytes = totalBytes,
                    chunkCount = chunkCount,
                    durationLabel = durationLabel,
                    durationMs = durationMs
                )
            }
        }

    suspend fun prepareShortVideoForStreamingUpload(context: Context, uri: Uri): Result<MediaUploadPrep> =
        withContext(Dispatchers.IO) {
            runCatching {
                val appContext = context.applicationContext
                val durationMs = extractDurationMillis(appContext, uri)
                if (durationMs != null && durationMs > MAX_SHORT_VIDEO_TOLERANCE_MS) {
                    throw IllegalArgumentException(
                        "Short videos must be 1 minute (60 seconds) or shorter. Selected video is ${formatMillis(durationMs)}."
                    )
                }
                val totalBytes = measureUriBytes(appContext, uri)
                require(totalBytes > 0L) { "Selected video file is empty" }
                val durationLabel = durationMs?.let(::formatMillis)
                val chunkCount = ((totalBytes + RAW_CHUNK_SIZE - 1L) / RAW_CHUNK_SIZE).toInt().coerceAtLeast(1)
                MediaUploadPrep(
                    totalBytes = totalBytes,
                    chunkCount = chunkCount,
                    durationLabel = durationLabel,
                    durationMs = durationMs
                )
            }
        }

    suspend fun streamUriChunks(
        context: Context,
        uri: Uri,
        onChunk: suspend (chunkIndex: Int, chunkBase64: String) -> Unit
    ): Result<Int> {
        return runCatching {
            val appContext = context.applicationContext
            val buffer = ByteArray(RAW_CHUNK_SIZE)
            var chunkIndex = 0
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                while (true) {
                    var filled = 0
                    while (filled < RAW_CHUNK_SIZE) {
                        val read = withContext(Dispatchers.IO) {
                            input.read(buffer, filled, RAW_CHUNK_SIZE - filled)
                        }
                        if (read == -1) break
                        filled += read
                    }
                    if (filled == 0) break
                    val encoded = Base64.encodeToString(buffer, 0, filled, Base64.NO_WRAP)
                    onChunk(chunkIndex, encoded)
                    chunkIndex++
                }
            } ?: error("Unable to open selected file")
            require(chunkIndex > 0) { "Selected file is empty" }
            chunkIndex
        }
    }

    private fun measureUriBytes(context: Context, uri: Uri): Long {
        val afdSize = runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length }
        }.getOrNull()
        if (afdSize != null && afdSize > 0L) return afdSize

        return context.contentResolver.openInputStream(uri)?.use { input ->
            val buf = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val read = input.read(buf)
                if (read == -1) break
                total += read
            }
            total
        } ?: error("Unable to read selected file")
    }

    fun extractDurationMillis(context: Context, uri: Uri): Long? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context.applicationContext, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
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

    suspend fun downloadUrlToCacheFile(
        context: Context,
        url: String,
        subdir: String,
        fileName: String
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val cacheDir = File(context.applicationContext.cacheDir, subdir).apply { mkdirs() }
            val tempFile = File(cacheDir, "$fileName.tmp")
            val outFile = File(cacheDir, fileName)

            val request = Request.Builder().url(url).build()
            httpClient.newCall(request).execute().use { response ->
                require(response.isSuccessful) { "Download failed (HTTP ${response.code})" }
                val bodyStream = response.body?.byteStream() ?: error("Empty download stream")
                FileOutputStream(tempFile).use { out ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = bodyStream.read(buf)
                        if (read == -1) break
                        out.write(buf, 0, read)
                    }
                    out.fd.sync()
                }
            }
            promoteTempFile(tempFile, outFile)
            outFile
        }
    }

    suspend fun writeChunksToCacheFile(
        context: Context,
        subdir: String,
        fileName: String,
        writeChunks: suspend (writeBytes: (ByteArray) -> Unit) -> Unit
    ): File {
        val cacheDir = File(context.applicationContext.cacheDir, subdir).apply { mkdirs() }
        val tempFile = File(cacheDir, "$fileName.tmp")
        val outFile = File(cacheDir, fileName)
        val stream = withContext(Dispatchers.IO) { FileOutputStream(tempFile) }
        try {
            writeChunks { bytes ->
                stream.write(bytes)
            }
            withContext(Dispatchers.IO) {
                stream.fd.sync()
            }
        } finally {
            withContext(Dispatchers.IO) {
                stream.close()
            }
        }
        withContext(Dispatchers.IO) {
            promoteTempFile(tempFile, outFile)
        }
        return outFile
    }

    private fun promoteTempFile(tempFile: File, outFile: File) {
        if (outFile.exists()) {
            outFile.delete()
        }
        if (!tempFile.renameTo(outFile)) {
            tempFile.copyTo(outFile, overwrite = true)
            tempFile.delete()
        }
    }

    fun createTempCameraVideoFile(context: Context): File {
        val dir = File(context.applicationContext.cacheDir, "camera_drafts").apply { mkdirs() }
        return File(dir, "short_cam_${System.currentTimeMillis()}.mp4")
    }

    /**
     * Replaces the recorded camera video's audio track with the reused audio track from the
     * original Short video (or matching song), preserving video orientation and looping audio if shorter.
     * Falls back safely to [recordedVideoFile] if audio extraction/muxing is unsupported.
     */
    suspend fun muxVideoWithOriginalAudio(
        context: Context,
        recordedVideoFile: File,
        originalAudioSourcePathOrUrl: String
    ): File = withContext(Dispatchers.IO) {
        if (!recordedVideoFile.exists() || recordedVideoFile.length() == 0L) {
            return@withContext recordedVideoFile
        }
        val localAudioFile: File = try {
            when {
                originalAudioSourcePathOrUrl.startsWith("http://") ||
                    originalAudioSourcePathOrUrl.startsWith("https://") -> {
                    downloadUrlToCacheFile(
                        context = context,
                        url = originalAudioSourcePathOrUrl,
                        subdir = "camera_drafts",
                        fileName = "sound_ref_${originalAudioSourcePathOrUrl.hashCode()}.media"
                    ).getOrNull() ?: return@withContext recordedVideoFile
                }
                originalAudioSourcePathOrUrl.startsWith("file://") -> {
                    File(Uri.parse(originalAudioSourcePathOrUrl).path ?: return@withContext recordedVideoFile)
                }
                else -> File(originalAudioSourcePathOrUrl)
            }
        } catch (_: Exception) {
            return@withContext recordedVideoFile
        }
        if (!localAudioFile.exists() || localAudioFile.length() == 0L) {
            return@withContext recordedVideoFile
        }

        val outFile = File(
            File(context.applicationContext.cacheDir, "camera_drafts").apply { mkdirs() },
            "short_muxed_${System.currentTimeMillis()}.mp4"
        )
        val videoExtractor = MediaExtractor()
        val audioExtractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        try {
            videoExtractor.setDataSource(recordedVideoFile.absolutePath)
            var videoTrackIndex = -1
            var videoFormat: MediaFormat? = null
            for (i in 0 until videoExtractor.trackCount) {
                val fmt = videoExtractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("video/")) {
                    videoTrackIndex = i
                    videoFormat = fmt
                    break
                }
            }
            if (videoTrackIndex < 0 || videoFormat == null) {
                return@withContext recordedVideoFile
            }

            audioExtractor.setDataSource(localAudioFile.absolutePath)
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until audioExtractor.trackCount) {
                val fmt = audioExtractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) {
                return@withContext recordedVideoFile
            }

            val rotationDegrees = extractVideoRotationDegrees(recordedVideoFile.absolutePath)

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            if (rotationDegrees != 0) {
                muxer.setOrientationHint(rotationDegrees)
            }

            val muxVideoTrack = muxer.addTrack(videoFormat)
            val muxAudioTrack = muxer.addTrack(audioFormat)
            muxer.start()
            muxerStarted = true

            val maxSampleSize = 1024 * 1024
            val buffer = ByteBuffer.allocate(maxSampleSize)
            val bufferInfo = MediaCodec.BufferInfo()

            // 1. Copy camera video stream
            videoExtractor.selectTrack(videoTrackIndex)
            var maxVideoPtsUs = 0L
            while (true) {
                bufferInfo.offset = 0
                val sampleSize = videoExtractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                bufferInfo.size = sampleSize
                bufferInfo.presentationTimeUs = videoExtractor.sampleTime
                if (bufferInfo.presentationTimeUs > maxVideoPtsUs) {
                    maxVideoPtsUs = bufferInfo.presentationTimeUs
                }
                bufferInfo.flags = videoExtractor.sampleFlags
                muxer.writeSampleData(muxVideoTrack, buffer, bufferInfo)
                videoExtractor.advance()
            }

            if (maxVideoPtsUs <= 0L) {
                val fallbackDurationMs = extractDurationMillis(context, Uri.fromFile(recordedVideoFile)) ?: 15_000L
                maxVideoPtsUs = fallbackDurationMs * 1000L
            }
            maxVideoPtsUs = minOf(maxVideoPtsUs, MAX_SHORT_VIDEO_DURATION_MS * 1000L)

            // 2. Copy original audio stream up to recorded video duration (looping if shorter)
            audioExtractor.selectTrack(audioTrackIndex)
            var ptsOffsetUs = 0L
            var lastWrittenAudioPtsUs = -1L
            var loopSafety = 0
            while (loopSafety < 30) {
                loopSafety++
                var passMaxPtsUs = 0L
                var wroteAnyInPass = false
                while (true) {
                    bufferInfo.offset = 0
                    val sampleSize = audioExtractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) break
                    val rawSamplePts = audioExtractor.sampleTime.coerceAtLeast(0L)
                    val targetPts = ptsOffsetUs + rawSamplePts
                    if (targetPts > maxVideoPtsUs) {
                        break
                    }
                    if (targetPts <= lastWrittenAudioPtsUs) {
                        audioExtractor.advance()
                        continue
                    }
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = targetPts
                    bufferInfo.flags = audioExtractor.sampleFlags
                    muxer.writeSampleData(muxAudioTrack, buffer, bufferInfo)
                    lastWrittenAudioPtsUs = targetPts
                    if (rawSamplePts > passMaxPtsUs) passMaxPtsUs = rawSamplePts
                    wroteAnyInPass = true
                    audioExtractor.advance()
                }
                if (!wroteAnyInPass || lastWrittenAudioPtsUs >= maxVideoPtsUs - 50_000L) {
                    break
                }
                ptsOffsetUs = lastWrittenAudioPtsUs + 23_220L
                audioExtractor.seekTo(0L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            muxer.stop()
            muxer.release()
            muxer = null
            muxerStarted = false

            if (outFile.exists() && outFile.length() > 0L) {
                outFile
            } else {
                outFile.delete()
                recordedVideoFile
            }
        } catch (_: Exception) {
            if (outFile.exists()) outFile.delete()
            recordedVideoFile
        } finally {
            try {
                videoExtractor.release()
            } catch (_: Exception) {
            }
            try {
                audioExtractor.release()
            } catch (_: Exception) {
            }
            try {
                if (muxerStarted) muxer?.stop()
                muxer?.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun extractVideoRotationDegrees(path: String): Int {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        } catch (_: Exception) {
            0
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    suspend fun extractVideoThumbnailDataUri(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context.applicationContext, uri)
                val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: return@withContext null
                val maxDim = 420
                val scale = minOf(
                    maxDim.toFloat() / frame.width.coerceAtLeast(1),
                    maxDim.toFloat() / frame.height.coerceAtLeast(1),
                    1f
                )
                val targetW = (frame.width * scale).toInt().coerceAtLeast(1)
                val targetH = (frame.height * scale).toInt().coerceAtLeast(1)
                val scaled = if (targetW != frame.width || targetH != frame.height) {
                    Bitmap.createScaledBitmap(frame, targetW, targetH, true).also {
                        if (it !== frame) frame.recycle()
                    }
                } else {
                    frame
                }
                val out = ByteArrayOutputStream()
                var quality = 78
                var dataUri: String
                do {
                    out.reset()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    dataUri = "data:image/jpeg;base64,$encoded"
                    quality -= 15
                } while (dataUri.length > MAX_COVER_DATA_URI_CHARS && quality >= 35)
                scaled.recycle()
                if (dataUri.length <= MAX_COVER_DATA_URI_CHARS) dataUri else null
            } catch (_: Exception) {
                null
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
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
        val appCache = context.applicationContext.cacheDir
        val tracksBytes = File(appCache, "tracks").takeIf { it.exists() && it.isDirectory }
            ?.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
        val shortsBytes = File(appCache, "shorts").takeIf { it.exists() && it.isDirectory }
            ?.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
        return tracksBytes + shortsBytes
    }

    fun clearAllOfflineCache(context: Context) {
        val appCache = context.applicationContext.cacheDir
        listOf("tracks", "shorts").forEach { dirName ->
            val dir = File(appCache, dirName)
            if (dir.exists() && dir.isDirectory) {
                dir.listFiles()?.forEach { it.delete() }
            }
        }
        val prefs = context.applicationContext.getSharedPreferences(DOWNLOADS_PREFS, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        val shortPrefs = context.applicationContext.getSharedPreferences(SHORT_DOWNLOADS_PREFS, Context.MODE_PRIVATE)
        shortPrefs.edit().clear().apply()
    }

    fun recordDownloadedTrack(context: Context, trackId: String, savedLocation: String) {
        val prefs = context.applicationContext.getSharedPreferences(DOWNLOADS_PREFS, Context.MODE_PRIVATE)
        prefs.edit().putString("path_$trackId", savedLocation).apply()
    }

    fun recordDownloadedShort(context: Context, shortId: String, savedLocation: String) {
        val prefs = context.applicationContext.getSharedPreferences(SHORT_DOWNLOADS_PREFS, Context.MODE_PRIVATE)
        prefs.edit().putString("short_$shortId", savedLocation).apply()
    }

    fun getRecordedShortDownloads(context: Context): Map<String, String> {
        val prefs = context.applicationContext.getSharedPreferences(SHORT_DOWNLOADS_PREFS, Context.MODE_PRIVATE)
        return prefs.all.entries.mapNotNull { (key, value) ->
            if (key.startsWith("short_") && value is String && value.isNotBlank()) {
                key.removePrefix("short_") to value
            } else {
                null
            }
        }.toMap()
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

    suspend fun saveAudioFileToDownloads(
        context: Context,
        title: String,
        artist: String,
        sourceFile: File
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val appContext = context.applicationContext
            val header = ByteArray(12)
            val headerRead = FileInputStream(sourceFile).use { it.read(header) }.coerceAtLeast(0)
            val (ext, mimeType) = detectAudioFormat(header.copyOf(headerRead))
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
                resolver.openOutputStream(itemUri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buf)
                            if (read == -1) break
                            out.write(buf, 0, read)
                        }
                    }
                } ?: error("Unable to write downloaded track")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                "Downloads/SoutheasternBlog/$fileName"
            } else {
                val musicDir = appContext.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
                    ?: File(appContext.filesDir, "downloads").apply { mkdirs() }
                if (!musicDir.exists()) musicDir.mkdirs()
                val file = File(musicDir, fileName)
                FileOutputStream(file).use { out ->
                    FileInputStream(sourceFile).use { input ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buf)
                            if (read == -1) break
                            out.write(buf, 0, read)
                        }
                    }
                }
                file.name
            }
        }
    }

    private fun detectAudioFormat(bytes: ByteArray): Pair<String, String> {
        if (bytes.size >= 12) {
            if (bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
                bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte()
            ) {
                return "wav" to "audio/wav"
            }
            if (bytes[4] == 'f'.code.toByte() && bytes[5] == 't'.code.toByte() &&
                bytes[6] == 'y'.code.toByte() && bytes[7] == 'p'.code.toByte()
            ) {
                return "m4a" to "audio/mp4"
            }
            if (bytes[0] == 'O'.code.toByte() && bytes[1] == 'g'.code.toByte() &&
                bytes[2] == 'g'.code.toByte() && bytes[3] == 'S'.code.toByte()
            ) {
                return "ogg" to "audio/ogg"
            }
            if (bytes[0] == 'f'.code.toByte() && bytes[1] == 'L'.code.toByte() &&
                bytes[2] == 'a'.code.toByte() && bytes[3] == 'C'.code.toByte()
            ) {
                return "flac" to "audio/flac"
            }
        }
        return "mp3" to "audio/mpeg"
    }

    suspend fun saveShortVideoToDevice(
        context: Context,
        creatorName: String,
        caption: String,
        shortId: String,
        sourceFile: File
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(sourceFile.exists() && sourceFile.length() > 0L) {
                "Short video file is not available to save."
            }
            val appContext = context.applicationContext
            val safeCreator = creatorName
                .replace(Regex("[^a-zA-Z0-9_\\- ]"), "")
                .trim()
                .replace(Regex("\\s+"), "_")
                .take(28)
                .ifBlank { "Southeastern" }
            val safeCaption = caption
                .replace(Regex("[^a-zA-Z0-9_\\- ]"), "")
                .trim()
                .replace(Regex("\\s+"), "_")
                .take(24)
            val idSuffix = shortId
                .replace(Regex("[^a-zA-Z0-9_-]"), "")
                .takeLast(6)
                .ifBlank { System.currentTimeMillis().toString().takeLast(6) }
            val baseName = listOf(safeCreator, safeCaption, idSuffix)
                .filter { it.isNotBlank() }
                .joinToString("_")
            val fileName = "${baseName}_${System.currentTimeMillis().toString().takeLast(4)}.mp4"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(
                        MediaStore.Video.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_MOVIES + "/SoutheasternBlog"
                    )
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = appContext.contentResolver
                val itemUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Unable to create video file in Movies")
                try {
                    resolver.openOutputStream(itemUri)?.use { out ->
                        FileInputStream(sourceFile).use { input ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buf)
                                if (read == -1) break
                                out.write(buf, 0, read)
                            }
                        }
                    } ?: error("Unable to write downloaded short video")
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(itemUri, values, null, null)
                } catch (err: Exception) {
                    runCatching { resolver.delete(itemUri, null, null) }
                    throw err
                }
                "Movies/SoutheasternBlog/$fileName"
            } else {
                val moviesDir = appContext.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
                    ?: File(appContext.filesDir, "short_downloads").apply { mkdirs() }
                if (!moviesDir.exists()) moviesDir.mkdirs()
                val file = File(moviesDir, fileName)
                FileOutputStream(file).use { out ->
                    FileInputStream(sourceFile).use { input ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buf)
                            if (read == -1) break
                            out.write(buf, 0, read)
                        }
                    }
                }
                file.name
            }
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "HQ Audio"
        val kb = bytes / 1024.0
        return when {
            kb < 1024.0 -> String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
            kb < 1024.0 * 1024.0 -> String.format(Locale.US, "%.1f MB", kb / 1024.0)
            else -> String.format(Locale.US, "%.2f GB", kb / (1024.0 * 1024.0))
        }
    }

    fun formatMillis(ms: Long): String {
        val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    private const val DOWNLOADS_PREFS = "southeastern_downloads"
    private const val SHORT_DOWNLOADS_PREFS = "southeastern_short_downloads"
}
