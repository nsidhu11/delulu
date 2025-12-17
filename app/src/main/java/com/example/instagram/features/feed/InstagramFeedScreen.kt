@file:kotlin.OptIn(ExperimentalMaterial3Api::class)

package com.example.instagram.features.feed

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.rememberAsyncImagePainter
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.example.instagram.features.live.FAKE_USERS
import com.example.instagram.features.live.PROFILE_PICS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// --- 1. OPTIMIZED PLAYER MANAGEMENT ---
@Composable
fun rememberExoPlayer(context: Context, loop: Boolean = false): ExoPlayer {
    val lifecycleOwner = LocalLifecycleOwner.current
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            volume = 1f
            playWhenReady = true
        }
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) exoPlayer.pause()
            else if (event == Lifecycle.Event.ON_RESUME) exoPlayer.play()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.release()
        }
    }
    return exoPlayer
}

// --- 2. MAIN FEED SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstagramFeedScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var posts by remember { mutableStateOf<List<DeluluPost>>(emptyList()) }
    var stories by remember { mutableStateOf<List<Story>>(emptyList()) }
    var hasPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
            } else {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    var currentStoryIndex by remember { mutableIntStateOf(-1) }
    var reelState by remember { mutableStateOf<Pair<List<DeluluPost>, Int>?>(null) }
    var showComments by remember { mutableStateOf(false) }
    var visiblePostId by remember { mutableStateOf<String?>(null) }
    val feedExoPlayer = rememberExoPlayer(context, loop = false)

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms -> hasPermission = perms.values.all { it } }

    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            withContext(Dispatchers.IO) {
                val repo = MediaRepository(context)
                val (p, s) = repo.getDeluluFeed()
                posts = p
                stories = s
            }
        }
    }

    Scaffold(
        topBar = { FeedTopBar() },
        containerColor = Color.White
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!hasPermission) {
                PermissionRequestContent {
                    permissionLauncher.launch(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                            arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
                        else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                    )
                }
            } else if (posts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.Black)
                }
            } else {
                val lazyListState = rememberLazyListState()

                // Track visible items
                LaunchedEffect(lazyListState) {
                    snapshotFlow { lazyListState.layoutInfo.visibleItemsInfo }
                        .collect { visibleItems ->
                            if (visibleItems.isNotEmpty()) {
                                // Find the most visible video post
                                val mostVisiblePost = visibleItems
                                    .filter { it.key is String }
                                    .maxByOrNull {
                                        val itemTop = it.offset
                                        val itemBottom = it.offset + it.size
                                        val viewportTop = 0
                                        val viewportBottom = lazyListState.layoutInfo.viewportEndOffset

                                        // Calculate visible percentage
                                        val visibleTop = maxOf(itemTop, viewportTop)
                                        val visibleBottom = minOf(itemBottom, viewportBottom)
                                        val visibleHeight = maxOf(0, visibleBottom - visibleTop)
                                        visibleHeight.toFloat() / it.size.toFloat()
                                    }

                                val newVisibleId = mostVisiblePost?.key as? String
                                if (newVisibleId != null && newVisibleId != visiblePostId) {
                                    // Check if this post is a video post
                                    val post = posts.find { it.id == newVisibleId }
                                    if (post?.isReel == true) {
                                        visiblePostId = newVisibleId
                                    }
                                }
                            }
                        }
                }

                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.fillMaxSize()
                ) {
                    item { StoriesSection(stories) { currentStoryIndex = it } }
                    items(posts, key = { it.id }) { post ->
                        FeedPostItem(
                            post = post,
                            exoPlayer = feedExoPlayer,
                            isVisible = visiblePostId == post.id && reelState == null,
                            onPostClick = {
                                if (post.isReel) {
                                    feedExoPlayer.pause()
                                    visiblePostId = null // Clear to allow re-detection when returning
                                    val allReels = posts.filter { it.isReel }
                                    val index = allReels.indexOfFirst { it.id == post.id }
                                    if (index != -1) reelState = allReels to index
                                }
                            },
                            onCommentClick = { showComments = true }
                        )
                    }
                }
            }
        }

        if (currentStoryIndex != -1) StoryViewer(stories, currentStoryIndex) { currentStoryIndex = -1 }

        reelState?.let { (reels, startIndex) ->
            ReelViewer(reels, startIndex) {
                reelState = null
                // Visibility tracking will handle resuming the correct video
            }
        }

        if (showComments) {
            ModalBottomSheet(onDismissRequest = { showComments = false }) {
                CommentsSheetContent()
            }
        }
    }
}

// --- 3. FEED POST ITEM ---
@OptIn(ExperimentalFoundationApi::class, UnstableApi::class)
@Composable
fun FeedPostItem(
    post: DeluluPost,
    exoPlayer: ExoPlayer,
    isVisible: Boolean,
    onPostClick: () -> Unit,
    onCommentClick: () -> Unit
) {
    val context = LocalContext.current
    var isLiked by remember { mutableStateOf(false) }
    var showBigHeart by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { post.items.size })

    // SYNC FIX: Explicitly set media and prepare whenever the page changes or visibility changes
    LaunchedEffect(pagerState.currentPage, isVisible) {
        val item = post.items[pagerState.currentPage]
        if (item.isVideo) {
            if (isVisible) {
                val mediaItem = MediaItem.Builder()
                    .setUri(item.uri)
                    .setMediaId(item.uri.toString())
                    .build()

                exoPlayer.setMediaItem(mediaItem)
                exoPlayer.prepare()
                exoPlayer.play()
            } else {
                exoPlayer.pause()
            }
        } else {
            exoPlayer.stop()
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(rememberAsyncImagePainter(post.userAvatar), null, Modifier.size(32.dp).clip(CircleShape), contentScale = ContentScale.Crop)
            Spacer(Modifier.width(10.dp))
            Text(post.username, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.8f)
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            isLiked = true
                            showBigHeart = true
                            scope.launch { delay(1000); showBigHeart = false }
                        },
                        onTap = { onPostClick() }
                    )
                }
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                val item = post.items[page]
                Box(modifier = Modifier.fillMaxSize()) {
                    // THUMBNAIL (Shows while video is loading/syncing)
                    Image(
                        painter = rememberAsyncImagePainter(
                            model = ImageRequest.Builder(context)
                                .data(item.uri)
                                .decoderFactory(VideoFrameDecoder.Factory())
                                .videoFrameMillis(500)
                                .build()
                        ),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (item.isVideo && pagerState.currentPage == page) {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    player = exoPlayer
                                    useController = false
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                    // VISUAL SYNC: Ensure the surface is pushed to the top
                                    setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                                }
                            },
                            update = { view ->
                                // Force re-bind on update to fix black screen issue
                                if (view.player != exoPlayer) {
                                    view.player = exoPlayer
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
            AnimatedHeart(visible = showBigHeart)
        }

        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null,
                    tint = if (isLiked) Color.Red else Color.Black,
                    modifier = Modifier.size(28.dp).clickable { isLiked = !isLiked })
                Spacer(Modifier.width(16.dp))
                Icon(Icons.Outlined.ChatBubbleOutline, null, Modifier.size(28.dp).clickable { onCommentClick() })
            }
            Spacer(Modifier.height(8.dp))
            Text("${if (isLiked) post.likeCount + 1 else post.likeCount} likes", fontWeight = FontWeight.Bold)
            Text(post.caption, fontSize = 14.sp)
        }
    }
}

// --- 4. REEL VIEWER (FULL SCREEN) ---
@OptIn(UnstableApi::class, ExperimentalFoundationApi::class)
@Composable
fun ReelViewer(reels: List<DeluluPost>, startIndex: Int, onClose: () -> Unit) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(initialPage = startIndex, pageCount = { reels.size })
    val reelPlayer = rememberExoPlayer(context, loop = true)
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(reelPlayer) {
        while (isActive) {
            val duration = reelPlayer.duration.coerceAtLeast(1L)
            progress = (reelPlayer.currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            delay(16)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        val videoUri = reels[pagerState.currentPage].items.first().uri
        reelPlayer.stop()
        reelPlayer.setMediaItem(MediaItem.fromUri(videoUri))
        reelPlayer.prepare()
        reelPlayer.play()
    }

    BackHandler { onClose() }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Single PlayerView outside the pager - this fixes the video display issue
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = reelPlayer
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                }
            },
            update = { view ->
                if (view.player != reelPlayer) view.player = reelPlayer
            },
            modifier = Modifier.fillMaxSize()
        )

        // VerticalPager for overlays and interaction only
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                detectTapGestures(onTap = {
                    if (reelPlayer.isPlaying) reelPlayer.pause() else reelPlayer.play()
                })
            }
        ) { page ->
            Box(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f)), startY = 0.7f)))

                Column(modifier = Modifier.align(Alignment.BottomStart).padding(bottom = 40.dp, start = 16.dp)) {
                    Text(reels[page].username, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(reels[page].caption, color = Color.White, fontSize = 14.sp, maxLines = 2)
                }

                Column(modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 40.dp, end = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    ReelActionButton(Icons.Default.Favorite, "${reels[page].likeCount}")
                    ReelActionButton(Icons.Outlined.ChatBubbleOutline, "245")
                    ReelActionButton(Icons.Outlined.Send, "")
                }
            }
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp),
            color = Color.White,
            trackColor = Color.White.copy(alpha = 0.2f)
        )

        IconButton(onClick = onClose, modifier = Modifier.statusBarsPadding().padding(16.dp)) {
            Icon(Icons.Default.Close, null, tint = Color.White)
        }
    }
}

// --- 5. UI COMPONENTS (Rest of original file) ---
@Composable
fun FeedTopBar() {
    Row(modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Instagram", fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun StoriesSection(stories: List<Story>, onStoryClick: (Int) -> Unit) {
    LazyRow(contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        items(stories.size) { index ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onStoryClick(index) }) {
                Box(modifier = Modifier.size(72.dp).border(2.dp, Color.Magenta, CircleShape).padding(4.dp)) {
                    Image(rememberAsyncImagePainter(stories[index].userAvatar), null, Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                }
                Text(stories[index].username.take(8), fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun BoxScope.AnimatedHeart(visible: Boolean) {
    val scale = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            launch { scale.animateTo(1.2f, spring(Spring.DampingRatioMediumBouncy)) }
            launch { alpha.animateTo(1f, tween(100)) }
            delay(600)
            launch { scale.animateTo(0f, tween(300)) }
            launch { alpha.animateTo(0f, tween(300)) }
        }
    }
    Icon(Icons.Default.Favorite, null, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(100.dp).scale(scale.value).alpha(alpha.value))
}

@Composable
fun ReelActionButton(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(30.dp))
        if (text.isNotEmpty()) Text(text, color = Color.White, fontSize = 12.sp)
    }
}

@Composable
fun CommentsSheetContent() {
    Box(Modifier.fillMaxWidth().height(400.dp), contentAlignment = Alignment.Center) {
        Text("Comments Coming Soon")
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun StoryViewer(stories: List<Story>, startIndex: Int, onClose: () -> Unit) {
    var currentIndex by remember { mutableIntStateOf(startIndex) }
    Box(modifier = Modifier.fillMaxSize().background(Color.Black).clickable { onClose() }) {
        Image(rememberAsyncImagePainter(stories[currentIndex].mediaItem.uri), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
    }
}

@Composable
fun PermissionRequestContent(onClick: () -> Unit) {
    Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
        Button(onClick = onClick) { Text("Grant Access") }
    }
}