package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.AudioFileHelper
import com.example.audio.PlayerState
import com.example.audio.RepeatMode
import com.example.data.Track
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.DeepForest
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.LikeRose
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.VibrantGold
import kotlin.math.abs

private val PLAYBACK_SPEEDS = listOf(0.75f, 1.0f, 1.25f, 1.5f)

@Composable
fun NowPlayingSheet(
    playerState: PlayerState,
    isLiked: Boolean,
    inPlaylist: Boolean,
    isDownloading: Boolean,
    isDownloaded: Boolean,
    upNextTracks: List<Track>,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onToggleLike: () -> Unit,
    onTogglePlaylist: () -> Unit,
    onDownloadClick: () -> Unit,
    onCommentsClick: () -> Unit,
    onShareClick: (Track) -> Unit,
    onPlayQueueTrack: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    val track = playerState.currentTrack ?: return
    val duration = playerState.durationMs.coerceAtLeast(0L)
    val currentPos = playerState.currentPositionMs.coerceIn(0L, duration.coerceAtLeast(1L))

    var isScrubbing by remember(track.id) { mutableStateOf(false) }
    var scrubFraction by remember(track.id) { mutableFloatStateOf(0f) }

    val progressFraction = if (isScrubbing) {
        scrubFraction
    } else if (duration > 0L) {
        (currentPos.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val displayPositionMs = if (isScrubbing && duration > 0L) {
        (scrubFraction * duration).toLong()
    } else {
        currentPos
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ForestGreen.copy(alpha = 0.55f),
                        StudioObsidian,
                        StudioObsidian
                    )
                )
            )
            .testTag("now_playing_sheet")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_collapse")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Minimize player",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "NOW PLAYING",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = VibrantGold
                        )
                        Text(
                            text = "Southeastern Blog",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = { onShareClick(track) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_share")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share ${track.title}",
                            tint = Color.White
                        )
                    }
                }
            }

            // Cover Art with studio glow
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .widthIn(max = 320.dp)
                        .aspectRatio(1f)
                        .shadow(
                            elevation = 24.dp,
                            shape = RoundedCornerShape(24.dp),
                            ambientColor = VibrantGold,
                            spotColor = VibrantGold
                        )
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.5.dp, VibrantGold.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                ) {
                    TrackCoverImage(
                        coverUrl = track.coverUrl,
                        contentDescription = "Album artwork for ${track.title}",
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Track Metadata & Live Counts
            item {
                Spacer(modifier = Modifier.height(22.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.titleMedium,
                                color = VibrantGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ForestGreen.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = track.genre.ifBlank { "Afrobeats" },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = VibrantGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatBadge(label = "${track.playsCount} plays")
                        StatBadge(label = "${track.likesCount} likes")
                        StatBadge(label = "${track.downloadsCount} downloads")
                    }

                    if (!track.description.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = track.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Audiomack-style Interactive Waveform Scrubber
            item {
                Spacer(modifier = Modifier.height(22.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                ) {
                    AudiomackWaveformScrubber(
                        trackKey = track.id,
                        progress = progressFraction,
                        enabled = duration > 0L && !playerState.isBuffering,
                        onScrub = { frac ->
                            isScrubbing = true
                            scrubFraction = frac
                        },
                        onScrubFinished = {
                            if (duration > 0L) {
                                onSeekTo((scrubFraction * duration).toLong())
                            }
                            isScrubbing = false
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = AudioFileHelper.formatMillis(displayPositionMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = VibrantGold
                        )
                        Text(
                            text = AudioFileHelper.formatMillis(duration),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Main Transport Controls
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_shuffle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = if (playerState.isShuffleEnabled) "Shuffle on" else "Shuffle off",
                            tint = if (playerState.isShuffleEnabled) VibrantGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = onPrevious,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_previous")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous track",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Surface(
                        onClick = onTogglePlayPause,
                        enabled = !playerState.isBuffering,
                        shape = CircleShape,
                        color = VibrantGold,
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .size(68.dp)
                            .testTag("now_playing_play_pause")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (playerState.isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    color = DeepForest,
                                    strokeWidth = 3.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                                    tint = DeepForest,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onNext,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_next")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next track",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_repeat")
                    ) {
                        val (icon, tint, desc) = when (playerState.repeatMode) {
                            RepeatMode.OFF -> Triple(Icons.Rounded.Repeat, MaterialTheme.colorScheme.onSurfaceVariant, "Repeat off")
                            RepeatMode.ALL -> Triple(Icons.Rounded.Repeat, VibrantGold, "Repeat all")
                            RepeatMode.ONE -> Triple(Icons.Rounded.RepeatOne, VibrantGold, "Repeat one")
                        }
                        Icon(imageVector = icon, contentDescription = desc, tint = tint)
                    }
                }
            }

            // Secondary Studio Pill Bar: Speed, Like, Playlist, Download, Comments
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioSurfaceElevated,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Speed Cycle Pill
                        val speedLabel = if (playerState.playbackSpeed == 1.0f) "1x" else "${playerState.playbackSpeed}x"
                        Surface(
                            onClick = {
                                val nextIndex = (PLAYBACK_SPEEDS.indexOfFirst {
                                    abs(it - playerState.playbackSpeed) < 0.05f
                                } + 1) % PLAYBACK_SPEEDS.size
                                onSetSpeed(PLAYBACK_SPEEDS[nextIndex])
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = StudioSurface,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("now_playing_speed")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = "Playback speed",
                                    tint = if (playerState.playbackSpeed != 1.0f) VibrantGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = speedLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (playerState.playbackSpeed != 1.0f) VibrantGold else Color.White
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggleLike,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("now_playing_like")
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (isLiked) "Unlike track" else "Like track",
                                tint = if (isLiked) LikeRose else Color.White
                            )
                        }

                        IconButton(
                            onClick = onTogglePlaylist,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("now_playing_playlist")
                        ) {
                            Icon(
                                imageVector = if (inPlaylist) Icons.Rounded.BookmarkAdded else Icons.Outlined.BookmarkAdd,
                                contentDescription = if (inPlaylist) "Remove from playlist" else "Add to playlist",
                                tint = if (inPlaylist) VibrantGold else Color.White
                            )
                        }

                        IconButton(
                            onClick = onDownloadClick,
                            enabled = !isDownloading,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("now_playing_download")
                        ) {
                            if (isDownloading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = VibrantGold
                                )
                            } else {
                                Icon(
                                    imageVector = if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Outlined.Download,
                                    contentDescription = "Download track",
                                    tint = if (isDownloaded) MaterialTheme.colorScheme.secondary else Color.White
                                )
                            }
                        }

                        IconButton(
                            onClick = onCommentsClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("now_playing_comments")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = "Open comments (${track.commentsCount})",
                                tint = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                HighQualityDownloadButton(
                    isDownloading = isDownloading,
                    isDownloaded = isDownloaded,
                    onClick = onDownloadClick,
                    compact = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .testTag("now_playing_hq_download_cta")
                )
            }

            // Up Next Queue Section
            if (upNextTracks.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = null,
                            tint = VibrantGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Up Next",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                itemsIndexed(upNextTracks.take(12), key = { _, item -> "queue_${item.id}" }) { index, queuedTrack ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StudioSurfaceElevated.copy(alpha = 0.72f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onPlayQueueTrack(queuedTrack) }
                            .testTag("queue_item_${queuedTrack.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = VibrantGold,
                                modifier = Modifier.width(26.dp)
                            )
                            TrackCoverImage(
                                coverUrl = queuedTrack.coverUrl,
                                contentDescription = "Cover for ${queuedTrack.title}",
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = queuedTrack.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${queuedTrack.artist} • ${queuedTrack.genre}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!queuedTrack.durationLabel.isNullOrBlank()) {
                                Text(
                                    text = queuedTrack.durationLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun AudiomackWaveformScrubber(
    trackKey: String,
    progress: Float,
    enabled: Boolean,
    onScrub: (Float) -> Unit,
    onScrubFinished: () -> Unit
) {
    val barHeights = remember(trackKey) {
        val seed = trackKey.hashCode()
        List(44) { idx ->
            val wave = kotlin.math.sin((idx * 0.48) + (seed % 19))
            val harmonic = kotlin.math.cos((idx * 0.91) + (seed % 7))
            (0.28f + 0.66f * ((wave * 0.6f + harmonic * 0.4f + 1.0) / 2.0).toFloat()).coerceIn(0.22f, 1.0f)
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .pointerInput(trackKey, enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onScrub(frac)
                    onScrubFinished()
                }
            }
            .pointerInput(trackKey, enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = { onScrubFinished() },
                    onDragCancel = { onScrubFinished() }
                ) { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onScrub(frac)
                }
            }
            .testTag("waveform_scrubber")
    ) {
        val count = barHeights.size
        val slotWidth = size.width / count
        val barWidth = (slotWidth * 0.58f).coerceAtLeast(3f)
        val activeIndex = (progress * count).toInt()

        barHeights.forEachIndexed { index, amplitude ->
            val barH = size.height * amplitude
            val top = (size.height - barH) / 2f
            val left = index * slotWidth + (slotWidth - barWidth) / 2f
            val isPlayed = index <= activeIndex && progress > 0f
            val barColor = when {
                index == activeIndex && progress > 0f -> AmberGlow
                isPlayed -> VibrantGold
                else -> Color.White.copy(alpha = 0.22f)
            }
            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, top),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
private fun StatBadge(label: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = StudioSurfaceElevated
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
