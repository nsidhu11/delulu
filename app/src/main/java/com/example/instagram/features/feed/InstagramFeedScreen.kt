@file:kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)

package com.example.instagram.features.feed

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.C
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
import com.example.instagram.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ============================================================================
// VIDEO PLAYER ENGINE
// ============================================================================

@OptIn(UnstableApi::class)
@Composable
fun rememberExoPlayer(context: Context, loop: Boolean = false): ExoPlayer {
    val lifecycleOwner = LocalLifecycleOwner.current
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            setAudioAttributes(
                androidx.media3.common.AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            volume = 0f
            playWhenReady = true
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
                Lifecycle.Event.ON_RESUME -> { if (exoPlayer.playWhenReady) exoPlayer.play() }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.release()
        }
    }
    return exoPlayer
}

// ============================================================================
// MAIN SCREEN STRUCTURE
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class, UnstableApi::class)
@Composable
fun InstagramFeedScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var posts by remember { mutableStateOf<List<DeluluPost>>(emptyList()) }
    var stories by remember { mutableStateOf<List<Story>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    // --- Permissions ---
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
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms -> hasPermission = perms.values.all { it } }

    // --- State ---
    var currentStoryIndex by remember { mutableIntStateOf(-1) }
    var reelState by remember { mutableStateOf<Pair<List<DeluluPost>, Int>?>(null) }
    var showComments by remember { mutableStateOf(false) }
    var visiblePostId by remember { mutableStateOf<String?>(null) }

    // --- Status Bar Fix ---
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Only set light status bar when NOT in reel mode
            if (reelState == null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
                window.statusBarColor = android.graphics.Color.WHITE
            }
        }
    }

    // --- Load Data ---
    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            isLoading = true
            try {
                withContext(Dispatchers.IO) {
                    val repo = MediaRepository(context)
                    val (p, s) = repo.getDeluluFeed()
                    posts = p
                    stories = s
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isLoading = false
            }
        }
    }

    // Back Handler to close Reels view
    BackHandler(enabled = reelState != null) {
        reelState = null
    }

    Scaffold(
        topBar = {
            if (reelState == null) {
                FeedTopBar()
            }
            // If in Reel mode, the top area is handled inside the Reels content content to overlay
        },
        bottomBar = {
            // UPDATED: Added onHomeClick and logic to handle navigation
            BottomNavBar(
                isReelActive = reelState != null,
                onReelClick = {
                    val allReels = posts.filter { it.isReel }
                    if (allReels.isNotEmpty()) {
                        reelState = allReels to 0
                    }
                },
                onHomeClick = {
                    // Navigate back to home feed
                    reelState = null
                }
            )
        },
        containerColor = if (reelState != null) Color.Black else Color.White,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        // padding contains the system bars + topBar + bottomBar insets

        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!hasPermission) {
                PermissionRequestContent {
                    permissionLauncher.launch(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                            arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
                        else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                    )
                }
            } else if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.Black)
                }
            } else if (posts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No media found on device", style = MaterialTheme.typography.bodyLarge)
                }
            } else {

                if (reelState == null) {
                    // --- NORMAL FEED VIEW ---
                    val lazyListState = rememberLazyListState()

                    // Scroll Detection for Auto-Play in Feed
                    LaunchedEffect(lazyListState) {
                        snapshotFlow { lazyListState.layoutInfo.visibleItemsInfo }
                            .collect { visibleItems ->
                                if (visibleItems.isNotEmpty() && reelState == null) {
                                    val mostVisibleItem = visibleItems
                                        .filter { it.key is String }
                                        .mapNotNull { item ->
                                            val itemTop = item.offset
                                            val itemBottom = item.offset + item.size
                                            val visibleHeight = maxOf(0, minOf(itemBottom, lazyListState.layoutInfo.viewportEndOffset) - maxOf(itemTop, 0))
                                            val visiblePercentage = visibleHeight.toFloat() / item.size.toFloat()
                                            if (visiblePercentage > 0.6f) item.key as? String to visiblePercentage else null
                                        }
                                        .maxByOrNull { it.second }

                                    val newVisibleId = mostVisibleItem?.first
                                    val videoPost = newVisibleId?.let { id -> posts.find { it.id == id && it.isReel } }
                                    visiblePostId = videoPost?.id
                                }
                            }
                    }

                    LazyColumn(state = lazyListState, modifier = Modifier.fillMaxSize()) {
                        item {
                            StoriesSection(stories) { currentStoryIndex = it }
                            Divider(color = Color(0xFFEFEFEF), thickness = 0.5.dp)
                        }

                        posts.forEach { post ->
                            item(key = post.id) {
                                FeedPostItem(
                                    post = post,
                                    isVisible = visiblePostId == post.id && reelState == null,
                                    onPostClick = {
                                        // On click, enter Full Screen Reels Mode
                                        if (post.isReel) {
                                            visiblePostId = null
                                            val allReels = posts.filter { it.isReel }
                                            val reelIndex = allReels.indexOfFirst { it.id == post.id }
                                            if (reelIndex != -1) reelState = allReels to reelIndex
                                        }
                                    },
                                    onCommentClick = { showComments = true }
                                )
                            }
                        }
                    }
                } else {
                    // --- REELS FULL SCREEN VIEW ---
                    val (reels, startIndex) = reelState!!
                    ReelFullScreenPager(
                        reels = reels,
                        startIndex = startIndex,
                        modifier = Modifier.fillMaxSize(),
                        onBack = { reelState = null }
                    )
                }
            }
        }

        // --- Overlays ---

        if (currentStoryIndex != -1 && stories.isNotEmpty()) {
            StoryViewer(stories, currentStoryIndex) { currentStoryIndex = -1 }
        }

        if (showComments) {
            ModalBottomSheet(onDismissRequest = { showComments = false }) {
                CommentsSheetContent()
            }
        }
    }
}

// ============================================================================
// REELS FULL SCREEN PAGER
// ============================================================================

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReelFullScreenPager(
    reels: List<DeluluPost>,
    startIndex: Int,
    modifier: Modifier = Modifier,
    onBack: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = startIndex, pageCount = { reels.size })

    // Vertical Pager for scrolling up/down between reels
    VerticalPager(
        state = pagerState,
        modifier = modifier.background(Color.Black)
    ) { page ->
        ReelFullScreenItem(
            post = reels[page],
            isVisible = (pagerState.currentPage == page),
            onBack = onBack
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
fun ReelFullScreenItem(
    post: DeluluPost,
    isVisible: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val exoPlayer = rememberExoPlayer(context, loop = true)
    var isMuted by remember { mutableStateOf(false) }

    // Status Bar Fix for Reels (White icons on black background)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            window.statusBarColor = android.graphics.Color.TRANSPARENT
        }
    }

    // Handle Player Lifecycle
    LaunchedEffect(isVisible) {
        if (isVisible) {
            val videoUri = post.items.first().uri
            exoPlayer.stop()
            exoPlayer.setMediaItem(MediaItem.fromUri(videoUri))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        } else {
            exoPlayer.pause()
        }
    }

    LaunchedEffect(isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black) // Background color for letterboxing if needed
    ) {
        // Video Layer - Fills entire screen with rounded corners
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    // RESIZE_MODE_FIT: Shows entire video without cropping or distortion
                    // If video is narrower than screen, black bars appear on sides
                    // If video is shorter than screen, black bars appear on top/bottom
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                view.player = exoPlayer
                view.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp) // Add padding around video to show rounded corners better
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp)) // Add rounded corners - change 24.dp to adjust
                .clickable { isMuted = !isMuted }
        )

        // Overlay Gradient for text visibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp) // Match the video padding
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp)) // Match the video corner radius
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.3f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.7f)
                        )
                    )
                )
        )

        // --- Top Bar Overlay ("Reels" Header) ---
        Column(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.windowInsetsTopHeight(WindowInsets.statusBars))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Back Arrow
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier
                        .size(28.dp)
                        .clickable { onBack() }
                )

                Spacer(Modifier.weight(1f))

                // Centered "Reels" Text
                Text(
                    text = "Reels",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.weight(1f))

                // App Icon on far right
                Image(
                    painter = painterResource(id = R.drawable.app_icon),
                    contentDescription = "App Icon",
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                )
            }
        }

        // --- Right Side Actions ---
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 20.dp, end = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            ReelActionIcon(iconRes = R.drawable.ic_like, text = "${post.likeCount}")
            ReelActionIcon(iconRes = R.drawable.ic_comment, text = "1.2k")
            ReelActionIcon(iconRes = R.drawable.ic_share, text = "")
            ReelActionIcon(icon = Icons.Default.MoreHoriz, text = "")

            // Audio Album Art Box
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .border(2.dp, Color.White, androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
            ) {
                Image(
                    painter = painterResource(id = post.userAvatar),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // --- Bottom Left Info ---
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 20.dp, start = 16.dp, end = 60.dp)
        ) {
            // User info
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = post.userAvatar),
                    contentDescription = null,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .border(1.dp, Color.White, CircleShape),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = post.username,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.width(8.dp))
                // Follow Button
                Box(
                    modifier = Modifier
                        .border(1.dp, Color.White.copy(alpha = 0.8f), androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("Follow", color = Color.White, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Caption
            Text(
                text = post.caption,
                color = Color.White,
                fontSize = 14.sp,
                maxLines = 2,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Audio Tag
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${post.username} • Original Audio",
                    color = Color.White,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun ReelActionIcon(
    icon: ImageVector? = null,
    iconRes: Int? = null,
    text: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        } else if (iconRes != null) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
        if (text.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = text, color = Color.White, fontSize = 12.sp)
        }
    }
}

// ============================================================================
// TOP BAR & BOTTOM BAR
// ============================================================================

@Composable
fun FeedTopBar() {
    Column(modifier = Modifier.background(Color.White)) {
        Spacer(modifier = Modifier.windowInsetsTopHeight(WindowInsets.statusBars))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Delulugram",
                fontSize = 28.sp,
                fontFamily = FontFamily.Cursive,
                fontWeight = FontWeight.ExtraBold,
                color = Color.Black
            )
            Spacer(Modifier.weight(1f))
            Box(modifier = Modifier.clickable { }) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_like),
                    contentDescription = "Notifications",
                    modifier = Modifier.size(26.dp),
                    tint = Color.Black
                )
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(Color(0xFFFF3040), CircleShape)
                        .border(1.5.dp, Color.White, CircleShape)
                        .align(Alignment.TopEnd)
                )
            }
            Spacer(Modifier.width(20.dp))
            Box(modifier = Modifier.clickable { }) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_share),
                    contentDescription = "Messages",
                    modifier = Modifier.size(26.dp),
                    tint = Color.Black
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 6.dp, y = (-4).dp)
                        .background(Color(0xFFFF3040), CircleShape)
                        .border(1.5.dp, Color.White, CircleShape)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("1", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun BottomNavBar(isReelActive: Boolean, onReelClick: () -> Unit, onHomeClick: () -> Unit) {
    val items = listOf(
        R.drawable.ic_home,
        R.drawable.ic_search,
        R.drawable.ic_create,
        R.drawable.ic_reels,
        R.drawable.ic_profile
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(53.dp)
            .background(Color.White)
            .padding(bottom = 3.dp)
            .border(width = 0.5.dp, color = Color.LightGray.copy(alpha = 0.5f), shape = androidx.compose.ui.graphics.RectangleShape),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, iconRes ->
            // Logic to switch icons based on active state
            val finalIconRes = when(index) {
                0 -> if (!isReelActive) R.drawable.ic_home_filled else R.drawable.ic_home
                3 -> if (isReelActive) R.drawable.ic_reels_filled else R.drawable.ic_reels
                else -> iconRes
            }

            IconButton(onClick = {
                when (index) {
                    0 -> onHomeClick() // Handle Home click
                    3 -> onReelClick() // Handle Reel click
                    else -> { /* Navigate */ }
                }
            }) {
                if (index == 4) {
                    Image(
                        painter = painterResource(id = iconRes),
                        contentDescription = "Profile",
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .border(1.dp, Color.LightGray, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        painter = painterResource(id = finalIconRes),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = Color.Black
                    )
                }
            }
        }
    }
}

// ============================================================================
// STORIES
// ============================================================================

@Composable
fun StoriesSection(stories: List<Story>, onStoryClick: (Int) -> Unit) {
    // Filter stories to show media from today, yesterday, and tomorrow (same dates for all years)
    val filteredStories = remember(stories) {
        val currentDate = java.util.Calendar.getInstance()
        val todayMonth = currentDate.get(java.util.Calendar.MONTH)
        val todayDay = currentDate.get(java.util.Calendar.DAY_OF_MONTH)

        // Calculate yesterday's date
        val yesterday = java.util.Calendar.getInstance().apply {
            add(java.util.Calendar.DAY_OF_MONTH, -1)
        }
        val yesterdayMonth = yesterday.get(java.util.Calendar.MONTH)
        val yesterdayDay = yesterday.get(java.util.Calendar.DAY_OF_MONTH)

        // Calculate tomorrow's date
        val tomorrow = java.util.Calendar.getInstance().apply {
            add(java.util.Calendar.DAY_OF_MONTH, 1)
        }
        val tomorrowMonth = tomorrow.get(java.util.Calendar.MONTH)
        val tomorrowDay = tomorrow.get(java.util.Calendar.DAY_OF_MONTH)

        stories.filter { story ->
            // Get the date from the story's media item timestamp
            val storyDate = java.util.Calendar.getInstance().apply {
                timeInMillis = story.mediaItem.timestamp
            }
            val storyMonth = storyDate.get(java.util.Calendar.MONTH)
            val storyDay = storyDate.get(java.util.Calendar.DAY_OF_MONTH)

            // Check if the story matches today, yesterday, or tomorrow (ignoring year)
            (storyMonth == todayMonth && storyDay == todayDay) ||
                    (storyMonth == yesterdayMonth && storyDay == yesterdayDay) ||
                    (storyMonth == tomorrowMonth && storyDay == tomorrowDay)
        }
    }

    LazyRow(
        contentPadding = PaddingValues(top = 8.dp, bottom = 10.dp, start = 12.dp, end = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(id = R.drawable.app_icon),
                        contentDescription = null,
                        modifier = Modifier.size(64.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .align(Alignment.BottomEnd)
                            .offset(x = 0.dp, y = (-2).dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1877F2))
                            .border(2.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text("delulu", fontSize = 11.sp, color = Color.Gray)
            }
        }

        items(filteredStories.size) { index ->
            val story = filteredStories[index]
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onStoryClick(index) }
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFFFBAA47), Color(0xFFD91A46), Color(0xFFA60F93))
                            ),
                            shape = CircleShape
                        )
                        .padding(4.dp)
                ) {
                    Image(
                        painter = painterResource(id = story.userAvatar),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = story.username,
                    fontSize = 11.sp,
                    color = Color.Black
                )
            }
        }
    }
}

// ============================================================================
// FEED POST
// ============================================================================

@OptIn(ExperimentalFoundationApi::class, UnstableApi::class)
@Composable
fun FeedPostItem(
    post: DeluluPost,
    isVisible: Boolean,
    onPostClick: () -> Unit,
    onCommentClick: () -> Unit
) {
    val context = LocalContext.current
    var isLiked by remember { mutableStateOf(false) }
    var showBigHeart by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }  // Volume ON by default
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { post.items.size })

    val videoPlayer = if (post.isReel) rememberExoPlayer(context, loop = false) else null

    LaunchedEffect(isVisible, post.id) {
        if (post.isReel && isVisible && videoPlayer != null) {
            val videoUri = post.items.first().uri
            videoPlayer.stop()
            videoPlayer.setMediaItem(MediaItem.fromUri(videoUri))
            videoPlayer.prepare()
            videoPlayer.playWhenReady = true
        } else if (videoPlayer != null && !isVisible) {
            videoPlayer.pause()
        }
    }
    LaunchedEffect(isMuted) { videoPlayer?.volume = if (isMuted) 0f else 1f }

    // --- LOGIC: Aspect Ratio Handling (Instagram-Style Forced Ratios) ---
    val firstItem = post.items.firstOrNull()
    val width = firstItem?.width?.toFloat() ?: 1f
    val height = firstItem?.height?.toFloat() ?: 1f

    // Determine orientation and force Instagram-style aspect ratios
    val containerRatio = if (post.isReel) {
        4f / 5f  // All videos/reels use 4:5 ratio
    } else {
        when {
            width > height * 1.1f -> 16f / 9f  // Landscape photos: 16:9 (~1.78)
            height > width * 1.1f -> 4f / 5f   // Portrait photos: 4:5 (0.8)
            else -> 1f                          // Square photos: 1:1
        }
    }

    // For videos: determine if we should fit or crop based on video dimensions
    val videoAspectRatio = if (height > 0) width / height else 1f
    val shouldFitVideo = post.isReel && videoAspectRatio < 0.9f  // Portrait videos (taller than square) use Fit
    val videoResizeMode = if (shouldFitVideo) {
        AspectRatioFrameLayout.RESIZE_MODE_FIT  // Fit portrait videos (show entire video)
    } else {
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM  // Crop very tall videos
    }

    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {

        // --- Post Header ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = post.userAvatar),
                contentDescription = null,
                modifier = Modifier.size(32.dp).clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(post.username, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Black)
                    if (post.isReel) {
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Filled.Verified, null, tint = Color(0xFF1877F2), modifier = Modifier.size(12.dp))
                    }
                }
                if (post.location.isNotEmpty()) {
                    Text(post.location, fontSize = 11.sp, color = Color.Black)
                }
            }
            Spacer(Modifier.weight(1f))
            Icon(Icons.Default.MoreHoriz, "More", tint = Color.Black, modifier = Modifier.size(20.dp))
        }

        // --- Post Content ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(containerRatio)
                .clipToBounds()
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
                // REMOVED padding from this Box. It now fills the parent completely.
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = rememberAsyncImagePainter(
                            model = ImageRequest.Builder(context)
                                .data(item.uri)
                                .decoderFactory(VideoFrameDecoder.Factory())
                                .videoFrameMillis(1000)
                                .build()
                        ),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,  // Fill container, crop edges if needed
                        modifier = Modifier.fillMaxSize()
                    )

                    if (item.isVideo && isVisible && videoPlayer != null) {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    player = videoPlayer
                                    useController = false
                                    resizeMode = videoResizeMode  // Smart resize based on video orientation
                                    setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                                }
                            },
                            update = { view ->
                                view.player = videoPlayer
                                view.resizeMode = videoResizeMode
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            // Mute button for reels
            if (post.isReel) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .size(24.dp)
                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                        .clickable { isMuted = !isMuted },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                        contentDescription = "Mute",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            AnimatedHeart(visible = showBigHeart)
        }

        // --- Actions Bar ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_like),
                contentDescription = "Like",
                tint = if (isLiked) Color.Red else Color.Black,
                modifier = Modifier.size(24.dp).clickable { isLiked = !isLiked }
            )
            Spacer(Modifier.width(16.dp))
            Icon(
                painter = painterResource(id = R.drawable.ic_comment),
                contentDescription = "Comment",
                tint = Color.Black,
                modifier = Modifier.size(24.dp).clickable { onCommentClick() }
            )
            Spacer(Modifier.width(16.dp))
            Icon(
                painter = painterResource(id = R.drawable.ic_share),
                contentDescription = "Share",
                tint = Color.Black,
                modifier = Modifier.size(24.dp)
            )

            if (post.items.size > 1) {
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.Center) {
                    repeat(post.items.size) { iteration ->
                        val color = if (pagerState.currentPage == iteration) Color(0xFF3897F0) else Color.LightGray
                        Box(modifier = Modifier.padding(2.dp).clip(CircleShape).background(color).size(6.dp))
                    }
                }
                Spacer(Modifier.weight(1f))
            } else {
                Spacer(Modifier.weight(1f))
            }

            Icon(
                painter = painterResource(id = R.drawable.ic_save),
                contentDescription = "Save",
                tint = Color.Black,
                modifier = Modifier.size(24.dp)
            )
        }

        // --- Caption Area ---
        Column(modifier = Modifier.padding(horizontal = 14.dp)) {
            Text(
                "${if (isLiked) post.likeCount + 1 else post.likeCount} likes",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(4.dp))
            val captionText = buildAnnotatedString {
                withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) { append(post.username) }
                append(" ")
                append(post.caption)
            }
            Text(captionText, fontSize = 13.sp, lineHeight = 18.sp)
            Spacer(Modifier.height(4.dp))
            Text("View all 14 comments", color = Color.Gray, fontSize = 13.sp, modifier = Modifier.clickable { onCommentClick() })
            Spacer(Modifier.height(4.dp))
            Text("2 hours ago", color = Color.Gray, fontSize = 10.sp)
        }
    }
}

// ============================================================================
// HELPERS
// ============================================================================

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
    Image(
        painter = painterResource(id = R.drawable.ic_like),
        colorFilter = ColorFilter.tint(Color.White),
        contentDescription = null,
        modifier = Modifier
            .align(Alignment.Center)
            .size(100.dp)
            .scale(scale.value)
            .alpha(alpha.value)
    )
}

@Composable
fun PermissionRequestContent(onClick: () -> Unit) {
    Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
        Text("Media permission needed")
        Spacer(Modifier.height(16.dp))
        Button(onClick = onClick) { Text("Grant Access") }
    }
}

@ExperimentalComposeUiApi
@Composable
fun StoryViewer(stories: List<Story>, startIndex: Int, onClose: () -> Unit) {
    val currentIndex by remember { mutableIntStateOf(startIndex) }
    Box(modifier = Modifier.fillMaxSize().background(Color.Black).clickable { onClose() }) {
        Image(
            painter = rememberAsyncImagePainter(stories[currentIndex].mediaItem.uri),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
fun CommentsSheetContent() {
    Box(Modifier.fillMaxWidth().height(400.dp), contentAlignment = Alignment.Center) {
        Text("Comments coming soon")
    }
}