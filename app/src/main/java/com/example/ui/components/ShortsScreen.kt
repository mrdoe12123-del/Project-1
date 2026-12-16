package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.ContentFrame
import com.example.audio.AudioFileHelper
import com.example.data.ArtistProfile
import com.example.data.ShortSoundContext
import com.example.data.ShortSoundGrouping
import com.example.data.ShortVideo
import com.example.data.Track
import com.example.data.UiState
import com.example.data.resolvedSoundTitle
import com.example.ui.theme.DeepForest
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.LikeRose
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.VibrantGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ShortsScreen(
    shortVideosState: UiState<List<ShortVideo>>,
    allTracks: List<Track>,
    artistDirectory: List<ArtistProfile>,
    likedIds: Set<String>,
    downloadingShortIds: Set<String> = emptySet(),
    downloadedShortIds: Set<String> = emptySet(),
    currentUserId: String,
    isAdmin: Boolean,
    pendingDeepLinkShortId: String?,
    onConsumePendingDeepLink: () -> Unit,
    resolveVideoSource: suspend (ShortVideo) -> Result<String>,
    onToggleLike: (ShortVideo) -> Unit,
    onOpenComments: (ShortVideo) -> Unit,
    onDownloadShort: (ShortVideo) -> Unit = {},
    onShareShort: (ShortVideo) -> Unit,
    onRecordView: (ShortVideo) -> Unit,
    onUploadShortClick: () -> Unit,
    onOpenCameraClick: () -> Unit,
    onUseSoundCamera: (ShortSoundContext) -> Unit,
    onUseSoundUpload: (ShortSoundContext) -> Unit,
    onPlayMatchingTrack: (Track) -> Unit,
    onDeleteShortClick: (ShortVideo) -> Unit,
    onWhatsAppNotify: (String) -> Unit
) {
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("shorts_screen")
    ) {
        when (shortVideosState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = VibrantGold)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStudioCard(
                        title = "Unable to load Shorts",
                        subtitle = shortVideosState.message,
                        actionLabel = null,
                        onActionClick = null
                    )
                }
            }

            is UiState.Success -> {
                val shorts = shortVideosState.data
                if (shorts.isEmpty()) {
                    ShortsEmptyState(
                        onUploadShortClick = onUploadShortClick,
                        onOpenCameraClick = onOpenCameraClick,
                        onWhatsAppNotify = onWhatsAppNotify
                    )
                } else {
                    ShortsVerticalFeed(
                        shorts = shorts,
                        allTracks = allTracks,
                        artistDirectory = artistDirectory,
                        likedIds = likedIds,
                        downloadingShortIds = downloadingShortIds,
                        downloadedShortIds = downloadedShortIds,
                        currentUserId = currentUserId,
                        isAdmin = isAdmin,
                        pendingDeepLinkShortId = pendingDeepLinkShortId,
                        onConsumePendingDeepLink = onConsumePendingDeepLink,
                        resolveVideoSource = resolveVideoSource,
                        onToggleLike = onToggleLike,
                        onOpenComments = onOpenComments,
                        onDownloadShort = onDownloadShort,
                        onShareShort = onShareShort,
                        onRecordView = onRecordView,
                        onUploadShortClick = onUploadShortClick,
                        onOpenCameraClick = onOpenCameraClick,
                        onUseSoundCamera = onUseSoundCamera,
                        onUseSoundUpload = onUseSoundUpload,
                        onPlayMatchingTrack = onPlayMatchingTrack,
                        onDeleteShortClick = onDeleteShortClick,
                        onWhatsAppNotify = onWhatsAppNotify
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortsVerticalFeed(
    shorts: List<ShortVideo>,
    allTracks: List<Track>,
    artistDirectory: List<ArtistProfile>,
    likedIds: Set<String>,
    downloadingShortIds: Set<String>,
    downloadedShortIds: Set<String>,
    currentUserId: String,
    isAdmin: Boolean,
    pendingDeepLinkShortId: String?,
    onConsumePendingDeepLink: () -> Unit,
    resolveVideoSource: suspend (ShortVideo) -> Result<String>,
    onToggleLike: (ShortVideo) -> Unit,
    onOpenComments: (ShortVideo) -> Unit,
    onDownloadShort: (ShortVideo) -> Unit,
    onShareShort: (ShortVideo) -> Unit,
    onRecordView: (ShortVideo) -> Unit,
    onUploadShortClick: () -> Unit,
    onOpenCameraClick: () -> Unit,
    onUseSoundCamera: (ShortSoundContext) -> Unit,
    onUseSoundUpload: (ShortSoundContext) -> Unit,
    onPlayMatchingTrack: (Track) -> Unit,
    onDeleteShortClick: (ShortVideo) -> Unit,
    onWhatsAppNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val groupedShorts = remember(shorts) {
        ShortSoundGrouping.groupShortsUnderOriginal(shorts)
    }
    val pagerState = rememberPagerState(pageCount = { groupedShorts.size })
    var isMuted by remember { mutableStateOf(false) }
    var isUserPaused by remember { mutableStateOf(false) }
    var isPlayerPlaying by remember { mutableStateOf(false) }
    var isVideoLoading by remember { mutableStateOf(true) }
    var videoError by remember { mutableStateOf<String?>(null) }
    var playbackProgress by remember { mutableFloatStateOf(0f) }
    var selectedShortForSound by remember { mutableStateOf<ShortVideo?>(null) }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context.applicationContext).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            playWhenReady = true
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isVideoLoading = playbackState == Player.STATE_BUFFERING
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                isPlayerPlaying = isPlaying
            }

            override fun onPlayerError(error: PlaybackException) {
                isVideoLoading = false
                isPlayerPlaying = false
                videoError = error.localizedMessage ?: "Unable to play this short video"
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        exoPlayer.pause()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (!isUserPaused) {
            exoPlayer.play()
        }
    }

    LaunchedEffect(pendingDeepLinkShortId, groupedShorts) {
        val targetId = pendingDeepLinkShortId ?: return@LaunchedEffect
        val index = groupedShorts.indexOfFirst { it.id == targetId }
        if (index >= 0) {
            pagerState.scrollToPage(index)
            onConsumePendingDeepLink()
        }
    }

    LaunchedEffect(isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    val currentShort = groupedShorts.getOrNull(pagerState.settledPage) ?: groupedShorts.first()

    LaunchedEffect(currentShort.id) {
        isUserPaused = false
        isVideoLoading = true
        videoError = null
        playbackProgress = 0f
        exoPlayer.stop()
        exoPlayer.clearMediaItems()

        val sourceResult = resolveVideoSource(currentShort)
        sourceResult.onSuccess { playableUri ->
            val mediaItem = MediaItem.Builder()
                .setUri(playableUri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setEndPositionMs(AudioFileHelper.MAX_SHORT_VIDEO_DURATION_MS)
                        .build()
                )
                .build()
            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            exoPlayer.volume = if (isMuted) 0f else 1f
            onRecordView(currentShort)
        }.onFailure { err ->
            isVideoLoading = false
            videoError = err.localizedMessage ?: "Failed to load video stream"
        }
    }

    LaunchedEffect(exoPlayer, currentShort.id, isUserPaused) {
        while (true) {
            val duration = exoPlayer.duration
            val pos = exoPlayer.currentPosition
            playbackProgress = if (duration > 0L) {
                (pos.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            delay(200L)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("shorts_vertical_pager"),
            key = { idx -> groupedShorts[idx].id }
        ) { page ->
            val item = groupedShorts[page]
            val soundThread = remember(item.id, groupedShorts) {
                ShortSoundGrouping.buildSoundThread(item, groupedShorts)
            }
            val positionInThread = remember(item.id, soundThread) {
                val idx = soundThread.allVideos.indexOfFirst { it.id == item.id }
                if (idx >= 0) idx + 1 else 1
            }
            val isOriginalVideo = item.id == soundThread.originalVideo.id
            val isCurrentPage = page == pagerState.settledPage
            val isLiked = likedIds.contains(item.id)
            val isDownloading = downloadingShortIds.contains(item.id)
            val isDownloaded = downloadedShortIds.contains(item.id)
            val canDelete = isAdmin || item.uploadedBy == currentUserId || item.artistUserId == currentUserId

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (isCurrentPage) {
                            if (exoPlayer.isPlaying) {
                                exoPlayer.pause()
                                isUserPaused = true
                            } else {
                                exoPlayer.play()
                                isUserPaused = false
                            }
                        }
                    }
            ) {
                if (!item.thumbnailUrl.isNullOrBlank()) {
                    TrackCoverImage(
                        coverUrl = item.thumbnailUrl,
                        contentDescription = item.caption,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (isCurrentPage && videoError == null) {
                    ContentFrame(
                        player = exoPlayer,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                // Top & bottom contrast scrims for readability
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                            )
                        )
                )

                // Loading or paused or error indicator
                if (isCurrentPage && isVideoLoading && videoError == null) {
                    CircularProgressIndicator(
                        color = VibrantGold,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                if (isCurrentPage && videoError != null) {
                    Surface(
                        color = StudioSurface.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = VibrantGold,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = videoError ?: "Video unavailable",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = isCurrentPage && !isPlayerPlaying && !isVideoLoading && videoError == null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.62f))
                            .border(2.dp, VibrantGold, CircleShape)
                            .clickable {
                                exoPlayer.play()
                                isUserPaused = false
                            }
                            .testTag("short_center_play_button_${item.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play short video",
                            tint = VibrantGold,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                // Right-side TikTok action rail
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Creator avatar badge
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(ForestGreen)
                            .border(2.dp, VibrantGold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.creatorName.firstOrNull()?.uppercaseChar()?.toString() ?: "S",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = VibrantGold
                        )
                    }

                    // Explicit Play / Pause button on video
                    ShortActionRailButton(
                        icon = if (isCurrentPage && isPlayerPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        label = if (isCurrentPage && isPlayerPlaying) "Pause" else "Play",
                        tint = VibrantGold,
                        contentDescription = if (isCurrentPage && isPlayerPlaying) "Pause short video" else "Play short video",
                        testTag = "short_play_pause_button_${item.id}",
                        onClick = {
                            if (isCurrentPage) {
                                if (exoPlayer.isPlaying) {
                                    exoPlayer.pause()
                                    isUserPaused = true
                                } else {
                                    exoPlayer.play()
                                    isUserPaused = false
                                }
                            }
                        }
                    )

                    ShortActionRailButton(
                        icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        label = item.likesCount.toString(),
                        tint = if (isLiked) LikeRose else Color.White,
                        contentDescription = "Like short video",
                        testTag = "short_like_button_${item.id}",
                        onClick = { onToggleLike(item) }
                    )

                    ShortActionRailButton(
                        icon = Icons.Outlined.ChatBubbleOutline,
                        label = item.commentsCount.toString(),
                        tint = Color.White,
                        contentDescription = "Open short comments",
                        testTag = "short_comment_button_${item.id}",
                        onClick = { onOpenComments(item) }
                    )

                    ShortActionRailButton(
                        icon = if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                        label = when {
                            isDownloading -> "Saving"
                            isDownloaded && item.downloadsCount > 0L -> "${item.downloadsCount}"
                            isDownloaded -> "Saved"
                            item.downloadsCount > 0L -> "${item.downloadsCount}"
                            else -> "Save"
                        },
                        tint = if (isDownloaded) EmeraldAccent else Color.White,
                        contentDescription = if (isDownloaded) "Save short video again" else "Download short video",
                        testTag = "short_download_button_${item.id}",
                        isLoading = isDownloading,
                        onClick = { onDownloadShort(item) }
                    )

                    ShortActionRailButton(
                        icon = Icons.Rounded.Share,
                        label = "Share",
                        tint = Color.White,
                        contentDescription = "Share short video",
                        testTag = "short_share_button_${item.id}",
                        onClick = { onShareShort(item) }
                    )

                    if (canDelete) {
                        ShortActionRailButton(
                            icon = Icons.Outlined.DeleteOutline,
                            label = "Delete",
                            tint = MaterialTheme.colorScheme.error,
                            contentDescription = "Delete short video",
                            testTag = "short_delete_button_${item.id}",
                            onClick = { onDeleteShortClick(item) }
                        )
                    }

                    ShortActionRailButton(
                        icon = Icons.Rounded.Videocam,
                        label = "Use Sound",
                        tint = VibrantGold,
                        contentDescription = "Record with camera using this sound",
                        testTag = "short_camera_use_sound_button_${item.id}",
                        onClick = {
                            val orig = soundThread.originalVideo
                            onUseSoundCamera(
                                ShortSoundContext(
                                    soundTitle = soundThread.soundTitle,
                                    originalShortId = orig.id,
                                    soundCreatorName = orig.creatorName,
                                    soundCreatorUserId = orig.artistUserId ?: orig.uploadedBy,
                                    sourceShort = orig
                                )
                            )
                        }
                    )

                    // TikTok spinning vinyl disc for "Use Sound" + video count badge
                    ShortSpinningSoundDisc(
                        isSpinning = isCurrentPage && isPlayerPlaying,
                        videoCount = soundThread.totalVideoCount,
                        onClick = { selectedShortForSound = item },
                        testTag = "short_sound_disc_${item.id}"
                    )
                }

                // Bottom-left creator & caption info
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 84.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "@${item.creatorName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = CircleShape,
                            color = ForestGreen.copy(alpha = 0.8f),
                            border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = item.genre,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = VibrantGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = item.durationLabel?.takeIf { it.isNotBlank() } ?: "01:00",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = item.caption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Sound thread linkage badge: Original #1 vs Video under Original + Accounts count
                    Surface(
                        onClick = { selectedShortForSound = item },
                        shape = CircleShape,
                        color = if (isOriginalVideo) {
                            ForestGreen.copy(alpha = 0.78f)
                        } else {
                            Color.Black.copy(alpha = 0.62f)
                        },
                        border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("short_thread_badge_${item.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = null,
                                tint = VibrantGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isOriginalVideo) {
                                    "Original • ${soundThread.totalVideoCount} ${if (soundThread.totalVideoCount == 1) "video" else "videos"} • ${soundThread.accountsUsingSound.size} ${if (soundThread.accountsUsingSound.size == 1) "account" else "accounts"}"
                                } else {
                                    "Under @${soundThread.originalVideo.creatorName} • #$positionInThread of ${soundThread.totalVideoCount} • ${soundThread.accountsUsingSound.size} accounts"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = VibrantGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = { selectedShortForSound = item },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.56f),
                            border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .testTag("short_sound_pill_${item.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = VibrantGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = soundThread.soundTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Text(
                                    text = "• ${soundThread.totalVideoCount} • Use Sound",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = VibrantGold
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${item.viewsCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                // Bottom playback progress indicator
                if (isCurrentPage) {
                    LinearProgressIndicator(
                        progress = { playbackProgress },
                        color = VibrantGold,
                        trackColor = Color.White.copy(alpha = 0.22f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .align(Alignment.BottomCenter)
                    )
                }
            }
        }

        // Top Shorts Bar Overlay
        ShortsTopBarOverlay(
            isMuted = isMuted,
            onToggleMute = { isMuted = !isMuted },
            onOpenCameraClick = onOpenCameraClick,
            onUploadShortClick = onUploadShortClick,
            onWhatsAppClick = {
                WhatsAppContactHelper.openWhatsApp(
                    context = context,
                    onFallback = onWhatsAppNotify
                )
            },
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }

    selectedShortForSound?.let { activeShort ->
        val soundLabel = activeShort.resolvedSoundTitle()
        val matchingTrack = allTracks.firstOrNull { track ->
            soundLabel.contains(track.title, ignoreCase = true) ||
                soundLabel.equals("${track.title} - ${track.artist}", ignoreCase = true)
        }
        ShortSoundSheet(
            shortVideo = activeShort,
            allShorts = groupedShorts,
            artistDirectory = artistDirectory,
            matchingTrack = matchingTrack,
            isAdmin = isAdmin,
            onDismiss = { selectedShortForSound = null },
            onUseSoundCamera = { soundCtx ->
                onUseSoundCamera(soundCtx)
            },
            onUseSoundUpload = { soundCtx ->
                onUseSoundUpload(soundCtx)
            },
            onSelectShort = { clip ->
                val idx = groupedShorts.indexOfFirst { it.id == clip.id }
                if (idx >= 0) {
                    scope.launch {
                        pagerState.animateScrollToPage(idx)
                    }
                }
            },
            onPlayTrack = onPlayMatchingTrack
        )
    }
}

@Composable
private fun ShortSpinningSoundDisc(
    isSpinning: Boolean,
    videoCount: Int,
    onClick: () -> Unit,
    testTag: String
) {
    val infiniteTransition = rememberInfiniteTransition(label = "sound_disc_spin")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sound_disc_angle"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .graphicsLayer {
                        rotationZ = if (isSpinning) angle else 0f
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(ForestGreen, Color(0xFF0A0F0D), Color.Black)
                        )
                    )
                    .border(2.dp, VibrantGold, CircleShape)
                    .clickable(onClick = onClick)
                    .testTag(testTag),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Album,
                    contentDescription = "Use this sound",
                    tint = VibrantGold,
                    modifier = Modifier.size(28.dp)
                )
            }
            if (videoCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = VibrantGold,
                    border = BorderStroke(1.dp, DeepForest)
                ) {
                    Text(
                        text = videoCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = DeepForest,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        }
        Text(
            text = "Sound ($videoCount)",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = VibrantGold
        )
    }
}

@Composable
private fun ShortsTopBarOverlay(
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onOpenCameraClick: () -> Unit,
    onUploadShortClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Shorts",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Surface(
                shape = CircleShape,
                color = ForestGreen.copy(alpha = 0.82f),
                border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.55f))
            ) {
                Text(
                    text = "Southeastern",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = VibrantGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onWhatsAppClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(EmeraldAccent.copy(alpha = 0.22f))
                    .testTag("shorts_whatsapp_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Chat,
                    contentDescription = "Contact us on WhatsApp",
                    tint = EmeraldAccent
                )
            }

            IconButton(
                onClick = onToggleMute,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .testTag("shorts_mute_button")
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = if (isMuted) "Unmute shorts" else "Mute shorts",
                    tint = Color.White
                )
            }

            IconButton(
                onClick = onOpenCameraClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(ForestGreen.copy(alpha = 0.88f))
                    .border(1.5.dp, VibrantGold, CircleShape)
                    .testTag("shorts_top_camera_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = "Record short with camera",
                    tint = VibrantGold
                )
            }

            Button(
                onClick = onUploadShortClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VibrantGold,
                    contentColor = DeepForest
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(40.dp)
                    .testTag("upload_short_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "Short",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun ShortActionRailButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    contentDescription: String,
    testTag: String,
    isLoading: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        IconButton(
            onClick = onClick,
            enabled = !isLoading,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.42f))
                .testTag(testTag)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = VibrantGold,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(25.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

@Composable
private fun ShortsEmptyState(
    onUploadShortClick: () -> Unit,
    onOpenCameraClick: () -> Unit,
    onWhatsAppNotify: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioObsidian)
            .statusBarsPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Shorts",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onOpenCameraClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(ForestGreen.copy(alpha = 0.88f))
                        .border(1.5.dp, VibrantGold, CircleShape)
                        .testTag("shorts_empty_camera_button")
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = "Open camera", tint = VibrantGold)
                }
                Button(
                    onClick = onUploadShortClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VibrantGold,
                        contentColor = DeepForest
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("upload_short_empty_top_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Upload Short", fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        EmptyStudioCard(
            title = "No short videos yet",
            subtitle = "Record with the camera or upload a 1-minute vertical music reel for Southeastern Blog listeners.",
            actionLabel = "Record with Camera",
            onActionClick = onOpenCameraClick
        )

        WhatsAppContactCard(
            onNotify = { msg -> onWhatsAppNotify(msg) }
        )
    }
}
