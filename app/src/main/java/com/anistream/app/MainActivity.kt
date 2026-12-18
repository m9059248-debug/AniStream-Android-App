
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

val BG = Color(0xFF050505)
val RED = Color(0xFFE50914)
val CARD = Color(0xFF181818)
val GREY = Color(0xFFB3B3B3)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { App() }
    }
}

sealed class Screen {
    object Main : Screen()
    data class Detail(val a: Anime) : Screen()
    data class Watch(val a: Anime, val e: Episode) : Screen()
}

@Composable
fun App() {
    var screen by remember { mutableStateOf<Screen>(Screen.Main) }
    var tab by remember { mutableStateOf(0) }
    var list by remember { mutableStateOf<List<Anime>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        try {
            list = Api.anime()
        } catch (e: Exception) {
            error = e.message ?: "Error"
        }
        loading = false
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = RED,
            background = BG,
            surface = BG
        )
    ) {
        Surface(Modifier.fillMaxSize(), color = BG) {
            BackHandler(screen != Screen.Main) {
                val s = screen
                screen = if (s is Screen.Watch) {
                    Screen.Detail(s.a)
                } else {
                    Screen.Main
                }
            }

            when (val s = screen) {
                is Screen.Detail ->
                    DetailScreen(s.a, { screen = Screen.Main }) {
                        e -> screen = Screen.Watch(s.a, e)
                    }

                is Screen.Watch ->
                    WatchScreen(s.e) {
                        screen = Screen.Detail(s.a)
                    }

                Screen.Main ->
                    MainScreen(
                        tab,
                        { tab = it },
                        list,
                        loading,
                        error
                    ) {
                        screen = Screen.Detail(it)
                    }
            }
        }
    }
}

@Composable
fun MainScreen(
    tab: Int,
    onTab: (Int) -> Unit,
    list: List<Anime>,
    loading: Boolean,
    error: String?,
    open: (Anime) -> Unit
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
            NavigationBar(
                containerColor = Color(0xFF050505),
                tonalElevation = 0.dp
            ) {
                tabs.forEachIndexed { i, (name, icon) ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { onTab(i) },
                        icon = { Icon(icon, name) },
                        label = { Text(name, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            selectedTextColor = Color.White,
                            unselectedIconColor = GREY,
                            unselectedTextColor = GREY,
                            indicatorColor = CARD
                        )
                    )
                }
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (tab) {
                0 -> HomeTab(list, loading, error, open)

                1 -> GridTab(
                    list.filter { it.genre.contains("movie", true) },
                    open,
                    "Abhi koi movie nahi hai"
                )

                2 -> SearchTab(list, open)

                3 -> Box(
                    Modifier.fillMaxSize(),
                    Alignment.Center
                ) {
                    Text(
                        "Downloads yahan dikhenge",
                        color = GREY
                    )
                }

                else -> ProfileTab()
            }
        }
    }
}

@Composable
fun Poster(
    a: Anime,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(modifier.clickable { onClick() }) {
        AsyncImage(
            model = a.poster,
            contentDescription = a.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(4.dp))
                .background(CARD)
        )

        Text(
            a.title,
            color = Color.White,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
fun PosterRow(
    title: String,
    items: List<Anime>,
    open: (Anime) -> Unit
) {
    if (items.isEmpty()) return

    Column {
        Text(
            title,
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(
                start = 16.dp,
                bottom = 10.dp
            )
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items) { a ->
                Poster(a, Modifier.width(122.dp)) {
                    open(a)
                }
            }
        }

        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun Hero(
    a: Anime,
    open: (Anime) -> Unit
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(420.dp)
    ) {
        AsyncImage(
            model = a.banner.ifBlank { a.poster },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .background(CARD)
        )

        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color(0xFF050505)
                        )
                    )
                )
        )

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                a.title,
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )

            Text(
                a.genre,
                color = Color(0xFFD4D4D8),
                fontSize = 12.sp,
                maxLines = 2,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            Button(
                onClick = { open(a) },
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RED,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Icon(Icons.Default.PlayArrow, null)
                Spacer(Modifier.width(6.dp))
                Text(
                    "Play",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun HomeTab(
    list: List<Anime>,
    loading: Boolean,
    error: String?,
    open: (Anime) -> Unit
) {
    if (loading) {
        Box(
            Modifier.fillMaxSize(),
            Alignment.Center
        ) {
            CircularProgressIndicator(color = RED)
        }
        return
    }

    if (error != null) {
        Box(
            Modifier.fillMaxSize(),
            Alignment.Center
        ) {
            Text(
                "Data load nahi hua. Supabase URL/Key check karo.\n\n$error",
                color = GREY,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(24.dp)
            )
        }
        return
    }

    LazyColumn(Modifier.fillMaxSize()) {

        // AniStream Logo Header
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = 16.dp,
                        vertical = 12.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(
                        id = R.drawable.anistream_logo
                    ),
                    contentDescription = "AniStream Hindi Logo",
                    modifier = Modifier.size(42.dp),
                    contentScale = ContentScale.Fit
                )

                Spacer(Modifier.width(10.dp))

                Text(
                    "AniStream Hindi",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        list.firstOrNull()?.let { h ->
            item { Hero(h, open) }
        }

        item { Spacer(Modifier.height(16.dp)) }

        item {
            PosterRow(
                "New Releases",
                list.take(15),
                open
            )
        }

        item {
            PosterRow(
                "Ongoing",
                list.filter {
                    it.status.equals("Ongoing", true)
                },
                open
            )
        }

        item {
            PosterRow(
                "Completed",
                list.filter {
                    it.status.equals("Completed", true)
                },
                open
            )
        }

        item {
            PosterRow(
                "Upcoming",
                list.filter {
                    it.status.equals("Upcoming", true)
                },
                open
            )
        }
    }
}

@Composable
fun GridTab(
    items: List<Anime>,
    open: (Anime) -> Unit,
    empty: String
) {
    if (items.isEmpty()) {
        Box(
            Modifier.fillMaxSize(),
            Alignment.Center
        ) {
            Text(empty, color = GREY)
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(items) { a ->
            Poster(a, Modifier.fillMaxWidth()) {
                open(a)
            }
        }
    }
}

@Composable
fun SearchTab(
    list: List<Anime>,
    open: (Anime) -> Unit
) {
    var q by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = q,
            onValueChange = { q = it },
            singleLine = true,
            placeholder = {
                Text("Anime search karo")
            },
            leadingIcon = {
                Icon(Icons.Default.Search, null)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )

        GridTab(
            if (q.isBlank()) {
                list
            } else {
                list.filter {
                    it.title.contains(q, true)
                }
            },
            open,
            "Kuch nahi mila"
        )
    }
}

@Composable
fun MenuRow(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(
                horizontal = 16.dp,
                vertical = 16.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            null,
            tint = Color.White
        )

        Spacer(Modifier.width(14.dp))

        Text(
            text,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )

        Icon(
            Icons.Default.ChevronRight,
            null,
            tint = GREY
        )
    }
}

@Composable
fun ProfileTab() {
    val ctx = LocalContext.current

    fun go(u: String) {
        try {
            ctx.startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(u)
                )
            )
        } catch (e: Exception) {
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(RED),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "U",
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                "Username",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                "Your bio goes here",
                color = GREY,
                fontSize = 13.sp
            )
        }

        MenuRow(Icons.Default.FormatListBulleted, "My List") {}
        MenuRow(Icons.Default.Download, "Downloads") {}
        MenuRow(Icons.Default.Settings, "Settings") {}

        Text(
            "Support",
            color = GREY,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(
                start = 16.dp,
                top = 20.dp,
                bottom = 4.dp
            )
        )

        MenuRow(Icons.Default.Email, "Gmail") {
            go("mailto:k99171561@gmail.com")
        }

        MenuRow(Icons.Default.Send, "Telegram") {
            go("https://t.me/Anistream_hindi")
        }

        MenuRow(Icons.Default.Chat, "Message obito on WhatsApp") {
            go("https://wa.me/918502926105")
        }

        MenuRow(Icons.Default.PhotoCamera, "Instagram") {
            go("https://instagram.com/anistream_hindi")
        }
    }
}

@Composable
fun DetailScreen(
    a: Anime,
    onBack: () -> Unit,
    onPlay: (Episode) -> Unit
) {
    var eps by remember {
        mutableStateOf<List<Episode>>(emptyList())
    }

    var loaded by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(a.id) {
        try {
            eps = Api.episodes(a.id)
        } catch (e: Exception) {
        }

        loaded = true
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(260.dp)
            ) {
                AsyncImage(
                    model = a.banner.ifBlank { a.poster },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CARD)
                )

                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color(0xFF050505)
                                )
                            )
                        )
                )

                IconButton(
                    onClick = onBack,
                    modifier = Modifier.padding(8.dp)
                ) {
                    Icon(
                        Icons.Default.ArrowBack,
                        "Back",
                        tint = Color.White
                    )
                }
            }
        }

        item {
            Column(
                Modifier.padding(horizontal = 16.dp)
            ) {
                Text(
                    a.title,
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    "${a.status} • ${a.episodes} Episodes • ${a.language}",
                    color = GREY,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 6.dp)
                )

                Button(
                    onClick = {
                        eps.firstOrNull()?.let(onPlay)
                    },
                    enabled = eps.isNotEmpty(),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RED,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Play Episode 1",
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    a.genre.split(",")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .joinToString(" • "),
                    color = Color(0xFFD4D4D8),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 12.dp)
                )

                Text(
                    a.description,
                    color = Color(0xFFD4D4D8),
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    modifier = Modifier.padding(vertical = 10.dp)
                )

                Text(
                    "Episodes",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(10.dp))
            }
        }

        items(eps) { e ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onPlay(e) }
                    .padding(
                        horizontal = 16.dp,
                        vertical = 6.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = a.poster,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(120.dp, 68.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(CARD)
                )

                Spacer(Modifier.width(12.dp))

                Text(
                    "${e.number}. ${e.title.ifBlank { "Episode ${e.number}" }}",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )

                Icon(
                    Icons.Default.PlayArrow,
                    null,
                    tint = GREY
                )
            }
        }

        if (loaded && eps.isEmpty()) {
            item {
                Text(
                    "Episodes abhi add nahi hue",
                    color = GREY,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        item {
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun Chip(
    text: String,
    on: Boolean,
    click: () -> Unit
) {
    Box(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (on) RED else CARD)
            .clickable { click() }
            .padding(
                horizontal = 14.dp,
                vertical = 7.dp
            )
    ) {
        Text(
            text,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun VideoPlayer(url: String) {
    val ctx = LocalContext.current

    val mod = Modifier
        .fillMaxWidth()
        .aspectRatio(16f / 9f)
        .background(Color.Black)

    key(url) {
        if (url.contains(".m3u8") || url.contains(".mp4")) {
            val exo = remember {
                ExoPlayer.Builder(ctx).build()
            }

            LaunchedEffect(url) {
                exo.setMediaItem(MediaItem.fromUri(url))
                exo.prepare()
                exo.playWhenReady = true
            }

            DisposableEffect(Unit) {
                onDispose {
                    exo.release()
                }
            }

            AndroidView(
                factory = { c ->
                    PlayerView(c).apply {
                        player = exo
                    }
                },
                modifier = mod
            )
        } else {
            AndroidView(
                factory = { c ->
                    WebView(c).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        webViewClient = WebViewClient()
                        loadUrl(url)
                    }
                },
                modifier = mod
            )
        }
    }
}

@Composable
fun WatchScreen(
    e: Episode,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current

    var servers by remember {
        mutableStateOf<List<Server>>(emptyList())
    }

    var state by remember {
        mutableStateOf("loading")
    }

    LaunchedEffect(e.id) {
        try {
            servers = Api.servers(e.id)
            state = "ok"
        } catch (x: Exception) {
            state = "err"
        }
    }

    val langs = servers.map { it.language }.distinct()

    var lang by remember(servers) {
        mutableStateOf(langs.firstOrNull() ?: "")
    }

    val qs = servers.filter {
        it.language == lang
    }

    var quality by remember(servers, lang) {
        mutableStateOf(
            (
                qs.firstOrNull { it.quality == "720p" }
                    ?: qs.firstOrNull()
                )?.quality ?: ""
        )
    }

    val cur = qs.firstOrNull {
        it.quality == quality
    }

    Column(Modifier.fillMaxSize()) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.Default.ArrowBack,
                "Back",
                tint = Color.White
            )
        }

        if (cur != null) {
            VideoPlayer(cur.url)
        } else {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black),
                Alignment.Center
            ) {
                when (state) {
                    "loading" ->
                        CircularProgressIndicator(color = RED)

                    "err" ->
                        Text("Video load nahi hua", color = GREY)

                    else ->
                        Text(
                            "Is episode ka video abhi nahi hai",
                            color = GREY
                        )
                }
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                e.title.ifBlank { "Episode ${e.number}" },
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                "Episode ${e.number}",
                color = GREY,
                fontSize = 13.sp
            )

            if (langs.isNotEmpty()) {
                Text(
                    "Language",
                    color = GREY,
                    fontSize = 12.sp
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    langs.forEach { l ->
                        Chip(
                            l.ifBlank { "Default" },
                            l == lang
                        ) {
                            lang = l
                        }
                    }
                }
            }

            if (qs.isNotEmpty()) {
                Text(
                    "Quality",
                    color = GREY,
                    fontSize = 12.sp
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    qs.forEach { s ->
                        Chip(
                            s.quality.ifBlank { "Auto" },
                            s.quality == quality
                        ) {
                            quality = s.quality
                        }
                    }
                }
            }

            val dl = cur?.download ?: ""

            if (dl.isNotBlank()) {
                Button(
                    onClick = {
                        try {
                            ctx.startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse(dl)
                                )
                            )
                        } catch (x: Exception) {
                        }
                    },
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CARD,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Icon(Icons.Default.Download, null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Download Episode",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
