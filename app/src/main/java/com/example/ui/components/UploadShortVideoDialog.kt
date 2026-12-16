package com.example.ui.components

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.AudioFileHelper
import com.example.data.ArtistProfile
import com.example.data.Track
import com.example.ui.MusicGenres
import com.example.ui.UploadProgressState
import com.example.ui.theme.DeepForest
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.VibrantGold

private enum class ShortVideoInputMode {
    DEVICE_PICKER,
    URL
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadShortVideoDialog(
    uploadState: UploadProgressState,
    defaultCreatorName: String = "God's plan",
    defaultGenre: String = MusicGenres.UPLOAD_OPTIONS.first(),
    isAdmin: Boolean = false,
    artistAccounts: List<ArtistProfile> = emptyList(),
    initialTargetArtist: ArtistProfile? = null,
    initialSoundTitle: String? = null,
    initialVideoUri: Uri? = null,
    initialSoundCreatorName: String? = null,
    availableSongs: List<Track> = emptyList(),
    onOpenCameraClick: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onPublish: (
        caption: String,
        creatorName: String,
        soundTitle: String?,
        genre: String,
        videoUri: Uri?,
        videoStreamUrl: String?,
        targetArtistUserId: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTargetArtistId by remember(initialTargetArtist?.userId) {
        mutableStateOf(initialTargetArtist?.userId)
    }
    var caption by remember { mutableStateOf("") }
    var creatorName by remember(defaultCreatorName, initialTargetArtist?.userId, isAdmin) {
        val fallbackName = if (isAdmin) "God's plan" else "Southeastern Creator"
        mutableStateOf((initialTargetArtist?.artistName ?: defaultCreatorName).ifBlank { fallbackName })
    }
    var soundTitle by remember(initialSoundTitle) { mutableStateOf(initialSoundTitle.orEmpty()) }
    var genre by remember(defaultGenre, initialTargetArtist?.userId) {
        val candidate = initialTargetArtist?.primaryGenre ?: defaultGenre
        mutableStateOf(if (MusicGenres.UPLOAD_OPTIONS.contains(candidate)) candidate else MusicGenres.UPLOAD_OPTIONS.first())
    }
    var inputMode by remember { mutableStateOf(ShortVideoInputMode.DEVICE_PICKER) }
    var videoUri by remember(initialVideoUri) { mutableStateOf(initialVideoUri) }
    var videoFileName by remember(initialVideoUri) {
        val label = initialVideoUri?.let { uri ->
            val durationMs = AudioFileHelper.extractDurationMillis(context, uri)
            val durationBadge = durationMs?.let { " (${AudioFileHelper.formatMillis(it)})" } ?: ""
            "Camera Recording$durationBadge"
        }
        mutableStateOf(label)
    }
    var videoUrl by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                val durationMs = AudioFileHelper.extractDurationMillis(context, uri)
                if (durationMs != null && durationMs > 60_999L) {
                    videoUri = null
                    videoFileName = null
                    validationError =
                        "Short videos must be 1 minute (60s) or shorter. Selected video is ${AudioFileHelper.formatMillis(durationMs)}."
                } else {
                    videoUri = uri
                    val baseName = resolveShortDisplayName(context, uri)
                    val durationBadge = durationMs?.let { " (${AudioFileHelper.formatMillis(it)})" } ?: ""
                    videoFileName = "$baseName$durationBadge"
                    validationError = null
                }
            }
        }
    )

    ModalBottomSheet(
        onDismissRequest = { if (!uploadState.isUploading) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Upload Short Video",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Publish a 1-minute TikTok-style clip • Unlimited storage",
                        style = MaterialTheme.typography.bodySmall,
                        color = VibrantGold
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    enabled = !uploadState.isUploading,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_short_upload_dialog")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close upload short dialog")
                }
            }

            if (!initialSoundCreatorName.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ForestGreen.copy(alpha = 0.28f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Reusing sound • Will appear under @$initialSoundCreatorName's original video",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = VibrantGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (isAdmin && artistAccounts.isNotEmpty()) {
                Text(
                    text = "Publish onto Artist Account",
                    style = MaterialTheme.typography.labelLarge
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(artistAccounts, key = { it.userId }) { account ->
                        val isSelected = selectedTargetArtistId == account.userId
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedTargetArtistId = account.userId
                                creatorName = account.artistName
                                if (MusicGenres.UPLOAD_OPTIONS.contains(account.primaryGenre)) {
                                    genre = account.primaryGenre
                                }
                            },
                            enabled = !uploadState.isUploading,
                            label = { Text(account.artistName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ForestGreen,
                                selectedLabelColor = VibrantGold
                            )
                        )
                    }
                }
            }

            OutlinedTextField(
                value = caption,
                onValueChange = {
                    if (it.length <= 300) caption = it
                    validationError = null
                },
                label = { Text("Video Caption *") },
                placeholder = { Text("e.g., Studio freestyle drop #SoutheasternBlog") },
                maxLines = 3,
                enabled = !uploadState.isUploading,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("short_caption_input")
            )

            OutlinedTextField(
                value = creatorName,
                onValueChange = {
                    if (it.length <= 100) creatorName = it
                    validationError = null
                },
                label = { Text("Creator / Artist Name *") },
                singleLine = true,
                enabled = !uploadState.isUploading,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("short_creator_input")
            )

            OutlinedTextField(
                value = soundTitle,
                onValueChange = { if (it.length <= 120) soundTitle = it },
                label = { Text("Song / Sound Credit (Optional)") },
                placeholder = { Text("e.g., God's plan - Victory Anthem") },
                singleLine = true,
                enabled = !uploadState.isUploading,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("short_sound_input")
            )

            if (availableSongs.isNotEmpty()) {
                Text(
                    text = "Use Sound from App Songs",
                    style = MaterialTheme.typography.labelLarge,
                    color = VibrantGold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(availableSongs.take(25), key = { "sound_${it.id}" }) { song ->
                        val songSoundLabel = "${song.title} - ${song.artist}".take(120)
                        val isPicked = soundTitle.equals(songSoundLabel, ignoreCase = true)
                        FilterChip(
                            selected = isPicked,
                            onClick = {
                                soundTitle = songSoundLabel
                                if (MusicGenres.UPLOAD_OPTIONS.contains(song.genre)) {
                                    genre = song.genre
                                }
                            },
                            enabled = !uploadState.isUploading,
                            label = { Text(song.title) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ForestGreen,
                                selectedLabelColor = VibrantGold
                            )
                        )
                    }
                }
            }

            Text(
                text = "Category",
                style = MaterialTheme.typography.labelLarge
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MusicGenres.UPLOAD_OPTIONS) { option ->
                    FilterChip(
                        selected = genre == option,
                        onClick = { genre = option },
                        enabled = !uploadState.isUploading,
                        label = { Text(option) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            Text(
                text = "Video Source *",
                style = MaterialTheme.typography.labelLarge
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = inputMode == ShortVideoInputMode.DEVICE_PICKER,
                    onClick = {
                        inputMode = ShortVideoInputMode.DEVICE_PICKER
                        validationError = null
                    },
                    enabled = !uploadState.isUploading,
                    leadingIcon = { Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("Pick Short Video") },
                    modifier = Modifier.testTag("short_mode_file_chip")
                )
                FilterChip(
                    selected = inputMode == ShortVideoInputMode.URL,
                    onClick = {
                        inputMode = ShortVideoInputMode.URL
                        validationError = null
                    },
                    enabled = !uploadState.isUploading,
                    leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("MP4 Stream URL") },
                    modifier = Modifier.testTag("short_mode_url_chip")
                )
            }

            if (inputMode == ShortVideoInputMode.DEVICE_PICKER) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onOpenCameraClick != null) {
                        OutlinedButton(
                            onClick = onOpenCameraClick,
                            enabled = !uploadState.isUploading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("open_camera_from_upload_button")
                        ) {
                            Icon(Icons.Rounded.Videocam, contentDescription = null, tint = VibrantGold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Camera", color = VibrantGold, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            videoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        enabled = !uploadState.isUploading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.5f)
                            .height(50.dp)
                            .testTag("pick_short_video_button")
                    ) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(videoFileName ?: "Choose 1-Min Video")
                    }
                }
            } else {
                OutlinedTextField(
                    value = videoUrl,
                    onValueChange = {
                        videoUrl = it
                        validationError = null
                    },
                    label = { Text("Direct HTTPS Video URL (.mp4)") },
                    placeholder = { Text("https://example.com/short-clip.mp4") },
                    singleLine = true,
                    enabled = !uploadState.isUploading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("short_url_input")
                )
            }

            val displayedError = validationError ?: uploadState.errorText
            if (displayedError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = displayedError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (uploadState.isUploading) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { uploadState.progress },
                        color = VibrantGold,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = uploadState.statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = {
                    val cleanCaption = caption.trim()
                    val cleanCreator = creatorName.trim()
                    if (cleanCaption.isEmpty()) {
                        validationError = "Please enter a video caption."
                        return@Button
                    }
                    if (cleanCreator.isEmpty()) {
                        validationError = "Please enter a creator or artist name."
                        return@Button
                    }
                    if (inputMode == ShortVideoInputMode.DEVICE_PICKER && videoUri == null) {
                        validationError = "Please choose a short video file."
                        return@Button
                    }
                    if (inputMode == ShortVideoInputMode.URL &&
                        !videoUrl.trim().startsWith("https://") &&
                        !videoUrl.trim().startsWith("http://")
                    ) {
                        validationError = "Please enter a valid HTTPS video URL."
                        return@Button
                    }

                    onPublish(
                        cleanCaption,
                        cleanCreator,
                        soundTitle.trim().takeIf { it.isNotEmpty() },
                        genre,
                        if (inputMode == ShortVideoInputMode.DEVICE_PICKER) videoUri else null,
                        if (inputMode == ShortVideoInputMode.URL) videoUrl.trim() else null,
                        selectedTargetArtistId
                    )
                },
                enabled = !uploadState.isUploading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VibrantGold,
                    contentColor = DeepForest
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("publish_short_button")
            ) {
                Text(
                    text = if (uploadState.isUploading) "Publishing Short..." else "Publish Short Video",
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

private fun resolveShortDisplayName(context: Context, uri: Uri): String {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else {
                null
            }
        } ?: uri.lastPathSegment ?: "Selected short video"
    } catch (_: Exception) {
        uri.lastPathSegment ?: "Selected short video"
    }
}
