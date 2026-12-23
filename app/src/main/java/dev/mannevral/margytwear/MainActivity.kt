package dev.mannevral.margytwear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private data class FeedItem(
    val id: String,
    val creator: String,
    val caption: String,
    val likes: String,
    val comments: List<String>
)

private val sampleFeed = listOf(
    FeedItem("demo-1", "@margyt", "Wear OS feed surface — data adapter is not connected yet.", "12.4K",
        listOf("Comments adapter will be connected after source/API inspection.", "Rotary scrolling is enabled here.")),
    FeedItem("demo-2", "@wear", "A dedicated full-screen video page for the round display.", "8.2K",
        listOf("The comment list is independently scrollable.", "No sample video is bundled.")),
    FeedItem("demo-3", "@dev", "Next: wire the real MargyTPlus repository and player URLs.", "4.1K",
        listOf("The APK currently provides compiled code only.", "This page is a porting scaffold, not a finished client."))
)

private enum class Destination { Feed, Comments, Search, Profile, Settings }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = Color(0xFF09090D)) {
                    MargyTWearApp()
                }
            }
        }
    }
}

@Composable
private fun MargyTWearApp() {
    var destination by remember { mutableStateOf(Destination.Feed) }
    var selectedVideo by remember { mutableIntStateOf(0) }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF09090D)).padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Destination.entries.forEach { item ->
                val active = destination == item
                Button(
                    onClick = { destination = item },
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (active) Color(0xFF8B5CF6) else Color(0xFF24232B),
                        contentColor = Color.White
                    )
                ) {
                    Text(when (item) {
                        Destination.Feed -> "▶"
                        Destination.Comments -> "☰"
                        Destination.Search -> "⌕"
                        Destination.Profile -> "●"
                        Destination.Settings -> "⚙"
                    }, fontSize = 14.sp)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        when (destination) {
            Destination.Feed -> FeedScreen(selectedVideo, { selectedVideo = it }, { destination = Destination.Comments })
            Destination.Comments -> CommentsScreen(sampleFeed[selectedVideo.coerceIn(sampleFeed.indices)].comments)
            Destination.Search -> SimpleListScreen("Search", listOf("Search adapter pending", "Search suggestions", "Recent searches"))
            Destination.Profile -> SimpleListScreen("Profile", listOf("Profile data adapter pending", "Following", "Followers", "Liked videos"))
            Destination.Settings -> SimpleListScreen("Settings", listOf("Playback", "Rotary controls: enabled", "Compact mode", "About MargyT Wear"))
        }
    }
}

@Composable
private fun FeedScreen(startPage: Int, onPageChanged: (Int) -> Unit, onComments: () -> Unit) {
    val pagerState = rememberPagerState(initialPage = startPage) { sampleFeed.size }
    val scope = rememberCoroutineScope()
    Box(
        Modifier.fillMaxSize().onRotaryScrollEvent { event ->
            scope.launch {
                val delta = if (event.verticalScrollPixels > 0) 1 else -1
                pagerState.animateScrollToPage((pagerState.currentPage + delta).coerceIn(sampleFeed.indices))
            }
            true
        }
    ) {
        VerticalPager(state = pagerState, modifier = Modifier.fillMaxSize(), pageSpacing = 8.dp) { page ->
            FeedPage(sampleFeed[page], onComments)
        }
    }
    LaunchedEffect(pagerState.currentPage) { onPageChanged(pagerState.currentPage) }
}

@Composable
private fun FeedPage(item: FeedItem, onComments: () -> Unit) {
    Box(
        Modifier.fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF25213A), Color(0xFF111116), Color(0xFF25152E))), RoundedCornerShape(34.dp))
            .padding(14.dp)
    ) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("VIDEO", color = Color(0xFFB8A0FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("Player surface", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text("Media3 integration pending", color = Color.LightGray, fontSize = 10.sp)
        }
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth()) {
            Text(item.creator, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(item.caption, color = Color.White, fontSize = 11.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("♥ " + item.likes, color = Color.White, fontSize = 11.sp)
                Button(onClick = onComments, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6))) {
                    Text("Comments", fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun CommentsScreen(comments: List<String>) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().onRotaryScrollEvent { event ->
            scope.launch { listState.scrollBy(event.verticalScrollPixels) }
            true
        }.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Comments", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            items(comments) { comment ->
                Surface(Modifier.fillMaxWidth().padding(vertical = 4.dp), color = Color(0xFF1D1B25), shape = RoundedCornerShape(16.dp)) {
                    Text(comment, color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(12.dp))
                }
            }
        }
    }
}

@Composable
private fun SimpleListScreen(title: String, rows: List<String>) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().onRotaryScrollEvent { event ->
            scope.launch { listState.scrollBy(event.verticalScrollPixels) }
            true
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            items(rows) { row ->
                Surface(Modifier.fillMaxWidth().padding(vertical = 4.dp), color = Color(0xFF1D1B25), shape = RoundedCornerShape(16.dp)) {
                    Text(row, color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(12.dp))
                }
            }
        }
    }
}
