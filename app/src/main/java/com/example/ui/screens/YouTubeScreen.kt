package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.components.NeonPanelCard
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextSecondary

private val ALLOWED_YOUTUBE_HOSTS = setOf(
    "youtube.com",
    "m.youtube.com",
    "www.youtube.com",
    "youtu.be",
    "www.youtube-nocookie.com",
    "youtube-nocookie.com",
    "accounts.google.com",
    "consent.youtube.com"
)

private fun isAllowedUrl(uri: Uri?): Boolean {
    if (uri == null || uri.scheme?.lowercase() != "https") return false
    val host = uri.host?.lowercase() ?: return false
    return ALLOWED_YOUTUBE_HOSTS.any { host == it || host.endsWith(".$it") }
}

private val DJ_CATEGORIES = listOf(
    "EDM Live Sets" to "EDM live DJ festival set",
    "Techno Mix" to "cyberpunk techno DJ mix",
    "Scratch Tutorials" to "DJ scratching turntable tutorial",
    "House Classics" to "deep house club mix",
    "Drum & Bass" to "liquid drum and bass DJ mix",
    "Beatmaking" to "electronic beat making tutorial"
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeScreen(
    glowEnabled: Boolean
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var currentUrl by remember { mutableStateOf("https://m.youtube.com/results?search_query=EDM+live+DJ+set") }
    var loadProgress by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun navigateSearch(q: String) {
        val trimmed = q.trim()
        val encoded = Uri.encode(if (trimmed.isEmpty()) "DJ live mix" else trimmed)
        val url = "https://m.youtube.com/results?search_query=$encoded"
        currentUrl = url
        webViewRef?.loadUrl(url)
    }

    fun openExternalYouTube() {
        val target = if (isAllowedUrl(Uri.parse(currentUrl))) Uri.parse(currentUrl)
        else Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(searchQuery.ifBlank { "DJ mix" })}")
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, target))
        } catch (_: Exception) {
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.stopLoading()
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header & Open in YouTube button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("YOUTUBE", style = MaterialTheme.typography.headlineMedium.copy(color = Color.White))
                Text(
                    text = "Official Embedded Search & Playback",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                )
            }
            Button(
                onClick = { openExternalYouTube() },
                colors = ButtonDefaults.buttonColors(containerColor = NeonPink, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("open_in_youtube_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("OPEN APP", style = MaterialTheme.typography.labelSmall)
            }
        }

        // Search input + controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NeonCyan)
            }
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search DJ sets, mixes, tutorials...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { navigateSearch(searchQuery) }),
                trailingIcon = {
                    IconButton(onClick = { navigateSearch(searchQuery) }) {
                        Icon(Icons.Filled.Search, contentDescription = "Search YouTube", tint = NeonCyan)
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonPink,
                    unfocusedBorderColor = HairlineBorder,
                    focusedContainerColor = CarbonElevated.copy(alpha = 0.7f),
                    unfocusedContainerColor = CarbonElevated.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("youtube_search_input")
            )
            IconButton(onClick = { webViewRef?.reload() }) {
                Icon(Icons.Filled.Refresh, contentDescription = "Reload", tint = TextSecondary)
            }
        }

        // Curated Categories
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(DJ_CATEGORIES) { (label, query) ->
                Surface(
                    onClick = {
                        searchQuery = label
                        navigateSearch(query)
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = CarbonElevated,
                    border = BorderStroke(1.dp, NeonPink.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Compliance Notice Banner
        NeonPanelCard(
            accentColor = NeonPink,
            glowIntensity = if (glowEnabled) 0.25f else 0.1f,
            cornerRadius = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = NeonPink, modifier = Modifier.size(16.dp))
                Text(
                    text = stringResource(R.string.youtube_policy_notice),
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                )
            }
        }

        if (loadProgress in 1..99) {
            LinearProgressIndicator(
                progress = { loadProgress / 100f },
                color = NeonPink,
                trackColor = CarbonElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
            )
        }

        // Sandboxed Official YouTube WebView (no audio extraction, strict HTTPS host allowlist)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(ObsidianVoid)
        ) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        setBackgroundColor(android.graphics.Color.parseColor("#05050A"))
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            mediaPlaybackRequiresUserGesture = false
                            allowFileAccess = false
                            allowContentAccess = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val uri = request?.url ?: return true
                                return if (isAllowedUrl(uri)) {
                                    currentUrl = uri.toString()
                                    false
                                } else {
                                    // External non-YouTube links open safely in system browser
                                    try {
                                        if (uri.scheme == "https") {
                                            ctx.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                        }
                                    } catch (_: Exception) {
                                    }
                                    true
                                }
                            }
                        }
                        loadUrl(currentUrl)
                        webViewRef = this
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
