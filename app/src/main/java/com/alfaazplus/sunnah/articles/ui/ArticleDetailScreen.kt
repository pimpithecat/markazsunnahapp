package com.alfaazplus.sunnah.articles.ui

import com.alfaazplus.sunnah.ui.components.common.MarkazSkeleton
import com.alfaazplus.sunnah.ui.theme.LocalMarkazColors
import com.alfaazplus.sunnah.ui.theme.MarkazShapes
import com.alfaazplus.sunnah.ui.theme.MarkazPillShape

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.text.TextUtils
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.articles.data.ArticleBookmarkStore
import com.alfaazplus.sunnah.articles.data.ArticleDetail
import com.alfaazplus.sunnah.articles.data.ArticleRepository
import com.alfaazplus.sunnah.articles.data.toArticleDetail
import com.alfaazplus.sunnah.ui.LocalNavHostController
import com.alfaazplus.sunnah.ui.safeNavigate
import com.alfaazplus.sunnah.ui.utils.keys.Routes
import com.alfaazplus.sunnah.ui.utils.network.NetworkStateMonitor

/**
 * Some TagDiv page-builder posts (notably video posts) have an empty REST
 * `content.rendered` even though the actual page contains the video iframe.
 * Below this length the article is either shown as a native video or, when no
 * YouTube id was found, loaded by URL.
 */
private const val MIN_ARTICLE_HTML_LENGTH = 40

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleDetailScreen(articleId: Int) {
    val context = LocalContext.current
    val navController = LocalNavHostController.current
    val isDark = isSystemInDarkTheme()

    var article by remember { mutableStateOf<ArticleDetail?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var offline by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    var isOfflineCopy by remember { mutableStateOf(false) }
    var refreshingSavedCopy by remember { mutableStateOf(false) }
    var isBookmarked by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }

    val chromeClient = remember(context) {
        ArticleChromeClient(context) { isFullscreen = it }
    }

    BackHandler(enabled = isFullscreen) {
        chromeClient.hideFullscreen()
    }

    LaunchedEffect(articleId, attempt) {
        loading = true
        error = null
        offline = false
        article = null
        isOfflineCopy = false
        refreshingSavedCopy = false

        isBookmarked = ArticleBookmarkStore.isBookmarked(articleId)
        val saved = ArticleBookmarkStore.get(articleId)

        // A saved article must never wait for the network: show the offline
        // copy first, then refresh it silently in the background.
        if (saved != null) {
            article = saved.toArticleDetail()
            loading = false
            refreshingSavedCopy = true
        } else if (!NetworkStateMonitor.isNetworkConnected(context)) {
            // Do not keep the user on a skeleton for a request that cannot
            // succeed. Only bookmarked articles have readable offline content.
            loading = false
            offline = true
            return@LaunchedEffect
        }

        ArticleRepository.getArticle(articleId)
            .onSuccess { loaded ->
                article = loaded
                offline = false
                isOfflineCopy = false
                refreshingSavedCopy = false
                // Keep the offline copy in sync when the article is bookmarked.
                if (isBookmarked) {
                    ArticleBookmarkStore.refresh(loaded)
                }
            }
            .onFailure {
                refreshingSavedCopy = false
                if (saved != null) {
                    article = saved.toArticleDetail()
                    isBookmarked = true
                    isOfflineCopy = true
                } else {
                    offline = !NetworkStateMonitor.isNetworkConnected(context)
                    error = if (offline) {
                        null
                    } else {
                        context.getString(R.string.articles_detail_load_failed)
                    }
                }
            }

        loading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_left),
                            contentDescription = stringResource(R.string.back),
                            tint = colorScheme.onSurface,
                        )
                    }
                },
                actions = {
                    article?.let { item ->
                        IconButton(
                            onClick = {
                                isBookmarked = !isBookmarked
                                ArticleBookmarkStore.toggleAsync(item)
                            },
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (isBookmarked) {
                                        R.drawable.ic_bookmark_check
                                    } else {
                                        R.drawable.ic_bookmark_plus
                                    }
                                ),
                                contentDescription = stringResource(
                                    if (isBookmarked) {
                                        R.string.articles_saved_remove
                                    } else {
                                        R.string.articles_save
                                    }
                                ),
                                tint = colorScheme.onSurface,
                            )
                        }

                        IconButton(onClick = { shareArticle(context, item) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_share),
                                contentDescription = stringResource(R.string.share),
                                tint = colorScheme.onSurface,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.surfaceContainer,
                    titleContentColor = colorScheme.onSurface,
                ),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when {
                loading && article == null -> {
                    ArticleDetailSkeleton(modifier = Modifier.fillMaxSize())
                }

                error != null || offline -> {
                    ArticleDetailUnavailableState(
                        offline = offline,
                        message = error,
                        onRetry = { attempt++ },
                        onOpenSaved = {
                            navController.safeNavigate(Routes.ARTICLES_SAVED)
                        },
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                article != null -> {
                    val item = article!!
                    val videoId = item.videoId

                    Column(modifier = Modifier.fillMaxSize()) {
                        if (isOfflineCopy) {
                            OfflineNotice()
                        }

                        if (!videoId.isNullOrBlank()) {
                            ArticleVideoContent(
                                article = item,
                                videoId = videoId,
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            val hasTextContent =
                                item.html.trim().length >= MIN_ARTICLE_HTML_LENGTH
                            val loadPageByUrl =
                                !hasTextContent &&
                                    item.link.isNotBlank() &&
                                    !isOfflineCopy &&
                                    !refreshingSavedCopy

                            val html = remember(item, isDark, loadPageByUrl) {
                                if (loadPageByUrl) "" else buildArticleHtml(item, isDark)
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                ArticleWebView(
                                    html = html,
                                    sourceUrl = item.link.takeIf { loadPageByUrl },
                                    isDark = isDark,
                                    chromeClient = chromeClient,
                                    modifier = Modifier.fillMaxSize(),
                                )

                                if (item.link.isBlank() && !hasTextContent) {
                                    Text(
                                        text = stringResource(R.string.articles_content_unavailable),
                                        style = typography.bodyMedium,
                                        color = colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .padding(24.dp),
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

/**
 * Lightweight placeholder shown while the article request is in flight. The
 * list only passes an id, so there is no metadata to show yet; a grey preview
 * of the final layout makes the wait feel intentional instead of a spinner.
 */
@Composable
private fun ArticleDetailSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MarkazSkeleton(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f),
            shape = MarkazShapes.small,
        )

        Spacer(modifier = Modifier.height(2.dp))
        SkeletonLine(fraction = 0.28f, height = 10.dp)
        SkeletonLine(fraction = 0.92f, height = 22.dp)
        SkeletonLine(fraction = 0.68f, height = 22.dp)
        SkeletonLine(fraction = 0.42f, height = 10.dp)
        Spacer(modifier = Modifier.height(8.dp))

        val paragraphWidths = listOf(1f, 0.97f, 0.93f, 0.6f, 1f, 0.95f, 0.88f, 0.72f)
        paragraphWidths.forEachIndexed { index, fraction ->
            SkeletonLine(fraction = fraction, height = 13.dp)
            if (index == 3) {
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun SkeletonLine(fraction: Float, height: Dp) {
    MarkazSkeleton(
        modifier = Modifier
            .fillMaxWidth(fraction)
            .height(height),
        shape = MarkazPillShape,
    )
}

@Composable
private fun ArticleDetailUnavailableState(
    offline: Boolean,
    message: String?,
    onRetry: () -> Unit,
    onOpenSaved: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(colorScheme.primary.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(
                    if (offline) R.drawable.ic_cloud_off else R.drawable.ic_info
                ),
                contentDescription = null,
                modifier = Modifier.size(42.dp),
                tint = colorScheme.primary,
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = stringResource(
                if (offline) {
                    R.string.articles_detail_offline_title
                } else {
                    R.string.articles_detail_load_failed
                }
            ),
            style = typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = colorScheme.onSurface,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (offline) {
                stringResource(R.string.articles_detail_offline_message)
            } else {
                message ?: stringResource(R.string.articles_detail_load_failed)
            },
            style = typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = if (offline) onOpenSaved else onRetry,
            modifier = Modifier.fillMaxWidth(),
            shape = MarkazShapes.small,
        ) {
            Text(
                text = stringResource(
                    if (offline) R.string.articles_open_saved else R.string.retry
                ),
            )
        }

        TextButton(
            onClick = if (offline) onRetry else onOpenSaved,
        ) {
            Text(
                text = stringResource(
                    if (offline) R.string.retry else R.string.articles_open_saved
                ),
            )
        }
    }
}

@Composable
private fun OfflineNotice() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colorScheme.secondaryContainer)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_info),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = colorScheme.onSecondaryContainer,
        )
        Text(
            text = stringResource(R.string.articles_offline_notice),
            style = typography.bodySmall,
            color = colorScheme.onSecondaryContainer,
        )
    }
}

/**
 * Native presentation for page-builder video posts. Only the article metadata
 * and a play affordance are shown; the video itself opens in the YouTube app
 * instead of loading the whole WordPress page in a WebView.
 */
@Composable
private fun ArticleVideoContent(
    article: ArticleDetail,
    videoId: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val imageUrl = article.imageUrl?.takeIf { it.isNotBlank() }
        ?: "https://img.youtube.com/vi/$videoId/hqdefault.jpg"
    val watchUrl = "https://www.youtube.com/watch?v=$videoId"
    val openVideo: () -> Unit = {
        openExternal(context, Uri.parse(watchUrl))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(MarkazShapes.medium)
                .background(LocalMarkazColors.current.skeletonBase)
                .clickable(onClick = openVideo),
            contentAlignment = Alignment.Center,
        ) {
            if (imageUrl != null) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = article.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            val playIconColor = MaterialTheme.colorScheme.onPrimary
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(24.dp)) {
                    val triangle = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width, size.height / 2f)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(triangle, playIconColor)
                }
            }
        }

        if (article.categories.isNotEmpty()) {
            Text(
                text = article.categories.take(2).joinToString(" · ").uppercase(),
                style = typography.labelSmall,
                color = colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
        }

        Text(
            text = article.title,
            style = typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = colorScheme.onSurface,
        )

        val meta = listOfNotNull(
            article.authorName?.takeIf { it.isNotBlank() },
            formatArticleDate(article.date).takeIf { it.isNotBlank() },
        ).joinToString(" · ")

        if (meta.isNotBlank()) {
            Text(
                text = meta,
                style = typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
            )
        }

        Button(
            onClick = openVideo,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.articles_watch_on_youtube))
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ArticleWebView(
    html: String,
    sourceUrl: String?,
    isDark: Boolean,
    chromeClient: ArticleChromeClient,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var webView by remember { mutableStateOf<WebView?>(null) }
    val background = if (isDark) AndroidColor.parseColor("#060D18") else AndroidColor.parseColor("#FFFFFF")

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(background)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.databaseEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.loadsImagesAutomatically = true
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                webChromeClient = chromeClient
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest,
                    ): Boolean {
                        // app-initiated loadUrl() calls are not intercepted; only
                        // user navigations (link clicks, scripted navigation) go
                        // to the system browser.
                        return openExternal(context, request.url)
                    }
                }
                webView = this
            }
        },
        update = { view ->
            val contentKey: Any = sourceUrl ?: html

            if (view.tag != contentKey) {
                view.tag = contentKey

                if (sourceUrl != null) {
                    view.loadUrl(sourceUrl)
                } else {
                    view.loadDataWithBaseURL(
                        "https://markazsunnah.com/",
                        html,
                        "text/html",
                        "UTF-8",
                        null,
                    )
                }
            }
        },
    )

    DisposableEffect(Unit) {
        onDispose {
            chromeClient.dispose()
            webView?.stopLoading()
            webView?.destroy()
            webView = null
        }
    }
}

/**
 * Minimal WebChromeClient that lets YouTube/HTML5 video play inline and
 * expands fullscreen video into an overlay on the activity's decor view.
 */
private class ArticleChromeClient(
    private val context: Context,
    private val onFullscreenChanged: (Boolean) -> Unit,
) : WebChromeClient() {
    private var customView: View? = null
    private var fullscreenContainer: FrameLayout? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null

    override fun onShowCustomView(view: View, callback: WebChromeClient.CustomViewCallback) {
        if (customView != null) {
            callback.onCustomViewHidden()
            return
        }

        val root = (context.findActivity()?.window?.decorView as? ViewGroup)
        if (root == null) {
            callback.onCustomViewHidden()
            return
        }

        val container = FrameLayout(context).apply {
            setBackgroundColor(AndroidColor.BLACK)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }

        container.addView(
            view,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )

        root.addView(container)

        customView = view
        fullscreenContainer = container
        customViewCallback = callback
        onFullscreenChanged(true)
    }

    override fun onHideCustomView() {
        removeCustomView(notifyCallback = false)
    }

    fun hideFullscreen() {
        removeCustomView(notifyCallback = true)
    }

    fun dispose() {
        removeCustomView(notifyCallback = true)
    }

    private fun removeCustomView(notifyCallback: Boolean) {
        fullscreenContainer?.let { container ->
            (container.parent as? ViewGroup)?.removeView(container)
        }

        val wasFullscreen = customView != null
        val callback = customViewCallback

        fullscreenContainer = null
        customView = null
        customViewCallback = null

        if (wasFullscreen) {
            onFullscreenChanged(false)
        }

        if (notifyCallback) {
            callback?.onCustomViewHidden()
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun openExternal(context: Context, uri: Uri): Boolean {
    return try {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}

private fun shareArticle(context: Context, article: ArticleDetail) {
    val text = buildString {
        append(article.title)
        if (article.link.isNotBlank()) {
            append("\n\n")
            append(article.link)
        }
        append("\n\n")
        append(context.getString(R.string.share_app_promo))
    }

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }

    context.startActivity(Intent.createChooser(intent, null))
}

private fun buildArticleHtml(article: ArticleDetail, isDark: Boolean): String {
    val background = if (isDark) "#060D18" else "#FFFFFF"
    val surface = if (isDark) "#0B1526" else "#F7F9FC"
    val text = if (isDark) "#EDF2F8" else "#0B1726"
    val muted = if (isDark) "#899BB3" else "#4E5D70"
    val border = if (isDark) "#263449" else "#E3E9F1"
    val accent = if (isDark) "#7BA7E0" else "#1E4D8C"
    val gold = if (isDark) "#DABC7E" else "#CC9D39"
    val goldInk = if (isDark) "#E8D2A0" else "#825D12"
    val paper = if (isDark) "rgba(218,188,126,.14)" else "#FCF7EA"
    val paperEnd = if (isDark) "rgba(218,188,126,.06)" else "#F6ECD2"
    val skeleton = if (isDark) "#13233B" else "#E9EFF6"

    val title = TextUtils.htmlEncode(article.title)
    val author = article.authorName?.let { TextUtils.htmlEncode(it) }
    val categories = article.categories.take(3).joinToString(" · ") { TextUtils.htmlEncode(it) }
    val date = formatArticleDate(article.date)

    val imageHtml = article.imageUrl
        ?.takeIf { it.isNotBlank() }
        ?.let { "<img class=\"hero\" src=\"${TextUtils.htmlEncode(it)}\" alt=\"\" />" }
        .orEmpty()

    val meta = listOfNotNull(author, date.takeIf { it.isNotBlank() })
        .joinToString(" · ")

    return """
        <!DOCTYPE html>
        <html lang="id">
        <head>
            <meta charset="utf-8" />
            <meta name="viewport" content="width=device-width, initial-scale=1" />
            <style>
                @font-face {
                    font-family: "Open Sans";
                    src: url("file:///android_asset/fonts/open_sans_regular.ttf") format("truetype");
                    font-weight: 400;
                }
                @font-face {
                    font-family: "Open Sans";
                    src: url("file:///android_asset/fonts/open_sans_bold.ttf") format("truetype");
                    font-weight: 700;
                }
                @font-face {
                    font-family: "Lusitana";
                    src: url("file:///android_asset/fonts/lusitana_regular.ttf") format("truetype");
                    font-weight: 400;
                }
                @font-face {
                    font-family: "Lusitana";
                    src: url("file:///android_asset/fonts/lusitana_bold.ttf") format("truetype");
                    font-weight: 700;
                }
                @font-face {
                    font-family: "Noto Naskh Arabic";
                    src: url("file:///android_asset/fonts/noto_naskh_arabic_regular.ttf") format("truetype");
                }
                @font-face {
                    font-family: "Amiri";
                    src: url("file:///android_asset/fonts/amiri_regular.ttf") format("truetype");
                }
                * { box-sizing: border-box; }
                body {
                    margin: 0;
                    padding: 18px 18px 44px;
                    background: $background;
                    color: $text;
                    font-family: "Open Sans", -apple-system, "Segoe UI", Roboto, Arial, sans-serif;
                    font-size: 16px;
                    line-height: 1.65;
                    -webkit-text-size-adjust: 100%;
                }
                .category {
                    font-size: 11px;
                    letter-spacing: .08em;
                    text-transform: uppercase;
                    font-weight: 700;
                    color: $muted;
                }
                h1.title {
                    font-family: "Lusitana", Georgia, serif;
                    font-size: 26px;
                    line-height: 1.25;
                    margin: 8px 0 10px;
                    font-weight: 700;
                }
                .meta {
                    font-size: 13px;
                    color: $muted;
                    margin-bottom: 18px;
                }
                .hero {
                    display: block;
                    width: 100%;
                    height: auto;
                    aspect-ratio: 16 / 9;
                    object-fit: cover;
                    background: $skeleton;
                    border-radius: 14px;
                    margin: 4px 0 20px;
                }
                .content h1, .content h2, .content h3, .content h4 {
                    font-family: "Lusitana", Georgia, serif;
                    line-height: 1.35;
                    margin: 24px 0 10px;
                }
                .content h1 { font-size: 24px; }
                .content h2 { font-size: 21px; }
                .content h3 { font-size: 19px; }
                .content p { margin: 0 0 16px; }
                .content a { color: $accent; }
                .content strong, .content b { font-weight: 700; }
                .content .takhrij, .content .source { color: $goldInk; font-weight: 700; font-size: 12px; }
                .content img, .content video {
                    max-width: 100%;
                    width: 100%;
                    height: auto;
                    aspect-ratio: 16 / 9;
                    object-fit: cover;
                    background: $skeleton;
                    border-radius: 10px;
                }
                .content iframe {
                    max-width: 100%;
                    width: 100%;
                    aspect-ratio: 16 / 9;
                    border: 0;
                    border-radius: 10px;
                }
                .content blockquote {
                    margin: 18px 0;
                    padding: 18px;
                    border: 1px solid $border;
                    border-left: 3px solid $gold;
                    border-radius: 0 18px 18px 0;
                    background: linear-gradient(180deg, $paper 0%, $paperEnd 100%);
                    color: $text;
                }
                .content blockquote p:last-child { margin-bottom: 0; }
                .content ul, .content ol { padding-left: 22px; }
                .content li { margin-bottom: 6px; }
                .content table {
                    width: 100%;
                    border-collapse: collapse;
                    font-size: 14px;
                    display: block;
                    overflow-x: auto;
                }
                .content th, .content td {
                    border: 1px solid $border;
                    padding: 6px 8px;
                    text-align: left;
                }
                .content figure { margin: 18px 0; }
                .content figcaption {
                    font-size: 13px;
                    color: $muted;
                    text-align: center;
                    margin-top: 6px;
                }
                .content .lang-ar,
                .content [lang="ar"],
                .content [dir="rtl"],
                .content .arabic,
                .content [style*="direction: rtl"] {
                    font-family: "Noto Naskh Arabic", "Amiri", "Traditional Arabic", serif;
                    font-size: 22px !important;
                    line-height: 2.05 !important;
                    direction: rtl;
                    text-align: right;
                }
                .content .lang-ar *,
                .content [lang="ar"] *,
                .content [dir="rtl"] *,
                .content .arabic * {
                    font-size: inherit !important;
                    line-height: inherit !important;
                }
                hr { border: 0; border-top: 1px solid $border; margin: 24px 0; }
            </style>
        </head>
        <body>
            ${if (categories.isNotBlank()) "<div class=\"category\">$categories</div>" else ""}
            <h1 class="title">$title</h1>
            ${if (meta.isNotBlank()) "<div class=\"meta\">$meta</div>" else ""}
            $imageHtml
            <div class="content">${article.html}</div>
        </body>
        </html>
    """.trimIndent()
}
