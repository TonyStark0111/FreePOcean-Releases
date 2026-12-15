package com.freepocean.app.ui

import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.freepocean.app.data.VideoEntity

@Composable
fun EmbedPlayer(embedUrl: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var customView by remember { mutableStateOf<View?>(null) }
    var customCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    val webView = remember(embedUrl) {
        WebView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(android.graphics.Color.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.builtInZoomControls = false
            settings.displayZoomControls = false
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val url = request?.url?.toString().orEmpty()
                    // Keep normal https navigation inside the embed view and
                    // refuse app-store / custom-scheme jumps from players.
                    return !url.startsWith("https://") && !url.startsWith("http://")
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    customView = view
                    customCallback = callback
                }

                override fun onHideCustomView() {
                    customView = null
                    customCallback = null
                }
            }
            loadUrl(embedUrl)
        }
    }

    DisposableEffect(webView) {
        onDispose {
            customCallback?.onCustomViewHidden()
            webView.stopLoading()
            webView.destroy()
        }
    }

    Box(modifier.background(Color.Black)) {
        AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize())
        customView?.let { view ->
            AndroidView(
                factory = {
                    (view.parent as? FrameLayout)?.removeView(view)
                    view
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun WatchScreen(
    video: VideoEntity,
    related: List<VideoEntity>,
    favoriteIds: Set<String>,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onOpen: (VideoEntity) -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favourite",
                    tint = PurpleLight
                )
            }
        }

        EmbedPlayer(
            embedUrl = video.embedUrl,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        )

        Column(Modifier.padding(16.dp)) {
            Text(
                video.title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.height(8.dp))
            Text(
                listOf(video.source, video.channel, video.category, video.duration)
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
                color = Color(0xFFB9AECF)
            )
            if (video.description.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(video.description, color = Color(0xFFE6E0F2))
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onToggleFavorite) {
                    Text(if (isFavorite) "Remove favourite" else "Add to favourites")
                }
                OutlinedButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = null)
                    Text(" Remove")
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Playback uses the source site's official embed player. Downloads are not included in this version.",
                color = Color(0xFF8F84A8),
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (related.isNotEmpty()) {
            SectionTitle("Related videos")
            // Fixed-height related rail keeps the watch page scrollable as one page.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(430.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                VideoGrid(related, favoriteIds, onOpen)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
