package com.christopherlook.opencodemobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.christopherlook.opencodemobile.data.Api
import com.christopherlook.opencodemobile.data.Prefs
import com.christopherlook.opencodemobile.data.Session

@Composable
fun App() {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }

    var connected by remember { mutableStateOf(prefs.connected) }
    var session by remember { mutableStateOf<Session?>(null) }

    val api = remember(connected) { Api(prefs.baseUrl, prefs.password) }

    if (!connected) {
        ConnectScreen(
            prefs = prefs,
            onConnected = { connected = true },
        )
    } else {
        val current = session
        if (current == null) {
            SessionsScreen(
                api = api,
                onOpen = { session = it },
                onSettings = { connected = false },
            )
        } else {
            ChatScreen(
                api = api,
                session = current,
                onBack = { session = null },
            )
        }
    }
}
