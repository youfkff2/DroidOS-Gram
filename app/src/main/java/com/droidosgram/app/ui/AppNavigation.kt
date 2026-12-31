package com.droidosgram.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidosgram.app.AppViewModel
import com.droidosgram.app.BuildConfig
import com.droidosgram.app.SessionMode
import com.droidosgram.app.core.data.AuthState
import com.droidosgram.app.core.data.RepositoryMode
import com.droidosgram.app.core.data.TelegramRepository
import com.droidosgram.app.demo.DemoSupport
import com.droidosgram.app.ui.auth.AuthScreen
import com.droidosgram.app.ui.calls.CallsScreen
import com.droidosgram.app.core.model.Story
import com.droidosgram.app.ui.chat.ConversationScreen
import com.droidosgram.app.ui.chats.ChatsScreen
import com.droidosgram.app.ui.chats.StoryViewer
import com.droidosgram.app.ui.profile.ProfileScreen
import androidx.compose.ui.draw.shadow
import com.droidosgram.app.ui.components.BannerHost
import com.droidosgram.app.ui.components.GlassCircleButton
import com.droidosgram.app.ui.components.HapticStyle
import com.droidosgram.app.ui.components.IosSpinner
import com.droidosgram.app.ui.components.RedCounterBadge
import com.droidosgram.app.ui.components.iosPressable
import com.droidosgram.app.ui.components.rememberIosHaptics
import com.droidosgram.app.ui.components.tgGlass
import com.droidosgram.app.ui.contacts.ContactsScreen
import com.droidosgram.app.ui.onboarding.AppMark
import com.droidosgram.app.ui.onboarding.WelcomeScreen
import com.droidosgram.app.ui.search.SearchScreen
import com.droidosgram.app.ui.settings.EditProfileScreen
import com.droidosgram.app.ui.settings.SettingsScreen
import com.droidosgram.app.ui.theme.IosTheme
import com.droidosgram.app.ui.components.AmbientBackground
import kotlinx.coroutines.launch

private const val ROUTE_HOME = "home"
private const val ROUTE_SEARCH = "search"
private const val ROUTE_EDIT_PROFILE = "edit_profile"
private const val ROUTE_CONVERSATION_PREFIX = "conversation:"
private const val ROUTE_PROFILE_PREFIX = "profile:"

enum class HomeTab(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
) {
    // Order matches the iPhone Telegram tab bar: Contacts, Calls, Chats, Settings.
    Contacts("Contacts", Icons.Rounded.AccountCircle, Icons.Rounded.AccountCircle),
    Calls("Calls", Icons.Rounded.Call, Icons.Rounded.Call),
    Chats("Chats", Icons.Rounded.ChatBubble, Icons.Rounded.ChatBubble),
    Settings("Settings", Icons.Rounded.Settings, Icons.Rounded.Settings),
}

@Composable
fun DroidOsGramApp(viewModel: AppViewModel) {
    val colors = IosTheme.colors
    val session by viewModel.session.collectAsState()
    val repository by viewModel.repository.collectAsState()
    val banner by viewModel.banner.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        when (session) {
            SessionMode.Boot -> BootScreen()

            SessionMode.Onboarding, SessionMode.MissingConfig -> {
                WelcomeScreen(
                    missingConfig = session == SessionMode.MissingConfig,
                    demoAvailable = DemoSupport.available,
                    debugBuild = BuildConfig.DEBUG,
                    onSignIn = viewModel::signInWithTelegram,
                    onTryDemo = viewModel::enterDemoMode,
                    onDismissMissingConfig = viewModel::cancelMissingConfig,
                    onSaveCredentials = { id, hash -> viewModel.saveCredentialsAndSignIn(id, hash) },
                    onShowBanner = { message, isError -> viewModel.showBanner(message, isError) },
                )
            }

            SessionMode.Demo, SessionMode.Real -> {
                val repo = repository
                if (repo == null) {
                    BootScreen()
                } else if (repo.mode == RepositoryMode.Demo) {
                    AppNavigation(repo = repo, viewModel = viewModel)
                } else {
                    val authState by repo.authState.collectAsState()
                    if (authState is AuthState.Ready) {
                        AppNavigation(repo = repo, viewModel = viewModel)
                    } else {
                        AuthScreen(
                            authState = authState,
                            onBack = viewModel::leaveSession,
                            onRetry = viewModel::retryRealSession,
                            onSubmitPhone = viewModel::submitPhoneNumber,
                            onSubmitCode = viewModel::submitCode,
                            onSubmitPassword = viewModel::submitPassword,
                        )
                    }
                }
            }
        }

        BannerHost(
            banner = banner,
            onDismiss = viewModel::dismissBanner,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 6.dp),
        )
    }
}

@Composable
private fun BootScreen() {
    val colors = IosTheme.colors
    AmbientBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AppMark(size = 88.dp)
            Spacer(Modifier.height(26.dp))
            IosSpinner(size = 24.dp, color = colors.accent)
        }
    }
}

@Composable
private fun AppNavigation(
    repo: TelegramRepository,
    viewModel: AppViewModel,
) {
    val colors = IosTheme.colors
    val scope = rememberCoroutineScope()
    val stack = rememberSaveable(
        saver = listSaver(
            save = { it.toList() },
            restore = { it.toMutableStateList() },
        ),
    ) { mutableStateListOf(ROUTE_HOME) }
    var forward by remember { mutableStateOf(true) }
    var homeTab by rememberSaveable { mutableStateOf(HomeTab.Chats) }
    val currentRoute = stack.lastOrNull() ?: ROUTE_HOME

    val showBanner: (String, Boolean) -> Unit = { message, isError ->
        viewModel.showBanner(message, isError)
    }

    fun push(route: String) {
        if (stack.lastOrNull() == route) return
        forward = true
        stack.add(route)
    }

    fun pop() {
        if (stack.size > 1) {
            forward = false
            stack.removeAt(stack.lastIndex)
        }
    }

    fun openChat(chatId: String) {
        push(ROUTE_CONVERSATION_PREFIX + chatId)
    }

    fun openProfile(chatId: String?) {
        push(ROUTE_PROFILE_PREFIX + (chatId ?: "me"))
    }

    fun openContactChat(contactChatId: String) {
        scope.launch {
            val chatId = runCatching { repo.createPrivateChat(contactChatId) }.getOrNull()
            if (chatId != null) {
                push(ROUTE_CONVERSATION_PREFIX + chatId)
            } else {
                viewModel.showBanner("Couldn't open this chat", isError = true)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        AnimatedContent(
            targetState = currentRoute,
            transitionSpec = {
                if (forward) {
                    (slideInHorizontally(tween(300)) { it / 4 } + fadeIn(tween(220))) togetherWith
                        (fadeOut(tween(140)))
                } else {
                    (fadeIn(tween(240))) togetherWith
                        (slideOutHorizontally(tween(260)) { it / 4 } + fadeOut(tween(160)))
                }
            },
            label = "route",
        ) { route ->
            when {
                route == ROUTE_HOME -> HomeShell(
                    repo = repo,
                    viewModel = viewModel,
                    selectedTab = homeTab,
                    onSelectTab = { homeTab = it },
                    onOpenChat = ::openChat,
                    onOpenContactChat = ::openContactChat,
                    onOpenSearch = { push(ROUTE_SEARCH) },
                    onOpenEditProfile = { push(ROUTE_EDIT_PROFILE) },
                    onOpenProfile = { openProfile(null) },
                )

                route == ROUTE_SEARCH -> {
                    val chats by repo.chats.collectAsState()
                    val contacts by repo.contacts.collectAsState()
                    SearchScreen(
                        repo = repo,
                        chats = chats,
                        contacts = contacts,
                        onBack = ::pop,
                        onOpenChat = ::openChat,
                        onOpenContactChat = ::openContactChat,
                    )
                }

                route == ROUTE_EDIT_PROFILE -> {
                    val user by repo.currentUser.collectAsState()
                    EditProfileScreen(
                        user = user,
                        repo = repo,
                        onBack = ::pop,
                        onShowBanner = showBanner,
                    )
                }

                route.startsWith(ROUTE_PROFILE_PREFIX) -> {
                    val target = route.removePrefix(ROUTE_PROFILE_PREFIX)
                    ProfileScreen(
                        repo = repo,
                        chatId = target.takeIf { it.isNotEmpty() && it != "me" },
                        onBack = ::pop,
                        onOpenEditProfile = { push(ROUTE_EDIT_PROFILE) },
                        onOpenSearch = { push(ROUTE_SEARCH) },
                        onOpenChat = ::openChat,
                        onShowBanner = showBanner,
                    )
                }

                route.startsWith(ROUTE_CONVERSATION_PREFIX) -> {
                    val chatId = route.removePrefix(ROUTE_CONVERSATION_PREFIX)
                    ConversationScreen(
                        repo = repo,
                        chatId = chatId,
                        onBack = ::pop,
                        onOpenProfile = { openProfile(it) },
                        onShowBanner = showBanner,
                    )
                }

                else -> {
                    forward = false
                    stack.clear()
                    stack.add(ROUTE_HOME)
                }
            }
        }
    }
}

@Composable
private fun HomeShell(
    repo: TelegramRepository,
    viewModel: AppViewModel,
    selectedTab: HomeTab,
    onSelectTab: (HomeTab) -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenContactChat: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    val chats by repo.chats.collectAsState()
    val contacts by repo.contacts.collectAsState()
    val calls by repo.calls.collectAsState()
    val stories by repo.stories.collectAsState()
    val connection by repo.connection.collectAsState()
    val user by repo.currentUser.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsState()
    val demoMode = repo.mode == RepositoryMode.Demo

    val totalUnread = remember(chats) { chats.sumOf { it.unreadCount } }
    val navigationBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // Floating glass tab capsule (62dp) + search circle + 10dp vertical margins + gap.
    val contentBottomPadding = navigationBottom + 62.dp + 20.dp + 14.dp
    val holder = rememberSaveableStateHolder()
    // Index 0 is the signed-in user's own story; 1..n map onto repo.stories.
    var storyViewerIndex by remember { mutableStateOf<Int?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        holder.SaveableStateProvider(selectedTab.name) {
            when (selectedTab) {
                HomeTab.Chats -> ChatsScreen(
                    repo = repo,
                    chats = chats,
                    connection = connection,
                    bottomPadding = contentBottomPadding,
                    onOpenChat = onOpenChat,
                    onOpenSearch = onOpenSearch,
                    onNewChat = onOpenSearch,
                    onOpenStories = { index ->
                        if (index == 0) {
                            if (demoMode) {
                                storyViewerIndex = 0
                            } else {
                                viewModel.showBanner("Posting stories isn't available in this alpha build", false)
                            }
                        } else if (demoMode) {
                            storyViewerIndex = index
                        } else {
                            viewModel.showBanner("Story viewing isn't available in this alpha build", false)
                        }
                    },
                    onShowBanner = { message, isError -> viewModel.showBanner(message, isError) },
                )

                HomeTab.Contacts -> ContactsScreen(
                    contacts = contacts,
                    bottomPadding = contentBottomPadding,
                    onOpenChat = onOpenContactChat,
                )

                HomeTab.Calls -> CallsScreen(
                    calls = calls,
                    demoMode = demoMode,
                    bottomPadding = contentBottomPadding,
                    onOpenChat = onOpenChat,
                    onShowBanner = { message, isError -> viewModel.showBanner(message, isError) },
                )

                HomeTab.Settings -> SettingsScreen(
                    user = user,
                    themeMode = themeMode,
                    hapticsEnabled = hapticsEnabled,
                    demoMode = demoMode,
                    bottomPadding = contentBottomPadding,
                    onOpenProfile = onOpenProfile,
                    onThemeChange = viewModel::setThemeMode,
                    onHapticsChange = viewModel::setHapticsEnabled,
                    onSignOut = {
                        if (demoMode) viewModel.leaveDemo() else viewModel.signOut()
                    },
                    onResetDemo = viewModel::resetDemoData,
                )
            }
        }

        HomeTabBar(
            selected = selectedTab,
            unread = totalUnread,
            onSelect = onSelectTab,
            onOpenSearch = onOpenSearch,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding(),
        )

        // Full-screen story viewer sits above the tab bar while open.
        val viewerIndex = storyViewerIndex
        if (demoMode && viewerIndex != null) {
            val viewerStories = remember(user, stories) {
                val own = Story(
                    id = "me",
                    title = user?.firstName?.takeIf { it.isNotBlank() } ?: "My Story",
                    colorIndex = user?.colorIndex ?: 0,
                    hasUnread = false,
                    caption = "A calm morning in the city before the design review \u2615",
                    emoji = "\uD83C\uDF05",
                    minutesAgo = 0,
                )
                listOf(own) + stories
            }
            if (viewerStories.isNotEmpty()) {
                StoryViewer(
                    stories = viewerStories,
                    initialIndex = viewerIndex,
                    onClose = { storyViewerIndex = null },
                    onReply = {
                        viewModel.showBanner("Replying to stories isn't available in this alpha build", false)
                    },
                )
            }
        }
    }
}

@Composable
internal fun HomeTabBar(
    selected: HomeTab,
    unread: Int,
    onSelect: (HomeTab) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    val haptics = rememberIosHaptics()
    val barShape = RoundedCornerShape(31.dp)
    val pillShape = RoundedCornerShape(27.dp)
    val barElevation = if (colors.isDark) 10.dp else 9.dp
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .height(62.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Frosted capsule holding the app tabs. The active tab gets a soft inset pill.
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .tgGlass(shape = barShape, strong = false, elevation = barElevation)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HomeTab.entries.forEach { tab ->
                val isSelected = tab == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(pillShape)
                        .then(
                            if (isSelected) {
                                Modifier.background(
                                    color = if (colors.isDark) {
                                        colors.accent.copy(alpha = 0.22f)
                                    } else {
                                        // Soft blue-grey glass pill behind the active tab.
                                        Color(0xFFE3ECF7)
                                    },
                                    shape = pillShape,
                                )
                            } else {
                                Modifier
                            },
                        )
                        .iosPressable(
                            haptic = HapticStyle.None,
                            pressScale = 0.95f,
                            highlightColor = colors.fillStrong.copy(alpha = 0.25f),
                            onClick = {
                                if (!isSelected) {
                                    haptics.perform(HapticStyle.Selection)
                                    onSelect(tab)
                                }
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.icon,
                                contentDescription = tab.label,
                                tint = if (isSelected) colors.accent else colors.label.copy(alpha = 0.82f),
                                modifier = Modifier.size(24.dp),
                            )
                            if (tab == HomeTab.Chats && unread > 0) {
                                RedCounterBadge(
                                    count = unread,
                                    ringColor = colors.background,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 12.dp, y = (-6).dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            color = if (isSelected) colors.accent else colors.label.copy(alpha = 0.82f),
                            fontSize = 10.5.sp,
                            lineHeight = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        // Separate circular frosted search button, like the official iOS tab bar.
        GlassCircleButton(
            onClick = onOpenSearch,
            size = 62.dp,
            strong = true,
            elevation = barElevation,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = colors.label,
                modifier = Modifier.size(25.dp),
            )
        }
    }
}
