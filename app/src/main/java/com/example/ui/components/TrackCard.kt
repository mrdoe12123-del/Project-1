package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Track
import com.example.ui.theme.DeepForest
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.LikeRose
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.VibrantGold

@Composable
fun TrackCard(
    track: Track,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isLiked: Boolean,
    inPlaylist: Boolean,
    isDownloading: Boolean,
    isDownloaded: Boolean,
    isAdmin: Boolean,
    onPlayClick: () -> Unit,
    onToggleLike: () -> Unit,
    onTogglePlaylist: () -> Unit,
    onAddToQueue: () -> Unit,
    onDownloadClick: () -> Unit,
    onCommentsClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onViewClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    rank: Int? = null
) {
    val borderColor = if (isCurrentTrack) {
        VibrantGold.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("track_card_${track.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (isCurrentTrack) 4.dp else 1.dp,
        border = BorderStroke(if (isCurrentTrack) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (rank != null) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (rank <= 3) VibrantGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(30.dp)
                    )
                }

                // Album Cover with Play overlay
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onPlayClick)
                        .testTag("play_track_button_${track.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    TrackCoverImage(
                        coverUrl = track.coverUrl,
                        contentDescription = "Cover art for ${track.title}",
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = if (isCurrentTrack) 0.42f else 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isCurrentTrack) VibrantGold else Color.Black.copy(alpha = 0.68f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCurrentTrack && isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = DeepForest,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (isCurrentTrack && isPlaying) {
                                        Icons.Rounded.Pause
                                    } else {
                                        Icons.Rounded.PlayArrow
                                    },
                                    contentDescription = if (isCurrentTrack && isPlaying) "Pause ${track.title}" else "Play ${track.title}",
                                    tint = if (isCurrentTrack) DeepForest else Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Title, Artist, Genre & Meta Pills (tap to open high-quality Track & Download View)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onViewClick)
                        .padding(vertical = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isCurrentTrack && isPlaying) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Now playing",
                                tint = VibrantGold,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ForestGreen.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = track.genre.ifBlank { "Afrobeats" },
                                style = MaterialTheme.typography.labelSmall,
                                color = VibrantGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Headphones,
                                contentDescription = null,
                                tint = VibrantGold,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${track.playsCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        MetaChip(label = "${track.likesCount} likes")
                        MetaChip(label = "${track.downloadsCount} dl")
                        if (!track.durationLabel.isNullOrBlank()) {
                            MetaChip(label = track.durationLabel)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Secondary Icon Row (48dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                ) {
                    // Like Toggle
                    IconButton(
                        onClick = onToggleLike,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("like_track_${track.id}")
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isLiked) "Unlike ${track.title}" else "Like ${track.title}",
                            tint = if (isLiked) LikeRose else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Share Song Link
                    IconButton(
                        onClick = onShareClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("share_track_${track.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share song link for ${track.title}",
                            tint = VibrantGold
                        )
                    }

                    // Playlist Toggle
                    IconButton(
                        onClick = onTogglePlaylist,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("playlist_toggle_${track.id}")
                    ) {
                        Icon(
                            imageVector = if (inPlaylist) {
                                Icons.Rounded.BookmarkAdded
                            } else {
                                Icons.Outlined.BookmarkAdd
                            },
                            contentDescription = if (inPlaylist) "Remove from Playlist" else "Add to Playlist",
                            tint = if (inPlaylist) VibrantGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Add to Up Next Queue
                    IconButton(
                        onClick = onAddToQueue,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("queue_track_${track.id}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = "Add ${track.title} to Up Next queue",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Comments Button
                    IconButton(
                        onClick = onCommentsClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("comments_button_${track.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Comments (${track.commentsCount}) for ${track.title}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // View Track & Download Specs
                    IconButton(
                        onClick = onViewClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("view_track_${track.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "View details and download options for ${track.title}",
                            tint = VibrantGold.copy(alpha = 0.85f)
                        )
                    }
                }

                if (isAdmin) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_track_${track.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete ${track.title}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Balanced Studio Primary Action Row: Play + High-Quality Download Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onPlayClick,
                    shape = RoundedCornerShape(12.dp),
                    color = if (isCurrentTrack && isPlaying) {
                        VibrantGold
                    } else {
                        StudioSurfaceElevated
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isCurrentTrack && isPlaying) VibrantGold else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(0.88f)
                        .height(44.dp)
                        .testTag("stream_cta_${track.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = if (isCurrentTrack && isPlaying) {
                                Icons.Rounded.Pause
                            } else {
                                Icons.Rounded.PlayArrow
                            },
                            contentDescription = null,
                            tint = if (isCurrentTrack && isPlaying) DeepForest else VibrantGold,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = when {
                                isCurrentTrack && isBuffering -> "Wait"
                                isCurrentTrack && isPlaying -> "Pause"
                                else -> "Play"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isCurrentTrack && isPlaying) DeepForest else Color.White
                        )
                    }
                }

                HighQualityDownloadButton(
                    isDownloading = isDownloading,
                    isDownloaded = isDownloaded,
                    onClick = onDownloadClick,
                    compact = true,
                    modifier = Modifier
                        .weight(1.32f)
                        .testTag("download_track_${track.id}")
                )
            }
        }
    }
}

@Composable
private fun MetaChip(label: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
