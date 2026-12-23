package dev.mannevral.margytwear

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView
import cat.narezany.margytplus.data.FeedVideo
import cat.narezany.margytplus.data.mobile.MobileRepository
import cat.narezany.margytplus.data.mobile.NativeComment
import cat.narezany.margytplus.data.mobile.NativeProfile
import cat.narezany.margytplus.data.SearchPage
import cat.narezany.margytplus.WebAccountTransport
import cat.narezany.margytplus.ui.FeedPlayback
import kotlinx.coroutines.launch

private enum class Screen { Feed, Comments, Search, Profile, Settings }

class MainActivity : ComponentActivity() {
    private lateinit var repository: MobileRepository
    private lateinit var webTransport: WebAccountTransport

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        webTransport = WebAccountTransport(this)
        repository = MobileRepository(this, webTransport)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = Color(0xFF08080D)) {
                    MargyTWear(repository, webTransport)
                }
            }
        }
    }

    override fun onDestroy() {
        if (::webTransport.isInitialized) webTransport.close()
        super.onDestroy()
    }
}

@Composable
private fun MargyTWear(repository: MobileRepository, webTransport: WebAccountTransport) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var screen by remember { mutableStateOf(Screen.Feed) }
    var accountReady by remember { mutableStateOf(false) }
    var accountName by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var videos by remember { mutableStateOf<List<FeedVideo>>(emptyList()) }
    var cursor by remember { mutableLongStateOf(0L) }
    var hasMore by remember { mutableStateOf(true) }
    var selectedVideo by remember { mutableStateOf<FeedVideo?>(null) }
    var likedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val loginLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        scope.launch {
            runCatching { repository.restoreAccount(false) }
            val account = repository.getAccount()
            accountReady = account != null
            accountName = account?.let { it.displayName.ifBlank { it.username } }.orEmpty()
            if (account != null) {
                runCatching { webTransport.ready(account, "https://www.tiktok.com") }
                    .onFailure { error = it.message ?: "Не удалось восстановить веб-сессию" }
                runCatching { repository.feed(0L, false) }
                    .onSuccess { page -> videos = page.items; cursor = page.cursor; hasMore = page.hasMore }
                    .onFailure { error = it.message ?: "Не удалось загрузить ленту" }
            }
        }
    }

    LaunchedEffect(Unit) {
        loading = true
        runCatching { repository.restoreAccount(false) }
            .onFailure { error = it.message ?: "Не удалось восстановить сессию" }
        val account = repository.getAccount()
        accountReady = account != null
        accountName = account?.displayName?.ifBlank { account.username }.orEmpty()
        if (account != null) {
            runCatching { webTransport.ready(account, "https://www.tiktok.com") }
                .onFailure { error = it.message ?: "Не удалось восстановить веб-сессию" }
            runCatching { repository.feed(0L, false) }
                .onSuccess { page -> videos = page.items; cursor = page.cursor; hasMore = page.hasMore }
                .onFailure { error = it.message ?: "Не удалось загрузить ленту" }
        }
        loading = false
    }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF08080D)).padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(Screen.Feed to "▶", Screen.Search to "⌕", Screen.Profile to "●", Screen.Settings to "⚙").forEach { (target, icon) ->
                Button(
                    onClick = { screen = target },
                    modifier = Modifier.size(38.dp),
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (screen == target) Color(0xFF8B5CF6) else Color(0xFF24232B)
                    )
                ) { Text(icon, fontSize = 14.sp) }
            }
        }
        Spacer(Modifier.height(5.dp))
        when (screen) {
            Screen.Feed -> {
                if (!accountReady) {
                    LoginPanel(accountName, loading, error) {
                        loginLauncher.launch(Intent().setClassName(context.packageName, "cat.narezany.margytplus.TikTokWebLoginActivity"))
                    }
                } else if (videos.isEmpty()) {
                    EmptyPanel(if (loading) "Загружаем ленту…" else error ?: "Лента пока пуста") {
                        scope.launch {
                            loading = true
                            runCatching { repository.feed(0L, true) }
                                .onSuccess { page -> videos = page.items; cursor = page.cursor; hasMore = page.hasMore }
                                .onFailure { error = it.message ?: "Ошибка загрузки ленты" }
                            loading = false
                        }
                    }
                } else {
                    FeedPager(
                        videos = videos,
                        userAgent = repository.getUserAgent(),
                        likedIds = likedIds,
                        onLike = { video ->
                            scope.launch {
                                runCatching { repository.like(video, !(video.liked || video.id in likedIds)) }
                                    .onSuccess { success ->
                                        if (success) likedIds = if (video.id in likedIds || video.liked) likedIds - video.id else likedIds + video.id
                                    }
                                    .onFailure { error = it.message ?: "Не удалось поставить лайк" }
                            }
                        },
                        onComments = { video -> selectedVideo = video; screen = Screen.Comments },
                        onLoadMore = {
                            if (!loading && hasMore) scope.launch {
                                loading = true
                                runCatching { repository.feed(cursor, false) }
                                    .onSuccess { page ->
                                        videos = videos + page.items
                                        cursor = page.cursor
                                        hasMore = page.hasMore
                                    }
                                    .onFailure { error = it.message ?: "Ошибка загрузки следующей страницы" }
                                loading = false
                            }
                        }
                    )
                }
            }
            Screen.Comments -> {
                val video = selectedVideo
                if (video == null) EmptyPanel("Видео не выбрано") { screen = Screen.Feed }
                else CommentsPanel(repository, video, onBack = { screen = Screen.Feed })
            }
            Screen.Search -> SearchPanel(repository, onVideo = { video -> selectedVideo = video; videos = listOf(video); cursor = 0L; hasMore = false; screen = Screen.Feed })
            Screen.Profile -> ProfilePanel(repository, accountName)
            Screen.Settings -> SettingsPanel(accountName, onLogout = {
                repository.logout()
                accountReady = false
                accountName = ""
                videos = emptyList()
                likedIds = emptySet()
                screen = Screen.Feed
            })
        }
    }
}

@Composable
private fun LoginPanel(name: String, loading: Boolean, error: String?, onLogin: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("MargyT", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text(if (name.isNotBlank()) name else "Войди в TikTok", color = Color.LightGray, fontSize = 12.sp)
        error?.let { Text(it, color = Color(0xFFFF8A80), fontSize = 10.sp, maxLines = 3) }
        Spacer(Modifier.height(10.dp))
        Button(onClick = onLogin, enabled = !loading) { Text("Войти через TikTok") }
    }
}

@Composable
private fun EmptyPanel(message: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(message, color = Color.White, fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Button(onClick = onRetry) { Text("Повторить") }
    }
}

@Composable
private fun FeedPager(
    videos: List<FeedVideo>,
    userAgent: String,
    likedIds: Set<String>,
    onLike: (FeedVideo) -> Unit,
    onComments: (FeedVideo) -> Unit,
    onLoadMore: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { videos.size })
    val scope = rememberCoroutineScope()
    Box(
        Modifier.fillMaxSize().onRotaryScrollEvent { event ->
            scope.launch {
                val delta = if (event.verticalScrollPixels > 0) 1 else -1
                pagerState.animateScrollToPage((pagerState.currentPage + delta).coerceIn(0, videos.lastIndex))
            }
            true
        }
    ) {
        VerticalPager(state = pagerState, modifier = Modifier.fillMaxSize(), pageSpacing = 4.dp) { page ->
            val video = videos[page]
            VideoPage(
                video = video,
                userAgent = userAgent,
                active = pagerState.currentPage == page,
                liked = video.liked || video.id in likedIds,
                onLike = { onLike(video) },
                onComments = { onComments(video) }
            )
        }
    }
    LaunchedEffect(pagerState.currentPage, videos.size) {
        if (pagerState.currentPage >= videos.size - 2) onLoadMore()
    }
}

@Composable
private fun VideoPage(
    video: FeedVideo,
    userAgent: String,
    active: Boolean,
    liked: Boolean,
    onLike: () -> Unit,
    onComments: () -> Unit
) {
    val context = LocalContext.current
    val playback = remember(video.id) { FeedPlayback(context, userAgent) }
    DisposableEffect(playback) {
        onDispose {
            playback.setForeground(false)
            playback.dispose()
        }
    }
    Column(
        Modifier.fillMaxSize()
            .background(Color(0xFF17151F), RoundedCornerShape(28.dp))
            .padding(9.dp)
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    playback.bind(this, video.id)
                    playback.select(video)
                    playback.setForeground(active)
                    playback.setMuted(false)
                }
            },
            update = { playback.setForeground(active) },
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
        Spacer(Modifier.height(5.dp))
        Text(video.author.ifBlank { "@${video.authorHandle}" }, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(video.description, color = Color.White, fontSize = 10.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            val likeLabel = (if (liked) "♥" else "♡") + " " + video.likes
            Text(likeLabel, color = if (liked) Color(0xFFFF6B8A) else Color.White, fontSize = 11.sp)
            Button(onClick = onLike, contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp)) { Text(if (liked) "Unlike" else "Like", fontSize = 10.sp) }
            Button(onClick = onComments, contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp)) { Text("Comments", fontSize = 10.sp) }
        }
    }
}

@Composable
private fun CommentsPanel(repository: MobileRepository, video: FeedVideo, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var comments by remember { mutableStateOf<List<NativeComment>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(video.id) {
        loading = true
        runCatching { repository.comments(video.id, 0L, "") }
            .onSuccess { comments = it.items }
            .onFailure { error = it.message ?: "Не удалось загрузить комментарии" }
        loading = false
    }
    Column(
        Modifier.fillMaxSize().onRotaryScrollEvent { event ->
            scope.launch { listState.scrollBy(event.verticalScrollPixels) }
            true
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Комментарии", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        error?.let { Text(it, color = Color(0xFFFF8A80), fontSize = 10.sp) }
        if (loading && comments.isEmpty()) Text("Загрузка…", color = Color.LightGray, fontSize = 11.sp)
        LazyColumn(state = listState, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 5.dp)) {
            items(comments, key = { it.id }) { comment ->
                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).background(Color(0xFF211F29), RoundedCornerShape(14.dp)).padding(9.dp)) {
                    Text(comment.author.ifBlank { comment.handle }, color = Color(0xFFB8A0FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(comment.text, color = Color.White, fontSize = 11.sp)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f).background(Color(0xFF25232D), RoundedCornerShape(16.dp)).padding(9.dp),
                textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 11.sp),
                decorationBox = { inner -> if (draft.isEmpty()) Text("Комментарий…", color = Color.Gray, fontSize = 11.sp); inner() }
            )
            Spacer(Modifier.width(4.dp))
            Button(
                onClick = {
                    val text = draft.trim()
                    if (text.isNotEmpty()) scope.launch {
                        runCatching { repository.publish(video.id, text, "", "") }
                            .onSuccess { created -> if (created != null) comments = comments + created; draft = "" }
                            .onFailure { error = it.message ?: "Не удалось отправить комментарий" }
                    }
                },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) { Text("↑", fontSize = 12.sp) }
        }
        TextButton(onClick = onBack) { Text("Назад", fontSize = 10.sp) }
    }
}

@Composable
private fun SearchPanel(repository: MobileRepository, onVideo: (FeedVideo) -> Unit) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<SearchPage?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    Column(
        Modifier.fillMaxSize().onRotaryScrollEvent { event ->
            scope.launch { listState.scrollBy(event.verticalScrollPixels) }
            true
        }
    ) {
        Text("Поиск", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f).background(Color(0xFF25232D), RoundedCornerShape(16.dp)).padding(9.dp),
                textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 11.sp),
                decorationBox = { inner -> if (query.isEmpty()) Text("Видео или автор", color = Color.Gray, fontSize = 11.sp); inner() }
            )
            Button(onClick = {
                if (query.isNotBlank()) scope.launch {
                    loading = true
                    runCatching { repository.search(query.trim(), false, 0L, "") }
                        .onSuccess { results = it }
                        .onFailure { error = it.message ?: "Ошибка поиска" }
                    loading = false
                }
            }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) { Text("⌕") }
        }
        error?.let { Text(it, color = Color(0xFFFF8A80), fontSize = 10.sp) }
        if (loading) Text("Ищем…", color = Color.LightGray, fontSize = 10.sp)
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 4.dp)) {
            items(results?.videos.orEmpty(), key = { it.id }) { video ->
                Button(
                    onClick = { onVideo(video) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    contentPadding = PaddingValues(8.dp)
                ) {
                    Column {
                        Text(video.author.ifBlank { video.authorHandle }, fontSize = 10.sp)
                        Text(video.description, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfilePanel(repository: MobileRepository, accountName: String) {
    var profile by remember { mutableStateOf<NativeProfile?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        runCatching { repository.profile() }
            .onSuccess { profile = it }
            .onFailure { error = it.message ?: "Не удалось загрузить профиль" }
    }
    Column(
        Modifier.fillMaxSize().padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(profile?.name?.ifBlank { accountName } ?: accountName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(profile?.handle?.let { "@$it" }.orEmpty(), color = Color(0xFFB8A0FF), fontSize = 11.sp)
        Text(profile?.bio.orEmpty(), color = Color.LightGray, fontSize = 10.sp, maxLines = 3)
        Spacer(Modifier.height(6.dp))
        Text("Подписчики ${profile?.followers ?: 0}", color = Color.White, fontSize = 10.sp)
        Text("Подписки ${profile?.following ?: 0}", color = Color.White, fontSize = 10.sp)
        Text("Видео ${profile?.videoCount ?: 0}", color = Color.White, fontSize = 10.sp)
        error?.let { Text(it, color = Color(0xFFFF8A80), fontSize = 9.sp) }
    }
}

@Composable
private fun SettingsPanel(accountName: String, onLogout: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("MargyT Wear", color = Color.White, fontWeight = FontWeight.Bold)
        Text(accountName, color = Color.LightGray, fontSize = 10.sp)
        Spacer(Modifier.height(10.dp))
        Button(onClick = onLogout) { Text("Выйти") }
    }
}
