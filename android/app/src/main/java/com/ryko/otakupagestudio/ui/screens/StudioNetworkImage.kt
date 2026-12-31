package com.ryko.otakupagestudio.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest

private const val STUDIO_IMAGE_PROXY = "https://otaku-360-studio.vercel.app/api/image"

private fun normalizeStudioImageUrl(raw: String): String {
    val value = raw.trim()
    if (value.isEmpty()) return value
    val withScheme = when {
        value.startsWith("//") -> "https:$value"
        value.startsWith("www.", ignoreCase = true) -> "https://$value"
        else -> value
    }
    return withScheme.replace(" ", "%20")
}

private fun studioProxyUrl(source: String): String =
    Uri.parse(STUDIO_IMAGE_PROXY).buildUpon()
        .appendQueryParameter("url", source)
        .build()
        .toString()

@Composable
fun StudioNetworkImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    imageScale: Float = 1f,
    translationX: Float = 0f,
    translationY: Float = 0f,
    circular: Boolean = false
) {
    val context = LocalContext.current
    val normalizedUrl = remember(url) { normalizeStudioImageUrl(url) }
    val isRemote = remember(normalizedUrl) {
        normalizedUrl.startsWith("https://", true) || normalizedUrl.startsWith("http://", true)
    }
    var useProxy by remember(normalizedUrl) { mutableStateOf(false) }
    var retryKey by remember(normalizedUrl) { mutableIntStateOf(0) }
    var loading by remember(normalizedUrl) { mutableStateOf(normalizedUrl.isNotBlank()) }
    var failed by remember(normalizedUrl) { mutableStateOf(normalizedUrl.isBlank()) }

    val displayedUrl = remember(normalizedUrl, useProxy) {
        if (useProxy && isRemote) studioProxyUrl(normalizedUrl) else normalizedUrl
    }
    val request = remember(context, displayedUrl, retryKey) {
        ImageRequest.Builder(context)
            .data(displayedUrl)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .networkCachePolicy(CachePolicy.ENABLED)
            .build()
    }

    Box(
        modifier
            .clip(if (circular) CircleShape else RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (normalizedUrl.isNotBlank()) {
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = imageScale; scaleY = imageScale; this.translationX = translationX; this.translationY = translationY },
                contentScale = contentScale,
                onLoading = {
                    loading = true
                    failed = false
                },
                onSuccess = {
                    loading = false
                    failed = false
                },
                onError = {
                    loading = false
                    if (isRemote && !useProxy) {
                        // Some publishers reject native clients. Retry through the
                        // same-origin image proxy before showing a broken-image state.
                        useProxy = true
                        loading = true
                    } else {
                        failed = true
                    }
                }
            )
        }

        if (loading && !failed) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center).padding(12.dp),
                strokeWidth = 2.dp
            )
        }

        if (failed) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.42f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.BrokenImage,
                    contentDescription = "Image unavailable",
                    tint = Color.White
                )
                IconButton(
                    onClick = {
                        if (useProxy) useProxy = false
                        retryKey++
                        loading = true
                        failed = false
                    },
                    modifier = Modifier.align(Alignment.BottomEnd)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Retry image", tint = Color.White)
                }
            }
        }
    }
}
