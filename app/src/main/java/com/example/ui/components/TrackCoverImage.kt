package com.example.ui.components

import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R

@Composable
fun TrackCoverImage(
    coverUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val trimmed = coverUrl?.trim().orEmpty()
    if (trimmed.isEmpty()) {
        Image(
            painter = painterResource(R.drawable.img_cover_default_1797009299813),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else if (trimmed.startsWith("data:image/")) {
        val imageBytes = remember(trimmed) {
            val commaIndex = trimmed.indexOf(',')
            if (commaIndex >= 0 && commaIndex + 1 < trimmed.length) {
                try {
                    Base64.decode(trimmed.substring(commaIndex + 1), Base64.DEFAULT)
                } catch (_: IllegalArgumentException) {
                    null
                }
            } else {
                null
            }
        }
        if (imageBytes != null) {
            AsyncImage(
                model = imageBytes,
                contentDescription = contentDescription,
                placeholder = painterResource(R.drawable.img_cover_default_1797009299813),
                error = painterResource(R.drawable.img_cover_default_1797009299813),
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        } else {
            Image(
                painter = painterResource(R.drawable.img_cover_default_1797009299813),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
    } else {
        AsyncImage(
            model = trimmed,
            contentDescription = contentDescription,
            placeholder = painterResource(R.drawable.img_cover_default_1797009299813),
            error = painterResource(R.drawable.img_cover_default_1797009299813),
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}
