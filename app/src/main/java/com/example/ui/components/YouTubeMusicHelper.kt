package com.example.ui.components

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.view.View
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LavenderSoft
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.util.AngelrynAudioCoordinator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

private const val MOBILE_BROWSER_UA =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

private val AUDIO_STREAM_HEADERS: Map<String, String> = mapOf(
    "User-Agent" to MOBILE_BROWSER_UA,
    "Accept" to "*/*",
    "Accept-Language" to "en-US,en;q=0.9",
    "Origin" to "https://www.youtube.com",
    "Referer" to "https://www.youtube.com/"
)

data class YouTubeMusicTrack(
    val videoId: String,
    val title: String,
    val artist: String,
    val durationText: String = "",
    val thumbnailUrl: String = if (videoId.startsWith("it_")) "" else "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
    val previewAudioUrl: String = ""
)

data class ResolvedAudioStream(
    val url: String,
    val isPreviewClip: Boolean = false,
    val sourceLabel: String = "YouTube Audio",
    val fetchedAtMs: Long = System.currentTimeMillis()
)

data class SharePageParseResult(
    val videoId: String? = null,
    val extractedQuery: String? = null
)

private val YOUTUBE_ID_REGEX = Regex("^[a-zA-Z0-9_-]{11}$")
private val ITUNES_TRACK_ID_REGEX = Regex("^it_[0-9]{4,18}$")
private val PLAYABLE_MUSIC_ID_REGEX = Regex("^([a-zA-Z0-9_-]{11}|it_[0-9]{4,18})$")
private val HTTP_URL_REGEX = Regex("""https?://[^\s<>"'`]+""", RegexOption.IGNORE_CASE)

private val QUICK_MUSIC_QUERIES = listOf(
    "OPM love songs",
    "Acoustic OPM",
    "Tagalog poetry instrumental",
    "Lo-fi chill beats",
    "Piano ballad soft"
)

private val PIPED_HOSTS = listOf(
    "https://pipedapi.kavin.rocks",
    "https://pipedapi.adminforge.de",
    "https://pipedapi.drgns.space",
    "https://api.piped.private.coffee"
)

private val INVIDIOUS_HOSTS = listOf(
    "https://inv.nadeko.net",
    "https://invidious.nerdvpn.de",
    "https://yewtu.be",
    "https://invidious.jing.rocks"
)

object YouTubeMusicService {

    private val streamCache = ConcurrentHashMap<String, ResolvedAudioStream>()
    private val previewFallbackCache = ConcurrentHashMap<String, ResolvedAudioStream>()
    private val trackMetadataCache = ConcurrentHashMap<String, YouTubeMusicTrack>()
    private const val STREAM_CACHE_TTL_MS = 18 * 60 * 1000L

    fun isPlayableMusicId(id: String): Boolean = PLAYABLE_MUSIC_ID_REGEX.matches(id.trim())

    fun extractUrlCandidate(input: String): String? {
        val raw = HTTP_URL_REGEX.find(input.trim())?.value ?: return null
        return raw.trimEnd('.', ',', ';', ')', ']', '!', '?')
    }

    fun extractVideoIdFromUrl(input: String, depth: Int = 0): String? {
        if (depth > 2) return null
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        if (YOUTUBE_ID_REGEX.matches(trimmed)) return trimmed

        val unescaped = trimmed
            .replace("\\u0026", "&")
            .replace("\\u003d", "=")
            .replace("\\u002F", "/")
            .replace("\\/", "/")
            .replace("&amp;", "&")

        val patterns = listOf(
            Regex("""[?&](?:v|vi)=([a-zA-Z0-9_-]{11})(?:[&#?/]|$)"""),
            Regex("""youtu\.be/([a-zA-Z0-9_-]{11})(?:[&#?/]|$)"""),
            Regex("""(?:youtube(?:-nocookie)?\.com)/(?:embed|shorts|live|v|e)/([a-zA-Z0-9_-]{11})(?:[&#?/]|$)"""),
            Regex("""ytimg\.com/vi(?:_webp)?/([a-zA-Z0-9_-]{11})(?:[/?&#]|$)"""),
            Regex("""["']videoId["']\s*:\s*["']([a-zA-Z0-9_-]{11})["']""")
        )
        for (pattern in patterns) {
            pattern.find(unescaped)?.groupValues?.getOrNull(1)?.let { return it }
        }

        // Check nested redirect query parameters (e.g., google.com/url?q=https%3A%2F%2Fmusic.youtube.com...)
        val nestedParamRegex = Regex("""[?&](?:q|url|u|link|continue|browser_fallback_url)=([^&#]+)""", RegexOption.IGNORE_CASE)
        nestedParamRegex.findAll(unescaped).forEach { match ->
            val encoded = match.groupValues.getOrNull(1).orEmpty()
            if (encoded.isNotBlank()) {
                val decoded = runCatching { URLDecoder.decode(encoded, "UTF-8") }.getOrDefault(encoded)
                if (decoded != unescaped) {
                    extractVideoIdFromUrl(decoded, depth + 1)?.let { return it }
                }
            }
        }
        return null
    }

    fun parseShareHtmlForYouTubeOrTitle(html: String): SharePageParseResult {
        if (html.isBlank()) return SharePageParseResult()
        val unescaped = html
            .replace("\\u0026", "&")
            .replace("\\u003d", "=")
            .replace("\\u002F", "/")
            .replace("\\/", "/")
            .replace("&amp;", "&")

        // 1. Check canonical, og:url, meta refresh, JS location, and embedded YouTube URLs
        val candidateAttrs = listOf(
            Regex("""<meta[^>]+property=["']og:url["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+content=["']([^"']+)["'][^>]+property=["']og:url["']""", RegexOption.IGNORE_CASE),
            Regex("""<link[^>]+rel=["']canonical["'][^>]+href=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+http-equiv=["']refresh["'][^>]+content=["'][^"']*url=([^"';\s>]+)""", RegexOption.IGNORE_CASE),
            Regex("""window\.location(?:\.href|\.replace)?\s*(?:=|\()\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""https?://(?:music\.|www\.|m\.)?(?:youtube\.com|youtu\.be)/[^\s"'<>\\]+""", RegexOption.IGNORE_CASE),
            Regex("""https?://(?:i\.)?ytimg\.com/vi(?:_webp)?/[a-zA-Z0-9_-]{11}[^\s"'<>\\]*""", RegexOption.IGNORE_CASE)
        )
        for (regex in candidateAttrs) {
            regex.findAll(unescaped).forEach { m ->
                val url = m.groupValues.getOrNull(1)?.ifBlank { m.value } ?: m.value
                extractVideoIdFromUrl(url)?.let { vid ->
                    return SharePageParseResult(videoId = vid)
                }
            }
        }

        // Direct JSON videoId fallback inside page
        extractVideoIdFromUrl(unescaped)?.let { vid ->
            return SharePageParseResult(videoId = vid)
        }

        // 2. Otherwise extract clean title / og:title for song search fallback
        val titlePatterns = listOf(
            Regex("""<meta[^>]+property=["']og:title["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+content=["']([^"']+)["'][^>]+property=["']og:title["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+name=["']title["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        )
        for (regex in titlePatterns) {
            val rawTitle = regex.find(html)?.groupValues?.getOrNull(1)
                ?.let { cleanHtmlEntityTitle(it) }
                .orEmpty()
            if (isUsefulMusicQueryTitle(rawTitle)) {
                return SharePageParseResult(extractedQuery = rawTitle.take(100))
            }
        }
        return SharePageParseResult()
    }

    private fun cleanHtmlEntityTitle(raw: String): String {
        val cleaned = raw
            .replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&quot;", "\"")
            .replace("&ndash;", "-")
            .replace("&mdash;", "-")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return cleaned
            .replace(Regex("""\s*[-|•]\s*(YouTube Music|YouTube|Google Search|Google)$""", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    private fun isUsefulMusicQueryTitle(title: String): Boolean {
        if (title.length < 2) return false
        val lower = title.lowercase()
        val blocked = setOf(
            "google", "google search", "youtube", "youtube music", "share",
            "before you continue", "redirecting", "just a moment", "error"
        )
        return lower !in blocked && !lower.startsWith("http") && !lower.startsWith("share.google")
    }

    suspend fun searchTracks(rawQuery: String): Result<List<YouTubeMusicTrack>> = withContext(Dispatchers.IO) {
        val query = rawQuery.trim()
        if (query.isEmpty()) return@withContext Result.success(emptyList())

        // 1. Direct YouTube URL / Video ID support (also extracts URLs inside pasted text like "Source: YouTube Music https://...")
        extractVideoIdFromUrl(query)?.let { directId ->
            val track = fetchTrackMetadata(directId)
            return@withContext Result.success(listOf(track))
        }

        // 2. Short / Share URL resolution (e.g., https://share.google/..., https://goo.gl/..., https://music.youtube.com/...)
        extractUrlCandidate(query)?.let { url ->
            val resolved = runCatching { resolveShareUrl(url) }.getOrNull()
            if (resolved?.videoId != null) {
                val track = fetchTrackMetadata(resolved.videoId)
                return@withContext Result.success(listOf(track))
            }
            val effectiveQuery = resolved?.extractedQuery?.takeIf { it.isNotBlank() }
            if (effectiveQuery != null) {
                val found = searchByKeyword(effectiveQuery)
                if (found.isNotEmpty()) return@withContext Result.success(found)
            }
            // Also try checking if the text surrounding the URL has a search clue
            val textWithoutUrl = query.replace(url, " ")
                .replace(Regex("""\b(source|youtube\s*music|youtube|link)\b\s*:?""", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("""\s+"""), " ")
                .trim()
            if (textWithoutUrl.length >= 2) {
                val found = searchByKeyword(textWithoutUrl)
                if (found.isNotEmpty()) return@withContext Result.success(found)
            }
            return@withContext Result.failure(
                Exception("Could not read track from that link. Try searching the song title or pasting a direct YouTube link.")
            )
        }

        val found = searchByKeyword(query)
        if (found.isNotEmpty()) {
            Result.success(found)
        } else {
            Result.failure(Exception("Could not reach YouTube Music right now. Check your internet and tap Retry."))
        }
    }

    private fun searchByKeyword(query: String): List<YouTubeMusicTrack> {
        val musicQuery = if (query.contains("official", ignoreCase = true) ||
            query.contains("song", ignoreCase = true) ||
            query.contains("music", ignoreCase = true) ||
            query.contains("audio", ignoreCase = true) ||
            query.contains("lyrics", ignoreCase = true)
        ) query else "$query music"

        // Primary: YouTube HTML search (handles ytInitialData videoRenderer & videoWithContextRenderer)
        runCatching { searchViaYouTubeHtml(musicQuery) }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return it }
        runCatching { searchViaYouTubeHtml(query) }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return it }

        // Secondary: YouTube InnerTube WEB search JSON API
        runCatching { searchViaYouTubeInnerTube(musicQuery) }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return it }

        // Tertiary: Healthy Piped music_songs APIs
        runCatching { searchViaPiped(query) }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return it }

        // Quaternary: Invidious JSON APIs
        runCatching { searchViaInvidious(musicQuery) }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return it }

        // Final fallback: Official iTunes Search API (always returns playable HTTPS .m4a previews!)
        runCatching { searchViaItunes(query) }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return it }

        return emptyList()
    }

    private fun resolveShareUrl(initialUrl: String): SharePageParseResult {
        var currentUrl = normalizeSafeUrl(initialUrl) ?: return SharePageParseResult()
        val visited = mutableSetOf<String>()

        for (hop in 0 until 6) {
            if (!visited.add(currentUrl)) break

            extractVideoIdFromUrl(currentUrl)?.let { return SharePageParseResult(videoId = it) }

            // Handle Google Search redirects (e.g. https://www.google.com/search?q=song+name)
            if (currentUrl.contains("google.com/search", ignoreCase = true) ||
                currentUrl.contains("music.youtube.com/search", ignoreCase = true)
            ) {
                extractQueryParam(currentUrl, "q")?.let { q ->
                    if (isUsefulMusicQueryTitle(q)) return SharePageParseResult(extractedQuery = q)
                }
            }

            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 8000
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                )
                setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                setRequestProperty("Accept-Language", "en-US,en;q=0.9")
            }

            val (code, location, body) = conn.use {
                val respCode = it.responseCode
                val loc = it.getHeaderField("Location")
                val text = if (respCode in 200..299) {
                    it.inputStream.bufferedReader(Charsets.UTF_8).use { r -> r.readText() }
                } else ""
                Triple(respCode, loc, text)
            }

            if (code in 300..399 && !location.isNullOrBlank()) {
                val nextUrl = resolveRedirectLocation(currentUrl, location) ?: break
                extractVideoIdFromUrl(nextUrl)?.let { return SharePageParseResult(videoId = it) }
                currentUrl = nextUrl
                continue
            }

            if (body.isNotBlank()) {
                val parsed = parseShareHtmlForYouTubeOrTitle(body)
                if (parsed.videoId != null || !parsed.extractedQuery.isNullOrBlank()) {
                    return parsed
                }
            }
            break
        }
        return SharePageParseResult()
    }

    private fun normalizeSafeUrl(url: String): String? {
        val parsed = runCatching { Uri.parse(url.trim()) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase() ?: return null
        if (scheme != "https" && scheme != "http") return null
        val host = parsed.host?.lowercase() ?: return null
        if (scheme == "http" && (host.contains("google") || host.contains("youtube") || host.contains("youtu.be"))) {
            return "https://" + url.trim().removePrefix("http://").removePrefix("HTTP://")
        }
        return url.trim()
    }

    private fun resolveRedirectLocation(baseUrl: String, location: String): String? {
        val trimmed = location.trim()
        if (trimmed.startsWith("intent://", ignoreCase = true)) {
            Regex("""S\.browser_fallback_url=([^;]+)""", RegexOption.IGNORE_CASE).find(trimmed)
                ?.groupValues?.getOrNull(1)?.let { encoded ->
                    val decoded = runCatching { URLDecoder.decode(encoded, "UTF-8") }.getOrDefault(encoded)
                    normalizeSafeUrl(decoded)?.let { return it }
                }
            val httpsCandidate = "https://" + trimmed.removePrefix("intent://").substringBefore("#Intent;")
            return normalizeSafeUrl(httpsCandidate)
        }
        val resolved = runCatching { URL(URL(baseUrl), trimmed).toString() }.getOrNull() ?: return null
        return normalizeSafeUrl(resolved)
    }

    private fun extractQueryParam(url: String, paramName: String): String? {
        return runCatching {
            val uri = Uri.parse(url)
            uri.getQueryParameter(paramName)?.trim()?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun fetchTrackMetadata(videoId: String): YouTubeMusicTrack {
        trackMetadataCache[videoId]?.let { return it }
        if (ITUNES_TRACK_ID_REGEX.matches(videoId)) {
            val lookupId = videoId.removePrefix("it_")
            runCatching {
                val json = JSONObject(httpGet("https://itunes.apple.com/lookup?id=$lookupId", false))
                val first = json.optJSONArray("results")?.optJSONObject(0)
                if (first != null) {
                    val track = YouTubeMusicTrack(
                        videoId = videoId,
                        title = first.optString("trackName", "Music Track").take(90),
                        artist = first.optString("artistName", "Artist").take(60),
                        thumbnailUrl = first.optString("artworkUrl100", "").replace("100x100", "300x300"),
                        previewAudioUrl = first.optString("previewUrl", "")
                    )
                    trackMetadataCache[videoId] = track
                    return track
                }
            }
        }
        fetchOEmbedTrack(videoId)?.let {
            trackMetadataCache[videoId] = it
            return it
        }
        fetchWatchPageMetadata(videoId)?.let {
            trackMetadataCache[videoId] = it
            return it
        }
        return YouTubeMusicTrack(
            videoId = videoId,
            title = "YouTube Track ($videoId)",
            artist = "YouTube Music"
        )
    }

    /**
     * Resolves a direct HTTPS audio stream URL for native Android MediaPlayer playback.
     * Tries Piped audio streams, Invidious adaptive audio formats, and YouTube InnerTube player,
     * with caching to prevent repeated network lookups.
     */
    suspend fun resolveDirectAudioUrl(
        videoId: String,
        titleHint: String = "",
        artistHint: String = ""
    ): ResolvedAudioStream? = withContext(Dispatchers.IO) {
        val cleanId = videoId.trim()
        if (!isPlayableMusicId(cleanId)) return@withContext null

        val now = System.currentTimeMillis()
        streamCache[cleanId]?.let { cached ->
            if (now - cached.fetchedAtMs < STREAM_CACHE_TTL_MS && cached.url.startsWith("https://")) {
                return@withContext cached
            }
        }

        if (ITUNES_TRACK_ID_REGEX.matches(cleanId)) {
            val track = fetchTrackMetadata(cleanId)
            val url = track.previewAudioUrl.takeIf { it.startsWith("https://") }
            if (url != null) {
                return@withContext ResolvedAudioStream(url = url, isPreviewClip = true, sourceLabel = "Music Preview").also {
                    streamCache[cleanId] = it
                }
            }
            return@withContext null
        }

        // Run InnerTube, Piped, and Invidious concurrently with a tight ceiling so playback starts fast
        val fastDirect = withTimeoutOrNull(7500L) {
            coroutineScope {
                val innerTubeJob = async { resolveAudioFromInnerTube(cleanId) }
                val pipedJob = async { resolveAudioFromPiped(cleanId) }
                val invidiousJob = async { resolveAudioFromInvidious(cleanId) }
                innerTubeJob.await() ?: pipedJob.await() ?: invidiousJob.await()
            }
        }
        if (fastDirect != null) {
            streamCache[cleanId] = fastDirect
            return@withContext fastDirect
        }

        // Keep fallback preview resolution separate so WebView can try before 30s preview fallback,
        // unless no YouTube stream was found — caller handles WebView vs Preview cleanly!
        null
    }

    /**
     * Fallback official music preview (.m4a / .mp3 via iTunes or Deezer) when YouTube stream
     * extraction or embedded WebView playback is blocked by label/embed restrictions.
     */
    suspend fun resolvePreviewAudioFallback(
        videoId: String,
        titleHint: String = "",
        artistHint: String = ""
    ): ResolvedAudioStream? = withContext(Dispatchers.IO) {
        val cacheKey = "${videoId}_${titleHint}_${artistHint}".lowercase()
        val now = System.currentTimeMillis()
        previewFallbackCache[cacheKey]?.let { cached ->
            if (now - cached.fetchedAtMs < STREAM_CACHE_TTL_MS) return@withContext cached
        }

        val resolvedTrack = if (titleHint.isBlank() || titleHint.startsWith("YouTube Track", ignoreCase = true)) {
            fetchTrackMetadata(videoId)
        } else {
            YouTubeMusicTrack(videoId = videoId, title = titleHint, artist = artistHint)
        }

        val cleanTitle = cleanSongTitleForPreviewSearch(resolvedTrack.title)
        val cleanArtist = resolvedTrack.artist
            .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
            .replace("YouTube Music", "", ignoreCase = true)
            .replace("YouTube", "", ignoreCase = true)
            .trim()
        val searchQuery = listOf(cleanTitle, cleanArtist).filter { it.isNotBlank() }.joinToString(" ").trim()
        if (searchQuery.isBlank() || searchQuery.startsWith("YouTube Track", ignoreCase = true)) {
            return@withContext null
        }

        // 1. iTunes official preview (.m4a)
        runCatching {
            val encoded = URLEncoder.encode(searchQuery, "UTF-8")
            val json = JSONObject(httpGet("https://itunes.apple.com/search?term=$encoded&media=music&limit=5", false))
            val arr = json.optJSONArray("results")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val preview = item.optString("previewUrl").trim()
                    if (preview.startsWith("https://")) {
                        return@withContext ResolvedAudioStream(
                            url = preview,
                            isPreviewClip = true,
                            sourceLabel = "Audio Preview"
                        ).also { previewFallbackCache[cacheKey] = it }
                    }
                }
            }
        }

        // 2. Retry with title only if artist channel name differed from recording artist
        if (cleanTitle.isNotBlank() && cleanTitle != searchQuery) {
            runCatching {
                val encoded = URLEncoder.encode(cleanTitle, "UTF-8")
                val json = JSONObject(httpGet("https://itunes.apple.com/search?term=$encoded&media=music&limit=3", false))
                val arr = json.optJSONArray("results")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val preview = arr.optJSONObject(i)?.optString("previewUrl")?.trim().orEmpty()
                        if (preview.startsWith("https://")) {
                            return@withContext ResolvedAudioStream(
                                url = preview,
                                isPreviewClip = true,
                                sourceLabel = "Audio Preview"
                            ).also { previewFallbackCache[cacheKey] = it }
                        }
                    }
                }
            }
        }

        // 3. Deezer preview fallback (.mp3)
        runCatching {
            val encoded = URLEncoder.encode(searchQuery, "UTF-8")
            val json = JSONObject(httpGet("https://api.deezer.com/search?q=$encoded&limit=4", false))
            val arr = json.optJSONArray("data")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val preview = arr.optJSONObject(i)?.optString("preview")?.trim().orEmpty()
                    if (preview.startsWith("https://")) {
                        return@withContext ResolvedAudioStream(
                            url = preview,
                            isPreviewClip = true,
                            sourceLabel = "Audio Preview"
                        ).also { previewFallbackCache[cacheKey] = it }
                    }
                }
            }
        }

        null
    }

    private fun cleanSongTitleForPreviewSearch(title: String): String {
        return title
            .replace(Regex("""\([^)]*(?:official|video|audio|lyric|lyrics|mv|hd|4k|visualizer|live)[^)]*\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\[[^]]*(?:official|video|audio|lyric|lyrics|mv|hd|4k|visualizer|live)[^]]*]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\|\s*.*$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private suspend fun resolveAudioFromPiped(videoId: String): ResolvedAudioStream? = coroutineScope {
        val jobs = PIPED_HOSTS.map { host ->
            async(Dispatchers.IO) {
                runCatching {
                    val obj = JSONObject(httpGet("$host/streams/$videoId", acceptLanguage = false, connectMs = 3500, readMs = 4500))
                    val streams = obj.optJSONArray("audioStreams") ?: return@runCatching null
                    var bestUrl: String? = null
                    var bestScore = -1
                    for (i in 0 until streams.length()) {
                        val st = streams.optJSONObject(i) ?: continue
                        val url = st.optString("url")
                        if (!url.startsWith("https://")) continue
                        val mime = st.optString("mimeType").lowercase()
                        val bitrate = st.optInt("bitrate", 0)
                        val formatBonus = if (mime.contains("mp4") || mime.contains("m4a")) 100_000 else 0
                        val score = formatBonus + bitrate.coerceAtMost(192_000)
                        if (score > bestScore) {
                            bestScore = score
                            bestUrl = url
                        }
                    }
                    bestUrl?.let { ResolvedAudioStream(url = it, isPreviewClip = false, sourceLabel = "YouTube Audio") }
                }.getOrNull()
            }
        }
        for (job in jobs) {
            val found = job.await()
            if (found != null) {
                jobs.forEach { if (it !== job) it.cancel() }
                return@coroutineScope found
            }
        }
        null
    }

    private suspend fun resolveAudioFromInvidious(videoId: String): ResolvedAudioStream? = coroutineScope {
        val jobs = INVIDIOUS_HOSTS.map { host ->
            async(Dispatchers.IO) {
                runCatching {
                    val obj = JSONObject(httpGet("$host/api/v1/videos/$videoId", acceptLanguage = false, connectMs = 3500, readMs = 4500))
                    val formats = obj.optJSONArray("adaptiveFormats") ?: return@runCatching null
                    var bestUrl: String? = null
                    var bestScore = -1
                    for (i in 0 until formats.length()) {
                        val fmt = formats.optJSONObject(i) ?: continue
                        val type = fmt.optString("type").lowercase()
                        if (!type.startsWith("audio/")) continue
                        val url = fmt.optString("url")
                        if (!url.startsWith("https://")) continue
                        val bitrate = fmt.optInt("bitrate", 0)
                        val bonus = if (type.contains("mp4")) 100_000 else 0
                        val score = bonus + bitrate.coerceAtMost(192_000)
                        if (score > bestScore) {
                            bestScore = score
                            bestUrl = url
                        }
                    }
                    bestUrl?.let { ResolvedAudioStream(url = it, isPreviewClip = false, sourceLabel = "YouTube Audio") }
                }.getOrNull()
            }
        }
        for (job in jobs) {
            val found = job.await()
            if (found != null) {
                jobs.forEach { if (it !== job) it.cancel() }
                return@coroutineScope found
            }
        }
        null
    }

    private fun resolveAudioFromInnerTube(videoId: String): ResolvedAudioStream? {
        val clients = listOf(
            JSONObject().apply {
                put("clientName", "IOS")
                put("clientVersion", "19.29.1")
                put("deviceModel", "iPhone16,2")
                put("osName", "iOS")
                put("osVersion", "17.5.1.21F90")
            } to "com.google.ios.youtube/19.29.1 (iPhone16,2; U; CPU iOS 17_5_1 like Mac OS X)",
            JSONObject().apply {
                put("clientName", "ANDROID")
                put("clientVersion", "19.29.37")
                put("androidSdkVersion", 34)
                put("osName", "Android")
                put("osVersion", "14")
            } to "com.google.android.youtube/19.29.37 (Linux; U; Android 14) gzip"
        )
        for ((clientObj, ua) in clients) {
            val res = runCatching {
                val payload = JSONObject().apply {
                    put("context", JSONObject().put("client", clientObj))
                    put("videoId", videoId)
                    put("contentCheckOk", true)
                    put("racyCheckOk", true)
                }.toString()
                val raw = httpPostJson("https://www.youtube.com/youtubei/v1/player?prettyPrint=false", payload, ua)
                val json = JSONObject(raw)
                val streamingData = json.optJSONObject("streamingData") ?: return@runCatching null
                val formats = streamingData.optJSONArray("adaptiveFormats") ?: return@runCatching null
                var bestUrl: String? = null
                var bestScore = -1
                for (i in 0 until formats.length()) {
                    val fmt = formats.optJSONObject(i) ?: continue
                    val mime = fmt.optString("mimeType").lowercase()
                    if (!mime.startsWith("audio/")) continue
                    val url = fmt.optString("url")
                    if (!url.startsWith("https://")) continue
                    val itag = fmt.optInt("itag", 0)
                    val bitrate = fmt.optInt("bitrate", 0)
                    val bonus = if (itag == 140 || mime.contains("audio/mp4")) 200_000 else 0
                    val score = bonus + bitrate.coerceAtMost(192_000)
                    if (score > bestScore) {
                        bestScore = score
                        bestUrl = url
                    }
                }
                bestUrl?.let { ResolvedAudioStream(url = it, isPreviewClip = false, sourceLabel = "YouTube Audio") }
            }.getOrNull()
            if (res != null) return res
        }
        return null
    }

    private fun httpGet(
        urlString: String,
        acceptLanguage: Boolean = true,
        connectMs: Int = 5500,
        readMs: Int = 6500
    ): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = connectMs
            readTimeout = readMs
            setRequestProperty("User-Agent", MOBILE_BROWSER_UA)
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

    private fun httpPostJson(urlString: String, body: String, userAgent: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 7000
            readTimeout = 8000
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("User-Agent", userAgent)
            setRequestProperty("Origin", "https://www.youtube.com")
        }
        return conn.use {
            OutputStreamWriter(it.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body)
                writer.flush()
            }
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

    private fun fetchWatchPageMetadata(videoId: String): YouTubeMusicTrack? = runCatching {
        val html = httpGet("https://www.youtube.com/watch?v=$videoId")
        val title = Regex("""<meta[^>]+property=["']og:title["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.let { cleanHtmlEntityTitle(it) }
            ?: Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                .find(html)?.groupValues?.getOrNull(1)?.let { cleanHtmlEntityTitle(it) }
            ?: return@runCatching null
        if (!isUsefulMusicQueryTitle(title)) return@runCatching null
        val author = Regex("""<link[^>]+itemprop=["']name["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.let { cleanHtmlEntityTitle(it) }
            ?: Regex(""""author"\s*:\s*"([^"]+)"""").find(html)?.groupValues?.getOrNull(1)
            ?: "YouTube Music"
        YouTubeMusicTrack(
            videoId = videoId,
            title = title.take(90),
            artist = author.take(60)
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

    private fun searchViaYouTubeInnerTube(query: String): List<YouTubeMusicTrack> {
        val payload = JSONObject().apply {
            put(
                "context",
                JSONObject().put(
                    "client",
                    JSONObject().apply {
                        put("clientName", "WEB")
                        put("clientVersion", "2.20240726.00.00")
                        put("hl", "en")
                        put("gl", "PH")
                    }
                )
            )
            put("query", query)
            put("params", "EgIQAQ%3D%3D")
        }.toString()
        val raw = httpPostJson(
            "https://www.youtube.com/youtubei/v1/search?prettyPrint=false",
            payload,
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
        )
        val root = JSONObject(raw)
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
        for (host in INVIDIOUS_HOSTS) {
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
        for (host in PIPED_HOSTS) {
            val obj = runCatching {
                JSONObject(httpGet("$host/search?q=$encoded&filter=music_songs", false))
            }.getOrNull() ?: continue
            val items = obj.optJSONArray("items") ?: continue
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
            if (list.isNotEmpty()) return list
        }
        return emptyList()
    }

    private fun searchViaItunes(query: String): List<YouTubeMusicTrack> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val json = JSONObject(httpGet("https://itunes.apple.com/search?term=$encoded&media=music&limit=15", false))
        val items = json.optJSONArray("results") ?: return emptyList()
        val list = mutableListOf<YouTubeMusicTrack>()
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val trackId = item.optLong("trackId", 0L)
            val title = item.optString("trackName")
            val preview = item.optString("previewUrl")
            if (trackId > 0L && title.isNotBlank() && preview.startsWith("https://")) {
                val durMs = item.optLong("trackTimeMillis", 0L)
                val secs = durMs / 1000L
                val dur = if (secs > 0L) "%d:%02d".format(secs / 60L, secs % 60L) else "0:30"
                list.add(
                    YouTubeMusicTrack(
                        videoId = "it_$trackId",
                        title = title.take(90),
                        artist = item.optString("artistName", "Artist").take(60),
                        durationText = dur,
                        thumbnailUrl = item.optString("artworkUrl100", "").replace("100x100", "300x300"),
                        previewAudioUrl = preview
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
            var retryCount = 0;
            function onYouTubeIframeAPIReady() {
              ytPlayer = new YT.Player('player', {
                videoId: '$safeId',
                host: 'https://www.youtube.com',
                playerVars: {
                  autoplay: $autoVal,
                  controls: 0,
                  playsinline: 1,
                  rel: 0,
                  modestbranding: 1,
                  enablejsapi: 1,
                  origin: 'https://www.youtube.com',
                  start: $startSec
                },
                events: {
                  onReady: function(e) {
                    isReady = true;
                    try {
                      e.target.unMute();
                      e.target.setVolume(100);
                    } catch(err){}
                    if (wantPlay) {
                      try {
                        e.target.seekTo($startSec, true);
                        e.target.playVideo();
                        setTimeout(function() {
                          try {
                            if (wantPlay && ytPlayer && ytPlayer.getPlayerState && ytPlayer.getPlayerState() !== 1) {
                              ytPlayer.mute();
                              ytPlayer.playVideo();
                              setTimeout(function() {
                                try { ytPlayer.unMute(); ytPlayer.setVolume(100); } catch(err){}
                              }, 300);
                            }
                          } catch(err){}
                        }, 1200);
                      } catch(err){}
                    }
                    if (window.AngelrynYT) window.AngelrynYT.onReady();
                  },
                  onStateChange: function(e) {
                    if (e.data === 1) {
                      try { e.target.unMute(); e.target.setVolume(100); } catch(err){}
                    }
                    if (window.AngelrynYT) window.AngelrynYT.onState(e.data);
                  },
                  onError: function(e) {
                    if (window.AngelrynYT) window.AngelrynYT.onError(e.data || -1);
                  }
                }
              });
            }
            function controlPlay() {
              wantPlay = true;
              if (ytPlayer && isReady) {
                try {
                  ytPlayer.unMute();
                  ytPlayer.setVolume(100);
                  ytPlayer.playVideo();
                } catch(e){}
              }
            }
            function controlPause() {
              wantPlay = false;
              if (ytPlayer && isReady) { try { ytPlayer.pauseVideo(); } catch(e){} }
            }
          </script>
        </body>
        </html>
    """.trimIndent()
}

private enum class MusicPlaybackStage {
    RESOLVING_STREAM,
    NATIVE_STREAM,
    YOUTUBE_WEBVIEW,
    NATIVE_PREVIEW_FALLBACK,
    FAILED
}

/**
 * Multi-tier audible YouTube & Music player:
 * 1) Resolves direct HTTPS audio streams and plays natively via Android MediaPlayer + AudioFocus
 * 2) Falls back to hardware-accelerated, unmuted YouTube IFrame WebView (proper viewport & origin)
 * 3) Auto-falls back to official .m4a/.mp3 audio preview if YouTube embed blocks playback (Error 150/153).
 */
@SuppressLint("SetJavaScriptEnabled", "AddJavascriptInterface")
@Composable
fun YouTubeAudioWebView(
    videoId: String,
    startSec: Long = 0L,
    isPlaying: Boolean,
    maxDurationSec: Long = 50L,
    title: String = "",
    artist: String = "",
    previewAudioUrl: String = "",
    onEnded: () -> Unit = {},
    onStatusChanged: (String?) -> Unit = {},
    onError: (String?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cleanId = videoId.trim()
    if (!YouTubeMusicService.isPlayableMusicId(cleanId)) return
    val context = LocalContext.current
    val safeStart = startSec.coerceIn(0L, 3600L).toInt()
    val focusToken = remember(cleanId) { "yt_music_${cleanId}_${System.nanoTime()}" }
    val latestOnEnded by rememberUpdatedState(onEnded)
    val latestOnStatus by rememberUpdatedState(onStatusChanged)
    val latestOnError by rememberUpdatedState(onError)

    var stage by remember(cleanId, safeStart) {
        mutableStateOf(
            if (previewAudioUrl.startsWith("https://")) MusicPlaybackStage.NATIVE_STREAM
            else MusicPlaybackStage.RESOLVING_STREAM
        )
    }
    var resolvedStream by remember(cleanId, safeStart) {
        mutableStateOf<ResolvedAudioStream?>(
            if (previewAudioUrl.startsWith("https://")) {
                ResolvedAudioStream(url = previewAudioUrl, isPreviewClip = true, sourceLabel = "Music Preview")
            } else null
        )
    }
    var mediaPlayerRef by remember(cleanId, safeStart) { mutableStateOf<MediaPlayer?>(null) }
    var isNativePrepared by remember(cleanId, safeStart) { mutableStateOf(false) }
    var webViewRef by remember(cleanId, safeStart) { mutableStateOf<WebView?>(null) }
    var webViewPlaying by remember(cleanId, safeStart) { mutableStateOf(false) }

    fun releaseNativePlayer() {
        mediaPlayerRef?.let { mp ->
            runCatching { mp.stop() }
            runCatching { mp.release() }
        }
        mediaPlayerRef = null
        isNativePrepared = false
    }

    // Warn immediately if device media volume is turned down to 0
    LaunchedEffect(isPlaying, cleanId) {
        if (isPlaying && AngelrynAudioCoordinator.isMediaStreamMuted(context)) {
            latestOnStatus("Device media volume is muted — turn up Media Volume")
        }
    }

    // Stop music cleanly at maxDurationSec (e.g., 50 seconds for Stories)
    LaunchedEffect(cleanId, isPlaying, maxDurationSec) {
        if (isPlaying && maxDurationSec > 0L) {
            delay(maxDurationSec * 1000L)
            releaseNativePlayer()
            webViewRef?.evaluateJavascript("controlPause();", null)
            AngelrynAudioCoordinator.releaseMediaFocus(context, focusToken)
            latestOnEnded()
        }
    }

    // Stage 1: Resolve direct audio stream when playing
    LaunchedEffect(cleanId, safeStart, stage) {
        if (stage == MusicPlaybackStage.RESOLVING_STREAM) {
            latestOnError(null)
            latestOnStatus("Connecting audio...")
            val direct = YouTubeMusicService.resolveDirectAudioUrl(cleanId, title, artist)
            if (direct != null) {
                resolvedStream = direct
                stage = MusicPlaybackStage.NATIVE_STREAM
            } else if (YOUTUBE_ID_REGEX.matches(cleanId)) {
                stage = MusicPlaybackStage.YOUTUBE_WEBVIEW
            } else {
                val preview = YouTubeMusicService.resolvePreviewAudioFallback(cleanId, title, artist)
                if (preview != null) {
                    resolvedStream = preview
                    stage = MusicPlaybackStage.NATIVE_PREVIEW_FALLBACK
                } else {
                    stage = MusicPlaybackStage.FAILED
                    latestOnStatus(null)
                    latestOnError("Audio stream unavailable. Check your connection and try another track.")
                }
            }
        }
    }

    // Stage 2: Native MediaPlayer for direct audio streams & official preview fallback
    val activeNativeUrl = when (stage) {
        MusicPlaybackStage.NATIVE_STREAM, MusicPlaybackStage.NATIVE_PREVIEW_FALLBACK -> resolvedStream?.url
        else -> null
    }

    DisposableEffect(cleanId, safeStart, activeNativeUrl) {
        val url = activeNativeUrl
        if (url.isNullOrBlank()) {
            onDispose { releaseNativePlayer() }
        } else {
            var disposed = false
            AngelrynAudioCoordinator.requestMediaFocus(context, focusToken) {
                releaseNativePlayer()
            }
            val mp = MediaPlayer()
            mediaPlayerRef = mp
            isNativePrepared = false
            runCatching {
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                runCatching {
                    mp.setDataSource(context, Uri.parse(url), AUDIO_STREAM_HEADERS)
                }.onFailure {
                    mp.setDataSource(url)
                }
                mp.setOnPreparedListener { prepared ->
                    if (disposed) {
                        runCatching { prepared.release() }
                        return@setOnPreparedListener
                    }
                    isNativePrepared = true
                    prepared.setVolume(1.0f, 1.0f)
                    val durMs = runCatching { prepared.duration }.getOrDefault(0)
                    val targetMs = safeStart * 1000
                    if (durMs > targetMs + 1500 && targetMs > 0) {
                        runCatching { prepared.seekTo(targetMs) }
                    }
                    if (isPlaying) {
                        runCatching { prepared.start() }
                        val mutedWarn = AngelrynAudioCoordinator.isMediaStreamMuted(context)
                        val label = resolvedStream?.sourceLabel ?: "Playing"
                        latestOnStatus(
                            if (mutedWarn) "Device media volume is muted — turn up Media Volume"
                            else "$label • Playing"
                        )
                    }
                }
                mp.setOnCompletionListener {
                    if (!disposed) {
                        AngelrynAudioCoordinator.releaseMediaFocus(context, focusToken)
                        latestOnStatus(null)
                        latestOnEnded()
                    }
                }
                mp.setOnErrorListener { _, _, _ ->
                    if (!disposed) {
                        releaseNativePlayer()
                        if (stage == MusicPlaybackStage.NATIVE_STREAM && YOUTUBE_ID_REGEX.matches(cleanId)) {
                            stage = MusicPlaybackStage.YOUTUBE_WEBVIEW
                        } else {
                            stage = MusicPlaybackStage.FAILED
                            latestOnStatus(null)
                            latestOnError("Could not play audio stream right now.")
                        }
                    }
                    true
                }
                mp.prepareAsync()
            }.onFailure {
                releaseNativePlayer()
                if (stage == MusicPlaybackStage.NATIVE_STREAM && YOUTUBE_ID_REGEX.matches(cleanId)) {
                    stage = MusicPlaybackStage.YOUTUBE_WEBVIEW
                } else {
                    stage = MusicPlaybackStage.FAILED
                    latestOnError("Could not start audio playback.")
                }
            }
            onDispose {
                disposed = true
                releaseNativePlayer()
                AngelrynAudioCoordinator.releaseMediaFocus(context, focusToken)
            }
        }
    }

    // Play/pause toggle for native MediaPlayer
    LaunchedEffect(isPlaying, isNativePrepared, mediaPlayerRef) {
        val mp = mediaPlayerRef ?: return@LaunchedEffect
        if (!isNativePrepared) return@LaunchedEffect
        runCatching {
            if (isPlaying) {
                AngelrynAudioCoordinator.requestMediaFocus(context, focusToken) { releaseNativePlayer() }
                mp.setVolume(1.0f, 1.0f)
                if (!mp.isPlaying) mp.start()
            } else {
                if (mp.isPlaying) mp.pause()
            }
        }
    }

    // Stage 3 fallback: If WebView doesn't report playback within 4.5s, try native preview fallback or fail cleanly
    LaunchedEffect(stage, webViewPlaying, isPlaying, cleanId) {
        if (stage == MusicPlaybackStage.YOUTUBE_WEBVIEW && isPlaying && !webViewPlaying) {
            latestOnStatus("Loading YouTube player...")
            delay(4500L)
            if (!webViewPlaying && stage == MusicPlaybackStage.YOUTUBE_WEBVIEW) {
                val preview = YouTubeMusicService.resolvePreviewAudioFallback(cleanId, title, artist)
                if (preview != null) {
                    resolvedStream = preview
                    stage = MusicPlaybackStage.NATIVE_PREVIEW_FALLBACK
                } else {
                    delay(3500L)
                    if (!webViewPlaying && stage == MusicPlaybackStage.YOUTUBE_WEBVIEW) {
                        stage = MusicPlaybackStage.FAILED
                        latestOnStatus(null)
                        latestOnError("Audio stream unavailable right now. Tap to retry.")
                    }
                }
            }
        }
    }

    // Render upgraded WebView fallback ONLY when stage == YOUTUBE_WEBVIEW
    if (stage == MusicPlaybackStage.YOUTUBE_WEBVIEW && YOUTUBE_ID_REGEX.matches(cleanId)) {
        val scope = rememberCoroutineScope()
        LaunchedEffect(isPlaying, cleanId) {
            val wv = webViewRef ?: return@LaunchedEffect
            if (isPlaying) {
                AngelrynAudioCoordinator.requestMediaFocus(context, focusToken) {
                    runCatching { wv.evaluateJavascript("controlPause();", null) }
                }
                wv.evaluateJavascript("controlPlay();", null)
            } else {
                wv.evaluateJavascript("controlPause();", null)
            }
        }

        DisposableEffect(cleanId, safeStart) {
            onDispose {
                webViewRef?.let { wv ->
                    runCatching { wv.evaluateJavascript("controlPause();", null) }
                    runCatching { wv.stopLoading() }
                    runCatching { wv.loadUrl("about:blank") }
                    runCatching { wv.destroy() }
                }
                webViewRef = null
                AngelrynAudioCoordinator.releaseMediaFocus(context, focusToken)
            }
        }

        key(cleanId, safeStart) {
            AndroidView(
                modifier = modifier
                    .size(220.dp, 124.dp)
                    .alpha(0.02f),
                factory = {
                    WebView(context).apply {
                        setLayerType(View.LAYER_TYPE_HARDWARE, null)
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            mediaPlaybackRequiresUserGesture = false
                            allowFileAccess = false
                            allowContentAccess = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            cacheMode = WebSettings.LOAD_DEFAULT
                            userAgentString =
                                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                        }
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val host = request?.url?.host?.lowercase().orEmpty()
                                return !(host.endsWith("youtube.com") || host.endsWith("youtube-nocookie.com") || host.endsWith("googlevideo.com"))
                            }
                        }
                        addJavascriptInterface(
                            object {
                                @JavascriptInterface
                                fun onReady() {
                                    post {
                                        if (isPlaying) {
                                            evaluateJavascript("controlPlay();", null)
                                        } else {
                                            evaluateJavascript("controlPause();", null)
                                        }
                                    }
                                }

                                @JavascriptInterface
                                fun onState(state: Int) {
                                    post {
                                        when (state) {
                                            1 -> { // YT.PlayerState.PLAYING
                                                webViewPlaying = true
                                                val mutedWarn = AngelrynAudioCoordinator.isMediaStreamMuted(context)
                                                latestOnStatus(
                                                    if (mutedWarn) "Device media volume is muted — turn up Media Volume"
                                                    else "YouTube • Playing"
                                                )
                                            }
                                            0 -> { // YT.PlayerState.ENDED
                                                webViewPlaying = false
                                                latestOnStatus(null)
                                                latestOnEnded()
                                            }
                                        }
                                    }
                                }

                                @JavascriptInterface
                                fun onError(code: Int) {
                                    post {
                                        webViewPlaying = false
                                        scope.launch {
                                            val preview = YouTubeMusicService.resolvePreviewAudioFallback(cleanId, title, artist)
                                            if (preview != null) {
                                                resolvedStream = preview
                                                stage = MusicPlaybackStage.NATIVE_PREVIEW_FALLBACK
                                            } else {
                                                stage = MusicPlaybackStage.FAILED
                                                latestOnStatus(null)
                                                latestOnError("YouTube embed restricted ($code) and preview unavailable.")
                                            }
                                        }
                                    }
                                }
                            },
                            "AngelrynYT"
                        )
                        loadDataWithBaseURL(
                            "https://www.youtube.com",
                            buildYouTubeEmbedHtml(cleanId, safeStart, isPlaying),
                            "text/html",
                            "UTF-8",
                            null
                        )
                        webViewRef = this
                    }
                }
            )
        }
    }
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
 * Tapping toggles audible music playback ON/OFF. Supports [autoPlayOnSelect] so newly added music plays immediately.
 */
@Composable
fun ProfileMusicBar(
    videoId: String,
    title: String,
    artist: String,
    startSec: Long = 0L,
    isOwner: Boolean = false,
    autoPlayOnSelect: Boolean = false,
    onEditClick: (() -> Unit)? = null,
    onRemoveClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var isPlaying by remember(videoId, autoPlayOnSelect) { mutableStateOf(autoPlayOnSelect && videoId.isNotBlank()) }
    var audioStatus by remember(videoId) { mutableStateOf<String?>(null) }
    var audioError by remember(videoId) { mutableStateOf<String?>(null) }

    LaunchedEffect(videoId) {
        if (videoId.isBlank()) {
            isPlaying = false
            audioError = null
            audioStatus = null
        }
    }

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
                            "Connect a YouTube Music song visitors can play on your profile.",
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
        if (isPlaying) {
            key(videoId, startSec) {
                YouTubeAudioWebView(
                    videoId = videoId,
                    startSec = startSec,
                    isPlaying = true,
                    maxDurationSec = 90L,
                    title = title,
                    artist = artist,
                    onEnded = {
                        isPlaying = false
                        audioStatus = null
                    },
                    onStatusChanged = { audioStatus = it },
                    onError = {
                        audioError = it
                        if (it != null) isPlaying = false
                    }
                )
            }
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
                .clickable {
                    audioError = null
                    isPlaying = !isPlaying
                }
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
                    if (!videoId.startsWith("it_")) {
                        AsyncImage(
                            model = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                            contentDescription = "Song artwork",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = LavenderSoft)
                    }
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
                    val subtitleText = when {
                        audioError != null -> audioError.orEmpty()
                        isPlaying && !audioStatus.isNullOrBlank() -> "${artist.ifBlank { "YouTube Music" }} • ${audioStatus}"
                        isPlaying -> "${artist.ifBlank { "YouTube Music" }} • Playing (Tap to stop)"
                        else -> "${artist.ifBlank { "YouTube Music" }} • Tap to play"
                    }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            audioError != null -> MaterialTheme.colorScheme.error
                            isPlaying -> LavenderSoft
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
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
                                modifier = Modifier.size(20.dp)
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
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * YouTube Music search & link-connect picker dialog for Stories (50s clip), Notes, and User Profiles.
 * Supports pasting `https://share.google/...`, `https://music.youtube.com/...`, `youtu.be/...`, or searching songs,
 * with live multi-tier audible preview playback.
 */
@Composable
fun YouTubeMusicPickerDialog(
    title: String = "Add Music from YouTube",
    showStartTimeTrim: Boolean = true,
    initialSelectedVideoId: String = "",
    onDismiss: () -> Unit,
    onSelectTrack: (track: YouTubeMusicTrack, startSec: Long) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<YouTubeMusicTrack>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var previewingTrack by remember { mutableStateOf<YouTubeMusicTrack?>(null) }
    var previewStatus by remember { mutableStateOf<String?>(null) }
    var previewError by remember { mutableStateOf<String?>(null) }
    var startSecFloat by remember { mutableFloatStateOf(0f) }
    var previewTriggerNonce by remember { mutableIntStateOf(0) }

    fun startPreview(track: YouTubeMusicTrack) {
        previewError = null
        if (previewingTrack?.videoId == track.videoId) {
            previewingTrack = null
            previewStatus = null
        } else {
            previewingTrack = track
            previewStatus = "Connecting audio..."
            previewTriggerNonce++
        }
    }

    fun runSearch(q: String) {
        val cleaned = q.trim()
        if (cleaned.isEmpty()) return
        val looksLikeUrl = YouTubeMusicService.extractUrlCandidate(cleaned) != null ||
            YouTubeMusicService.extractVideoIdFromUrl(cleaned) != null
        previewingTrack = null
        previewStatus = null
        previewError = null
        isLoading = true
        errorMessage = null
        scope.launch {
            YouTubeMusicService.searchTracks(cleaned)
                .onSuccess { list ->
                    results = list
                    if (list.isEmpty()) {
                        errorMessage = "No YouTube songs found for \"$cleaned\"."
                    } else if (looksLikeUrl) {
                        // Auto-preview immediately when connecting a YouTube / share.google link!
                        previewingTrack = list.first()
                        previewStatus = "Connecting audio..."
                        previewTriggerNonce++
                    }
                }
                .onFailure { err ->
                    results = emptyList()
                    errorMessage = com.example.data.friendlyAppErrorMessage(err, "Search failed. Try again.")
                }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        runSearch("OPM love songs")
    }

    Dialog(onDismissRequest = {
        previewingTrack = null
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
                        previewingTrack = null
                        onDismiss()
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "Close music picker")
                    }
                }

                // Active multi-tier audio player keyed per track, start offset, and replay nonce
                previewingTrack?.let { active ->
                    key(active.videoId, startSecFloat.toLong(), previewTriggerNonce) {
                        YouTubeAudioWebView(
                            videoId = active.videoId,
                            startSec = startSecFloat.toLong(),
                            isPlaying = true,
                            maxDurationSec = 50L,
                            title = active.title,
                            artist = active.artist,
                            previewAudioUrl = active.previewAudioUrl,
                            onEnded = {
                                previewingTrack = null
                                previewStatus = null
                            },
                            onStatusChanged = { previewStatus = it },
                            onError = { err ->
                                previewError = err
                                if (err != null) {
                                    previewingTrack = null
                                    previewStatus = null
                                }
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search song or paste YT / share.google link") },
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

                // Live Now-Playing Preview Strip (always shows playback & volume feedback)
                if (previewingTrack != null || previewError != null || AngelrynAudioCoordinator.isMediaStreamMuted(context)) {
                    val volumeMuted = AngelrynAudioCoordinator.isMediaStreamMuted(context)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (previewError != null || volumeMuted) {
                            LiteraryGold.copy(alpha = 0.14f)
                        } else {
                            DeepNavy.copy(alpha = 0.92f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (previewError != null || volumeMuted) LiteraryGold else LavenderAccent.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (previewingTrack != null) {
                                AnimatedMusicBars(isPlaying = true, tint = if (volumeMuted) LiteraryGold else LavenderSoft)
                            } else {
                                Icon(
                                    imageVector = if (volumeMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.Default.GraphicEq,
                                    contentDescription = null,
                                    tint = if (volumeMuted) LiteraryGold else LavenderAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                if (previewingTrack != null) {
                                    Text(
                                        text = previewingTrack?.title.orEmpty(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (volumeMuted) MaterialTheme.colorScheme.onSurface else PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = previewStatus ?: "Playing sound preview...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (volumeMuted) MaterialTheme.colorScheme.error else LavenderSoft,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else if (previewError != null) {
                                    Text(
                                        text = previewError.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                } else {
                                    Text(
                                        text = "Phone Media Volume is 0 — turn up volume to hear music.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            if (previewingTrack != null) {
                                IconButton(
                                    onClick = {
                                        previewingTrack = null
                                        previewStatus = null
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.Pause,
                                        contentDescription = "Stop preview",
                                        tint = if (volumeMuted) MaterialTheme.colorScheme.onSurface else PureWhite
                                    )
                                }
                            }
                        }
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
                            onValueChangeFinished = {
                                if (previewingTrack != null) previewTriggerNonce++
                            },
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
                            Text("Connecting to YouTube Music...", style = MaterialTheme.typography.bodySmall)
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
                            .heightIn(max = 310.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(results, key = { it.videoId }) { track ->
                            val isPreview = previewingTrack?.videoId == track.videoId
                            val isCurrent = initialSelectedVideoId == track.videoId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isCurrent || isPreview) LavenderAccent.copy(alpha = 0.14f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    )
                                    .clickable { startPreview(track) }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(DeepNavy),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (track.thumbnailUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = track.thumbnailUrl,
                                            contentDescription = track.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = LavenderSoft)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.38f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isPreview) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = if (isPreview) "Stop preview" else "Preview song",
                                            tint = PureWhite,
                                            modifier = Modifier.size(22.dp)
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
                                            if (isPreview) append(" • Playing")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isPreview) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        previewingTrack = null
                                        onSelectTrack(track, startSecFloat.toLong())
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("add_yt_track_${track.videoId}")
                                ) {
                                    Text(if (isCurrent) "Added" else "Add", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Text(
                    text = "Tip: Tap any song row to listen with sound, or paste any YouTube / share.google link above.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
