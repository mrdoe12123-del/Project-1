package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.audio.AudioFileHelper
import com.example.data.Track
import com.example.ui.theme.DeepForest
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.VibrantGold

const val DOWNLOAD_USSD_CODE = "*144*2*1*1*0770251042*50#"
const val DOWNLOAD_RECIPIENT_NUMBER = "0770251042"
const val DOWNLOAD_FEE_LABEL = "$50 LD"

@Composable
fun HighQualityDownloadButton(
    isDownloading: Boolean,
    isDownloaded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = true
) {
    val borderColor by animateColorAsState(
        targetValue = when {
            isDownloading -> VibrantGold
            isDownloaded -> EmeraldAccent
            else -> VibrantGold.copy(alpha = 0.78f)
        },
        label = "download_border_color"
    )

    val backgroundBrush = when {
        isDownloading -> Brush.horizontalGradient(listOf(StudioSurfaceHigh, StudioSurfaceElevated))
        isDownloaded -> Brush.horizontalGradient(
            listOf(EmeraldAccent.copy(alpha = 0.22f), ForestGreen.copy(alpha = 0.42f))
        )
        else -> Brush.horizontalGradient(
            listOf(ForestGreen, DeepForest)
        )
    }

    val minHeight = if (compact) 40.dp else 50.dp
    val cornerRadius = if (compact) 12.dp else 14.dp

    Surface(
        onClick = onClick,
        enabled = !isDownloading,
        shape = RoundedCornerShape(cornerRadius),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, borderColor),
        modifier = modifier
            .heightIn(min = minHeight)
            .clip(RoundedCornerShape(cornerRadius))
            .background(backgroundBrush)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 18.dp,
                vertical = if (compact) 8.dp else 12.dp
            )
        ) {
            if (isDownloading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(if (compact) 16.dp else 20.dp),
                    strokeWidth = 2.dp,
                    color = VibrantGold
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (compact) "Saving" else "Saving HQ Audio...",
                    style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = VibrantGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else if (isDownloaded) {
                Icon(
                    imageVector = Icons.Rounded.DownloadDone,
                    contentDescription = "Saved offline",
                    tint = EmeraldAccent,
                    modifier = Modifier.size(if (compact) 16.dp else 20.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (compact) "Saved" else "Saved Offline • Re-save",
                    style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "Download audio",
                    tint = VibrantGold,
                    modifier = Modifier.size(if (compact) 16.dp else 20.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (compact) "Download" else "Download HQ • $DOWNLOAD_FEE_LABEL",
                    style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (compact) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = VibrantGold.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = DOWNLOAD_FEE_LABEL,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = VibrantGold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackDownloadSheet(
    track: Track,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isDownloading: Boolean,
    isDownloaded: Boolean,
    savedLocation: String?,
    cachedSizeBytes: Long,
    showTrackNotes: Boolean = true,
    onDismiss: () -> Unit,
    onPlayClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onRemoveOfflineClick: () -> Unit,
    onViewAllDownloadsClick: () -> Unit,
    onCommentsClick: () -> Unit,
    onShareClick: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .testTag("track_download_sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header row with cover + track title + artist
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .shadow(12.dp, RoundedCornerShape(18.dp), ambientColor = VibrantGold)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.5.dp, VibrantGold.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                ) {
                    TrackCoverImage(
                        coverUrl = track.coverUrl,
                        contentDescription = "Cover art for ${track.title}",
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ForestGreen.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = track.genre.ifBlank { "Afrobeats" },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = VibrantGold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        if (isDownloaded) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = EmeraldAccent.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "OFFLINE READY",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = EmeraldAccent,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.titleSmall,
                        color = VibrantGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (showTrackNotes && !track.description.isNullOrBlank()) {
                Text(
                    text = track.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Audio Specs & Download Status Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = StudioSurfaceElevated,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HighQuality,
                            contentDescription = null,
                            tint = VibrantGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Audio & Download Details",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DetailMetricBox(
                            label = "Plays",
                            value = "${track.playsCount}",
                            modifier = Modifier.weight(1f)
                        )
                        DetailMetricBox(
                            label = "Downloads",
                            value = "${track.downloadsCount}",
                            modifier = Modifier.weight(1f)
                        )
                        DetailMetricBox(
                            label = "Audio File",
                            value = if (cachedSizeBytes > 0L) {
                                AudioFileHelper.formatFileSize(cachedSizeBytes)
                            } else {
                                track.durationLabel ?: "HQ Audio"
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (isDownloaded) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(EmeraldAccent.copy(alpha = 0.14f))
                                .padding(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Saved at ${savedLocation ?: "Downloads/SoutheasternBlog"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ForestGreen.copy(alpha = 0.35f))
                                .padding(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Payments,
                                contentDescription = null,
                                tint = VibrantGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Send $DOWNLOAD_FEE_LABEL to $DOWNLOAD_RECIPIENT_NUMBER ($DOWNLOAD_USSD_CODE) before downloading",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Primary High-Quality CTAs: Play + Download
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HighQualityDownloadButton(
                    isDownloading = isDownloading,
                    isDownloaded = isDownloaded,
                    onClick = onDownloadClick,
                    compact = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sheet_download_button_${track.id}")
                )

                Button(
                    onClick = onPlayClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VibrantGold,
                        contentColor = DeepForest
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("sheet_play_button_${track.id}")
                ) {
                    if (isCurrentTrack && isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = DeepForest,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = when {
                                isCurrentTrack && isPlaying -> Icons.Rounded.Pause
                                isDownloaded -> Icons.Rounded.GraphicEq
                                else -> Icons.Rounded.PlayArrow
                            },
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            isCurrentTrack && isBuffering -> "Preparing Audio..."
                            isCurrentTrack && isPlaying -> "Pause Playback"
                            isDownloaded -> "Play Offline"
                            else -> "Stream Track"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Secondary Actions Row: View Downloads, Comments, Share
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onViewAllDownloadsClick,
                    border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("sheet_view_downloads_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = VibrantGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Downloads",
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onCommentsClick,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("sheet_comments_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Comments (${track.commentsCount})",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                OutlinedButton(
                    onClick = onShareClick,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("sheet_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share track",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (isDownloaded) {
                OutlinedButton(
                    onClick = onRemoveOfflineClick,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("sheet_remove_offline_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteSweep,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Remove Offline Cache",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailMetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = StudioObsidian.copy(alpha = 0.65f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = VibrantGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DownloadPaymentDialog(
    track: Track,
    onDismiss: () -> Unit,
    onConfirmSent: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var hasInitiatedTransfer by remember(track.id) { mutableStateOf(false) }
    var isConfirmedChecked by remember(track.id) { mutableStateOf(false) }
    var codeCopied by remember(track.id) { mutableStateOf(false) }
    var dialerNotice by remember(track.id) { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = StudioSurface,
            border = BorderStroke(1.2.dp, VibrantGold.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("download_payment_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ForestGreen.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.5f))
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Payments,
                                contentDescription = null,
                                tint = VibrantGold,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Send $DOWNLOAD_FEE_LABEL to Download",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "${track.title} • ${track.artist}",
                            style = MaterialTheme.typography.bodySmall,
                            color = VibrantGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Text(
                    text = "Before this song can be downloaded, $DOWNLOAD_FEE_LABEL must be sent to $DOWNLOAD_RECIPIENT_NUMBER using the code below:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StudioObsidian,
                    border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "USSD PAYMENT CODE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = DOWNLOAD_USSD_CODE,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = VibrantGold,
                            modifier = Modifier.testTag("download_ussd_code_text")
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ForestGreen.copy(alpha = 0.55f)
                            ) {
                                Text(
                                    text = "Number: $DOWNLOAD_RECIPIENT_NUMBER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = VibrantGold.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "Fee: $DOWNLOAD_FEE_LABEL",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = VibrantGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            hasInitiatedTransfer = true
                            dialerNotice = null
                            val dialUri = Uri.fromParts("tel", DOWNLOAD_USSD_CODE, null)
                            val dialIntent = Intent(Intent.ACTION_DIAL, dialUri)
                            runCatching {
                                context.startActivity(dialIntent)
                            }.onFailure {
                                dialerNotice = "No phone dialer found. Copy the code and dial $DOWNLOAD_USSD_CODE on your phone."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VibrantGold,
                            contentColor = DeepForest
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dial_ussd_code_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Dial Code",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(DOWNLOAD_USSD_CODE))
                            codeCopied = true
                            hasInitiatedTransfer = true
                        },
                        border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("copy_ussd_code_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy USSD code",
                            tint = VibrantGold,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (codeCopied) "Copied" else "Copy",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (dialerNotice != null) {
                    Text(
                        text = dialerNotice!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = VibrantGold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = hasInitiatedTransfer) {
                            isConfirmedChecked = !isConfirmedChecked
                        }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = isConfirmedChecked,
                        onCheckedChange = { checked ->
                            if (hasInitiatedTransfer) {
                                isConfirmedChecked = checked
                            }
                        },
                        enabled = hasInitiatedTransfer,
                        colors = CheckboxDefaults.colors(
                            checkedColor = EmeraldAccent,
                            uncheckedColor = VibrantGold.copy(alpha = 0.6f),
                            checkmarkColor = Color.White
                        ),
                        modifier = Modifier.testTag("confirm_ussd_sent_checkbox")
                    )
                    Text(
                        text = if (hasInitiatedTransfer) {
                            "I sent $DOWNLOAD_FEE_LABEL to $DOWNLOAD_RECIPIENT_NUMBER"
                        } else {
                            "Tap Dial Code or Copy first to send $DOWNLOAD_FEE_LABEL"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasInitiatedTransfer) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("cancel_download_payment_button")
                    ) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Button(
                        onClick = onConfirmSent,
                        enabled = hasInitiatedTransfer && isConfirmedChecked,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldAccent,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("confirm_download_payment_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Download Song",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
