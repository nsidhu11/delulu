package com.example.instagram

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.rememberAsyncImagePainter
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.UUID
import kotlin.math.sin
import kotlin.random.Random

// --- DATA MODELS ---

data class Comment(
    val id: String = UUID.randomUUID().toString(),
    val username: String,
    val text: String,
    val isJoinMessage: Boolean = false,
    val profilePicModel: Any // Int (R.drawable) or Uri
)

// Model for Hearts
data class FloatingHeart(
    val id: String = UUID.randomUUID().toString(),
    val spawnTimeNanos: Long,
    val startX: Float,
    val startY: Float,
    val scale: Float,
    val speed: Float, // Pixels per millisecond
    val color: Color
)

// --- ASSET CONFIGURATION & MOCK DATA ---

val PROFILE_PICS = listOf(
    R.drawable.pfp_angel, R.drawable.pfp_dom, R.drawable.pfp_nikki, R.drawable.pfp_lola,
    R.drawable.pfp_ceo, R.drawable.pfp_professional, R.drawable.pfp_guy_glasses,
    R.drawable.pfp_bag, R.drawable.pfp_group, R.drawable.pfp_flower
)

val FAKE_USERS = listOf(
    "lucid.intervals", "the_gray_area", "static_void", "untitled.project.x", "just.exist.ing",
    "abstract.reality", "simply.xyz", "hollow_sounds", "zero.gravity.zone", "phase_shift_",
    "monochrome.mind", "quiet.chaos", "parallel_lines_", "null.set.co", "echo_chamber_",
    "polar_drift", "ash.and.ember", "lunar.tide", "terra_firma_", "neon.haze",
    "canvas.of.dust", "solar.flare.up", "velvet.canyon", "ember.glow_", "drift.wood.co",
    "cosmic.latte", "rogue.wave_", "mist_and_stone", "cryptic.archive", "retro_grade_",
    "sonic.bloom", "optic.nerve", "chill_pixel", "mystic_pixels", "analog.dreams",
    "orbit.al.spin", "glitch.mode", "silent.shutter", "pixel_ated.soul", "future.nostalgia",
    "beta.test.er", "urban.nomad.ic", "indigo.lens", "current_mood.jpg", "nova_scope",
    "lost_coordinates", "vibe.check.point", "wander_lust.er", "urban_echo", "the.open.journal",
    "alex.j.smith", "jordan.lee", "simply.taylor", "iam.sam", "casey.here",
    "morgan.files", "riley.jpg", "the.avery.log", "quinn.online", "just.cameron",
    "parker.mode", "jamie.pov", "reese.xyz", "rowan.co", "sage.central",
    "heyits.alex", "meet.jordan", "hello.taylor", "callme.sam", "dear.casey",
    "yours.morgan", "truly.riley", "finding.avery", "keepingupwith.quinn", "lifeof.cameron",
    "its.parker", "real.jamie", "only.reese", "that.rowan.kid", "intro.sage",
    "alex.creates", "jordan.lens", "taylor.writes", "sam.views", "casey.snaps",
    "morgan.designs", "riley.edits", "artby.avery", "quinn.vision", "cameron.captured",
    "a_smith", "j_lee_official", "t_williams", "s_jones_", "c_brown_x",
    "m_davis_ig", "r_miller_life", "a_wilson_co", "q_moore_", "c_taylor_vibe"
)

val GENERIC_COMMENTS = listOf(
    "hiii 👋", "Omg hi!!", "🔥🔥🔥", "First!", "Love this.", "😍", "sound is off?",
    "facts.", "Yesss", "lol", "where is this?", "💯💯", "lag", "louder pls",
    "cute!", "hey from london 🇬🇧", "what lip color is that?", "pinned comment pls",
    "queen/king 👑", "byeee", "Just joined, what are we talking about?",
    "Wait, can you say that one more time?", "I was literally just thinking about this yesterday.",
    "Please save this live!! I have to go to work 😭", "@jess_m check this out",
    "Your energy is unmatched today ✨", "Are you going to be posting this on the feed later?",
    "Honestly this is the best advice I’ve heard in a while.", "Can you show us the view from the window?",
    "Is this going to be a weekly thing now?", "You’re freezing a little bit, maybe check wifi?",
    "What’s the name of the song playing in the back?", "Happy birthday!! Hope you have the best day 🎂",
    "Ignore the haters, you’re doing great.", "How long are you staying live for?",
    "I tried that tip you gave last week about organization and it actually helped so much, thank you!",
    "This is such a coincidence, I’m going through the exact same thing right now. Glad I’m not alone.",
    "Can you talk a little bit more about how you got started? I really want to do what you do but I’m scared to start.",
    "Sorry to change the subject, but did you see the DM I sent? It’s about the collab we talked about.",
    "I’ve been following you since you had like 1k followers, it’s so crazy to see how much you’ve grown! Proud of you.",
    "Wait, so if I buy the ticket now, does it include the meet and greet or is that separate? I’m confused lol.",
    "I feel like you’re the only person on this app who is actually real and doesn't just use filters for everything.",
    "My wifi is being so bad right now so I keep missing parts of this, I really hope you upload the recording later!",
    "Serious question: How do you stay motivated when you aren't seeing results immediately? I’m struggling with that.",
    "I showed my mom your videos and now she’s literally obsessed with you, she says hi!!",
    "That’s a really interesting perspective. I never thought about it from that angle before.",
    "Everyone in the comments needs to chill out lol let them speak!!",
    "I missed the beginning, did you already address the announcement or are we still waiting for it?",
    "This live is exactly what I needed to hear today. I was having such a bad morning until now.",
    "Okay I have to run but thank you for hanging out with us! Love you! ❤️"
)

val HEART_COLORS = listOf(Color(0xFFCB2431), Color(0xFFFF0039), Color(0xFFE1306C), Color(0xFFE91E63), Color(0xFFE1306C))
val InstaRed = Color(0xFFE1306C)
const val HEART_PATH_DATA = "M480,840L422,788Q321,697 255,631Q189,565 150,512.5Q111,460 95.5,416Q80,372 80,326Q80,232 143,169Q206,106 300,106Q352,106 399,128Q446,150 480,190Q514,150 561,128Q608,106 660,106Q754,106 817,169Q880,232 880,326Q880,372 864.5,416Q849,460 810,512.5Q771,565 705,631Q639,697 538,788L480,840Z"

val TextShadowBrush = Brush.verticalGradient(
    colors = listOf(
        Color.Black.copy(alpha = 0.4f),
        Color.Transparent,
        Color.Transparent,
        Color.Black.copy(alpha = 0.8f)
    )
)

// --- NAVIGATION ENUM ---
enum class Screen { Home, Setup, Live }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppNavigation() }
    }
}

@Composable
fun AppNavigation() {
    var currentScreen by remember { mutableStateOf(Screen.Home) }
    var myUsername by remember { mutableStateOf("user") }
    var myProfileUri by remember { mutableStateOf<Uri?>(null) }

    when (currentScreen) {
        Screen.Home -> {
            HomeScreen(onNavigateToInsta = { currentScreen = Screen.Setup })
        }
        Screen.Setup -> {
            Box(modifier = Modifier.fillMaxSize()) {
                HomeScreen(onNavigateToInsta = {}) // Background
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f))) // Dim

                InstagramSetupDialog(
                    onDismiss = { currentScreen = Screen.Home },
                    onStartLive = { name, uri ->
                        myUsername = name
                        myProfileUri = uri
                        currentScreen = Screen.Live
                    }
                )
            }
        }
        Screen.Live -> {
            FakeGramLiveScreen(
                myUsername = myUsername,
                myProfileUri = myProfileUri,
                onClose = { currentScreen = Screen.Home }
            )
        }
    }
}

// --- LIVE SCREEN COMPOSABLE ---
@Composable
fun FakeGramLiveScreen(
    myUsername: String,
    myProfileUri: Uri?,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }

    // State
    val comments = remember { mutableStateListOf<Comment>() }
    val hearts = remember { mutableStateListOf<FloatingHeart>() }

    val listState = rememberLazyListState()
    var showSystemMessage by remember { mutableStateOf(true) }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_FRONT) }
    var userCommentText by remember { mutableStateOf("") }
    var isMicOn by remember { mutableStateOf(true) }
    val focusManager = LocalFocusManager.current

    // Viewer Count State (Random Start between 20k and 1M)
    var viewerCount by remember { mutableIntStateOf(Random.nextInt(20_000, 1_000_000)) }

    var animationTimeNanos by remember { mutableLongStateOf(0L) }

    // Config
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val screenHeight = with(density) { config.screenHeightDp.dp.toPx() }
    val screenWidth = with(density) { config.screenWidthDp.dp.toPx() }
    val heartPath = remember { PathParser().parsePathString(HEART_PATH_DATA).toPath() }
    val targetHeartSize = with(density) { 40.dp.toPx() }
    val baseScale = targetHeartSize / 960f

    // 1. Unified Physics Loop (Hearts + Chat Rolling)
    LaunchedEffect(Unit) {
        while (isActive) {
            withFrameNanos { frameTimeNanos ->
                animationTimeNanos = frameTimeNanos

                // --- HEART CLEANUP ---
                val iterator = hearts.iterator()
                while (iterator.hasNext()) {
                    val heart = iterator.next()
                    if (frameTimeNanos - heart.spawnTimeNanos > 4_000_000_000L) {
                        iterator.remove()
                    }
                }

                // --- SMOOTH CHAT ROLLING (LazyColumn method) ---
                if (listState.canScrollForward) {
                    var scrollSpeed = 2f
                    val layoutInfo = listState.layoutInfo
                    if (layoutInfo.visibleItemsInfo.isNotEmpty()) {
                        val lastVisibleIndex = layoutInfo.visibleItemsInfo.last().index
                        val totalItems = layoutInfo.totalItemsCount
                        val itemsBehind = totalItems - 1 - lastVisibleIndex

                        if (itemsBehind > 1) {
                            scrollSpeed += (itemsBehind * 3f)
                        }
                    }
                    listState.dispatchRawDelta(scrollSpeed)
                }
            }
        }
    }

    // 2. Viewer Count Fluctuation Logic
    LaunchedEffect(Unit) {
        while (isActive) {
            delay(Random.nextLong(2000, 5000))
            val change = (viewerCount * Random.nextDouble(-0.02, 0.02)).toInt()
            viewerCount = (viewerCount + change).coerceIn(20_000, 1_000_000)
        }
    }

    // 3. System Message Timer (2 seconds)
    LaunchedEffect(Unit) {
        delay(2000)
        showSystemMessage = false
    }

    // 4. Chat Simulation (Spawner)
    LaunchedEffect(Unit) {
        delay(2000)
        while (isActive) {
            delay(Random.nextLong(800, 3000))

            val user = FAKE_USERS.random()
            val pic = PROFILE_PICS.random()
            val isJoin = Random.nextFloat() < 0.2f

            val newComment = if (isJoin) {
                Comment(username = user, text = "joined", isJoinMessage = true, profilePicModel = pic)
            } else {
                Comment(username = user, text = GENERIC_COMMENTS.random(), isJoinMessage = false, profilePicModel = pic)
            }

            comments.add(newComment)

            if (comments.size > 200) comments.removeAt(0)
        }
    }

    // 5. Heart Spawner
    LaunchedEffect(Unit) {
        delay(1000)
        while (isActive) {
            delay(Random.nextLong(150, 600))
            val startX = screenWidth * 0.85f + Random.nextInt(-50, 50)
            val startY = screenHeight * 0.90f

            hearts.add(FloatingHeart(
                spawnTimeNanos = System.nanoTime(),
                startX = startX,
                startY = startY,
                scale = Random.nextFloat() * 0.5f + 0.8f,
                speed = Random.nextFloat() * 0.3f + 0.2f,
                color = HEART_COLORS.random()
            ))
        }
    }

    LaunchedEffect(comments.size) { if (comments.isNotEmpty()) listState.animateScrollToItem(comments.size - 1) }

    val launcher = rememberLauncherForActivityResult(contract = ActivityResultContracts.RequestPermission(), onResult = { hasCameraPermission = it })
    LaunchedEffect(Unit) { if (!hasCameraPermission) launcher.launch(Manifest.permission.CAMERA) }

    fun sendUserComment() {
        if (userCommentText.isNotBlank()) {
            comments.add(Comment(username = myUsername, text = userCommentText, isJoinMessage = false, profilePicModel = myProfileUri ?: R.drawable.propic_default))
            userCommentText = ""
            focusManager.clearFocus()
        }
    }

    // --- LAYOUT ---
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (hasCameraPermission) { CameraPreview(lensFacing = lensFacing, modifier = Modifier.fillMaxSize()) }
        Box(modifier = Modifier.fillMaxSize().background(TextShadowBrush))

        Box(modifier = Modifier.fillMaxSize().imePadding()) {

            TopLeftHeader(
                username = myUsername,
                profileModel = myProfileUri ?: R.drawable.propic_default,
                viewerCount = viewerCount,
                onClose = onClose
            )

            RightSideBar(
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 52.dp, end = 16.dp),
                isMicOn = isMicOn,
                onMicToggle = { isMicOn = !isMicOn },
                onCameraFlip = {
                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT)
                        CameraSelector.LENS_FACING_BACK else CameraSelector.LENS_FACING_FRONT
                },
                onClose = onClose
            )

            Column(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp)) {
                Box(modifier = Modifier.fillMaxWidth().height(250.dp).padding(horizontal = 16.dp)) {
                    CommentList(comments = comments, listState = listState)
                }

                Spacer(modifier = Modifier.height(8.dp))

                AnimatedVisibility(
                    visible = showSystemMessage, enter = fadeIn(), exit = fadeOut(),
                    modifier = Modifier.padding(horizontal = 16.dp).heightIn(min = 50.dp)
                ) {
                    SystemMessage(text = "We're telling your followers that you've started a live video.")
                }

                Spacer(modifier = Modifier.height(10.dp))

                LiveFooter(
                    text = userCommentText,
                    onTextChange = { userCommentText = it },
                    onSend = { sendUserComment() }
                )
            }
        }

        // 4. DETERMINISTIC RENDERING CANVAS
        Canvas(modifier = Modifier.fillMaxSize()) {
            val currentTime = animationTimeNanos

            hearts.forEach { heart ->
                val ageMillis = (currentTime - heart.spawnTimeNanos) / 1_000_000f

                if (ageMillis > 0) {
                    val currentY = heart.startY - (heart.speed * ageMillis)
                    val currentX = heart.startX + (sin(ageMillis / 300f) * 40f)
                    val alpha = if (ageMillis < 1500) 1f else (1f - ((ageMillis - 1500) / 1500f)).coerceIn(0f, 1f)

                    if (alpha > 0f) {
                        withTransform({
                            translate(left = currentX.toFloat(), top = currentY)
                            val finalScale = baseScale * heart.scale
                            scale(scaleX = finalScale, scaleY = finalScale, pivot = androidx.compose.ui.geometry.Offset.Zero)
                            translate(left = -480f, top = -480f)
                        }) {
                            drawPath(path = heartPath, color = heart.color.copy(alpha = alpha))
                        }
                    }
                }
            }
        }
    }
}

// --- HELPER FUNCTIONS ---

fun formatViewerCount(count: Int): String {
    return when {
        count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000f)
        count >= 1_000 -> String.format("%.1fK", count / 1_000f)
        else -> count.toString()
    }
}

// --- SUB-COMPONENTS ---

@Composable
fun TopLeftHeader(username: String, profileModel: Any, viewerCount: Int, onClose: () -> Unit) {
    Row(
        modifier = Modifier.padding(top = 50.dp, start = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = rememberAsyncImagePainter(profileModel),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(36.dp).clip(CircleShape).background(Color.Gray)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(username, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(InstaRed).padding(horizontal = 8.dp, vertical = 4.dp)) {
            Text("LIVE", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(Color.Black.copy(alpha = 0.5f)).padding(horizontal = 8.dp, vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(formatViewerCount(viewerCount), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun RightSideBar(modifier: Modifier = Modifier, isMicOn: Boolean, onMicToggle: () -> Unit, onCameraFlip: () -> Unit, onClose: () -> Unit) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        IconButton(onClick = onClose) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(27.dp))
        }
        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(27.dp))
        IconButton(onClick = onMicToggle) {
            Icon(if (isMicOn) Icons.Default.Mic else Icons.Default.MicOff, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Icon(Icons.Default.Videocam, contentDescription = null, tint = Color.White, modifier = Modifier.size(27.dp))
        IconButton(onClick = onCameraFlip) {
            Icon(Icons.Rounded.Cameraswitch, contentDescription = null, tint = Color.White, modifier = Modifier.size(27.dp))
        }
        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(27.dp))
    }
}

@Composable
fun LiveFooter(text: String, onTextChange: (String) -> Unit, onSend: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(24.dp))
                .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
                .background(Color.Black.copy(alpha = 0.1f)).padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (text.isEmpty()) Text("Comment", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
            BasicTextField(
                value = text, onValueChange = onTextChange, textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                singleLine = true, cursorBrush = SolidColor(Color.White),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }), modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Icon(Icons.Default.PersonAdd, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Icon(Icons.Outlined.LiveHelp, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
        Spacer(modifier = Modifier.width(16.dp))
        IconButton(onClick = onSend) {
            Icon(Icons.Outlined.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
fun CameraPreview(lensFacing: Int, modifier: Modifier = Modifier) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    AndroidView(
        modifier = modifier,
        factory = { ctx -> PreviewView(ctx).apply { layoutParams = ViewGroup.LayoutParams(-1, -1); scaleType = PreviewView.ScaleType.FILL_START } },
        update = { previewView ->
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                var cameraSelector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                if (!cameraProvider.hasCamera(cameraSelector)) cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                try { cameraProvider.unbindAll(); if (cameraProvider.hasCamera(cameraSelector)) cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview) }
                catch (e: Exception) {}
            }, ContextCompat.getMainExecutor(context))
        }
    )
}

@Composable
fun CommentList(comments: List<Comment>, listState: androidx.compose.foundation.lazy.LazyListState) {
    LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        items(comments) { comment ->
            if (comment.isJoinMessage) Text(text = "${comment.username} joined", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
            else Row(verticalAlignment = Alignment.Top) {
                Image(
                    painter = rememberAsyncImagePainter(comment.profilePicModel),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(32.dp).clip(CircleShape)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.padding(top = 2.dp)) {
                    Text(text = comment.username, color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(text = comment.text, color = Color.White, fontSize = 14.sp, lineHeight = 18.sp)
                }
            }
        }
    }
}

@Composable
fun SystemMessage(text: String) {
    Row(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = 0.45f)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Info, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(text, color = Color.White, fontSize = 14.sp, lineHeight = 18.sp)
    }
}