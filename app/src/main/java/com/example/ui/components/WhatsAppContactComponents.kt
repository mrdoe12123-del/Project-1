package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DeepForest
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.VibrantGold

object WhatsAppContactHelper {
    const val WHATSAPP_DISPLAY_NUMBER = "+231770251042"
    private const val WHATSAPP_INTL_DIGITS = "231770251042"

    fun buildWhatsAppUrl(
        prefillMessage: String = "Hello Southeastern Blog! I would like to connect with you."
    ): String {
        val encoded = Uri.encode(prefillMessage)
        return "https://wa.me/$WHATSAPP_INTL_DIGITS?text=$encoded"
    }

    fun openWhatsApp(
        context: Context,
        prefillMessage: String = "Hello Southeastern Blog! I would like to connect with you.",
        onFallback: (String) -> Unit = {}
    ) {
        val uri = Uri.parse(buildWhatsAppUrl(prefillMessage))
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            onFallback("WhatsApp link: ${buildWhatsAppUrl(prefillMessage)} ($WHATSAPP_DISPLAY_NUMBER)")
        }
    }
}

@Composable
fun WhatsAppContactCard(
    onNotify: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("whatsapp_contact_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            ForestGreen.copy(alpha = 0.35f),
                            StudioSurface
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(EmeraldAccent.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SupportAgent,
                        contentDescription = "Contact Southeastern Blog on WhatsApp",
                        tint = EmeraldAccent,
                        modifier = Modifier.size(25.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Contact Us on WhatsApp",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "Chat directly with Southeastern Blog (${WhatsAppContactHelper.WHATSAPP_DISPLAY_NUMBER})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                onClick = {
                    clipboard.setText(AnnotatedString(SongLinkHelper.APP_DOMAIN_URL))
                    onNotify("Copied ${SongLinkHelper.APP_DOMAIN_URL}")
                },
                shape = RoundedCornerShape(10.dp),
                color = ForestGreen.copy(alpha = 0.28f),
                border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("copy_app_domain_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = "Official app domain",
                        tint = VibrantGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = SongLinkHelper.APP_DOMAIN_URL,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = VibrantGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy website domain",
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        WhatsAppContactHelper.openWhatsApp(
                            context = context,
                            onFallback = { msg ->
                                clipboard.setText(AnnotatedString(WhatsAppContactHelper.WHATSAPP_DISPLAY_NUMBER))
                                onNotify(msg)
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldAccent,
                        contentColor = DeepForest
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("open_whatsapp_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Chat,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Chat on WhatsApp",
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(WhatsAppContactHelper.buildWhatsAppUrl()))
                        onNotify("Copied WhatsApp link (${WhatsAppContactHelper.WHATSAPP_DISPLAY_NUMBER})")
                    },
                    border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("copy_whatsapp_link_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy WhatsApp link",
                        tint = VibrantGold,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Copy",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
