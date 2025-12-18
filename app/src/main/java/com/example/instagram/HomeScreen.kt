package com.example.instagram

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// --- ENUMS ---
enum class FeatureType {
    INSTA_FEED, INSTA_LIVE, TIKTOK_FEED, FACETIME_CALL
}

data class SocialFeature(
    val id: String,
    val name: String,
    val iconRes: Int,
    val type: FeatureType,
    val height: Dp
)

@Composable
fun HomeScreen(
    onNavigateToInsta: () -> Unit,
    onNavigateToFeed: () -> Unit
) {
    val context = LocalContext.current

    val features = listOf(
        SocialFeature("ig_feed", "Delulu Feed", R.drawable.ig_logo, FeatureType.INSTA_FEED, 240.dp),
        SocialFeature("ig_live", "Delulu Live", R.drawable.ig_logo, FeatureType.INSTA_LIVE, 220.dp),
        SocialFeature("facetime", "Delulu Time", R.drawable.facetime_logo, FeatureType.FACETIME_CALL, 180.dp),
        SocialFeature("tiktok", "Deluling", R.drawable.tiktok_logo, FeatureType.TIKTOK_FEED, 260.dp)
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // --- BACKGROUND IMAGE ---
        Image(
            painter = painterResource(id = R.drawable.homescreen_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // --- CONTENT ---
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            // --- HEADER ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 48.dp, bottom = 8.dp), // Reduced bottom padding to fit instruction
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Logo + Title Row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.app_icon),
                        contentDescription = "App Logo",
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Delulu",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Cursive,
                        color = Color.White
                    )
                }

                Icon(
                    imageVector = Icons.Outlined.HelpOutline,
                    contentDescription = "Help",
                    tint = Color.Black,
                    modifier = Modifier.size(28.dp)
                )
            }

            // --- INSTRUCTION TEXT ---
            Text(
                text = "Tap a card for the experience",
                fontSize = 14.sp,
                color = Color.White, // Dark gray for readability but not too harsh
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 20.dp)
            )

            // --- STAGGERED GRID ---
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                verticalItemSpacing = 16.dp,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(features) { feature ->
                    FeatureCard(
                        feature = feature,
                        onClick = {
                            when (feature.type) {
                                FeatureType.INSTA_LIVE -> onNavigateToInsta()
                                FeatureType.INSTA_FEED -> onNavigateToFeed()
                                else -> Toast.makeText(context, "${feature.name} coming soon!", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun FeatureCard(feature: SocialFeature, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(feature.height)
            .border(BorderStroke(2.dp, Color.Black))
            .background(Color.White)
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // 1. IMAGE CONTENT WITH WHITE OVERLAYS
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clip(androidx.compose.ui.graphics.RectangleShape), // Clip images to box
                contentAlignment = Alignment.Center
            ) {
                // Layer A: The Images
                when (feature.type) {
                    FeatureType.TIKTOK_FEED -> {
                        Image(
                            painter = painterResource(id = R.drawable.card1), // Cat Image
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    FeatureType.INSTA_FEED -> {
                        Image(
                            painter = painterResource(id = R.drawable.card4), // Ghost Image
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    FeatureType.INSTA_LIVE -> {
                        Image(
                            painter = painterResource(id = R.drawable.card8), // Clock Image
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    FeatureType.FACETIME_CALL -> {
                        Column(Modifier.fillMaxSize()) {
                            // Top Image (Up)
                            Image(
                                painter = painterResource(id = R.drawable.card2), // Stick Figure Sitting
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            // Bottom Image (Down)
//                            Image(
//                                painter = painterResource(id = R.drawable.card3), // Stick Figures Couch
//                                contentDescription = null,
//                                contentScale = ContentScale.Crop,
//                                modifier = Modifier.weight(1f).fillMaxWidth()
//                            )
                        }
                    }
                }

                // Layer B: The UI Overlays (White)
                UiOverlay(feature.type)
            }

            // 2. FOOTER
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Image(
                    painter = painterResource(id = feature.iconRes),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(Color.Black),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = feature.name,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
        }
    }
}

// --- UI OVERLAYS (WHITE LINES/ICONS) ---

@Composable
fun UiOverlay(type: FeatureType) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // Changed stroke color to WHITE as requested
        val uiColor = Color.White
        val stroke = Stroke(width = 3f)

        // Helper to draw a heart path
        fun drawHeart(x: Float, y: Float, scale: Float) {
            val path = Path().apply {
                moveTo(x, y + 5 * scale)
                cubicTo(x - 5 * scale, y - 5 * scale, x - 10 * scale, y + 2 * scale, x, y + 10 * scale)
                cubicTo(x + 10 * scale, y + 2 * scale, x + 5 * scale, y - 5 * scale, x, y + 5 * scale)
            }
            drawPath(path, uiColor, style = stroke)
        }

        when (type) {
            FeatureType.INSTA_FEED -> {
                // Post Header
                drawCircle(uiColor, radius = 10f, center = Offset(20f, 20f), style = stroke) // Avatar
                drawLine(uiColor, Offset(40f, 20f), Offset(100f, 20f), strokeWidth = 3f) // Username

                // Actions Row (Floating above the image at bottom)
                val actionY = h - 40f
                drawHeart(15f, actionY - 5f, 1.2f) // Like
                drawCircle(uiColor, radius = 6f, center = Offset(50f, actionY), style = stroke) // Comment bubble

                // Caption lines
                val textY = actionY + 20f
                drawLine(uiColor, Offset(0f, textY), Offset(w * 0.8f, textY), strokeWidth = 2f)
            }

            FeatureType.INSTA_LIVE -> {
                // "LIVE" Badge
                drawRoundRect(
                    uiColor,
                    topLeft = Offset(w * 0.4f, 20f),
                    size = Size(40f, 18f),
                    cornerRadius = CornerRadius(4f),
                    style = stroke
                )

                // Comments scrolling up
                drawLine(uiColor, Offset(20f, h - 60f), Offset(w * 0.6f, h - 60f), strokeWidth = 2f)
                drawLine(uiColor, Offset(20f, h - 40f), Offset(w * 0.7f, h - 40f), strokeWidth = 2f)
                drawLine(uiColor, Offset(20f, h - 20f), Offset(w * 0.5f, h - 20f), strokeWidth = 2f)
            }

            FeatureType.TIKTOK_FEED -> {
                // Right Sidebar Icons
                val iconX = w - 25f
                val startY = h * 0.4f
                val gap = 35f

                drawCircle(uiColor, radius = 10f, center = Offset(iconX, startY), style = stroke) // Profile
                drawHeart(iconX, startY + gap - 5f, 1f) // Like
                drawCircle(uiColor, radius = 9f, center = Offset(iconX, startY + gap * 2), style = stroke) // Comment

                // Share arrow
                val sharePath = Path().apply {
                    moveTo(iconX - 5f, startY + gap * 3)
                    lineTo(iconX + 5f, startY + gap * 3)
                    lineTo(iconX + 5f, startY + gap * 3 - 5f)
                    lineTo(iconX + 12f, startY + gap * 3 + 2.5f) // Arrow tip
                    lineTo(iconX + 5f, startY + gap * 3 + 10f)
                }
                drawPath(sharePath, uiColor, style = stroke)

                // Bottom Text Overlay
                drawLine(uiColor, Offset(10f, h - 50f), Offset(w * 0.6f, h - 50f), strokeWidth = 3f) // Username
                drawLine(uiColor, Offset(10f, h - 35f), Offset(w * 0.8f, h - 35f), strokeWidth = 2f) // Caption

                // Spinning Disc
                drawCircle(uiColor, radius = 15f, center = Offset(w - 25f, h - 25f), style = stroke)
            }

            FeatureType.FACETIME_CALL -> {
                // Control Bar (floating pill)
                val pillW = w * 0.8f
                val pillH = 30f
                val pillX = (w - pillW) / 2
                val pillY = h - 50f

                drawRoundRect(
                    uiColor,
                    topLeft = Offset(pillX, pillY),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(15f),
                    style = stroke
                )

                // Buttons inside pill
                drawCircle(uiColor, radius = 6f, center = Offset(pillX + pillW * 0.3f, pillY + pillH/2), style = stroke)
                drawCircle(uiColor, radius = 8f, center = Offset(pillX + pillW * 0.5f, pillY + pillH/2), style = stroke) // End call
                drawCircle(uiColor, radius = 6f, center = Offset(pillX + pillW * 0.7f, pillY + pillH/2), style = stroke)
            }
        }
    }
}