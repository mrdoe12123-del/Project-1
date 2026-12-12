package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ArtistProfile
import com.example.ui.MusicGenres
import com.example.ui.UploadProgressState
import com.example.ui.theme.DeepForest
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.VibrantGold

private enum class AudioInputMode {
    FILE,
    URL
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadTrackDialog(
    uploadState: UploadProgressState,
    defaultArtistName: String = "God's plan",
    defaultGenre: String = MusicGenres.UPLOAD_OPTIONS.first(),
    isAdmin: Boolean = false,
    artistAccounts: List<ArtistProfile> = emptyList(),
    initialTargetArtist: ArtistProfile? = null,
    onDismiss: () -> Unit,
    onPublish: (
        title: String,
        artist: String,
        genre: String,
        description: String?,
        coverUri: Uri?,
        audioUri: Uri?,
        audioStreamUrl: String?,
        targetArtistUserId: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTargetArtistId by remember(initialTargetArtist?.userId) {
        mutableStateOf(initialTargetArtist?.userId)
    }
    var title by remember { mutableStateOf("") }
    var artist by remember(defaultArtistName, initialTargetArtist?.userId) {
        mutableStateOf(
            (initialTargetArtist?.artistName ?: defaultArtistName).ifBlank { "God's plan" }
        )
    }
    var genre by remember(defaultGenre, initialTargetArtist?.userId) {
        val candidate = initialTargetArtist?.primaryGenre ?: defaultGenre
        mutableStateOf(
            if (MusicGenres.UPLOAD_OPTIONS.contains(candidate)) candidate else MusicGenres.UPLOAD_OPTIONS.first()
        )
    }
    var description by remember { mutableStateOf("") }
    var coverUri by remember { mutableStateOf<Uri?>(null) }
    var coverFileName by remember { mutableStateOf<String?>(null) }
    var audioMode by remember { mutableStateOf(AudioInputMode.FILE) }
    var audioUri by remember { mutableStateOf<Uri?>(null) }
    var audioFileName by remember { mutableStateOf<String?>(null) }
    var audioUrl by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val coverStorageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                    // Provider may not support persistable permissions; immediate read still works
                }
                coverUri = uri
                coverFileName = resolveDisplayName(context, uri)
                validationError = null
            }
        }
    )

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                audioUri = uri
                audioFileName = resolveDisplayName(context, uri)
                validationError = null
            }
        }
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Publish Studio Drop",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onDismiss,
                    enabled = !uploadState.isUploading,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_upload_modal")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close upload dialog"
                    )
                }
            }

            if (isAdmin && artistAccounts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Upload on Artist Account",
                        style = MaterialTheme.typography.labelLarge,
                        color = VibrantGold
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "target_my_studio") {
                            FilterChip(
                                selected = selectedTargetArtistId == null,
                                onClick = {
                                    selectedTargetArtistId = null
                                    artist = defaultArtistName.ifBlank { "God's plan" }
                                    if (MusicGenres.UPLOAD_OPTIONS.contains(defaultGenre)) {
                                        genre = defaultGenre
                                    }
                                },
                                enabled = !uploadState.isUploading,
                                label = { Text("My Studio") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VibrantGold,
                                    selectedLabelColor = DeepForest
                                ),
                                modifier = Modifier.testTag("upload_target_my_studio")
                            )
                        }
                        items(artistAccounts, key = { "target_${it.userId}" }) { profile ->
                            FilterChip(
                                selected = selectedTargetArtistId == profile.userId,
                                onClick = {
                                    selectedTargetArtistId = profile.userId
                                    artist = profile.artistName
                                    if (MusicGenres.UPLOAD_OPTIONS.contains(profile.primaryGenre)) {
                                        genre = profile.primaryGenre
                                    }
                                },
                                enabled = !uploadState.isUploading,
                                label = { Text(profile.artistName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ForestGreen,
                                    selectedLabelColor = VibrantGold
                                ),
                                modifier = Modifier.testTag("upload_target_artist_${profile.userId}")
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= 120) title = it
                    validationError = null
                },
                label = { Text("Song Title *") },
                placeholder = { Text("e.g., Southeastern Anthem") },
                singleLine = true,
                enabled = !uploadState.isUploading,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upload_title_input")
            )

            OutlinedTextField(
                value = artist,
                onValueChange = {
                    if (it.length <= 100) artist = it
                    validationError = null
                },
                label = { Text("Artist Name *") },
                placeholder = { Text("e.g., God's plan") },
                singleLine = true,
                enabled = !uploadState.isUploading,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upload_artist_input")
            )

            // Genre Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Genre",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(MusicGenres.UPLOAD_OPTIONS) { option ->
                        FilterChip(
                            selected = genre == option,
                            onClick = { genre = option },
                            enabled = !uploadState.isUploading,
                            label = { Text(option) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ForestGreen,
                                selectedLabelColor = VibrantGold
                            ),
                            modifier = Modifier.testTag("upload_genre_${option.lowercase()}")
                        )
                    }
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = {
                    if (it.length <= 400) description = it
                },
                label = { Text("Track Notes / Credits (Optional)") },
                placeholder = { Text("Producer credits, story behind the release...") },
                minLines = 2,
                maxLines = 3,
                enabled = !uploadState.isUploading,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upload_description_input")
            )

            // Album Cover Picker (Zero-Permission Phone Storage File Browser via SAF)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (coverUri != null) {
                    AsyncImage(
                        model = coverUri,
                        contentDescription = "Selected album cover",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
                OutlinedButton(
                    onClick = {
                        coverStorageLauncher.launch(arrayOf("image/*"))
                    },
                    enabled = !uploadState.isUploading,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pick_cover_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(coverFileName ?: "Browse Phone Storage for Cover")
                }
                if (coverUri != null) {
                    IconButton(
                        onClick = {
                            coverUri = null
                            coverFileName = null
                        },
                        enabled = !uploadState.isUploading,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_cover_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove selected cover"
                        )
                    }
                }
            }

            // Audio Source Mode Selector
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = audioMode == AudioInputMode.FILE,
                    onClick = { audioMode = AudioInputMode.FILE },
                    enabled = !uploadState.isUploading,
                    leadingIcon = {
                        Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    label = { Text("Audio File (MP3/WAV)") },
                    modifier = Modifier.testTag("audio_mode_file_chip")
                )
                FilterChip(
                    selected = audioMode == AudioInputMode.URL,
                    onClick = { audioMode = AudioInputMode.URL },
                    enabled = !uploadState.isUploading,
                    leadingIcon = {
                        Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    label = { Text("Audio Stream URL") },
                    modifier = Modifier.testTag("audio_mode_url_chip")
                )
            }

            if (audioMode == AudioInputMode.FILE) {
                OutlinedButton(
                    onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                    enabled = !uploadState.isUploading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("pick_audio_file_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AudioFile,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(audioFileName ?: "Select MP3 / WAV File (up to 6 MB)")
                }
            } else {
                OutlinedTextField(
                    value = audioUrl,
                    onValueChange = {
                        audioUrl = it
                        validationError = null
                    },
                    label = { Text("Audio Stream URL (HTTPS) *") },
                    placeholder = { Text("https://example.com/track.mp3") },
                    singleLine = true,
                    enabled = !uploadState.isUploading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_audio_url_input")
                )
            }

            if (uploadState.isUploading) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { uploadState.progress.coerceIn(0f, 1f) },
                        color = VibrantGold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = uploadState.statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val displayError = validationError ?: uploadState.errorText
            if (displayError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = displayError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanArtist = artist.trim()
                    val cleanDesc = description.trim().takeIf { it.isNotEmpty() }
                    when {
                        cleanTitle.isEmpty() -> validationError = "Please enter a song title."
                        cleanArtist.isEmpty() -> validationError = "Please enter an artist name."
                        audioMode == AudioInputMode.FILE && audioUri == null ->
                            validationError = "Please select an audio file (MP3/WAV)."
                        audioMode == AudioInputMode.URL &&
                            !(audioUrl.trim().startsWith("https://") || audioUrl.trim().startsWith("http://")) ->
                            validationError = "Please enter a valid HTTP/HTTPS audio URL."
                        else -> onPublish(
                            cleanTitle,
                            cleanArtist,
                            genre,
                            cleanDesc,
                            coverUri,
                            if (audioMode == AudioInputMode.FILE) audioUri else null,
                            if (audioMode == AudioInputMode.URL) audioUrl.trim() else null,
                            selectedTargetArtistId
                        )
                    }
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
                    .testTag("publish_track_button")
            ) {
                Text(
                    text = if (uploadState.isUploading) "Publishing..." else "Publish Track",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private fun resolveDisplayName(context: android.content.Context, uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) return cursor.getString(idx) ?: "Selected audio"
        }
    }
    return uri.lastPathSegment ?: "Selected audio"
}
