package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonAddAlt1
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Track
import com.example.ui.LibraryTab
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.DeepForest
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.LikeRose
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.VibrantGold
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StudioTopBar(
    userEmail: String,
    followerCount: Long,
    isFollowing: Boolean,
    isFollowUpdating: Boolean,
    onFollowClick: () -> Unit,
    onUploadClick: () -> Unit,
    onSignOutClick: () -> Unit,
    downloadedCount: Int = 0,
    showUploadButton: Boolean = false,
    onViewDownloadsClick: () -> Unit = {},
    onOpenAccountClick: () -> Unit = {},
    onOpenSettingsClick: () -> Unit = {},
    onContactWhatsAppClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = StudioSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(DeepForest.copy(alpha = 0.85f), StudioSurface)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_southeastern_logo),
                        contentDescription = "Southeastern Blog Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                    )

                    Column {
                        Text(
                            text = "Southeastern Blog",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Owned by God's plan • southeasternblog.com",
                            style = MaterialTheme.typography.labelMedium,
                            color = VibrantGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showUploadButton) {
                        Button(
                            onClick = onUploadClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VibrantGold,
                                contentColor = DeepForest
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(42.dp)
                                .testTag("open_upload_modal_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudUpload,
                                contentDescription = "Upload track",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Upload",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Box {
                        Surface(
                            onClick = { menuExpanded = true },
                            shape = CircleShape,
                            color = StudioSurfaceElevated,
                            border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("account_menu_button")
                        ) {
                            Text(
                                text = userEmail.firstOrNull()?.uppercaseChar()?.toString() ?: "U",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = VibrantGold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(userEmail, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                onClick = {},
                                enabled = false
                            )
                            DropdownMenuItem(
                                text = { Text("Artist Account") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.AccountCircle, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onOpenAccountClick()
                                },
                                modifier = Modifier.testTag("open_artist_account_menu_item")
                            )
                            DropdownMenuItem(
                                text = { Text("Account Settings") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Settings, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onOpenSettingsClick()
                                },
                                modifier = Modifier.testTag("open_account_settings_menu_item")
                            )
                            DropdownMenuItem(
                                text = { Text("WhatsApp: ${WhatsAppContactHelper.WHATSAPP_DISPLAY_NUMBER}") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Chat, contentDescription = null, tint = EmeraldAccent)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onContactWhatsAppClick()
                                },
                                modifier = Modifier.testTag("whatsapp_menu_item")
                            )
                            DropdownMenuItem(
                                text = { Text("Sign Out") },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onSignOutClick()
                                },
                                modifier = Modifier.testTag("sign_out_menu_item")
                            )
                        }
                    }
                }
            }

            // Follow Blog Creator, Downloads & WhatsApp Pills
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                Surface(
                    onClick = onFollowClick,
                    enabled = !isFollowUpdating,
                    shape = RoundedCornerShape(10.dp),
                    color = if (isFollowing) VibrantGold else StudioSurfaceElevated,
                    border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("follow_blog_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = if (isFollowing) Icons.Rounded.Check else Icons.Rounded.PersonAddAlt1,
                            contentDescription = null,
                            tint = if (isFollowing) DeepForest else VibrantGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${if (isFollowing) "Following" else "Follow"} • $followerCount",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isFollowing) DeepForest else Color.White
                        )
                    }
                }

                Surface(
                    onClick = onViewDownloadsClick,
                    shape = RoundedCornerShape(10.dp),
                    color = if (downloadedCount > 0) EmeraldAccent.copy(alpha = 0.2f) else StudioSurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (downloadedCount > 0) EmeraldAccent else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("view_downloads_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DownloadDone,
                            contentDescription = "View downloads",
                            tint = if (downloadedCount > 0) EmeraldAccent else VibrantGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (downloadedCount > 0) "Downloads • $downloadedCount" else "Downloads",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Surface(
                    onClick = onContactWhatsAppClick,
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldAccent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("topbar_whatsapp_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Chat,
                            contentDescription = "Contact us on WhatsApp",
                            tint = EmeraldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "WhatsApp",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SpotlightHeroCard(
    track: Track,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    onPlayClick: () -> Unit,
    isDownloading: Boolean = false,
    isDownloaded: Boolean = false,
    onDownloadClick: () -> Unit = {},
    onViewClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 216.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onViewClick)
            .testTag("spotlight_hero_card"),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.45f)),
        color = StudioSurfaceElevated
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            TrackCoverImage(
                coverUrl = track.coverUrl,
                contentDescription = "Spotlight artwork for ${track.title}",
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                StudioObsidian.copy(alpha = 0.94f),
                                StudioObsidian.copy(alpha = 0.78f),
                                DeepForest.copy(alpha = 0.52f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = VibrantGold
                            ) {
                                Text(
                                    text = "#1 MOST STREAMED",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepForest,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = track.genre.ifBlank { "Afrobeats" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = "${track.artist} • ${track.playsCount} plays • ${track.downloadsCount} dl",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFD2E2D8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.5.dp, VibrantGold.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    ) {
                        TrackCoverImage(
                            coverUrl = track.coverUrl,
                            contentDescription = "Cover for ${track.title}",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onPlayClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VibrantGold,
                            contentColor = DeepForest
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(0.92f)
                            .height(42.dp)
                            .testTag("spotlight_play_button")
                    ) {
                        Icon(
                            imageVector = if (isCurrentTrack && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isCurrentTrack && isPlaying) "Pause Drop" else "Stream Now",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    HighQualityDownloadButton(
                        isDownloading = isDownloading,
                        isDownloaded = isDownloaded,
                        onClick = onDownloadClick,
                        compact = true,
                        modifier = Modifier
                            .weight(1.25f)
                            .testTag("spotlight_download_button")
                    )

                    Surface(
                        onClick = onShareClick,
                        shape = RoundedCornerShape(12.dp),
                        color = StudioSurfaceElevated,
                        border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("spotlight_share_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share song link for ${track.title}",
                                tint = VibrantGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TrendingChartsRow(
    tracks: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onTrackClick: (Track) -> Unit,
    onSeeAllClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val monthLabel = remember {
        SimpleDateFormat("MMMM yyyy", Locale.US).format(Date())
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = VibrantGold,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Top 10 Played Songs",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "Song of the Month • $monthLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = VibrantGold
                )
            }

            TextButton(
                onClick = onSeeAllClick,
                modifier = Modifier.testTag("see_all_top10_button")
            ) {
                Text(
                    text = "See Top 10",
                    fontWeight = FontWeight.Bold,
                    color = VibrantGold
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(tracks, key = { _, item -> "chart_${item.id}" }) { index, track ->
                val isCurrent = currentTrackId == track.id
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioSurface,
                    border = BorderStroke(
                        1.dp,
                        if (isCurrent) VibrantGold else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .width(156.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onTrackClick(track) }
                        .testTag("trending_chart_card_${track.id}")
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(134.dp)
                                .clip(RoundedCornerShape(14.dp))
                        ) {
                            TrackCoverImage(
                                coverUrl = track.coverUrl,
                                contentDescription = "Chart cover for ${track.title}",
                                modifier = Modifier.fillMaxSize()
                            )

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (index < 3) VibrantGold else StudioObsidian.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (index < 3) DeepForest else Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (isCurrent) VibrantGold else StudioObsidian.copy(alpha = 0.78f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isCurrent && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play ${track.title}",
                                    tint = if (isCurrent) DeepForest else Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Headphones,
                                contentDescription = null,
                                tint = VibrantGold,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${track.playsCount} streams",
                                style = MaterialTheme.typography.labelSmall,
                                color = VibrantGold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GenreBrowseCard(
    genre: String,
    trackCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (genre) {
        "Afrobeats" -> VibrantGold
        "Hip-Hop" -> AmberGlow
        "Gospel" -> EmeraldAccent
        "R&B" -> LikeRose
        "Highlife" -> Color(0xFF38BDF8)
        "Electronic" -> Color(0xFFA78BFA)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .height(84.dp)
            .testTag("browse_genre_${genre.lowercase()}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.16f), StudioSurfaceElevated)
                    )
                )
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.align(Alignment.CenterStart),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = genre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = if (trackCount == 1) "1 track" else "$trackCount tracks",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
            }
        }
    }
}

@Composable
fun LibrarySummaryBanner(
    playlistCount: Int,
    likedCount: Int,
    offlineCount: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SummaryStatTile(
            label = "Playlist",
            value = playlistCount.toString(),
            accent = VibrantGold,
            modifier = Modifier.weight(1f)
        )
        SummaryStatTile(
            label = "Liked",
            value = likedCount.toString(),
            accent = LikeRose,
            modifier = Modifier.weight(1f)
        )
        SummaryStatTile(
            label = "Offline",
            value = offlineCount.toString(),
            accent = EmeraldAccent,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun EmptyStudioCard(
    title: String,
    subtitle: String,
    actionLabel: String?,
    onActionClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp),
        shape = RoundedCornerShape(22.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_southeastern_logo),
                contentDescription = "Southeastern Blog Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
            )

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (actionLabel != null && onActionClick != null) {
                Button(
                    onClick = onActionClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VibrantGold,
                        contentColor = DeepForest
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("empty_state_action_button")
                ) {
                    Text(text = actionLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Top10PlayedSheet(
    tracks: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    downloadingIds: Set<String>,
    downloadedIds: Set<String>,
    onDismiss: () -> Unit,
    onPlayClick: (Track) -> Unit,
    onDownloadClick: (Track) -> Unit,
    onViewClick: (Track) -> Unit,
    onShareClick: (Track) -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val monthLabel = remember {
        SimpleDateFormat("MMMM yyyy", Locale.US).format(Date())
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .testTag("top10_played_sheet")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ForestGreen.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.55f))
                ) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = VibrantGold,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Top 10 Played Songs of the Month",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "$monthLabel • Ranked by Highest Streams",
                        style = MaterialTheme.typography.labelMedium,
                        color = VibrantGold
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(tracks.take(10), key = { _, item -> "top10_${item.id}" }) { index, track ->
                    val isCurrent = currentTrackId == track.id
                    Surface(
                        onClick = { onViewClick(track) },
                        shape = RoundedCornerShape(16.dp),
                        color = StudioSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (index == 0 || isCurrent) VibrantGold.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("top10_item_${track.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (index < 3) VibrantGold else StudioObsidian,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "#${index + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (index < 3) DeepForest else Color.White
                                        )
                                    }
                                }

                                TrackCoverImage(
                                    coverUrl = track.coverUrl,
                                    contentDescription = "Cover for ${track.title}",
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${track.playsCount} streams • ${track.genre}",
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = { onPlayClick(track) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VibrantGold,
                                        contentColor = DeepForest
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 40.dp)
                                        .testTag("top10_play_${track.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isCurrent && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isCurrent && isPlaying) "Pause ${track.title}" else "Play ${track.title}",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isCurrent && isPlaying) "Pause" else "Play",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }

                                HighQualityDownloadButton(
                                    isDownloading = downloadingIds.contains(track.id),
                                    isDownloaded = downloadedIds.contains(track.id),
                                    onClick = { onDownloadClick(track) },
                                    compact = true,
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .testTag("top10_download_${track.id}")
                                )

                                IconButton(
                                    onClick = { onShareClick(track) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("top10_share_${track.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Share song link for ${track.title}",
                                        tint = VibrantGold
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
