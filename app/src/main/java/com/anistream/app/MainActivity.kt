package com.anistream.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage

private val BG = Color(0xFF050505)
private val RED = Color(0xFFE50914)
private val CARD = Color(0xFF181818)
private val GREY = Color(0xFFB3B3B3)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AniStreamApp() }
    }
}

private sealed class AppScreen {
    object Main : AppScreen()
    data class Details(val anime: Anime) : AppScreen()
    data class Player(val anime: Anime, val episode: Episode) : AppScreen()
}

@Composable
private fun AniStreamApp() {
    var screen by remember { mutableStateOf<AppScreen>(AppScreen.Main) }
    var tab by remember { mutableIntStateOf(0) }
    var animeList by remember { mutableStateOf<List<Anime>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadKey) {
        loading = true
        error = null
        try {
            animeList = Api.anime()
        } catch (e: Exception) {
            error = e.message ?: "Unknown error"
        } finally {
            loading = false
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(primary = RED, background = BG, surface = BG)
    ) {
        Surface(Modifier.fillMaxSize(), color = BG) {
            BackHandler(screen != AppScreen.Main) {
                screen = when (val current = screen) {
                    is AppScreen.Player -> AppScreen.Details(current.anime)
                    is AppScreen.Details -> AppScreen.Main
                    AppScreen.Main -> AppScreen.Main
                }
            }

            when (val current = screen) {
                AppScreen.Main -> MainTabs(
                    tab = tab,
                    onTab = { tab = it },
                    animeList = animeList,
                    loading = loading,
                    error = error,
                    onRetry = {
                        reloadKey++
                    },
                    openAnime = { screen = AppScreen.Details(it) }
                )
                is AppScreen.Details -> AnimeDetailsScreen(
                    anime = current.anime,
                    onBack = { screen = AppScreen.Main },
                    playEpisode = { screen = AppScreen.Player(current.anime, it) }
                )
                is AppScreen.Player -> WatchScreen(
                    anime = current.anime,
                    startEpisode = current.episode,
                    onBack = { screen = AppScreen.Details(current.anime) }
                )
            }
        }
    }
}

@Composable
private fun AniStreamLogo(size: Dp = 54.dp) {
    Image(
        painter = painterResource(id = R.drawable.anistream_logo),
        contentDescription = "AniStream Hindi Logo",
        modifier = Modifier.size(size),
        contentScale = ContentScale.Fit
    )
}

@Composable
private fun BrandHeader() {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AniStreamLogo(44.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            "AniStream Hindi",
            color = Color.White,
            fontSize = 21.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun MainTabs(
    tab: Int,
    onTab: (Int) -> Unit,
    animeList: List<Anime>,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    openAnime: (Anime) -> Unit
) {
    val tabs = listOf<Pair<String, ImageVector>>(
        "Anime" to Icons.Default.PlayCircle,
        "Movie" to Icons.Default.Movie,
        "Search" to Icons.Default.Search,
        "Download" to Icons.Default.Download,
        "Profile" to Icons.Default.Person
    )

    Scaffold(
        containerColor = BG,
        bottomBar = {
            FloatingNavBar(tabs = tabs, selected = tab, onTab = onTab)
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (tab) {
                0 -> HomeScreen(animeList, loading, error, openAnime)
                1 -> AnimeGrid(
                    animeList.filter { it.genre.contains("movie", true) },
                    openAnime,
                    "Abhi koi movie nahi hai"
                )
                2 -> SearchScreen(animeList, openAnime)
                3 -> CenterMessage("Downloads yahan dikhenge")
                else -> ProfileScreen()
            }
        }
    }
}

@Composable
private fun FloatingNavBar(
    tabs: List<Pair<String, ImageVector>>,
    selected: Int,
    onTab: (Int) -> Unit
) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(BG)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFF1C1E21))
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, item ->
                val isSelected = selected == index
                Box(
                    Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (isSelected) Color(0xFF2C2F33) else Color.Transparent)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onTab(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        item.second,
                        contentDescription = item.first,
                        tint = if (isSelected) Color.White else Color(0xFFE0E0E0),
                        modifier = Modifier.size(if (isSelected) 28.dp else 26.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    list: List<Anime>,
    loading: Boolean,
    error: String?,
    open: (Anime) -> Unit
) {
    // Logo is displayed on loading, error, and successful home states.
    if (loading || error != null) {
        Column(
            Modifier.fillMaxSize().background(BG).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AniStreamLogo(100.dp)
            Spacer(Modifier.height(16.dp))
            Text(
                "AniStream Hindi",
                color = Color.White,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(18.dp))
            if (loading) {
                CircularProgressIndicator(color = RED)
                Spacer(Modifier.height(12.dp))
                Text("Anime load ho rahe hain...", color = GREY)
            } else {
                Text(
                    "Data load nahi hua\n\n${error ?: "Unknown error"}",
                    color = GREY,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item { BrandHeader() }

        list.firstOrNull()?.let { featured ->
            item { HeroBanner(featured, open) }
        }

        item { Spacer(Modifier.height(16.dp)) }
        item { PosterRow("New Releases", list.take(15), open) }
        item { PosterRow("Ongoing", list.filter { it.status.equals("Ongoing", true) }, open) }
        item { PosterRow("Completed", list.filter { it.status.equals("Completed", true) }, open) }
        item { PosterRow("Upcoming", list.filter { it.status.equals("Upcoming", true) }, open) }
    }
}

@Composable
private fun Poster(anime: Anime, modifier: Modifier = Modifier, open: () -> Unit) {
    Column(modifier.clickable { open() }) {
        AsyncImage(
            model = anime.poster,
            contentDescription = anime.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(0.68f)
                .clip(RoundedCornerShape(5.dp)).background(CARD)
        )
        Text(
            anime.title,
            color = Color.White,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun PosterRow(title: String, items: List<Anime>, open: (Anime) -> Unit) {
    if (items.isEmpty()) return
    Column {
        Text(
            title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 16.dp, bottom = 10.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items) { anime -> Poster(anime, Modifier.width(122.dp)) { open(anime) } }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun HeroBanner(anime: Anime, open: (Anime) -> Unit) {
    Box(Modifier.fillMaxWidth().height(390.dp)) {
        AsyncImage(
            model = anime.banner.ifBlank { anime.poster },
            contentDescription = anime.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().background(CARD)
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color.Transparent, BG))
            )
        )
        Column(
            Modifier.align(Alignment.BottomCenter).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                anime.title, color = Color.White, fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center
            )
            Text(
                anime.genre, color = GREY, fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            Button(
                onClick = { open(anime) },
                colors = ButtonDefaults.buttonColors(containerColor = RED),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth().height(44.dp)
            ) {
                Icon(Icons.Default.PlayArrow, null)
                Spacer(Modifier.width(6.dp))
                Text("Play", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AnimeGrid(items: List<Anime>, open: (Anime) -> Unit, emptyText: String) {
    if (items.isEmpty()) {
        CenterMessage(emptyText)
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(items) { anime -> Poster(anime, Modifier.fillMaxWidth()) { open(anime) } }
    }
}

@Composable
private fun SearchScreen(list: List<Anime>, open: (Anime) -> Unit) {
    var query by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        BrandHeader()
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text("Anime search karo") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        )
        AnimeGrid(
            if (query.isBlank()) list else list.filter { it.title.contains(query, true) },
            open,
            "Kuch nahi mila"
        )
    }
}

@Composable
private fun CenterMessage(message: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message, color = GREY, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ProfileScreen() {
    val context = LocalContext.current
    fun openUrl(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {}
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        BrandHeader()
        Column(
            Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.size(84.dp).clip(CircleShape).background(RED),
                contentAlignment = Alignment.Center
            ) {
                Text("U", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Text("Username", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Your bio goes here", color = GREY, fontSize = 13.sp)
        }
        ProfileMenu(Icons.Default.FormatListBulleted, "My List") {}
        ProfileMenu(Icons.Default.Download, "Downloads") {}
        ProfileMenu(Icons.Default.Settings, "Settings") {}
        Text("Support", color = GREY, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
        ProfileMenu(Icons.Default.Email, "Gmail") { openUrl("mailto:k99171561@gmail.com") }
        ProfileMenu(Icons.Default.Send, "Telegram") { openUrl("https://t.me/Anistream_hindi") }
        ProfileMenu(Icons.Default.Chat, "WhatsApp Support") { openUrl("https://wa.me/918502926105") }
        ProfileMenu(Icons.Default.PhotoCamera, "Instagram") { openUrl("https://instagram.com/anistream_hindi") }
    }
}

@Composable
private fun ProfileMenu(icon: ImageVector, label: String, action: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { action() }.padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Color.White)
        Spacer(Modifier.width(14.dp))
        Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Icon(Icons.Default.ChevronRight, null, tint = GREY)
    }
}

@Composable
private fun AnimeDetailsScreen(anime: Anime, onBack: () -> Unit, playEpisode: (Episode) -> Unit) {
    var episodes by remember { mutableStateOf<List<Episode>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(anime.id) {
        try {
            episodes = Api.episodes(anime.id, anime.title)
        } catch (e: Exception) {
            error = e.message
        } finally {
            loading = false
        }
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Box(Modifier.fillMaxWidth().height(250.dp)) {
                AsyncImage(
                    model = anime.banner.ifBlank { anime.poster },
                    contentDescription = anime.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().background(CARD)
                )
                IconButton(onClick = onBack, modifier = Modifier.padding(8.dp)) {
                    Icon(Icons.Default.ArrowBack, "Back", tint = Color.White)
                }
            }
        }
        item {
            Column(Modifier.padding(16.dp)) {
                Text(anime.title, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "${anime.status} • ${anime.episodes} Episodes • ${anime.language}",
                    color = GREY, fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp)
                )
                Button(
                    onClick = { episodes.firstOrNull()?.let(playEpisode) },
                    enabled = episodes.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = RED),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Play Episode 1")
                }
                Text(anime.genre, color = GREY, modifier = Modifier.padding(top = 12.dp))
                Text(anime.description, color = Color(0xFFD4D4D8), fontSize = 14.sp, lineHeight = 21.sp,
                    modifier = Modifier.padding(vertical = 10.dp))
                Text("Episodes", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
            }
        }
        items(episodes) { episode ->
            Row(
                Modifier.fillMaxWidth().clickable { playEpisode(episode) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = anime.poster, contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(120.dp, 68.dp).clip(RoundedCornerShape(6.dp)).background(CARD)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    "${episode.number}. ${episode.title.ifBlank { "Episode ${episode.number}" }}",
                    color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Default.PlayArrow, null, tint = GREY)
            }
        }
        if (!loading && episodes.isEmpty()) {
            item {
                Text(
                    error?.let { "Episode load error: $it" } ?: "Episodes abhi add nahi hue",
                    color = GREY, modifier = Modifier.padding(16.dp)
                )
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun QualityChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(18.dp)).background(if (selected) RED else CARD)
            .clickable { onClick() }.padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(label.ifBlank { "Default" }, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun VideoPlayer(url: String, altMode: Boolean = false) {
    val context = LocalContext.current
    val modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black)

    key(url, altMode) {
        val iframeUrl = remember(url) {
            val srcMatch = Regex("""src\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(url)
            srcMatch?.groupValues?.get(1) ?: url.trim()
        }
        var exoFailed by remember { mutableStateOf(false) }
        val isWebVideo = exoFailed || altMode || iframeUrl.contains("abyssplayer.com", true) ||
            url.trimStart().startsWith("<iframe", true) ||
            (!iframeUrl.contains(".m3u8", true) && !iframeUrl.contains(".mp4", true))

        if (!isWebVideo) {
            val player = remember {
                ExoPlayer.Builder(context).build().also {
                    it.addListener(object : androidx.media3.common.Player.Listener {
                        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                            exoFailed = true
                        }
                    })
                }
            }
            LaunchedEffect(iframeUrl) {
                player.setMediaItem(MediaItem.fromUri(iframeUrl))
                player.prepare()
                player.playWhenReady = true
            }
            DisposableEffect(Unit) {
                onDispose { player.release() }
            }
            AndroidView(
                factory = { ctx -> PlayerView(ctx).apply { this.player = player } },
                modifier = modifier
            )
        } else {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.loadsImagesAutomatically = true
                        settings.userAgentString = "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
                        settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        settings.allowContentAccess = true
                        settings.javaScriptCanOpenWindowsAutomatically = true
                        webViewClient = WebViewClient()
                        webChromeClient = android.webkit.WebChromeClient()
                        val safeUrl = iframeUrl.replace("&", "&amp;").replace("\"", "&quot;")
                        val html = """
                            <!doctype html><html><head>
                            <meta name="viewport" content="width=device-width, initial-scale=1.0">
                            <style>html,body{margin:0;padding:0;width:100%;height:100%;background:#000;overflow:hidden}
                            iframe{width:100%;height:100%;border:0}</style>
                            </head><body>
                            <iframe src="$safeUrl" allow="autoplay; fullscreen; picture-in-picture; encrypted-media"
                            allowfullscreen scrolling="no"></iframe>
                            </body></html>
                        """.trimIndent()
                        if (altMode) {
                            loadUrl(iframeUrl, mapOf("Referer" to "https://anistreamhindi.in/"))
                        } else {
                            loadDataWithBaseURL("https://anistreamhindi.in/", html, "text/html", "UTF-8", null)
                        }
                    }
                },
                modifier = modifier
            )
        }
    }
}

private fun enqueueDownload(
    context: android.content.Context,
    url: String,
    userAgent: String? = null,
    contentDisposition: String? = null,
    mimeType: String? = null
) {
    try {
        val fileName = android.webkit.URLUtil.guessFileName(url, contentDisposition, mimeType)
        val request = android.app.DownloadManager.Request(Uri.parse(url))
            .setTitle(fileName)
            .setNotificationVisibility(
                android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
            )
            .setDestinationInExternalPublicDir(
                android.os.Environment.DIRECTORY_DOWNLOADS,
                "AniStream/$fileName"
            )
        if (!userAgent.isNullOrBlank()) request.addRequestHeader("User-Agent", userAgent)
        request.addRequestHeader("Referer", "https://anistreamhindi.in/")
        val dm = context.getSystemService(android.content.Context.DOWNLOAD_SERVICE)
            as android.app.DownloadManager
        dm.enqueue(request)
        android.widget.Toast.makeText(
            context, "Download shuru ho gaya (notification dekho)", android.widget.Toast.LENGTH_LONG
        ).show()
    } catch (e: Exception) {
        android.widget.Toast.makeText(
            context, "Download nahi hua: ${e.message}", android.widget.Toast.LENGTH_LONG
        ).show()
    }
}

@Composable
private fun DownloadDialog(url: String, onClose: () -> Unit) {
    val context = LocalContext.current
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(Modifier.fillMaxSize().background(BG)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, "Close", tint = Color.White)
                }
                Text("Download", color = Color.White, fontWeight = FontWeight.Bold)
            }
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = WebViewClient()
                        setDownloadListener { dlUrl, userAgent, contentDisposition, mimeType, _ ->
                            enqueueDownload(context, dlUrl, userAgent, contentDisposition, mimeType)
                            onClose()
                        }
                        loadUrl(url)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun WatchScreen(anime: Anime, startEpisode: Episode, onBack: () -> Unit) {
    val context = LocalContext.current
    var episode by remember { mutableStateOf(startEpisode) }
    var allEpisodes by remember { mutableStateOf<List<Episode>>(emptyList()) }
    var servers by remember { mutableStateOf<List<Server>>(emptyList()) }
    var state by remember { mutableStateOf("loading") }
    var altPlayer by remember { mutableStateOf(false) }
    var downloadPage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(anime.id) {
        try {
            allEpisodes = Api.episodes(anime.id, anime.title)
        } catch (_: Exception) {
        }
    }

    LaunchedEffect(episode.number, episode.id) {
        state = "loading"
        servers = emptyList()
        try {
            servers = Api.servers(episode.id, episode.animeName, episode.number)
            state = if (servers.isEmpty()) {
                "Is episode ka video link database me nahi mila"
            } else "ok"
        } catch (e: Exception) {
            state = e.message ?: "error"
        }
    }

    val languages = servers.map { it.language }.distinct()
    var language by remember(servers) { mutableStateOf(languages.firstOrNull() ?: "") }
    val matchingServers = servers.filter { it.language == language }
    var quality by remember(servers, language) {
        mutableStateOf((matchingServers.firstOrNull { it.quality == "720p" }
            ?: matchingServers.firstOrNull())?.quality ?: "")
    }
    val current = matchingServers.firstOrNull { it.quality == quality }

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, "Back", tint = Color.White)
            }
            Text("AniStream Hindi", color = Color.White, fontWeight = FontWeight.Bold)
        }

        if (current != null && current.url.isNotBlank()) {
            VideoPlayer(current.url, altPlayer)
        } else {
            Box(
                Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (state == "loading") "Video load ho raha hai..." else "Video load nahi hua\n$state",
                    color = GREY, textAlign = TextAlign.Center
                )
            }
        }

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(anime.title, color = GREY, fontSize = 13.sp)
            Text(
                "Episode ${episode.number}",
                color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold
            )
            if (episode.title.isNotBlank() && !episode.title.equals("Episode ${episode.number}", true)) {
                Text(episode.title, color = GREY, fontSize = 14.sp)
            }

            if (allEpisodes.isNotEmpty()) {
                Text("Episodes", color = GREY, fontSize = 12.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(allEpisodes) { ep ->
                        QualityChip("Ep ${ep.number}", ep.number == episode.number) { episode = ep }
                    }
                }
            }

            if (languages.isNotEmpty()) {
                Text("Language", color = GREY, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    languages.forEach { item ->
                        QualityChip(item, item == language) { language = item }
                    }
                }
            }

            if (matchingServers.isNotEmpty()) {
                Text("Quality", color = GREY, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    matchingServers.forEach { server ->
                        QualityChip(server.quality, server.quality == quality) { quality = server.quality }
                    }
                }
            }

            if (current != null) {
                Text("Video na chale to player badlo", color = GREY, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QualityChip("Player 1", !altPlayer) { altPlayer = false }
                    QualityChip("Player 2", altPlayer) { altPlayer = true }
                }
            }

            val downloadUrl = current?.download ?: ""
            if (downloadUrl.isNotBlank()) {
                Button(
                    onClick = {
                        val clean = downloadUrl.substringBefore('?').lowercase()
                        val isFile = listOf(".mp4", ".mkv", ".webm", ".avi", ".zip")
                            .any { clean.endsWith(it) }
                        if (isFile) enqueueDownload(context, downloadUrl)
                        else downloadPage = downloadUrl
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CARD),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Icon(Icons.Default.Download, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Download Episode")
                }
            }

            if (current != null) {
                Text("Video link: ${current.url}", color = Color(0xFF666666), fontSize = 10.sp)
            }
        }
    }

    downloadPage?.let { page ->
        DownloadDialog(page) { downloadPage = null }
    }
}
