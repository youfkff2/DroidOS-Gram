package com.droidosgram.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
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
import com.droidosgram.app.ui.components.LiquidGlassBox
import com.droidosgram.app.ui.components.RedCounterBadge
import com.droidosgram.app.ui.components.glassSurface
import com.droidosgram.app.ui.components.iosPressable
import com.droidosgram.app.ui.components.liquidGlassBlurSupported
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
import kotlin.math.roundToInt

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
    // Unselected items use the outline glyph, the selected one the filled glyph
    // (official ItemComponent swaps image/selectedImage on selection).
    Contacts("Contacts", Icons.Outlined.AccountCircle, Icons.Rounded.AccountCircle),
    Calls("Calls", Icons.Outlined.Call, Icons.Rounded.Call),
    Chats("Chats", Icons.Outlined.ChatBubbleOutline, Icons.Rounded.ChatBubble),
    Settings("Settings", Icons.Outlined.Settings, Icons.Rounded.Settings),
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
    val colors = IosTheme.colors

    val totalUnread = remember(chats) { chats.sumOf { it.unreadCount } }
    val navigationBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // Floating glass tab capsule (62dp) + search circle + 10dp vertical margins + gap.
    val contentBottomPadding = navigationBottom + 62.dp + 20.dp + 14.dp
    val holder = rememberSaveableStateHolder()
    // Index 0 is the signed-in user's own story; 1..n map onto repo.stories.
    var storyViewerIndex by remember { mutableStateOf<Int?>(null) }

    // Official TabBarController.updateSelectedIndex(animated:) shrinks the tab
    // left to (height - 3) / height and brings the new one in from that scale
    // while it fades in. Derive the same ratio from the window height.
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val tabTransitionScale = remember(configuration.screenHeightDp, density) {
        val heightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
        if (heightPx > 0f) (heightPx - with(density) { 3.dp.toPx() }) / heightPx else 0.997f
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Record everything behind the floating glass so the tab bar and its
        // search orb can blur it with RenderEffect on Android 12+.
        val backdropLayer = rememberGraphicsLayer()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    backdropLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(backdropLayer)
                },
        ) {
            AnimatedContent(
                targetState = selectedTab,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    // Port of the official tap transition: the tab left stays under
                    // the new one, which fades in over 0.10 s from the slight shrink.
                    (fadeIn(animationSpec = tween(durationMillis = 100)) +
                        scaleIn(
                            animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f),
                            initialScale = tabTransitionScale,
                        )) togetherWith
                        (fadeOut(animationSpec = tween(durationMillis = 100)) +
                            scaleOut(
                                animationSpec = tween(durationMillis = 120),
                                targetScale = tabTransitionScale,
                            ))
                },
                label = "homeTab",
            ) { tab ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(if (tab == selectedTab) 1f else 0f),
                ) {
                    holder.SaveableStateProvider(tab.name) {
                        when (tab) {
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
                }
            }
        }

        // Content scrolling beneath the floating tab bar fades into the canvas
        // instead of clashing with the capsule's text: a bottom scrim stands in
        // for the blur a real Liquid Glass surface would apply.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(contentBottomPadding + 18.dp)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Transparent,
                            0.30f to colors.background.copy(alpha = 0.86f),
                            0.46f to colors.background,
                            1f to colors.background,
                        ),
                    ),
                ),
        )

        HomeTabBar(
            selected = selectedTab,
            unread = totalUnread,
            onSelect = onSelectTab,
            onOpenSearch = onOpenSearch,
            backdrop = backdropLayer,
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
    backdrop: GraphicsLayer? = null,
) {
    val colors = IosTheme.colors
    val haptics = rememberIosHaptics()
    val tabs = HomeTab.entries
    val selectedIndex = tabs.indexOf(selected).coerceAtLeast(0)
    val barShape = RoundedCornerShape(31.dp)
    val pillShape = RoundedCornerShape(27.dp)
    val barElevation = if (colors.isDark) 10.dp else 9.dp

    // Liquid lens state, ported from Telegram-iOS TabBarComponent:
    //  - the lens rests under the selected item and glides there on the
    //    official `.spring(duration: 0.4)`;
    //  - pressing and sliding along the bar lifts the lens (content scale 1.15)
    //    and moves it with the finger (TabSelectionRecognizer); release selects
    //    the item under the finger, like the official overrideSelectedItemId.
    val lensPosition = remember { Animatable(selectedIndex.toFloat()) }
    val lensSpring = remember { spring<Float>(dampingRatio = 0.76f, stiffness = 380f) }
    var itemsWidthPx by remember { mutableIntStateOf(0) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var dragTarget by remember { mutableIntStateOf(selectedIndex) }
    var dragReleaseStart by remember { mutableStateOf<Float?>(null) }
    val dragging = dragFraction != null
    val activeIndex = (if (dragging) dragTarget else selectedIndex).coerceIn(tabs.indices)
    val activeTab = tabs[activeIndex]
    val lensFraction = dragFraction ?: lensPosition.value

    val selectedIndexState = rememberUpdatedState(selectedIndex)
    val onSelectState = rememberUpdatedState(onSelect)

    LaunchedEffect(selectedIndex, dragging) {
        if (!dragging) {
            val releaseStart = dragReleaseStart
            dragReleaseStart = null
            if (releaseStart != null) {
                lensPosition.snapTo(releaseStart)
            }
            lensPosition.animateTo(selectedIndex.toFloat(), lensSpring)
        }
    }

    LaunchedEffect(selectedIndex) {
        if (!dragging) dragTarget = selectedIndex
    }

    val lensLift by animateFloatAsState(
        targetValue = if (dragging) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 520f),
        label = "tabLensLift",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .height(62.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Frosted capsule holding the app tabs. The selected tab sits on a
        // raised liquid-glass lens that slides between items.
        val blurActive = liquidGlassBlurSupported(backdrop)
        val capsuleTint = when {
            blurActive && colors.isDark -> Color(0xFF1C1C1E).copy(alpha = 0.56f)
            blurActive -> Color.White.copy(alpha = 0.62f)
            else -> colors.glassStrong
        }
        LiquidGlassBox(
            shape = barShape,
            backdrop = backdrop,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            elevation = barElevation,
            tint = capsuleTint,
            borderTop = colors.glassBorder,
            borderBottom = colors.glassBorderSoft,
            blurRadius = 22.dp,
            glare = 0.7f,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
                    .onSizeChanged { itemsWidthPx = it.width }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                if (itemsWidthPx > 0) {
                                    dragReleaseStart = null
                                    dragFraction = tabLensFractionFor(offset.x, itemsWidthPx, tabs.size)
                                    dragTarget = tabIndexFor(offset.x, itemsWidthPx, tabs.size)
                                }
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                if (itemsWidthPx > 0) {
                                    val x = change.position.x
                                    dragFraction = tabLensFractionFor(x, itemsWidthPx, tabs.size)
                                    val target = tabIndexFor(x, itemsWidthPx, tabs.size)
                                    if (target != dragTarget) {
                                        dragTarget = target
                                        haptics.perform(HapticStyle.Selection)
                                    }
                                }
                            },
                            onDragEnd = {
                                val target = dragTarget
                                val releasedAt = dragFraction
                                if (releasedAt != null) {
                                    dragReleaseStart = releasedAt
                                    dragFraction = null
                                    if (target != selectedIndexState.value) {
                                        haptics.perform(HapticStyle.Selection)
                                        onSelectState.value(tabs[target])
                                    }
                                }
                            },
                            onDragCancel = {
                                val releasedAt = dragFraction
                                if (releasedAt != null) {
                                    dragReleaseStart = releasedAt
                                    dragFraction = null
                                }
                            },
                        )
                    },
            ) {
                val itemWidth = maxWidth / tabs.size

                // Liquid lens: a raised glass pill placed under the active item
                // (inset 4 pt from the capsule, matching TabBarComponent).
                Box(
                    modifier = Modifier
                        .offset(x = itemWidth * lensFraction)
                        .width(itemWidth)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = lensLift
                            scaleY = lensLift
                        }
                        .shadow(
                            elevation = if (dragging) 7.dp else 3.dp,
                            shape = pillShape,
                            clip = false,
                            ambientColor = colors.glassShadow,
                            spotColor = colors.glassShadow,
                        )
                        .glassSurface(
                            shape = pillShape,
                            tint = if (colors.isDark) {
                                colors.accent.copy(alpha = 0.24f)
                            } else {
                                Color(0xFFDCE9FA).copy(alpha = 0.94f)
                            },
                            borderTop = if (colors.isDark) {
                                Color.White.copy(alpha = 0.34f)
                            } else {
                                Color.White
                            },
                            borderBottom = if (colors.isDark) {
                                Color.White.copy(alpha = 0.08f)
                            } else {
                                Color(0xFF9DB9DC).copy(alpha = 0.65f)
                            },
                            glare = 1.15f,
                        ),
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    tabs.forEach { tab ->
                        val isActive = tab == activeTab
                        TabBarItem(
                            tab = tab,
                            active = isActive,
                            lifted = dragging && isActive,
                            unread = if (tab == HomeTab.Chats) unread else 0,
                            onClick = {
                                if (tab != selected) {
                                    haptics.perform(HapticStyle.Selection)
                                    onSelect(tab)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        // Separate circular frosted search button, like the official iOS tab bar.
        LiquidGlassBox(
            shape = CircleShape,
            backdrop = backdrop,
            modifier = Modifier.size(62.dp),
            elevation = barElevation,
            tint = capsuleTint,
            borderTop = colors.glassBorder,
            borderBottom = colors.glassBorderSoft,
            blurRadius = 22.dp,
            glare = 0.7f,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .iosPressable(
                        haptic = HapticStyle.Light,
                        pressScale = 0.92f,
                        highlightColor = colors.fillStrong.copy(alpha = 0.30f),
                        onClick = onOpenSearch,
                    ),
                contentAlignment = Alignment.Center,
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
}

@Composable
private fun TabBarItem(
    tab: HomeTab,
    active: Boolean,
    lifted: Boolean,
    unread: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    val tint by animateColorAsState(
        targetValue = if (active) colors.accent else colors.label.copy(alpha = 0.82f),
        animationSpec = tween(durationMillis = 180),
        label = "tabTint",
    )
    // The official bar draws 10 pt medium titles, semibold when selected.
    val titleWeight by animateFloatAsState(
        targetValue = if (active) 600f else 500f,
        animationSpec = tween(durationMillis = 180),
        label = "tabWeight",
    )
    // Selection pop: ItemComponent.playSelectionAnimation() plays the tab's
    // icon animation once when it becomes selected; here the glyph squashes in
    // and springs back.
    val pop = remember { Animatable(1f) }
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(active) {
        if (!appeared) {
            appeared = true
        } else if (active) {
            pop.snapTo(0.82f)
            pop.animateTo(1.12f, tween(durationMillis = 110, easing = FastOutSlowInEasing))
            pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 520f))
        } else {
            pop.animateTo(1f, tween(durationMillis = 120))
        }
    }
    // The lifted selection content scales 1.15 while the lens is dragged.
    val contentScale by animateFloatAsState(
        targetValue = if (lifted) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 520f),
        label = "tabLift",
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(27.dp))
            .iosPressable(
                haptic = HapticStyle.None,
                pressScale = 0.95f,
                highlightColor = Color.Transparent,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.graphicsLayer {
                scaleX = contentScale
                scaleY = contentScale
            },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier.graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                },
            ) {
                Icon(
                    imageVector = if (active) tab.selectedIcon else tab.icon,
                    contentDescription = tab.label,
                    tint = tint,
                    modifier = Modifier.size(24.dp),
                )
                if (unread > 0) {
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
                color = tint,
                fontSize = 10.5.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight(titleWeight.roundToInt()),
            )
        }
    }
}

/** Lens centre in item-index units while the finger drags along the bar. */
private fun tabLensFractionFor(x: Float, widthPx: Int, count: Int): Float {
    if (widthPx <= 0 || count <= 1) return 0f
    val itemWidth = widthPx.toFloat() / count
    return (x / itemWidth - 0.5f).coerceIn(0f, (count - 1).toFloat())
}

/** Item under the finger along the bar's axis. */
private fun tabIndexFor(x: Float, widthPx: Int, count: Int): Int {
    if (widthPx <= 0 || count <= 0) return 0
    val itemWidth = widthPx.toFloat() / count
    return (x / itemWidth).toInt().coerceIn(0, count - 1)
}
