package com.droidosgram.app.ui.contacts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidosgram.app.core.model.Contact
import com.droidosgram.app.ui.components.ActionSheet
import com.droidosgram.app.ui.components.Avatar
import com.droidosgram.app.ui.components.EmptyState
import com.droidosgram.app.ui.components.GlassCircleButton
import com.droidosgram.app.ui.components.GlassPillButton
import com.droidosgram.app.ui.components.GlassSearchPill
import com.droidosgram.app.ui.components.HairlineDivider
import com.droidosgram.app.ui.components.HapticStyle
import com.droidosgram.app.ui.components.IosTextField
import com.droidosgram.app.ui.components.SheetAction
import com.droidosgram.app.ui.components.TelegramTopBar
import com.droidosgram.app.ui.components.iosPressable
import com.droidosgram.app.ui.components.rememberIosHaptics
import com.droidosgram.app.ui.components.tgGlass
import com.droidosgram.app.ui.theme.IosTheme
import kotlinx.coroutines.launch

private sealed interface ContactEntry {
    data class Header(val letter: String) : ContactEntry
    data class Row(val contact: Contact) : ContactEntry
}

private fun initialOf(contact: Contact): String {
    val raw = contact.firstName.firstOrNull()?.uppercaseChar() ?: '#'
    return if (raw in 'A'..'Z') raw.toString() else "#"
}

@Composable
fun ContactsScreen(
    contacts: List<Contact>,
    bottomPadding: Dp,
    onOpenChat: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IosTheme.colors
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val haptics = rememberIosHaptics()
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var sortDescending by rememberSaveable { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var activeLetter by remember { mutableStateOf<String?>(null) }

    val filtered = remember(contacts, query, sortDescending) {
        val q = query.trim().lowercase()
        val base = contacts.filter { contact ->
            q.isEmpty() ||
                contact.fullName.lowercase().contains(q) ||
                contact.username?.lowercase()?.contains(q) == true ||
                contact.phone?.contains(q) == true
        }
        if (sortDescending) {
            base.sortedWith(
                compareByDescending<Contact> { initialOf(it) }
                    .thenByDescending { it.firstName.lowercase() },
            )
        } else {
            base.sortedWith(
                compareBy<Contact> { initialOf(it) }
                    .thenBy { it.firstName.lowercase() },
            )
        }
    }

    val entries = remember(filtered) {
        buildList<ContactEntry> {
            var lastLetter: String? = null
            filtered.forEach { contact ->
                val letter = initialOf(contact)
                if (letter != lastLetter) {
                    add(ContactEntry.Header(letter))
                    lastLetter = letter
                }
                add(ContactEntry.Row(contact))
            }
        }
    }

    val availableLetters = remember(entries) {
        entries.filterIsInstance<ContactEntry.Header>().map { it.letter }.toSet()
    }
    val railLetters = remember { (('A'..'Z').map { it.toString() } + "#") }
    val targetForLetter = remember(entries, sortDescending) {
        val map = mutableMapOf<String, Int>()
        railLetters.forEach { letter ->
            fun rowInitial(index: Int): String {
                val row = entries[index] as? ContactEntry.Row ?: return ""
                return initialOf(row.contact)
            }
            val exact = entries.indexOfFirst { entry ->
                entry is ContactEntry.Row && initialOf(entry.contact) == letter
            }
            val rowIndex = if (exact >= 0) {
                exact
            } else {
                entries.indexOfFirst { entry ->
                    if (entry !is ContactEntry.Row) return@indexOfFirst false
                    val initial = initialOf(entry.contact)
                    if (sortDescending) initial <= letter else initial >= letter
                }
            }
            if (rowIndex >= 0) {
                val headerIndex = entries.subList(0, rowIndex).indexOfLast { it is ContactEntry.Header }
                map[letter] = (if (headerIndex >= 0) headerIndex else rowIndex).coerceAtLeast(0)
            }
        }
        map
    }

    fun jumpTo(letter: String) {
        val target = targetForLetter[letter] ?: return
        if (activeLetter != letter) {
            activeLetter = letter
            haptics.perform(HapticStyle.Selection)
        }
        scope.launch { listState.scrollToItem(target) }
    }

    LaunchedEffect(searching) {
        if (searching) {
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
        } else {
            query = ""
            keyboard?.hide()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        TelegramTopBar(
            left = {
                GlassPillButton(
                    text = "Sort",
                    onClick = { showSortSheet = true },
                    height = 40.dp,
                    horizontalPadding = 15.dp,
                    fontSize = 15.sp,
                )
            },
            right = {
                GlassCircleButton(
                    onClick = {
                        searching = !searching
                        if (searching) query = ""
                    },
                    size = 40.dp,
                ) {
                    Icon(
                        imageVector = if (searching) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = if (searching) "Close search" else "Search contacts",
                        tint = colors.label,
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
        ) {
            Text(
                text = "Contacts",
                color = colors.label,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        // Full-width frosted search pill, matching the official Contacts header.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            if (searching) {
                IosTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Search",
                    leadingIcon = Icons.Rounded.Search,
                    imeAction = ImeAction.Search,
                    minHeight = 42.dp,
                    shape = RoundedCornerShape(percent = 50),
                    glassTint = colors.glass.copy(alpha = colors.glass.alpha * 0.9f),
                    trailing = if (query.isNotEmpty()) {
                        {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .iosPressable(
                                        haptic = HapticStyle.Light,
                                        pressScale = 0.88f,
                                        onClick = { query = "" },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = colors.secondaryLabel,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
            } else {
                GlassSearchPill(
                    text = "Search",
                    onClick = { searching = true },
                )
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding + 10.dp),
            ) {
                if (entries.isEmpty()) {
                    item(key = "contacts-empty") {
                        EmptyState(
                            icon = if (query.isBlank()) Icons.Rounded.PersonOutline else Icons.Rounded.Search,
                            title = if (query.isBlank()) "No Contacts Yet" else "No Contacts Found",
                            message = if (query.isBlank()) {
                                "People you add as contacts, and people you chat with, will appear here."
                            } else {
                                "No contact matches \"${query.trim()}\". Try a different name or username."
                            },
                            modifier = Modifier.padding(top = 40.dp),
                        )
                    }
                } else {
                    items(
                        count = entries.size,
                        key = { index ->
                            when (val entry = entries[index]) {
                                is ContactEntry.Header -> "header-${entry.letter}"
                                is ContactEntry.Row -> "contact-${entry.contact.id}"
                            }
                        },
                    ) { index ->
                        when (val entry = entries[index]) {
                            is ContactEntry.Header -> {
                                Text(
                                    text = entry.letter,
                                    color = colors.secondaryLabel,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 6.dp),
                                )
                            }

                            is ContactEntry.Row -> {
                                ContactRow(
                                    contact = entry.contact,
                                    onClick = { onOpenChat(entry.contact.chatId) },
                                )
                            }
                        }
                    }
                }

                if (entries.isNotEmpty()) {
                    item(key = "contacts-count") {
                        Text(
                            text = "${filtered.size} ${if (filtered.size == 1) "contact" else "contacts"}",
                            color = colors.tertiaryLabel,
                            fontSize = 12.5.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp, bottom = 8.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // Plain alphabet index rail along the right edge.
            if (!searching && entries.isNotEmpty()) {
                val rowHeight = 14.5.dp
                val railHeight = rowHeight * railLetters.size
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 2.dp)
                        .width(24.dp)
                        .height(railHeight)
                        .pointerInput(railLetters, targetForLetter) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                fun handle(y: Float) {
                                    val heightPx = size.height.toFloat().coerceAtLeast(1f)
                                    val index = ((y / heightPx) * railLetters.size).toInt()
                                        .coerceIn(0, railLetters.size - 1)
                                    jumpTo(railLetters[index])
                                }
                                handle(down.position.y)
                                drag(down.id) { change ->
                                    handle(change.position.y)
                                    change.consume()
                                }
                                activeLetter = null
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    railLetters.forEach { letter ->
                        val enabled = letter in availableLetters
                        Box(
                            modifier = Modifier.height(rowHeight).width(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = letter,
                                color = if (enabled) colors.accent else colors.tertiaryLabel.copy(alpha = 0.65f),
                                fontSize = 10.5.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            if (activeLetter != null) {
                Box(modifier = Modifier.align(Alignment.Center).padding(end = 48.dp)) {
                    ActiveLetterBubble(letter = activeLetter)
                }
            }
        }
    }

    if (showSortSheet) {
        ActionSheet(
            onDismiss = { showSortSheet = false },
            title = "Sort Contacts",
            actions = listOf(
                SheetAction(
                    label = "Name (A–Z)",
                    icon = if (!sortDescending) Icons.Rounded.Check else null,
                    onClick = { sortDescending = false },
                ),
                SheetAction(
                    label = "Name (Z–A)",
                    icon = if (sortDescending) Icons.Rounded.Check else null,
                    onClick = { sortDescending = true },
                ),
            ),
        )
    }
}

@Composable
private fun ActiveLetterBubble(letter: String?) {
    val colors = IosTheme.colors
    Box(
        modifier = Modifier
            .size(68.dp)
            .tgGlass(shape = CircleShape, strong = true, elevation = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = letter.orEmpty(),
            color = colors.accent,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun ContactRow(
    contact: Contact,
    onClick: () -> Unit,
) {
    val colors = IosTheme.colors
    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .iosPressable(
                    pressScale = 1f,
                    highlightColor = colors.fill.copy(alpha = 0.7f),
                    onClick = onClick,
                )
                .padding(start = 16.dp, end = 36.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(
                title = contact.fullName,
                colorIndex = contact.colorIndex,
                size = 48.dp,
                isOnline = contact.isOnline,
                showOnlineDot = true,
                ringColor = colors.background,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.fullName,
                    color = colors.label,
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = when {
                    contact.isOnline -> "online"
                    !contact.username.isNullOrBlank() -> "@${contact.username}"
                    !contact.lastSeenText.isNullOrBlank() -> contact.lastSeenText
                    else -> contact.phone.orEmpty()
                }
                if (subtitle.isNotBlank()) {
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = subtitle,
                        color = if (contact.isOnline) colors.online else colors.secondaryLabel,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                        fontWeight = if (contact.isOnline) FontWeight.Medium else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        HairlineDivider(
            modifier = Modifier.align(Alignment.BottomEnd),
            startIndent = 76.dp,
        )
    }
}
