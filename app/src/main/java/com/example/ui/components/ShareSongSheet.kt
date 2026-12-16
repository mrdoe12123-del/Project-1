package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Track
import com.example.ui.theme.DeepForest
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.VibrantGold

object SongLinkHelper {
    const val WEB_HOST = "southeasternblog.com"
    const val APP_DOMAIN_URL = "https://$WEB_HOST"
    private const val APP_SCHEME = "southeasternblog"

    fun buildSongLink(track: Track): String = "$APP_DOMAIN_URL/song/${track.id}"

    fun buildAppDeepLink(track: Track): String = "$APP_SCHEME://song/${track.id}"

    fun buildShortLink(shortVideo: com.example.data.ShortVideo): String = "$APP_DOMAIN_URL/short/${shortVideo.id}"

    fun buildShortAppDeepLink(shortVideo: com.example.data.ShortVideo): String = "$APP_SCHEME://short/${shortVideo.id}"

    fun buildShareText(track: Track): String = buildString {
        append("Listen to \"${track.title}\" by ${track.artist} on Southeastern Blog (Owned by God's plan)\n")
        append("Song Link: ${buildSongLink(track)}\n")
        append("Open in App: ${buildAppDeepLink(track)}\n")
        append("Website: $APP_DOMAIN_URL")
        val streamUrl = track.audioUrl?.trim()
        if (!streamUrl.isNullOrBlank()) {
            append("\nDirect Stream: $streamUrl")
        }
    }

    fun buildShortShareText(shortVideo: com.example.data.ShortVideo): String = buildString {
        append("Watch \"${shortVideo.caption}\" by ${shortVideo.creatorName} on Southeastern Blog Shorts\n")
        append("Short Link: ${buildShortLink(shortVideo)}\n")
        append("Open in App: ${buildShortAppDeepLink(shortVideo)}\n")
        append("Website: $APP_DOMAIN_URL")
    }

    fun launchSystemShare(context: Context, track: Track) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${track.title} — ${track.artist} (Southeastern Blog)")
            putExtra(Intent.EXTRA_TEXT, buildShareText(track))
        }
        context.startActivity(Intent.createChooser(intent, "Share Song Link"))
    }

    fun launchSystemShortShare(context: Context, shortVideo: com.example.data.ShortVideo) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${shortVideo.creatorName} on Southeastern Blog Shorts")
            putExtra(Intent.EXTRA_TEXT, buildShortShareText(shortVideo))
        }
        context.startActivity(Intent.createChooser(intent, "Share Short Video"))
    }

    fun extractTrackIdFromUri(uri: Uri?): String? {
        if (uri == null) return null
        val queryId = uri.getQueryParameter("song") ?: uri.getQueryParameter("track")
        if (!queryId.isNullOrBlank()) return queryId.trim()

        val segments = uri.pathSegments.orEmpty()
        return when {
            uri.scheme.equals(APP_SCHEME, ignoreCase = true) && uri.host.equals("song", ignoreCase = true) -> {
                segments.firstOrNull()?.takeIf { it.isNotBlank() }
            }
            segments.size >= 2 && segments[0].equals("song", ignoreCase = true) -> {
                segments[1].takeIf { it.isNotBlank() }
            }
            else -> null
        }
    }

    fun extractShortIdFromUri(uri: Uri?): String? {
        if (uri == null) return null
        val queryId = uri.getQueryParameter("short")
        if (!queryId.isNullOrBlank()) return queryId.trim()

        val segments = uri.pathSegments.orEmpty()
        return when {
            uri.scheme.equals(APP_SCHEME, ignoreCase = true) && uri.host.equals("short", ignoreCase = true) -> {
                segments.firstOrNull()?.takeIf { it.isNotBlank() }
            }
            segments.size >= 2 && segments[0].equals("short", ignoreCase = true) -> {
                segments[1].takeIf { it.isNotBlank() }
            }
            else -> null
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareSongSheet(
    track: Track,
    onDismiss: () -> Unit,
    onLinkCopied: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val songLink = remember(track.id) { SongLinkHelper.buildSongLink(track) }
    val streamUrl = remember(track.audioUrl) { track.audioUrl?.trim()?.takeIf { it.isNotBlank() } }
    var copiedLabel by remember(track.id) { mutableStateOf<String?>(null) }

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
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("share_song_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = VibrantGold
                    )
                    Text(
                        text = "Share Song Link",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_share_song_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close share sheet",
                        tint = Color.White
                    )
                }
            }

            // Song Summary Row
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = StudioSurfaceElevated,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    TrackCoverImage(
                        coverUrl = track.coverUrl,
                        contentDescription = "Cover for ${track.title}",
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${track.artist} • ${track.genre}",
                            style = MaterialTheme.typography.bodySmall,
                            color = VibrantGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${track.playsCount} streams",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Copyable Song Link Box
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = StudioObsidian,
                border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = VibrantGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = songLink,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(songLink))
                            copiedLabel = "Song link copied!"
                            onLinkCopied(songLink)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("copy_song_link_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy song link",
                            tint = VibrantGold
                        )
                    }
                }
            }

            if (streamUrl != null) {
                Surface(
                    onClick = {
                        clipboard.setText(AnnotatedString(streamUrl))
                        copiedLabel = "Direct audio stream URL copied!"
                        onLinkCopied(streamUrl)
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = ForestGreen.copy(alpha = 0.3f),
                    border = BorderStroke(1.dp, ForestGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("copy_direct_stream_url_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = VibrantGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Copy Direct Audio URL",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (copiedLabel != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(EmeraldAccent.copy(alpha = 0.16f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = copiedLabel ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldAccent
                    )
                }
            }

            // Primary Actions: Copy Song Link + Share via Apps
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(songLink))
                        copiedLabel = "Song link copied!"
                        onLinkCopied(songLink)
                    },
                    border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("copy_song_link_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = VibrantGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Copy Link",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = {
                        SongLinkHelper.launchSystemShare(context, track)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VibrantGold,
                        contentColor = DeepForest
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1.15f)
                        .heightIn(min = 50.dp)
                        .testTag("share_song_via_apps_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Share Song",
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
