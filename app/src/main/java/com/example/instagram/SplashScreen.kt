package com.example.instagram

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onAnimationFinished: () -> Unit) {
    val fullText = "delulu is solulu"
    var displayedText by remember { mutableStateOf("") }

    // Logic to "write" the text letter by letter
    LaunchedEffect(Unit) {
        delay(500) // Initial wait
        fullText.forEach { char ->
            displayedText += char
            delay(100) // Typing speed
        }
        delay(1000) // Wait before closing
        onAnimationFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // --- YOUR APP ICON ---
            Image(
                painter = painterResource(id = R.drawable.app_icon_nobg), // Ensure this ID exists
                contentDescription = "App Icon",
                modifier = Modifier.size(100.dp) // Adjust size as needed
            )

            Spacer(modifier = Modifier.height(24.dp))

            // --- ANIMATED TEXT ---
            Text(
                text = displayedText,
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Cursive
            )
        }
    }
}