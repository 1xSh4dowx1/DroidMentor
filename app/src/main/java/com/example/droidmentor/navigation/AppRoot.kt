package com.example.droidmentor.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.droidmentor.container.appContainer

/** Works out where the app should open (see [resolveStartRoute]) and then shows the navigation. */
@Composable
fun AppRoot() {
    val container = LocalContext.current.appContainer
    var startRoute by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (startRoute == null) {
            startRoute = resolveStartRoute(container.lastChatStore, container.conversationRepository)
        }
    }

    startRoute?.let { AppNavHost(startDestination = it) }
}
