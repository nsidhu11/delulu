package com.example.instagram

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Updated Data Model: Uses Resource ID (Int) for logos instead of Vector Icons
data class SocialApp(
    val name: String,
    val iconRes: Int,
    val isWorking: Boolean
)

@Composable
fun HomeScreen(onNavigateToInsta: () -> Unit,
               onNavigateToFeed: () -> Unit) {
    val context = LocalContext.current

    // Feature List with Custom Logos
    val features = listOf(
        SocialApp("Instagram Live", R.drawable.ig_logo, true),
        SocialApp("Instagram Feed", R.drawable.ig_logo, true),
        SocialApp("FaceTime Call", R.drawable.facetime_logo, false),
        SocialApp("WhatsApp Chat", R.drawable.whatsapp_logo, false),
        SocialApp("TikTok Live", R.drawable.tiktok_logo, false)
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Background Image
        Image(
            painter = painterResource(id = R.drawable.bg_image),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Dark Overlay
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)))

        // Menu Content
        Column(modifier = Modifier.fillMaxSize().padding(top = 80.dp, start = 20.dp, end = 20.dp)) {
            Text(
                text = "Delulu",
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                items(features) { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.9f))
                            .clickable {
                                if (app.name == "Instagram Live") {
                                    onNavigateToInsta()
                                }else if (app.name == "Instagram Feed") {
                                    onNavigateToFeed()
                                }
                                else {
                                    Toast.makeText(context, "${app.name} coming soon!", Toast.LENGTH_SHORT).show()
                                }
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Custom App Logo (Circular)
                        Image(
                            painter = painterResource(id = app.iconRes),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                        )

                        Spacer(modifier = Modifier.width(16.dp))

                        // Text
                        Column {
                            Text(
                                text = app.name,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                            if (!app.isWorking) {
                                Text(
                                    text = "Coming Soon",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }
                        }

                        // Arrow removed as requested
                    }
                }
            }
        }
    }
}