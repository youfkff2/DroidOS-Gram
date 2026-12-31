package com.droidosgram.app.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.droidosgram.app.core.AuthState
import com.droidosgram.app.core.TdEngine
import com.droidosgram.app.ui.auth.AuthScreen
import com.droidosgram.app.ui.chats.ConversationScreen
import com.droidosgram.app.ui.chats.MediaViewer
import com.droidosgram.app.ui.home.HomeScreen
import com.droidosgram.app.ui.profile.ProfileScreen
import com.droidosgram.app.ui.search.SearchScreen
import com.droidosgram.app.ui.theme.AppPrefs
import com.droidosgram.app.ui.theme.DroidTheme
import com.droidosgram.app.ui.theme.TextStyles
import com.droidosgram.app.ui.theme.iosBackground
import kotlinx.coroutines.flow.StateFlow

private sealed interface Route {
    data object Home : Route
    data class Conversation(val chatId: Long) : Route
    data class Profile(val chatId: Long) : Route
    data object Search : Route
    data class Media(val path: String) : Route
}

@Composable
fun Root(engine: TdEngine, prefs: AppPrefs) {
    val themeMode by prefs.themeMode.collectAsState()
    DroidTheme(themeMode = themeMode) {
        SystemBarsEffect()
        val auth by engine.auth.collectAsState()
        when (auth) {
            is AuthState.Ready -> SignedInApp(engine = engine, prefs = prefs)
            else -> AuthScreen(engine = engine, state = auth)
        }
    }
}

@Composable
private fun SystemBarsEffect() {
    val view = LocalView.current
    val colors = com.droidosgram.app.ui.theme.DroidTheme.colors
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !colors.isDark
            controller.isAppearanceLightNavigationBars = !colors.isDark
        }
    }
}

@Composable
private fun SignedInApp(engine: TdEngine, prefs: AppPrefs) {
    val me by engine.me.collectAsState()
    val chats by engine.chats.collectAsState()
    val contacts by engine.contacts.collectAsState()
    val loadingChats by engine.loadingChats.collectAsState()
    val connection by engine.connection.collectAsState()

    val stack = remember { mutableStateListOf<Route>(Route.Home) }
    val current = stack.lastOrNull() ?: Route.Home

    fun push(route: Route) {
        stack.add(route)
    }

    fun pop(): Boolean {
        if (stack.size <= 1) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    BackHandler(enabled = stack.size > 1) {
        pop()
    }

    Box(modifier = Modifier.fillMaxSize().iosBackground()) {
        when (current) {
            Route.Home -> HomeScreen(
                engine = engine,
                me = me,
                chats = chats,
                contacts = contacts,
                loadingChats = loadingChats,
                connection = connection,
                prefs = prefs,
                onOpenChat = { chatId -> push(Route.Conversation(chatId)) },
                onOpenSearch = { push(Route.Search) },
            )

            is Route.Conversation -> {
                DisposableEffect(current.chatId) {
                    onDispose { engine.closeConversation() }
                }
                ConversationScreen(
                    chatId = current.chatId,
                    engine = engine,
                    onBack = { pop() },
                    onOpenProfile = { chatId -> push(Route.Profile(chatId)) },
                    onOpenMedia = { path -> push(Route.Media(path)) },
                )
            }

            is Route.Profile -> ProfileScreen(
                chatId = current.chatId,
                engine = engine,
                onBack = { pop() },
                onOpenChat = { chatId ->
                    val previous = stack.getOrNull(stack.lastIndex - 1)
                    if (previous == Route.Conversation(chatId)) {
                        pop()
                    } else {
                        stack.removeAt(stack.lastIndex)
                        stack.add(Route.Conversation(chatId))
                    }
                },
            )

            Route.Search -> SearchScreen(
                engine = engine,
                chats = chats,
                contacts = contacts,
                onBack = { pop() },
                onOpenChat = { chatId -> push(Route.Conversation(chatId)) },
            )

            is Route.Media -> MediaViewer(
                path = current.path,
                onClose = { pop() },
            )
        }
    }
}
