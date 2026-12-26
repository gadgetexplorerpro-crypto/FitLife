package com.example.workout.video

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.text.HtmlCompat
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.ui.components.FitLifeCard
import com.example.ui.components.SingleLineButtonText
import com.example.ui.theme.*
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class YouTubeWorkoutVideo(
    val videoId: String,
    val title: String,
    val channelTitle: String,
    val thumbnailUrl: String,
    val publishedAt: String = ""
)

sealed interface YouTubeSearchState {
    data object Idle : YouTubeSearchState
    data object Loading : YouTubeSearchState
    data object MissingApiKey : YouTubeSearchState
    data class Error(val message: String) : YouTubeSearchState
    data class Success(val videos: List<YouTubeWorkoutVideo>) : YouTubeSearchState
}

data class MiniVideoPlayerState(
    val isVisible: Boolean = false,
    val exerciseName: String = "",
    val searchState: YouTubeSearchState = YouTubeSearchState.Idle,
    val selectedVideo: YouTubeWorkoutVideo? = null,
    val isMinimized: Boolean = false,
    val isExpanded: Boolean = false
)

// --- YouTube Data API v3 Retrofit / Moshi DTOs ---

data class YouTubeSearchResponse(
    @Json(name = "items") val items: List<YouTubeSearchItem>? = null
)

data class YouTubeSearchItem(
    @Json(name = "id") val id: YouTubeVideoId? = null,
    @Json(name = "snippet") val snippet: YouTubeSnippet? = null
)

data class YouTubeVideoId(
    @Json(name = "videoId") val videoId: String? = null
)

data class YouTubeSnippet(
    @Json(name = "title") val title: String? = null,
    @Json(name = "channelTitle") val channelTitle: String? = null,
    @Json(name = "publishedAt") val publishedAt: String? = null,
    @Json(name = "thumbnails") val thumbnails: YouTubeThumbnails? = null
)

data class YouTubeThumbnails(
    @Json(name = "high") val high: YouTubeThumbnailDetail? = null,
    @Json(name = "medium") val medium: YouTubeThumbnailDetail? = null,
    @Json(name = "default") val defaultThumb: YouTubeThumbnailDetail? = null
)

data class YouTubeThumbnailDetail(
    @Json(name = "url") val url: String? = null
)

interface YouTubeApiService {
    @GET("youtube/v3/search")
    suspend fun searchVideos(
        @Query("part") part: String = "snippet",
        @Query("q") query: String,
        @Query("type") type: String = "video",
        @Query("videoEmbeddable") videoEmbeddable: String = "true",
        @Query("safeSearch") safeSearch: String = "strict",
        @Query("relevanceLanguage") relevanceLanguage: String = "en",
        @Query("maxResults") maxResults: Int = 6,
        @Query("key") apiKey: String
    ): YouTubeSearchResponse
}

object YouTubeWorkoutRepository {
    private const val BASE_URL = "https://www.googleapis.com/"

    private val queryCache = ConcurrentHashMap<String, List<YouTubeWorkoutVideo>>()

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val apiService: YouTubeApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(YouTubeApiService::class.java)
    }

    fun hasConfiguredApiKey(): Boolean {
        val key = BuildConfig.YOUTUBE_API_KEY.trim()
        return key.isNotEmpty() &&
            !key.equals("YOUR_YOUTUBE_API_KEY", ignoreCase = true) &&
            !key.equals("YOUTUBE_API_KEY_DEFAULT_VALUE", ignoreCase = true)
    }

    suspend fun searchRelatedWorkoutVideos(
        exerciseName: String,
        muscleHint: String = "",
        forceRefresh: Boolean = false
    ): YouTubeSearchState = withContext(Dispatchers.IO) {
        if (!hasConfiguredApiKey()) {
            return@withContext YouTubeSearchState.MissingApiKey
        }

        val cleanName = exerciseName.trim()
        if (cleanName.isEmpty()) {
            return@withContext YouTubeSearchState.Error("No exercise selected for video search.")
        }

        val normalizedQuery = buildString {
            append(cleanName)
            if (muscleHint.isNotBlank() && !cleanName.contains(muscleHint, ignoreCase = true)) {
                append(" ")
                append(muscleHint.replace("_", " ").trim())
            }
            append(" proper form exercise tutorial")
        }

        if (!forceRefresh) {
            queryCache[normalizedQuery]?.let { cached ->
                return@withContext YouTubeSearchState.Success(cached)
            }
        }

        try {
            val response = apiService.searchVideos(
                query = normalizedQuery,
                apiKey = BuildConfig.YOUTUBE_API_KEY.trim()
            )
            val videos = response.items.orEmpty().mapNotNull { item ->
                val vid = item.id?.videoId?.trim().orEmpty()
                val snippet = item.snippet ?: return@mapNotNull null
                if (vid.isEmpty()) return@mapNotNull null
                val rawTitle = snippet.title.orEmpty()
                val cleanTitle = HtmlCompat.fromHtml(rawTitle, HtmlCompat.FROM_HTML_MODE_LEGACY)
                    .toString()
                    .trim()
                    .ifBlank { cleanName }
                val rawChannel = snippet.channelTitle.orEmpty()
                val cleanChannel = HtmlCompat.fromHtml(rawChannel, HtmlCompat.FROM_HTML_MODE_LEGACY)
                    .toString()
                    .trim()
                    .ifBlank { "FitLife Form Guide" }
                val thumb = snippet.thumbnails?.medium?.url
                    ?: snippet.thumbnails?.high?.url
                    ?: snippet.thumbnails?.defaultThumb?.url
                    ?: "https://img.youtube.com/vi/$vid/mqdefault.jpg"
                YouTubeWorkoutVideo(
                    videoId = vid,
                    title = cleanTitle,
                    channelTitle = cleanChannel,
                    thumbnailUrl = thumb,
                    publishedAt = snippet.publishedAt.orEmpty()
                )
            }
            if (videos.isEmpty()) {
                YouTubeSearchState.Error("No workout videos found for \"$cleanName\".")
            } else {
                queryCache[normalizedQuery] = videos
                YouTubeSearchState.Success(videos)
            }
        } catch (httpEx: HttpException) {
            val msg = when (httpEx.code()) {
                400, 401, 403 -> "Video service unavailable right now (HTTP ${httpEx.code()}). Please verify your video API key in app Secrets."
                else -> "Unable to load workout videos (HTTP ${httpEx.code()}). Please try again."
            }
            YouTubeSearchState.Error(msg)
        } catch (ex: Exception) {
            YouTubeSearchState.Error(
                ex.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Unable to load workout videos right now. Check your connection."
            )
        }
    }
}

/**
 * FitLife-styled circular play icon that automatically matches the user's chosen app theme accent color.
 */
@Composable
fun FitLifeVideoBadgeIcon(
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 20.dp
) {
    Surface(
        shape = CircleShape,
        color = FitLifeTheme.colors.accent,
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = FitLifeTheme.colors.onAccent,
                modifier = Modifier.size(size * 0.68f)
            )
        }
    }
}

/**
 * Small inline workout video WebView player with automatic renderer crash recovery
 * and software-layer fallback when hardware GPU render nodes are unavailable.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InlineYouTubeEmbedWebView(
    videoId: String,
    modifier: Modifier = Modifier
) {
    val sanitizedId = remember(videoId) {
        videoId.replace(Regex("[^A-Za-z0-9_-]"), "")
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    var webViewRef by remember(sanitizedId) { mutableStateOf<WebView?>(null) }
    var useSoftwareLayer by remember(sanitizedId) { mutableStateOf(false) }
    var reloadKey by remember(sanitizedId) { mutableIntStateOf(0) }
    var playerFailed by remember(sanitizedId) { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, webViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            val wv = webViewRef ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_PAUSE -> runCatching { wv.onPause() }
                Lifecycle.Event.ON_RESUME -> runCatching { wv.onResume() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(sanitizedId, reloadKey) {
        onDispose {
            webViewRef?.let { wv ->
                runCatching {
                    wv.onPause()
                    wv.stopLoading()
                    wv.loadUrl("about:blank")
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    wv.removeAllViews()
                    wv.destroy()
                }
            }
            webViewRef = null
        }
    }

    val embedHtml = remember(sanitizedId) {
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
            <style>
                * { margin: 0; padding: 0; box-sizing: border-box; }
                html, body { width: 100%; height: 100%; background: #0B1210; overflow: hidden; }
                iframe { width: 100%; height: 100%; border: 0; display: block; }
            </style>
        </head>
        <body>
            <iframe
                src="https://www.youtube-nocookie.com/embed/$sanitizedId?playsinline=1&autoplay=1&rel=0&modestbranding=1&iv_load_policy=3"
                title="Workout Tutorial"
                allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
                allowfullscreen>
            </iframe>
        </body>
        </html>
        """.trimIndent()
    }

    if (playerFailed) {
        Box(
            modifier = modifier
                .background(FitBgDark)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.OndemandVideo,
                    contentDescription = null,
                    tint = FitLifeTheme.colors.accent,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = "Video preview unavailable right now",
                    style = MaterialTheme.typography.labelMedium,
                    color = FitTextPrimaryDark
                )
                FilledTonalButton(
                    onClick = {
                        playerFailed = false
                        reloadKey += 1
                    },
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    SingleLineButtonText("Retry Video")
                }
            }
        }
        return
    }

    key(sanitizedId, reloadKey, useSoftwareLayer) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    if (useSoftwareLayer) {
                        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                    }
                    setBackgroundColor(AndroidColor.parseColor("#0B1210"))
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val host = request?.url?.host.orEmpty()
                            return !(host.contains("youtube.com") ||
                                host.contains("youtube-nocookie.com") ||
                                host.contains("googlevideo.com") ||
                                host.contains("ytimg.com"))
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            if (request?.isForMainFrame == true) {
                                playerFailed = true
                            }
                        }

                        override fun onRenderProcessGone(
                            view: WebView?,
                            detail: RenderProcessGoneDetail?
                        ): Boolean {
                            runCatching {
                                (view?.parent as? ViewGroup)?.removeView(view)
                                view?.destroy()
                            }
                            webViewRef = null
                            if (!useSoftwareLayer) {
                                useSoftwareLayer = true
                                reloadKey += 1
                            } else {
                                playerFailed = true
                            }
                            return true
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_BOUND, true)
                    }
                    loadDataWithBaseURL(
                        "https://www.youtube-nocookie.com",
                        embedHtml,
                        "text/html",
                        "utf-8",
                        null
                    )
                    webViewRef = this
                }
            },
            onRelease = { wv ->
                runCatching {
                    wv.onPause()
                    wv.stopLoading()
                    wv.loadUrl("about:blank")
                    wv.removeAllViews()
                    wv.destroy()
                }
                if (webViewRef === wv) {
                    webViewRef = null
                }
            },
            modifier = modifier
        )
    }
}

/**
 * Compact docked in-app mini video player so users can play related workout videos right inside FitLife
 * while browsing exercises, collapse it to a slim bar, expand it, or switch between related videos.
 */
@Composable
fun MiniYouTubePlayerDock(
    state: MiniVideoPlayerState,
    onSelectVideo: (YouTubeWorkoutVideo) -> Unit,
    onToggleMinimize: () -> Unit,
    onToggleExpanded: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = state.isVisible,
        enter = slideInVertically { it / 2 } + fadeIn(),
        exit = slideOutVertically { it / 2 } + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = FitLifeTheme.colors.surfaceRaised,
            border = BorderStroke(1.dp, FitLifeTheme.colors.accent.copy(alpha = 0.45f)),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mini_youtube_player_dock")
        ) {
            AnimatedContent(
                targetState = state.isMinimized,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "mini_video_dock_state"
            ) { minimized ->
                if (minimized) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onToggleMinimize)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp, 38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(FitBgDark),
                            contentAlignment = Alignment.Center
                        ) {
                            val thumb = state.selectedVideo?.thumbnailUrl
                            if (!thumb.isNullOrBlank()) {
                                AsyncImage(
                                    model = thumb,
                                    contentDescription = state.selectedVideo?.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = FitBgDark.copy(alpha = 0.72f),
                                modifier = Modifier.size(22.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = FitLifeTheme.colors.accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.selectedVideo?.title ?: "${state.exerciseName} Form Guide",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = state.selectedVideo?.channelTitle ?: "Tap to expand in-app video",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = onToggleMinimize,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "Expand video player",
                                tint = FitLifeTheme.colors.accentForText
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Close video player",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Top Compact Control Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = FitLifeTheme.colors.accentGlow,
                                border = BorderStroke(0.65.dp, FitLifeTheme.colors.accent.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    FitLifeVideoBadgeIcon(size = 15.dp)
                                    Text(
                                        text = "WORKOUT VIDEO",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = FitLifeTheme.colors.accentForText,
                                        maxLines = 1
                                    )
                                }
                            }

                            Text(
                                text = state.selectedVideo?.title ?: state.exerciseName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            IconButton(
                                onClick = onToggleExpanded,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (state.isExpanded) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                                    contentDescription = if (state.isExpanded) "Shrink video" else "Enlarge video",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = onToggleMinimize,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Minimize video",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(48.dp).testTag("close_mini_video_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Close video",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Body by Search State
                        when (val s = state.searchState) {
                            YouTubeSearchState.Idle,
                            YouTubeSearchState.Loading -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(if (state.isExpanded) 210.dp else 156.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(FitBgDark),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            color = FitLifeTheme.colors.accent,
                                            modifier = Modifier.size(28.dp),
                                            strokeWidth = 2.5.dp
                                        )
                                        Text(
                                            text = "Finding ${state.exerciseName} form videos...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = FitTextSecondaryDark
                                        )
                                    }
                                }
                            }

                            YouTubeSearchState.MissingApiKey -> {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    border = BorderStroke(0.65.dp, FitLifeTheme.colors.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Key,
                                                contentDescription = null,
                                                tint = FitLifeTheme.colors.accentForText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Video Key Needed",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = "Configure your video API key in app Secrets to stream related workout tutorials inside FitLife.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            is YouTubeSearchState.Error -> {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = FitLifeTheme.colors.error.copy(alpha = 0.12f),
                                    border = BorderStroke(0.65.dp, FitLifeTheme.colors.error.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = s.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        FilledTonalButton(
                                            onClick = onRetry,
                                            modifier = Modifier.heightIn(min = 44.dp)
                                        ) {
                                            SingleLineButtonText("Retry")
                                        }
                                    }
                                }
                            }

                            is YouTubeSearchState.Success -> {
                                val currentVideo = state.selectedVideo ?: s.videos.first()
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(if (state.isExpanded) 225.dp else 164.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(FitBgDark)
                                ) {
                                    InlineYouTubeEmbedWebView(
                                        videoId = currentVideo.videoId,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                // Related videos quick switcher strip
                                if (s.videos.size > 1) {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(s.videos, key = { it.videoId }) { video ->
                                            val isSelected = video.videoId == currentVideo.videoId
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isSelected) FitLifeTheme.colors.accentGlow else MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isSelected) FitLifeTheme.colors.accent else FitLifeTheme.colors.border
                                                ),
                                                modifier = Modifier
                                                    .width(176.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { onSelectVideo(video) }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    AsyncImage(
                                                        model = video.thumbnailUrl,
                                                        contentDescription = video.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .size(54.dp, 36.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(FitBgDark)
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = video.title,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (isSelected) FitLifeTheme.colors.accentForText else MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                            lineHeight = 13.sp
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Detail-screen Related Workout Videos Card powered by YouTube Data API v3,
 * featuring an inline small embedded player + horizontal related tutorial picker.
 */
@Composable
fun RelatedWorkoutVideosCard(
    exerciseName: String,
    muscleHint: String,
    onPopOutMiniPlayer: ((YouTubeWorkoutVideo, List<YouTubeWorkoutVideo>) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var searchState by remember(exerciseName) { mutableStateOf<YouTubeSearchState>(YouTubeSearchState.Idle) }
    var activeVideo by remember(exerciseName) { mutableStateOf<YouTubeWorkoutVideo?>(null) }
    var refreshNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(exerciseName, refreshNonce) {
        searchState = YouTubeSearchState.Loading
        val result = YouTubeWorkoutRepository.searchRelatedWorkoutVideos(
            exerciseName = exerciseName,
            muscleHint = muscleHint,
            forceRefresh = refreshNonce > 0
        )
        searchState = result
        if (result is YouTubeSearchState.Success && activeVideo == null) {
            activeVideo = result.videos.firstOrNull()
        }
    }

    FitLifeCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    FitLifeVideoBadgeIcon(size = 24.dp)
                    Column {
                        Text(
                            text = "Related Workout Videos",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Small in-app form tutorials",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (activeVideo != null && searchState is YouTubeSearchState.Success && onPopOutMiniPlayer != null) {
                    TextButton(
                        onClick = {
                            val list = (searchState as YouTubeSearchState.Success).videos
                            onPopOutMiniPlayer(activeVideo!!, list)
                        },
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PictureInPictureAlt,
                            contentDescription = null,
                            tint = FitLifeTheme.colors.accentForText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        SingleLineButtonText("Mini Player")
                    }
                }
            }

            when (val s = searchState) {
                YouTubeSearchState.Idle,
                YouTubeSearchState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = FitLifeTheme.colors.accent,
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp
                            )
                            Text(
                                text = "Loading workout tutorials...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                YouTubeSearchState.MissingApiKey -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(0.65.dp, FitLifeTheme.colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Key,
                                contentDescription = null,
                                tint = FitLifeTheme.colors.accentForText,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Add your video API key in app Secrets to load & play related workout tutorials inside FitLife.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is YouTubeSearchState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = FitLifeTheme.colors.error.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = s.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { refreshNonce += 1 },
                                modifier = Modifier.heightIn(min = 44.dp)
                            ) {
                                SingleLineButtonText("Retry")
                            }
                        }
                    }
                }

                is YouTubeSearchState.Success -> {
                    val playing = activeVideo ?: s.videos.first()
                    var showInlinePlayer by remember(exerciseName) { mutableStateOf(false) }

                    if (showInlinePlayer) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(188.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(FitBgDark)
                        ) {
                            InlineYouTubeEmbedWebView(
                                videoId = playing.videoId,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        // Clean thumbnail preview card that starts playback inline on tap
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(172.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(FitBgDark)
                                .clickable { showInlinePlayer = true }
                        ) {
                            AsyncImage(
                                model = playing.thumbnailUrl,
                                contentDescription = playing.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(FitBgDark.copy(alpha = 0.36f))
                            )
                            Surface(
                                shape = CircleShape,
                                color = FitLifeTheme.colors.accent,
                                shadowElevation = 6.dp,
                                modifier = Modifier
                                    .size(52.dp)
                                    .align(Alignment.Center)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = "Play video in app",
                                        tint = FitLifeTheme.colors.onAccent,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = FitBgDark.copy(alpha = 0.78f),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(
                                        text = playing.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = FitTextPrimaryDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${playing.channelTitle} • Tap to play small in-app video",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FitTextSecondaryDark,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Related tutorial queue
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(s.videos, key = { it.videoId }) { video ->
                            val selected = video.videoId == playing.videoId
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) FitLifeTheme.colors.accentGlow else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) FitLifeTheme.colors.accent else FitLifeTheme.colors.border
                                ),
                                modifier = Modifier
                                    .width(196.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        activeVideo = video
                                        showInlinePlayer = true
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AsyncImage(
                                        model = video.thumbnailUrl,
                                        contentDescription = video.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(64.dp, 42.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(FitBgDark)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = video.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) FitLifeTheme.colors.accentForText else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            lineHeight = 14.sp
                                        )
                                        Text(
                                            text = video.channelTitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
