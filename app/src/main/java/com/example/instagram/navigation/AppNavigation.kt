package com.example.instagram.navigation

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.instagram.features.live.InstagramSetupDialog
import com.example.instagram.features.live.FakeGramLiveScreen
import com.example.instagram.HomeScreen

enum class Screen { Home, Setup, Live, Feed }

@Composable
fun AppNavigation() {
    var currentScreen by remember { mutableStateOf(Screen.Home) }
    var myUsername by remember { mutableStateOf("user") }
    var myProfileUri by remember { mutableStateOf<Uri?>(null) }

    when (currentScreen) {
        Screen.Home -> {
            HomeScreen(
                onNavigateToInsta = { currentScreen = Screen.Setup },
                onNavigateToFeed = { currentScreen = Screen.Feed })
        }
        Screen.Setup -> {
            Box(modifier = Modifier.fillMaxSize()) {
                HomeScreen(onNavigateToInsta = {}, onNavigateToFeed = {}) // Background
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
        Screen.Feed -> {
            // We import this from the new package we just created
            com.example.instagram.features.feed.InstagramFeedScreen(
                onBack = { currentScreen = Screen.Home }
            )
        }
    }
}