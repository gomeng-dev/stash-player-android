package gomeng.dev.stashplayer.feature.settings

import androidx.compose.ui.platform.LocalResources
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.roundToInt
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import java.util.Locale
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import gomeng.dev.stashplayer.core.ui.theme.StashSectionTitle

internal val LocalSettingTarget = compositionLocalOf<Int?> { null }

internal class SettingsViewport(val scroll: ScrollState) {
    var coordinates: LayoutCoordinates? = null
}

internal val LocalSettingsViewport = compositionLocalOf<SettingsViewport?> { null }

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Modifier.settingTarget(@StringRes id: Int): Modifier {
    if (LocalSettingTarget.current != id) return this
    val viewport = LocalSettingsViewport.current
    val margin = with(LocalDensity.current) { 12.dp.toPx() }
    val bring = remember(id) { BringIntoViewRequester() }
    var highlight by rememberSaveable(id) { mutableStateOf(true) }
    var target by remember(id) { mutableStateOf<LayoutCoordinates?>(null) }
    LaunchedEffect(id, target) {
        if (!highlight) return@LaunchedEffect
        val row = target ?: return@LaunchedEffect
        withFrameNanos { }
        val parent = viewport?.coordinates
        // Disabled rows cannot request keyboard focus. Position them inside the content
        // viewport explicitly, below the fixed toolbar and above the navigation bar.
        if (viewport != null && parent?.isAttached == true && row.isAttached) {
            val rowTop = parent.localBoundingBoxOf(row, clipBounds = false).top
            viewport.scroll.scrollTo((viewport.scroll.value + rowTop - margin).roundToInt())
        } else {
            bring.bringIntoView()
        }
        delay(2200)
        highlight = false
    }
    val focus = if (highlight) Modifier.border(2.dp, MiuixTheme.colorScheme.primary, RoundedCornerShape(16.dp))
        else Modifier
    return testTag("setting-" + LocalResources.current.getResourceEntryName(id))
        .bringIntoViewRequester(bring).onGloballyPositioned { target = it }.then(focus)
}

@Composable
internal fun SettingsSearchPanel(
    isFoldLikeLayout: Boolean,
    onOpen: (SettingsSection, String) -> Unit,
    defaultContent: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val config = LocalConfiguration.current
    val focusManager = LocalFocusManager.current
    val requester = remember { FocusRequester() }
    val query = rememberTextFieldState()
    var previous by rememberSaveable { mutableStateOf<Int?>(null) }
    val index = remember(context, config, resources) {
        val english = context.createConfigurationContext(Configuration(config).apply { setLocale(Locale.ENGLISH) })
        val korean = context.createConfigurationContext(Configuration(config).apply { setLocale(Locale.KOREAN) })
        settingTargets.map { target ->
            val group = resources.getString(target.section.title)
            val aliases = listOfNotNull(
                target.aliases?.let { korean.getString(it) },
                target.aliases?.let { english.getString(it) },
                target.aliases?.let { resources.getString(it) },
                english.getString(target.title), korean.getString(target.title),
            ).joinToString(" ")
            val section = if (resources.getResourceEntryName(target.title).startsWith("settings_subtitle_")) {
                group + " · " + resources.getString(R.string.settings_search_subtitles)
            } else group
            val label = when (target.title) {
                R.string.settings_ui_scale_reset_button -> R.string.settings_search_reset_scale
                else -> target.title
            }
            SearchableSetting(target.title, section, resources.getString(label), aliases)
        }
    }
    val results = remember(index, query.text) { index.searchSettings(query.text.toString()) }
    val scroll = rememberScrollState()
    val rootScroll = rememberScrollState()
    var lastQuery by rememberSaveable { mutableStateOf(query.text.toString()) }
    LaunchedEffect(query.text) {
        if (lastQuery != query.text.toString()) {
            previous = null
            scroll.scrollTo(0)
            lastQuery = query.text.toString()
        }
    }
    val searching = query.text.isNotBlank()
    val colors = MiuixTheme.colorScheme
    fun clear() {
        previous = null
        query.clearText()
        requester.requestFocus()
    }
    fun open(row: SearchableSetting) {
        focusManager.clearFocus()
        previous = row.id
        val target = settingTargets.first { it.title == row.id }
        onOpen(target.section, resources.getResourceEntryName(target.title))
    }
    BackHandler(enabled = searching) {
        query.clearText()
        previous = null
        focusManager.clearFocus()
    }
    Column(
        Modifier.padding(horizontal = if (isFoldLikeLayout) 24.dp else 18.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = 72.dp), contentAlignment = Alignment.CenterStart) {
            Text(stringResource(R.string.settings_title), style = StashSectionTitle.copy(fontSize = 30.sp))
        }
        BasicTextField(
            state = query,
            modifier = Modifier.fillMaxWidth().focusRequester(requester).testTag("settings-search")
                .background(colors.surface, CircleShape).heightIn(min = 49.dp),
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle = MiuixTheme.textStyles.main.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = {
                // The IME can replace the composing word and submit it before recomposition.
                // Resolve the final text here so one press opens the intended setting.
                index.searchSettings(query.text.toString()).firstOrNull()?.let(::open)
            },
            decorator = { input ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 4.dp)) {
                    Icon(Icons.Outlined.Search, stringResource(R.string.settings_search_placeholder), tint = colors.onSurfaceSecondary)
                    Box(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        if (query.text.isEmpty()) Text(stringResource(R.string.settings_search_placeholder), color = colors.onSurfaceSecondary)
                        input()
                    }
                    if (query.text.isNotEmpty()) IconButton(onClick = ::clear) {
                        Icon(Icons.Outlined.Close, stringResource(R.string.settings_search_clear))
                    }
                }
            },
        )
        androidx.compose.foundation.layout.Spacer(Modifier.heightIn(min = 15.dp))
        if (!searching) {
            Column(Modifier.verticalScroll(rootScroll).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
                defaultContent()
            }
        } else {
            Text(
                if (results.isEmpty()) stringResource(R.string.settings_search_empty)
                else stringResource(R.string.settings_search_count, results.size),
                modifier = Modifier.padding(start = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
                style = MiuixTheme.textStyles.body2, color = colors.onSurfaceSecondary,
            )
            Column(Modifier.verticalScroll(scroll).padding(bottom = 20.dp)) {
                Card(Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                    results.forEachIndexed { position, result ->
                        if (position > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = colors.dividerLine.copy(alpha = 0.4f))
                        val modifier = if (previous == result.id) {
                            val back = remember { FocusRequester() }
                            LaunchedEffect(result.id) {
                                withFrameNanos { }
                                back.requestFocus()
                            }
                            Modifier.focusRequester(back)
                        } else Modifier
                        Row(
                            modifier.fillMaxWidth().heightIn(min = 62.dp).clickable { open(result) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(result.title, style = MiuixTheme.textStyles.title3)
                                Text(result.section, color = colors.onSurfaceSecondary, style = MiuixTheme.textStyles.body2)
                            }
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = colors.onSurfaceSecondary)
                        }
                    }
                }
            }
        }
    }
}
