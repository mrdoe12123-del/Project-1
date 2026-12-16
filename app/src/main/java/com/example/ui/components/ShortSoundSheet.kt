package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ArtistProfile
import com.example.data.ShortSoundContext
import com.example.data.ShortSoundGrouping
import com.example.data.ShortVideo
import com.example.data.Track
import com.example.ui.theme.DeepForest
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.VibrantGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShortSoundSheet(
    shortVideo: ShortVideo,
    allShorts: List<ShortVideo>,
    artistDirectory: List<ArtistProfile> = emptyList(),
    matchingTrack: Track?,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onUseSoundCamera: (ShortSoundContext) -> Unit,
    onUseSoundUpload: (ShortSoundContext) -> Unit,
    onSelectShort: (ShortVideo) -> Unit,
    onPlayTrack: (Track) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val thread = remember(shortVideo, allShorts) {
        ShortSoundGrouping.buildSoundThread(shortVideo, allShorts)
    }
    val original = thread.originalVideo
    val soundContext = remember(thread) {
        ShortSoundContext(
            soundTitle = thread.soundTitle,
            originalShortId = original.id,
            soundCreatorName = original.creatorName,
            soundCreatorUserId = original.artistUserId ?: original.uploadedBy,
            sourceShort = original
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header: Sound icon + title + total video number + close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.radialGradient(
                                    listOf(ForestGreen, DeepForest, StudioObsidian)
                                )
                            )
                            .border(2.dp, VibrantGold, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (matchingTrack?.coverUrl != null) {
                            TrackCoverImage(
                                coverUrl = matchingTrack.coverUrl,
                                contentDescription = thread.soundTitle,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (!original.thumbnailUrl.isNullOrBlank()) {
                            TrackCoverImage(
                                coverUrl = original.thumbnailUrl,
                                contentDescription = thread.soundTitle,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Album,
                                contentDescription = null,
                                tint = VibrantGold,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = thread.soundTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = ForestGreen.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "${thread.totalVideoCount} ${if (thread.totalVideoCount == 1) "Video" else "Videos"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = VibrantGold,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                        .testTag("sound_total_videos_badge")
                                )
                            }
                            Text(
                                text = "${thread.accountsUsingSound.size} ${if (thread.accountsUsingSound.size == 1) "account" else "accounts"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.testTag("sound_accounts_count_text")
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_short_sound_sheet")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close sound details", tint = Color.White)
                }
            }

            if (matchingTrack != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StudioSurfaceElevated,
                    border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TrackCoverImage(
                            coverUrl = matchingTrack.coverUrl,
                            contentDescription = matchingTrack.title,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Full Song on Southeastern Blog",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = VibrantGold
                            )
                            Text(
                                text = "${matchingTrack.title} • ${matchingTrack.artist}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onPlayTrack(matchingTrack)
                            },
                            border = BorderStroke(1.dp, VibrantGold),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sound_play_full_song_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = VibrantGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Listen", color = VibrantGold, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Accounts who use this sound
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = null,
                        tint = VibrantGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Accounts Using This Sound (${thread.accountsUsingSound.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(thread.accountsUsingSound, key = { "acct_${it.accountUserId}_${it.accountName}" }) { usage ->
                        val profileAvatar = artistDirectory.firstOrNull {
                            it.userId == usage.accountUserId ||
                                it.artistName.equals(usage.accountName, ignoreCase = true)
                        }?.avatarUrl
                        Surface(
                            onClick = {
                                onDismiss()
                                onSelectShort(usage.sampleShort)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = StudioSurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (usage.isOriginalCreator) VibrantGold.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier.testTag("sound_account_chip_${usage.accountName}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(ForestGreen)
                                        .border(1.dp, VibrantGold, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!profileAvatar.isNullOrBlank()) {
                                        TrackCoverImage(
                                            coverUrl = profileAvatar,
                                            contentDescription = usage.accountName,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(
                                            text = usage.accountName.firstOrNull()?.uppercaseChar()?.toString() ?: "A",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = VibrantGold
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "@${usage.accountName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            if (usage.isOriginalCreator) append("Original • ")
                                            append("${usage.videoCount} ${if (usage.videoCount == 1) "video" else "videos"}")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (usage.isOriginalCreator) VibrantGold else EmeraldAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Original Video pinned above all Use-Sound videos
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Original Video (#1)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = VibrantGold
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StudioObsidian,
                    border = BorderStroke(
                        1.5.dp,
                        if (original.id == shortVideo.id) VibrantGold else VibrantGold.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onDismiss()
                            onSelectShort(original)
                        }
                        .testTag("sound_original_video_card_${original.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(84.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ForestGreen.copy(alpha = 0.4f)),
                            contentAlignment = Alignment.Center
                        ) {
                            TrackCoverImage(
                                coverUrl = original.thumbnailUrl,
                                contentDescription = original.caption,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.6f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play original video",
                                    tint = VibrantGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = VibrantGold
                            ) {
                                Text(
                                    text = "ORIGINAL • #1 of ${thread.totalVideoCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepForest,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "@${original.creatorName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = original.caption,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${original.viewsCount} views • ${original.durationLabel ?: "01:00"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = VibrantGold
                            )
                        }
                    }
                }
            }

            // Use-Sound Videos stacked under Original Video
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Videos Under Original (${thread.useSoundVideos.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                if (thread.useSoundVideos.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StudioSurfaceElevated.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No remix videos under this original video yet. Record with Camera to reuse this sound!",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(
                            items = thread.useSoundVideos,
                            key = { _, item -> "sound_short_${item.id}" }
                        ) { idx, clip ->
                            val videoNumber = idx + 2 // #1 is Original
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = StudioObsidian,
                                border = BorderStroke(
                                    1.dp,
                                    if (clip.id == shortVideo.id) VibrantGold else Color.White.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier
                                    .width(124.dp)
                                    .height(172.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onDismiss()
                                        onSelectShort(clip)
                                    }
                                    .testTag("sound_short_card_${clip.id}")
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    TrackCoverImage(
                                        coverUrl = clip.thumbnailUrl,
                                        contentDescription = clip.caption,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                                                )
                                            )
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = ForestGreen.copy(alpha = 0.9f),
                                        border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(6.dp)
                                    ) {
                                        Text(
                                            text = "#$videoNumber",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = VibrantGold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.5f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = VibrantGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(8.dp)
                                    ) {
                                        Text(
                                            text = "@${clip.creatorName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${clip.viewsCount} views",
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onDismiss()
                        onUseSoundCamera(soundContext)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VibrantGold,
                        contentColor = DeepForest
                    ),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(52.dp)
                        .testTag("use_sound_camera_cta_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Camera • Use Sound",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onUseSoundUpload(soundContext)
                    },
                    border = BorderStroke(1.dp, VibrantGold),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("use_sound_upload_cta_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VideoLibrary,
                        contentDescription = null,
                        tint = VibrantGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Upload",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = VibrantGold
                    )
                }
            }
        }
    }
}
