package com.example.ui.components

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LavenderSoft
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class YouTubeMusicTrack(
    val videoId: String,
    val title: String,
    val artist: String,
    val durationText: String = "",
    val thumbnailUrl: String = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
)

private val YOUTUBE_ID_REGEX = Regex("^[a-zA-Z0-9_-]{11}$")
private val QUICK_MUSIC_QUERIES = listOf(
    "OPM love songs",
    "Acoustic OPM",
    "Tagalog poetry instrumental",
    "Lo-fi chill beats",
    "Piano ballad soft"
)

object YouTubeMusicService {

    fun extractVideoIdFromUrl(input: String): String? {
        val trimmed = input.trim()
        if (YOUTUBE_ID_REGEX.matches(trimmed)) return trimmed
        val patterns = listOf(
            Regex("""[?&]v=([a-zA-Z0-9_-]{11})(?:[&#?]|$)"""),
            Regex("""youtu\.be/([a-zA-Z0-9_-]{11})(?:[&#?/]|$)"""),
            Regex("""youtube\.com/(?:embed|shorts|live)/([a-zA-Z0-9_-]{11})(?:[&#?/]|$)""")
        )
        for (pattern in patterns) {
            pattern.find(trimmed)?.groupValues?.getOrNull(1)?.let { return it }
        }
        return null
    }

    suspend fun searchTracks(rawQuery: String): Result<List<YouTubeMusicTrack>> = withContext(Dispatchers.IO) {
        val query = rawQuery.trim()
        if (query.isEmpty()) return@withContext Result.success(emptyList())

        // Direct YouTube URL / Video ID support via oEmbed
        extractVideoIdFromUrl(query)?.let { directId ->
            val track = fetchOEmbedTrack(directId) ?: YouTubeMusicTrack(
                videoId = directId,
                title = "YouTube Track ($directId)",
                artist = "YouTube Music"
            )
            return@withContext Result.success(listOf(track))
        }

        val musicQuery = if (query.contains("official", ignoreCase = true) ||
            query.contains("song", ignoreCase = true) ||
            query.contains("music", ignoreCase = true) ||
            query.contains("audio", ignoreCase = true) ||
            query.contains("lyrics", ignoreCase = true)
        ) query else "$query music"

        // Primary: YouTube Music / YouTube search HTML ytInitialData parser (no API key needed)
        val ytSearchResult = runCatching { searchViaYouTubeHtml(musicQuery) }.getOrNull()
            ?.takeIf { it.isNotEmpty() }
            ?: runCatching { searchViaYouTubeHtml(query) }.getOrNull()
        if (!ytSearchResult.isNullOrEmpty()) {
            return@withContext Result.success(ytSearchResult)
        }

        // Fallback 1: Piped music_songs API
        val pipedResult = runCatching { searchViaPiped(query) }.getOrNull()
        if (!pipedResult.isNullOrEmpty()) {
            return@withContext Result.success(pipedResult)
        }

        // Fallback 2: Invidious JSON API
        val invidiousResult = runCatching { searchViaInvidious(musicQuery) }.getOrNull()
        if (!invidiousResult.isNullOrEmpty()) {
            return@withContext Result.success(invidiousResult)
        }

        Result.failure(Exception("Could not reach YouTube Music right now. Tap Retry or paste a YouTube link."))
    }

    private fun httpGet(urlString: String, acceptLanguage: Boolean = true): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7000
            readTimeout = 8000
            setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
            )
            if (acceptLanguage) {
                setRequestProperty("Accept-Language", "en-US,en;q=0.9")
            }
        }
        return conn.use {
            if (it.responseCode !in 200..299) {
                error("HTTP ${it.responseCode}")
            }
            it.inputStream.bufferedReader(Charsets.UTF_8).use { r -> r.readText() }
        }
    }

    private inline fun <T> HttpURLConnection.use(block: (HttpURLConnection) -> T): T {
        return try {
            block(this)
        } finally {
            disconnect()
        }
    }

    private fun fetchOEmbedTrack(videoId: String): YouTubeMusicTrack? = runCatching {
        val encoded = URLEncoder.encode("https://www.youtube.com/watch?v=$videoId", "UTF-8")
        val json = JSONObject(httpGet("https://www.youtube.com/oembed?url=$encoded&format=json", false))
        YouTubeMusicTrack(
            videoId = videoId,
            title = json.optString("title", "YouTube Track").take(90),
            artist = json.optString("author_name", "YouTube").take(60),
            thumbnailUrl = json.optString("thumbnail_url", "https://i.ytimg.com/vi/$videoId/hqdefault.jpg")
        )
    }.getOrNull()

    private fun searchViaYouTubeHtml(query: String): List<YouTubeMusicTrack> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val html = httpGet("https://www.youtube.com/results?search_query=$encoded&sp=EgIQAQ%253D%253D")
        val marker = "var ytInitialData = "
        val startIdx = html.indexOf(marker).takeIf { it >= 0 }
            ?: html.indexOf("ytInitialData = ").takeIf { it >= 0 }?.let { it + "ytInitialData = ".length }
            ?: return emptyList()
        val jsonStart = html.indexOf('{', startIdx)
        if (jsonStart < 0) return emptyList()
        val jsonText = extractBalancedJson(html, jsonStart) ?: return emptyList()
        val root = JSONObject(jsonText)
        val out = mutableListOf<YouTubeMusicTrack>()
        val seen = mutableSetOf<String>()
        collectVideoRenderers(root, out, seen)
        return out
    }

    private fun extractBalancedJson(source: String, startIndex: Int): String? {
        var depth = 0
        var inString = false
        var escape = false
        val limit = minOf(source.length, startIndex + 2_500_000)
        for (i in startIndex until limit) {
            val c = source[i]
            if (escape) {
                escape = false
                continue
            }
            if (c == '\\' && inString) {
                escape = true
                continue
            }
            if (c == '"') {
                inString = !inString
                continue
            }
            if (inString) continue
            if (c == '{') depth++
            else if (c == '}') {
                depth--
                if (depth == 0) return source.substring(startIndex, i + 1)
            }
        }
        return null
    }

    private fun collectVideoRenderers(node: Any?, out: MutableList<YouTubeMusicTrack>, seen: MutableSet<String>) {
        if (out.size >= 20 || node == null) return
        when (node) {
            is JSONObject -> {
                val vr = node.optJSONObject("videoRenderer")
                    ?: node.optJSONObject("videoWithContextRenderer")
                if (vr != null) {
                    val videoId = vr.optString("videoId")
                    if (YOUTUBE_ID_REGEX.matches(videoId) && seen.add(videoId)) {
                        val title = extractRunsText(vr.optJSONObject("title"))
                            .ifBlank { vr.optJSONObject("headline")?.let { extractRunsText(it) }.orEmpty() }
                        val artist = extractRunsText(vr.optJSONObject("ownerText"))
                            .ifBlank { extractRunsText(vr.optJSONObject("longBylineText")) }
                            .ifBlank { extractRunsText(vr.optJSONObject("shortBylineText")) }
                            .ifBlank { "YouTube" }
                        val duration = vr.optJSONObject("lengthText")?.optString("simpleText").orEmpty()
                        if (title.isNotBlank()) {
                            out.add(
                                YouTubeMusicTrack(
                                    videoId = videoId,
                                    title = title.take(90),
                                    artist = artist.take(60),
                                    durationText = duration.take(16)
                                )
                            )
                        }
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < 20) {
                    collectVideoRenderers(node.opt(keys.next()), out, seen)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= 20) break
                    collectVideoRenderers(node.opt(i), out, seen)
                }
            }
        }
    }

    private fun extractRunsText(obj: JSONObject?): String {
        if (obj == null) return ""
        obj.optString("simpleText").takeIf { it.isNotBlank() }?.let { return it }
        val runs = obj.optJSONArray("runs") ?: return ""
        return buildString {
            for (i in 0 until runs.length()) {
                runs.optJSONObject(i)?.optString("text")?.let { append(it) }
            }
        }.trim()
    }

    private fun searchViaInvidious(query: String): List<YouTubeMusicTrack> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val hosts = listOf("https://inv.nadeko.net", "https://invidious.nerdvpn.de")
        for (host in hosts) {
            val arr = runCatching {
                JSONArray(httpGet("$host/api/v1/search?q=$encoded&type=video", false))
            }.getOrNull() ?: continue
            val list = mutableListOf<YouTubeMusicTrack>()
            for (i in 0 until minOf(arr.length(), 18)) {
                val item = arr.optJSONObject(i) ?: continue
                val vid = item.optString("videoId")
                val title = item.optString("title")
                if (YOUTUBE_ID_REGEX.matches(vid) && title.isNotBlank()) {
                    val secs = item.optLong("lengthSeconds", 0L)
                    val dur = if (secs > 0L) "%d:%02d".format(secs / 60L, secs % 60L) else ""
                    list.add(
                        YouTubeMusicTrack(
                            videoId = vid,
                            title = title.take(90),
                            artist = item.optString("author", "YouTube").take(60),
                            durationText = dur
                        )
                    )
                }
            }
            if (list.isNotEmpty()) return list
        }
        return emptyList()
    }

    private fun searchViaPiped(query: String): List<YouTubeMusicTrack> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val obj = JSONObject(httpGet("https://pipedapi.kavin.rocks/search?q=$encoded&filter=music_songs", false))
        val items = obj.optJSONArray("items") ?: return emptyList()
        val list = mutableListOf<YouTubeMusicTrack>()
        for (i in 0 until minOf(items.length(), 18)) {
            val item = items.optJSONObject(i) ?: continue
            val urlPath = item.optString("url")
            val vid = urlPath.substringAfter("v=", "").take(11)
            val title = item.optString("title")
            if (YOUTUBE_ID_REGEX.matches(vid) && title.isNotBlank()) {
                val secs = item.optLong("duration", 0L)
                val dur = if (secs > 0L) "%d:%02d".format(secs / 60L, secs % 60L) else ""
                list.add(
                    YouTubeMusicTrack(
                        videoId = vid,
                        title = title.take(90),
                        artist = item.optString("uploaderName", "YouTube").take(60),
                        durationText = dur
                    )
                )
            }
        }
        return list
    }
}

private fun buildYouTubeEmbedHtml(videoId: String, startSec: Int, autoPlay: Boolean): String {
    val safeId = if (YOUTUBE_ID_REGEX.matches(videoId)) videoId else ""
    val autoVal = if (autoPlay) 1 else 0
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <style>
            html, body { margin:0; padding:0; background:#0B162E; width:100%; height:100%; overflow:hidden; }
            #player { width:100%; height:100%; border:0; }
          </style>
        </head>
        <body>
          <div id="player"></div>
          <script src="https://www.youtube.com/iframe_api"></script>
          <script>
            var ytPlayer = null;
            var isReady = false;
            var wantPlay = $autoVal === 1;
            function onYouTubeIframeAPIReady() {
              ytPlayer = new YT.Player('player', {
                videoId: '$safeId',
                playerVars: {
                  autoplay: $autoVal,
                  controls: 0,
                  playsinline: 1,
                  rel: 0,
                  modestbranding: 1,
                  start: $startSec
                },
                events: {
                  onReady: function(e) {
                    isReady = true;
                    if (wantPlay) {
                      try { e.target.seekTo($startSec, true); e.target.playVideo(); } catch(err){}
                    }
                    if (window.AngelrynYT) window.AngelrynYT.onReady();
                  },
                  onStateChange: function(e) {
                    if (window.AngelrynYT) window.AngelrynYT.onState(e.data);
                  }
                }
              });
            }
            function controlPlay() {
              wantPlay = true;
              if (ytPlayer && isReady) { try { ytPlayer.playVideo(); } catch(e){} }
            }
            function controlPause() {
              wantPlay = false;
              if (ytPlayer && isReady) { try { ytPlayer.pauseVideo(); } catch(e){} }
            }
            function controlRestart(sec) {
              wantPlay = true;
              if (ytPlayer && isReady) { try { ytPlayer.seekTo(sec, true); ytPlayer.playVideo(); } catch(e){} }
            }
          </script>
        </body>
        </html>
    """.trimIndent()
}

/**
 * Lightweight YouTube IFrame audio/music player. Auto-stops after [maxDurationSec] seconds when set (>0),
 * and cleanly pauses & destroys the WebView when removed from composition.
 */
@SuppressLint("SetJavaScriptEnabled", "AddJavascriptInterface")
@Composable
fun YouTubeAudioWebView(
    videoId: String,
    startSec: Long = 0L,
    isPlaying: Boolean,
    maxDurationSec: Long = 50L,
    onEnded: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (!YOUTUBE_ID_REGEX.matches(videoId)) return
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val safeStart = startSec.coerceIn(0L, 3600L).toInt()

    // Stop music cleanly at maxDurationSec (e.g., 50 seconds for Stories)
    LaunchedEffect(videoId, isPlaying, maxDurationSec) {
        if (isPlaying && maxDurationSec > 0L) {
            delay(maxDurationSec * 1000L)
            webViewRef?.evaluateJavascript("controlPause();", null)
            onEnded()
        }
    }

    LaunchedEffect(isPlaying, videoId) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (isPlaying) {
            wv.evaluateJavascript("controlPlay();", null)
        } else {
            wv.evaluateJavascript("controlPause();", null)
        }
    }

    DisposableEffect(videoId, safeStart) {
        onDispose {
            webViewRef?.let { wv ->
                runCatching { wv.evaluateJavascript("controlPause();", null) }
                runCatching { wv.stopLoading() }
                runCatching { wv.loadUrl("about:blank") }
                runCatching { wv.destroy() }
            }
            webViewRef = null
        }
    }

    AndroidView(
        modifier = modifier.alpha(0.01f),
        factory = {
            WebView(context).apply {
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    allowFileAccess = false
                    allowContentAccess = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    cacheMode = WebSettings.LOAD_DEFAULT
                }
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        return true
                    }
                }
                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun onReady() {
                            post {
                                if (!isPlaying) evaluateJavascript("controlPause();", null)
                            }
                        }

                        @JavascriptInterface
                        fun onState(state: Int) {
                            if (state == 0) { // YT.PlayerState.ENDED
                                post { onEnded() }
                            }
                        }
                    },
                    "AngelrynYT"
                )
                loadDataWithBaseURL(
                    "https://www.youtube-nocookie.com",
                    buildYouTubeEmbedHtml(videoId, safeStart, isPlaying),
                    "text/html",
                    "UTF-8",
                    null
                )
                webViewRef = this
            }
        }
    )
}

@Composable
fun AnimatedMusicBars(
    isPlaying: Boolean,
    tint: Color = LavenderAccent,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "music_bars")
    val bar1 by transition.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f, targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.35f, targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(500, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3"
    )
    Row(
        modifier = modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(bar1, bar2, bar3).forEach { frac ->
            val h = if (isPlaying) (4f + 11f * frac).dp else 5.dp
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(h)
                    .clip(RoundedCornerShape(2.dp))
                    .background(tint)
            )
        }
    }
}

/**
 * Clickable Profile Music bar used on both the user's own Profile and visited ("stalked") Writer Profiles.
 * Tapping toggles YouTube playback ON/OFF.
 */
@Composable
fun ProfileMusicBar(
    videoId: String,
    title: String,
    artist: String,
    startSec: Long = 0L,
    isOwner: Boolean = false,
    onEditClick: (() -> Unit)? = null,
    onRemoveClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var isPlaying by remember(videoId) { mutableStateOf(false) }

    if (videoId.isBlank()) {
        if (isOwner && onEditClick != null) {
            Surface(
                onClick = onEditClick,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, LavenderAccent.copy(alpha = 0.35f)),
                modifier = modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("profile_add_music_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(LavenderAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = LavenderAccent, modifier = Modifier.size(18.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Add Profile Music", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Connect a YouTube song visitors can play on your profile.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.Default.Add, contentDescription = "Add profile music", tint = LavenderAccent)
                }
            }
        }
        return
    }

    Box(modifier = modifier.fillMaxWidth()) {
        // Only mount the hidden YouTube WebView while actively playing (saves memory & avoids startup jank)
        if (isPlaying) {
            YouTubeAudioWebView(
                videoId = videoId,
                startSec = startSec,
                isPlaying = true,
                maxDurationSec = 90L,
                onEnded = { isPlaying = false },
                modifier = Modifier.size(1.dp)
            )
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.Transparent,
            border = BorderStroke(
                width = if (isPlaying) 1.5.dp else 1.dp,
                color = if (isPlaying) LavenderAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (isPlaying) {
                        Brush.horizontalGradient(listOf(DeepNavy, Color(0xFF2D2260)))
                    } else {
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    }
                )
                .clickable { isPlaying = !isPlaying }
                .testTag("profile_music_play_toggle")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(DeepNavy),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                        contentDescription = "Song artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Stop profile music" else "Play profile music",
                            tint = PureWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = title.ifBlank { "YouTube Music" },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isPlaying) PureWhite else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isPlaying) {
                            AnimatedMusicBars(isPlaying = true, tint = LavenderSoft)
                        }
                    }
                    Text(
                        text = buildString {
                            append(artist.ifBlank { "YouTube" })
                            append(if (isPlaying) " • Tap to stop" else " • Tap to play")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isPlaying) LavenderSoft else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isOwner) {
                    if (onEditClick != null) {
                        IconButton(onClick = {
                            isPlaying = false
                            onEditClick()
                        }) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = "Change profile music",
                                tint = if (isPlaying) PureWhite else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (onRemoveClick != null) {
                        IconButton(onClick = {
                            isPlaying = false
                            onRemoveClick()
                        }) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Remove profile music",
                                tint = if (isPlaying) LavenderSoft else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * YouTube Music search picker dialog for Stories (50s clip) and User Profiles.
 */
@Composable
fun YouTubeMusicPickerDialog(
    title: String = "Add Music from YouTube",
    showStartTimeTrim: Boolean = true,
    initialSelectedVideoId: String = "",
    onDismiss: () -> Unit,
    onSelectTrack: (track: YouTubeMusicTrack, startSec: Long) -> Unit
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<YouTubeMusicTrack>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var previewingId by remember { mutableStateOf<String?>(null) }
    var startSecFloat by remember { mutableFloatStateOf(0f) }

    fun runSearch(q: String) {
        if (q.isBlank()) return
        previewingId = null
        isLoading = true
        errorMessage = null
        scope.launch {
            YouTubeMusicService.searchTracks(q)
                .onSuccess { list ->
                    results = list
                    if (list.isEmpty()) errorMessage = "No YouTube songs found for \"$q\"."
                }
                .onFailure { err ->
                    results = emptyList()
                    errorMessage = err.localizedMessage ?: "Search failed. Try again."
                }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        runSearch("OPM love songs")
    }

    Dialog(onDismissRequest = {
        previewingId = null
        onDismiss()
    }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = LavenderAccent)
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = {
                        previewingId = null
                        onDismiss()
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "Close music picker")
                    }
                }

                // Active hidden preview player
                previewingId?.let { vid ->
                    YouTubeAudioWebView(
                        videoId = vid,
                        startSec = startSecFloat.toLong(),
                        isPlaying = true,
                        maxDurationSec = 50L,
                        onEnded = { previewingId = null },
                        modifier = Modifier.size(1.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search song, artist, or paste YT link") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { runSearch(query) }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("youtube_music_search_input"),
                        shape = RoundedCornerShape(16.dp)
                    )
                    Button(
                        onClick = { runSearch(query) },
                        enabled = query.isNotBlank() && !isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("youtube_music_search_button")
                    ) {
                        Text("Find")
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QUICK_MUSIC_QUERIES.forEach { preset ->
                        FilterChip(
                            selected = query.equals(preset, ignoreCase = true),
                            onClick = {
                                query = preset
                                runSearch(preset)
                            },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                if (showStartTimeTrim) {
                    Column {
                        Text(
                            text = "Clip starts at ${startSecFloat.toInt()}s (plays up to 50s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Slider(
                            value = startSecFloat,
                            onValueChange = { startSecFloat = it },
                            valueRange = 0f..180f
                        )
                    }
                }

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(color = LavenderAccent)
                            Text("Searching YouTube...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                } else if (errorMessage != null && results.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = { runSearch(query.ifBlank { "OPM love songs" }) }) {
                                Text("Retry YouTube Music")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(results, key = { it.videoId }) { track ->
                            val isPreview = previewingId == track.videoId
                            val isCurrent = initialSelectedVideoId == track.videoId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isCurrent || isPreview) LavenderAccent.copy(alpha = 0.1f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    )
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(DeepNavy)
                                        .clickable {
                                            previewingId = if (isPreview) null else track.videoId
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = track.thumbnailUrl,
                                        contentDescription = track.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.35f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isPreview) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = if (isPreview) "Stop preview" else "Preview song",
                                            tint = PureWhite,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(track.artist)
                                            if (track.durationText.isNotBlank()) append(" • ${track.durationText}")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        previewingId = null
                                        onSelectTrack(track, startSecFloat.toLong())
                                    },
                                    modifier = Modifier.testTag("add_yt_track_${track.videoId}")
                                ) {
                                    Text(if (isCurrent) "Added" else "Add", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Text(
                    text = "Tip: Tap thumbnail to preview before adding. You can also paste any YouTube link above.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
