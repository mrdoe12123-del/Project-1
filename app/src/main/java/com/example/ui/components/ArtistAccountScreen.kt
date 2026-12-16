package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.audio.AudioFileHelper
import com.example.data.ArtistProfile
import com.example.data.Track
import com.example.data.UserSettings
import com.example.ui.MusicGenres
import com.example.ui.theme.DeepForest
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.VibrantGold

enum class AccountSectionTab(val label: String) {
    ARTIST_PROFILE("Artist Account"),
    SETTINGS("Account Settings")
}

@Composable
fun ArtistAccountScreen(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    isAdmin: Boolean,
    artistProfile: ArtistProfile?,
    artistDirectory: List<ArtistProfile>,
    userSettings: UserSettings,
    allTracks: List<Track>,
    isSavingProfile: Boolean,
    isSavingSettings: Boolean,
    downloadedCount: Int,
    offlineCacheBytes: Long,
    playerCurrentId: String?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    likedIds: Set<String>,
    playlistIds: Set<String>,
    downloadingIds: Set<String>,
    downloadedIds: Set<String>,
    initialSection: AccountSectionTab = AccountSectionTab.ARTIST_PROFILE,
    onSaveProfile: (
        artistName: String,
        accountType: String,
        primaryGenre: String,
        bio: String?,
        location: String?,
        socialLink: String?,
        avatarUri: Uri?,
        existingAvatarUrl: String?,
        clearAvatar: Boolean
    ) -> Unit,
    onSaveSettings: (
        autoPlayNext: Boolean,
        highQualityAudio: Boolean,
        showTrackNotes: Boolean,
        defaultSpeed: Double,
        payoutMobileNumber: String?
    ) -> Unit,
    onUploadClick: () -> Unit,
    onOpenOfflineLibrary: () -> Unit,
    onClearOfflineCache: () -> Unit,
    onSignOutClick: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onTogglePlaylist: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onCommentsClick: (Track) -> Unit,
    onDeleteTrack: (Track) -> Unit,
    onViewTrack: (Track) -> Unit,
    onShareTrack: (Track) -> Unit = {},
    onUploadToArtist: (ArtistProfile) -> Unit = {},
    onWhatsAppNotify: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var sectionTab by remember(initialSection) { mutableStateOf(initialSection) }
    var confirmClearCache by remember { mutableStateOf(false) }

    // Artist Profile Form State
    var artistName by remember { mutableStateOf(artistProfile?.artistName ?: userDisplayName) }
    var accountType by remember { mutableStateOf(artistProfile?.accountType ?: "artist") }
    var primaryGenre by remember { mutableStateOf(artistProfile?.primaryGenre ?: MusicGenres.UPLOAD_OPTIONS.first()) }
    var bio by remember { mutableStateOf(artistProfile?.bio ?: "") }
    var location by remember { mutableStateOf(artistProfile?.location ?: "") }
    var socialLink by remember { mutableStateOf(artistProfile?.socialLink ?: "") }
    var pickedAvatarUri by remember { mutableStateOf<Uri?>(null) }
    var clearAvatar by remember { mutableStateOf(false) }
    var profileValidationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(artistProfile) {
        if (artistProfile != null) {
            artistName = artistProfile.artistName
            accountType = artistProfile.accountType
            primaryGenre = artistProfile.primaryGenre
            bio = artistProfile.bio ?: ""
            location = artistProfile.location ?: ""
            socialLink = artistProfile.socialLink ?: ""
            pickedAvatarUri = null
            clearAvatar = false
        }
    }

    // Account Settings Form State
    var autoPlayNext by remember { mutableStateOf(userSettings.autoPlayNext) }
    var highQualityAudio by remember { mutableStateOf(userSettings.highQualityAudio) }
    var showTrackNotes by remember { mutableStateOf(userSettings.showTrackNotes) }
    var defaultSpeed by remember { mutableDoubleStateOf(userSettings.defaultSpeed) }
    var payoutMobileNumber by remember { mutableStateOf(userSettings.payoutMobileNumber ?: "") }

    LaunchedEffect(userSettings) {
        autoPlayNext = userSettings.autoPlayNext
        highQualityAudio = userSettings.highQualityAudio
        showTrackNotes = userSettings.showTrackNotes
        defaultSpeed = userSettings.defaultSpeed
        payoutMobileNumber = userSettings.payoutMobileNumber ?: ""
    }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                }
                pickedAvatarUri = uri
                clearAvatar = false
                profileValidationError = null
            }
        }
    )

    val myTracks = remember(allTracks, currentUserId, artistProfile) {
        val profileName = artistProfile?.artistName?.trim()
        allTracks.filter { track ->
            track.artistUserId == currentUserId ||
                track.uploadedBy == currentUserId ||
                (!profileName.isNullOrBlank() && track.artist.equals(profileName, ignoreCase = true))
        }.sortedByDescending { it.playsCount }
    }

    val totalStreams = remember(myTracks) { myTracks.sumOf { it.playsCount } }
    val totalDownloads = remember(myTracks) { myTracks.sumOf { it.downloadsCount } }
    val totalLikes = remember(myTracks) { myTracks.sumOf { it.likesCount } }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("artist_account_screen")
    ) {
        // Header Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(DeepForest.copy(alpha = 0.9f), StudioSurfaceElevated)
                            )
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(DeepForest)
                                .border(2.dp, VibrantGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                pickedAvatarUri != null -> AsyncImage(
                                    model = pickedAvatarUri,
                                    contentDescription = "Selected artist avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                !clearAvatar && !artistProfile?.avatarUrl.isNullOrBlank() -> TrackCoverImage(
                                    coverUrl = artistProfile?.avatarUrl,
                                    contentDescription = "Artist avatar",
                                    modifier = Modifier.fillMaxSize()
                                )
                                else -> Text(
                                    text = (artistName.ifBlank { userDisplayName }).firstOrNull()?.uppercaseChar()?.toString() ?: "A",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = VibrantGold
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = artistName.ifBlank { userDisplayName },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isAdmin || myTracks.isNotEmpty()) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = "Verified Creator",
                                        tint = VibrantGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = CircleShape,
                                color = ForestGreen.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = if (accountType == "artist") "Artist Studio • $primaryGenre" else "Listener Account",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = VibrantGold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section Switcher Pills
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AccountSectionTab.entries.forEach { tab ->
                    val selected = sectionTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = { sectionTab = tab },
                        leadingIcon = {
                            Icon(
                                imageVector = if (tab == AccountSectionTab.ARTIST_PROFILE) {
                                    Icons.Rounded.AccountCircle
                                } else {
                                    Icons.Rounded.Settings
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VibrantGold,
                            selectedLabelColor = DeepForest,
                            selectedLeadingIconColor = DeepForest,
                            containerColor = StudioSurfaceElevated,
                            labelColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("account_subtab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        if (sectionTab == AccountSectionTab.ARTIST_PROFILE) {
            // Artist Analytics Banner
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        AccountStatColumn(value = myTracks.size.toString(), label = "Songs", color = VibrantGold)
                        AccountStatColumn(value = totalStreams.toString(), label = "Streams", color = EmeraldAccent)
                        AccountStatColumn(value = totalDownloads.toString(), label = "Downloads", color = Color.White)
                        AccountStatColumn(value = totalLikes.toString(), label = "Likes", color = VibrantGold)
                    }
                }
            }

            // Artist Profile Editor Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.ManageAccounts, contentDescription = null, tint = VibrantGold)
                            Text(
                                text = "Artist Profile & Identity",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }

                        // Account Role Selector
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = accountType == "artist",
                                onClick = { accountType = "artist" },
                                label = { Text("Artist Account") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ForestGreen,
                                    selectedLabelColor = VibrantGold
                                ),
                                modifier = Modifier.testTag("role_artist_chip")
                            )
                            FilterChip(
                                selected = accountType == "listener",
                                onClick = { accountType = "listener" },
                                label = { Text("Listener Account") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ForestGreen,
                                    selectedLabelColor = VibrantGold
                                ),
                                modifier = Modifier.testTag("role_listener_chip")
                            )
                        }

                        // Avatar Picker Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { avatarPickerLauncher.launch(arrayOf("image/*")) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pick_artist_avatar_button")
                            ) {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Choose Artist Photo", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (pickedAvatarUri != null || (!clearAvatar && !artistProfile?.avatarUrl.isNullOrBlank())) {
                                IconButton(
                                    onClick = {
                                        pickedAvatarUri = null
                                        clearAvatar = true
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove avatar")
                                }
                            }
                        }

                        OutlinedTextField(
                            value = artistName,
                            onValueChange = {
                                if (it.length <= 100) artistName = it
                                profileValidationError = null
                            },
                            label = { Text("Artist / Stage Name *") },
                            placeholder = { Text("e.g., God's plan") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("artist_name_input")
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Primary Genre",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(MusicGenres.UPLOAD_OPTIONS) { genre ->
                                    FilterChip(
                                        selected = primaryGenre == genre,
                                        onClick = { primaryGenre = genre },
                                        label = { Text(genre) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ForestGreen,
                                            selectedLabelColor = VibrantGold
                                        )
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = location,
                            onValueChange = { if (it.length <= 80) location = it },
                            label = { Text("City / Country (Optional)") },
                            placeholder = { Text("e.g., Monrovia, Liberia") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("artist_location_input")
                        )

                        OutlinedTextField(
                            value = bio,
                            onValueChange = { if (it.length <= 300) bio = it },
                            label = { Text("Artist Bio (Optional)") },
                            placeholder = { Text("Tell listeners about your sound and story...") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("artist_bio_input")
                        )

                        OutlinedTextField(
                            value = socialLink,
                            onValueChange = { if (it.length <= 200) socialLink = it },
                            label = { Text("Social or Music Link (Optional)") },
                            placeholder = { Text("https://instagram.com/...") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("artist_social_input")
                        )

                        profileValidationError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Button(
                            onClick = {
                                val cleanName = artistName.trim()
                                if (cleanName.isEmpty()) {
                                    profileValidationError = "Please enter your artist or display name."
                                } else {
                                    onSaveProfile(
                                        cleanName,
                                        accountType,
                                        primaryGenre,
                                        bio,
                                        location,
                                        socialLink,
                                        pickedAvatarUri,
                                        artistProfile?.avatarUrl,
                                        clearAvatar
                                    )
                                }
                            },
                            enabled = !isSavingProfile,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VibrantGold,
                                contentColor = DeepForest
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("save_artist_profile_button")
                        ) {
                            if (isSavingProfile) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = DeepForest,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = if (isSavingProfile) {
                                    "Saving Profile..."
                                } else if (artistProfile == null) {
                                    "Create Artist Account"
                                } else {
                                    "Save Artist Profile"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Artist Releases Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "My Releases (${myTracks.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    if (isAdmin) {
                        Button(
                            onClick = onUploadClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ForestGreen,
                                contentColor = VibrantGold
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("artist_publish_song_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Publish Song", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (myTracks.isEmpty()) {
                item {
                    EmptyStudioCard(
                        title = "No releases under this account yet",
                        subtitle = if (isAdmin) {
                            "Tap Publish Song to upload your music directly from phone storage."
                        } else {
                            "Songs published onto your artist account will appear here."
                        },
                        actionLabel = if (isAdmin) "Publish First Song" else null,
                        onActionClick = if (isAdmin) onUploadClick else null
                    )
                }
            } else {
                items(myTracks, key = { "my_release_${it.id}" }) { track ->
                    TrackCard(
                        track = track,
                        isCurrentTrack = playerCurrentId == track.id,
                        isPlaying = isPlaying,
                        isBuffering = isBuffering,
                        isLiked = likedIds.contains(track.id),
                        inPlaylist = playlistIds.contains(track.id),
                        isDownloading = downloadingIds.contains(track.id),
                        isDownloaded = downloadedIds.contains(track.id),
                        isAdmin = isAdmin || track.uploadedBy == currentUserId,
                        onPlayClick = { onPlayTrack(track) },
                        onToggleLike = { onToggleLike(track) },
                        onTogglePlaylist = { onTogglePlaylist(track) },
                        onAddToQueue = { onAddToQueue(track) },
                        onDownloadClick = { onDownloadTrack(track) },
                        onCommentsClick = { onCommentsClick(track) },
                        onDeleteClick = { onDeleteTrack(track) },
                        onViewClick = { onViewTrack(track) },
                        onShareClick = { onShareTrack(track) }
                    )
                }
            }

            // Community Artist Directory
            if (artistDirectory.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Artists on Southeastern Blog",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        if (isAdmin) {
                            Text(
                                text = "Admin Studio ($userEmail): Upload a song onto any artist account below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = VibrantGold
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(artistDirectory, key = { "dir_${it.userId}" }) { artist ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = StudioSurfaceElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (artist.userId == currentUserId) VibrantGold else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.width(if (isAdmin) 172.dp else 152.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(CircleShape)
                                                .background(DeepForest)
                                                .border(1.5.dp, VibrantGold, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (!artist.avatarUrl.isNullOrBlank()) {
                                                TrackCoverImage(
                                                    coverUrl = artist.avatarUrl,
                                                    contentDescription = "Avatar for ${artist.artistName}",
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Text(
                                                    text = artist.artistName.firstOrNull()?.uppercaseChar()?.toString() ?: "A",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = VibrantGold
                                                )
                                            }
                                        }
                                        Text(
                                            text = artist.artistName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = artist.primaryGenre,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VibrantGold,
                                            maxLines = 1
                                        )
                                        if (!artist.location.isNullOrBlank()) {
                                            Text(
                                                text = artist.location,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (isAdmin) {
                                            Button(
                                                onClick = { onUploadToArtist(artist) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = ForestGreen,
                                                    contentColor = VibrantGold
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(36.dp)
                                                    .testTag("upload_to_artist_${artist.userId}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Add,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Upload Song",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // ACCOUNT SETTINGS TAB
            // 1. Connected Google Account
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = VibrantGold)
                            Text(
                                text = "Google Account",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        Text(
                            text = "Signed in as $userDisplayName",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldAccent
                            )
                        }
                        OutlinedButton(
                            onClick = onSignOutClick,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Create or Switch Google Account",
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 2. Audio & Playback Settings
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = VibrantGold)
                            Text(
                                text = "Audio & Playback Preferences",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }

                        SettingSwitchRow(
                            title = "High-Quality Audio",
                            subtitle = "Bit-exact studio clarity playback and full-fidelity downloads",
                            checked = highQualityAudio,
                            onCheckedChange = { highQualityAudio = it },
                            testTag = "setting_hq_audio_switch"
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        SettingSwitchRow(
                            title = "Auto-Play Next Song",
                            subtitle = "Continue streaming highest-stream tracks automatically",
                            checked = autoPlayNext,
                            onCheckedChange = { autoPlayNext = it },
                            testTag = "setting_autoplay_switch"
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        SettingSwitchRow(
                            title = "Show Release Notes & Credits",
                            subtitle = "Display producer notes and artist credits on track sheets",
                            checked = showTrackNotes,
                            onCheckedChange = { showTrackNotes = it },
                            testTag = "setting_notes_switch"
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Default Playback Speed",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0.75, 1.0, 1.25, 1.5).forEach { speed ->
                                    FilterChip(
                                        selected = kotlin.math.abs(defaultSpeed - speed) < 0.05,
                                        onClick = { defaultSpeed = speed },
                                        label = { Text("${speed}x") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ForestGreen,
                                            selectedLabelColor = VibrantGold
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Creator Payout & Save Settings
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Payments, contentDescription = null, tint = VibrantGold)
                            Text(
                                text = "Payout & Download Settings",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }

                        OutlinedTextField(
                            value = payoutMobileNumber,
                            onValueChange = { if (it.length <= 30) payoutMobileNumber = it },
                            label = { Text("Private Mobile Money Number (Optional)") },
                            placeholder = { Text("e.g., 0770251042") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setting_payout_number_input")
                        )

                        Text(
                            text = "Platform download transfer code: $DOWNLOAD_USSD_CODE ($DOWNLOAD_FEE_LABEL to $DOWNLOAD_RECIPIENT_NUMBER)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = {
                                onSaveSettings(
                                    autoPlayNext,
                                    highQualityAudio,
                                    showTrackNotes,
                                    defaultSpeed,
                                    payoutMobileNumber
                                )
                            },
                            enabled = !isSavingSettings,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VibrantGold,
                                contentColor = DeepForest
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("save_account_settings_button")
                        ) {
                            if (isSavingSettings) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = DeepForest,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = if (isSavingSettings) "Saving Settings..." else "Save Account Settings",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 4. Offline Downloads & Cache Storage
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = VibrantGold)
                            Text(
                                text = "Unlimited App Storage",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        Text(
                            text = "$downloadedCount songs saved • ${AudioFileHelper.formatFileSize(offlineCacheBytes)} cached (Unlimited)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = onOpenOfflineLibrary,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Downloads", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { confirmClearCache = true },
                                enabled = downloadedCount > 0 || offlineCacheBytes > 0L,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("clear_offline_cache_button")
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Clear Cache", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 5. Contact Us on WhatsApp
            item {
                WhatsAppContactCard(
                    onNotify = onWhatsAppNotify
                )
            }
        }
    }

    if (confirmClearCache) {
        AlertDialog(
            onDismissRequest = { confirmClearCache = false },
            title = { Text("Clear Offline Cache") },
            text = { Text("Remove all cached offline tracks from app storage? Files already exported to your Downloads folder remain safe.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClearCache = false
                        onClearOfflineCache()
                    }
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearCache = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun AccountStatColumn(
    value: String,
    label: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = DeepForest,
                checkedTrackColor = VibrantGold
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
