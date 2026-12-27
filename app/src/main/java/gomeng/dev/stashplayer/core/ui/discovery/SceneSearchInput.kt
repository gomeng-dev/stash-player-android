package gomeng.dev.stashplayer.core.ui.discovery

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.local.RecentSearchTerm
import gomeng.dev.stashplayer.core.ui.components.currentWindowSizeDp
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class SearchMenu { Hidden, Suggestions, History }

internal fun nextSearchCursor(current: Int, size: Int, down: Boolean): Int = when {
    size <= 0 -> -1
    down -> (current + 1) % size
    current <= 0 -> size - 1
    else -> (current - 1).coerceAtMost(size - 1)
}

@Composable
fun StashDiscoverySearchInput(
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    onClear: (() -> Unit)?,
    modifier: Modifier = Modifier,
    recentSearchTerms: List<RecentSearchTerm> = emptyList(),
    onSubmit: ((String) -> Unit)? = null,
    onFavoriteChange: (RecentSearchTerm) -> Unit = {},
    suggestions: List<Pair<String, String>> = emptyList(),
    compact: Boolean = false,
    requestFocus: Boolean = false,
    onFocusHandled: () -> Unit = {},
    onComposing: (Boolean) -> Unit = {},
) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val colors = MiuixTheme.colorScheme
    val caption = stashString(if (compact) R.string.renewal_library_search_hint else R.string.auto_kr_0003)
    var fieldSize by remember { mutableStateOf(IntSize.Zero) }
    // The route retains the last committed string. An unfinished IME composition stays in the editor.
    val editor = remember { TextFieldState(initialText = value) }
    var committed by remember { mutableStateOf(value) }
    var focused by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(SearchMenu.Hidden) }
    val showHistory = menu == SearchMenu.History
    val entries = remember(showHistory, suggestions, recentSearchTerms) {
        if (showHistory) recentSearchTerms.map { it.query } else suggestions.map { it.first }
    }
    val visible = enabled && menu != SearchMenu.Hidden && editor.composition == null && entries.isNotEmpty()
    var cursor by remember(menu, editor.text, entries) { mutableIntStateOf(-1) }
    val currentCompositionHandler by rememberUpdatedState(onComposing)
    val currentFocusHandler by rememberUpdatedState(onFocusHandled)
    val currentTextHandler by rememberUpdatedState(onValueChange)

    fun defaultMenu() = if (editor.text.isBlank()) SearchMenu.History else SearchMenu.Suggestions

    LaunchedEffect(editor) {
        snapshotFlow { editor.text.toString() to (editor.composition != null) }.collect { (text, composing) ->
            currentCompositionHandler(composing)
            if (!composing && text != committed) {
                committed = text
                currentTextHandler(text)
                if (focused) menu = defaultMenu()
            }
        }
    }

    LaunchedEffect(value) {
        if (committed != value) {
            committed = value
            editor.setTextAndPlaceCursorAtEnd(value)
            currentCompositionHandler(false)
        }
    }
    LaunchedEffect(requestFocus, enabled) {
        if (requestFocus && enabled) {
            focus.requestFocus()
            keyboard?.show()
            currentFocusHandler()
        }
    }
    DisposableEffect(Unit) {
        onDispose { currentCompositionHandler(false) }
    }
    BackHandler(visible) { menu = SearchMenu.Hidden }

    fun submit(text: String) {
        // The IME can send Search before finishComposingText. This explicit action commits
        // the displayed text, while the observer still ignores unfinished keystrokes.
        menu = SearchMenu.Hidden
        committed = text
        editor.setTextAndPlaceCursorAtEnd(text)
        onSubmit?.invoke(text) ?: onValueChange(text)
        focusManager.clearFocus()
    }
    fun submitCurrent() = submit(if (visible) entries.getOrNull(cursor) ?: editor.text.toString() else editor.text.toString())

    Box(modifier.onSizeChanged { fieldSize = it }) {
        BasicTextField(
            state = editor,
            enabled = enabled,
            lineLimits = TextFieldLineLimits.SingleLine,
            modifier = Modifier.fillMaxWidth().focusRequester(focus)
                .onFocusChanged {
                    focused = it.isFocused
                    menu = if (it.isFocused) defaultMenu() else SearchMenu.Hidden
                }
                .onPreviewKeyEvent { event ->
                    if (!enabled || editor.composition != null || event.type != KeyEventType.KeyDown) {
                        return@onPreviewKeyEvent false
                    }
                    when (event.key) {
                        Key.DirectionDown, Key.DirectionUp -> {
                            if (menu == SearchMenu.Hidden) menu = defaultMenu()
                            else if (!visible) return@onPreviewKeyEvent false
                            else cursor = nextSearchCursor(cursor, entries.size, event.key == Key.DirectionDown)
                            true
                        }
                        Key.Enter, Key.NumPadEnter -> { submitCurrent(); true }
                        Key.Escape -> {
                            if (!visible) return@onPreviewKeyEvent false
                            menu = SearchMenu.Hidden
                            true
                        }
                        else -> false
                    }
                }
                .clip(CircleShape).background(colors.surfaceContainerHigh)
                .semantics { contentDescription = caption },
            textStyle = MiuixTheme.textStyles.main.copy(color = colors.onSurface, fontSize = 15.sp),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = { submitCurrent() },
            decorator = { input ->
                Row(
                    Modifier.heightIn(min = 44.dp).padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Search, null, Modifier.size(18.dp), tint = colors.onSurfaceVariantSummary)
                    Box(Modifier.weight(1f).padding(horizontal = 7.dp)) {
                        if (editor.text.isEmpty()) {
                            Text(
                                if (compact) caption else stashString(R.string.auto_kr_0402),
                                color = colors.onSurfaceVariantSummary, fontSize = 14.sp, maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        input()
                    }
                    if (editor.text.isNotEmpty() && onClear != null) {
                        IconButton(
                            onClick = {
                                committed = ""
                                editor.clearText()
                                onComposing(false)
                                onClear()
                                focus.requestFocus()
                                menu = SearchMenu.Hidden
                            },
                            enabled = enabled, modifier = Modifier.size(34.dp, 44.dp),
                        ) {
                            Icon(Icons.Outlined.Clear, stashString(R.string.auto_kr_0403), Modifier.size(18.dp), colors.onSurface)
                        }
                    }
                    if (recentSearchTerms.isNotEmpty()) {
                        IconButton(
                            onClick = { menu = if (showHistory) SearchMenu.Hidden else SearchMenu.History },
                            enabled = enabled, modifier = Modifier.size(34.dp, 44.dp),
                        ) {
                            Icon(
                                Icons.Outlined.History, stashString(R.string.renewal_library_search_terms),
                                Modifier.size(19.dp), tint = if (showHistory) colors.primary else colors.onSurface,
                            )
                        }
                    }
                }
            },
        )
        if (visible && fieldSize.width > 0) {
            val density = LocalDensity.current
            val width = with(density) { fieldSize.width.toDp() }
            val y = fieldSize.height + with(density) { 6.dp.roundToPx() }
            // Keep keyboard ownership in the editor while navigating the suggestion rows.
            Popup(
                alignment = Alignment.TopCenter, offset = IntOffset(0, y),
                properties = PopupProperties(focusable = false),
                onDismissRequest = { menu = SearchMenu.Hidden },
            ) {
                SearchResults(width, entries, cursor, if (showHistory) recentSearchTerms else null, suggestions, ::submit, onFavoriteChange)
            }
        }
    }
}

@Composable
private fun SearchResults(
    width: Dp,
    entries: List<String>,
    cursor: Int,
    history: List<RecentSearchTerm>?,
    suggestions: List<Pair<String, String>>,
    onSubmit: (String) -> Unit,
    onFavoriteChange: (RecentSearchTerm) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val muted = colors.onSurfaceVariantSummary
    val shape = RoundedCornerShape(20.dp)
    val scroll = rememberScrollState()
    val screenHeight = currentWindowSizeDp().height
    val rowHeight = with(LocalDensity.current) { 48.dp.roundToPx() }
    LaunchedEffect(cursor, entries) {
        val top = cursor.coerceAtLeast(0) * rowHeight
        val bottom = top + 2 * rowHeight
        if (top < scroll.value || cursor < 0) scroll.scrollTo(top)
        else if (bottom > scroll.value + scroll.viewportSize) scroll.scrollTo(bottom - scroll.viewportSize)
    }
    Column(
        Modifier.width(width.coerceAtLeast(235.dp)).heightIn(max = minOf(screenHeight * .44f, 365.dp))
            .shadow(10.dp, shape).background(colors.surface).verticalScroll(scroll).padding(8.dp),
    ) {
        Text(
            stashString(if (history != null) R.string.renewal_library_search_terms else R.string.renewal_library_suggestions),
            modifier = Modifier.padding(8.dp), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = muted,
        )
        entries.forEachIndexed { index, text ->
            val term = history?.getOrNull(index)
            val kind = if (history == null) suggestions[index].second else null
            val active = cursor == index
            val foreground = if (active) colors.primary else colors.onSurface
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp))
                    .then(if (active) Modifier.background(colors.primary.copy(alpha = .12f)) else Modifier),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier.weight(1f).heightIn(min = 48.dp).semantics { selected = active }
                        .clickable(role = Role.Button) { onSubmit(text) }.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val icon = when {
                        term != null -> Icons.Outlined.History
                        kind == stashString(R.string.library_tag) -> Icons.Outlined.LocalOffer
                        else -> Icons.Outlined.Search
                    }
                    Icon(icon, null, Modifier.size(16.dp), tint = muted)
                    Text(text, Modifier.weight(1f), color = foreground, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (kind != null) Text(kind, color = muted, fontSize = 12.sp, maxLines = 1)
                }
                if (term != null) {
                    IconButton(onClick = { onFavoriteChange(term) }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            if (term.favorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            stashString(if (term.favorite) R.string.search_history_unfavorite else R.string.search_history_favorite, text),
                            Modifier.size(20.dp), tint = if (term.favorite) androidx.compose.ui.graphics.Color(0xFFEEA11D) else muted,
                        )
                    }
                }
            }
        }
    }
}
