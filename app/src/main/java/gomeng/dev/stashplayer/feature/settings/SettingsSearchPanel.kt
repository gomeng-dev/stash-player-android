package gomeng.dev.stashplayer.feature.settings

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import gomeng.dev.stashplayer.R
import java.util.Locale

internal val LocalSettingTarget = compositionLocalOf<Int?> { null }

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Modifier.settingTarget(@StringRes id: Int): Modifier {
    if (LocalSettingTarget.current != id) return this
    val bring = remember(id) { BringIntoViewRequester() }
    var highlight by rememberSaveable(id) { mutableStateOf(true) }
    LaunchedEffect(id) {
        if (highlight) {
            withFrameNanos { }
            bring.bringIntoView()
            delay(2200)
            highlight = false
        }
    }
    val focus = if (highlight) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
        else Modifier
    return testTag("setting-" + LocalContext.current.resources.getResourceEntryName(id))
        .bringIntoViewRequester(bring).then(focus)
}

@Composable
internal fun SettingsSectionIcon(section: SettingsSection) {
    val (icon, color) = when (section) {
        SettingsSection.Server -> Icons.Outlined.Dns to 0xFF3A75EB
        SettingsSection.Security -> Icons.Outlined.Lock to 0xFF24885C
        SettingsSection.Playback -> Icons.Outlined.PlayArrow to 0xFFD95452
        SettingsSection.Appearance -> Icons.Outlined.Palette to 0xFF8156CB
        SettingsSection.Interface -> Icons.Outlined.Tune to 0xFF2879BA
        SettingsSection.Support -> Icons.AutoMirrored.Outlined.HelpOutline to 0xFFD47429
        SettingsSection.Development -> Icons.Outlined.Code to 0xFF606979
    }
    Box(Modifier.size(36.dp).background(Color(color), RoundedCornerShape(12.dp)), Alignment.Center) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}

@Composable
internal fun SettingsSearchPanel(
    isFoldLikeLayout: Boolean,
    onOpen: (SettingsSection, String) -> Unit,
    defaultContent: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val focusManager = LocalFocusManager.current
    val requester = remember { FocusRequester() }
    var query by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    var previous by rememberSaveable { mutableStateOf<Int?>(null) }
    val index = remember(context, config) {
        val english = context.createConfigurationContext(Configuration(config).apply { setLocale(Locale.ENGLISH) })
        val korean = context.createConfigurationContext(Configuration(config).apply { setLocale(Locale.KOREAN) })
        settingTargets.map { target ->
            val group = context.getString(target.section.title)
            val aliases = listOfNotNull(
                target.aliases?.let { korean.getString(it) },
                target.aliases?.let { english.getString(it) },
                target.aliases?.let { context.getString(it) },
                english.getString(target.title), korean.getString(target.title),
            ).joinToString(" ")
            val section = if (context.resources.getResourceEntryName(target.title).startsWith("settings_subtitle_")) {
                group + " · " + context.getString(R.string.settings_search_subtitles)
            } else group
            val label = when (target.title) {
                R.string.settings_ui_scale_reset_button -> R.string.settings_search_reset_scale
                R.string.settings_subtitle_font_scale_reset_button -> R.string.settings_search_reset_subtitles
                else -> target.title
            }
            SearchableSetting(target.title, section, context.getString(label), aliases)
        }
    }
    val results = remember(index, query.text) { index.searchSettings(query.text) }
    val scroll = rememberScrollState()
    val rootScroll = rememberScrollState()
    val scrollScope = androidx.compose.runtime.rememberCoroutineScope()
    val searching = query.text.isNotBlank()
    val colors = MaterialTheme.colorScheme
    fun clear() {
        previous = null
        query = TextFieldValue()
        requester.requestFocus()
    }
    fun open(row: SearchableSetting) {
        focusManager.clearFocus()
        previous = row.id
        val target = settingTargets.first { it.title == row.id }
        onOpen(target.section, context.resources.getResourceEntryName(target.title))
    }
    BackHandler(enabled = searching) {
        query = TextFieldValue()
        previous = null
        focusManager.clearFocus()
    }
    Column(
        Modifier.padding(horizontal = if (isFoldLikeLayout) 24.dp else 16.dp).padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        BasicTextField(
            value = query,
            onValueChange = {
                if (it.text != query.text) {
                    previous = null
                    scrollScope.launch { scroll.scrollTo(0) }
                }
                query = it
            },
            modifier = Modifier.fillMaxWidth().focusRequester(requester).testTag("settings-search")
                .background(colors.surface, CircleShape).heightIn(min = 50.dp),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                if (query.composition == null) results.firstOrNull()?.let { open(it) }
            }),
            decorationBox = { input ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 4.dp)) {
                    Icon(Icons.Outlined.Search, stringResource(R.string.settings_search_placeholder), tint = colors.onSurfaceVariant)
                    Box(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        if (query.text.isEmpty()) Text(stringResource(R.string.settings_search_placeholder), color = colors.onSurfaceVariant)
                        input()
                    }
                    if (query.text.isNotEmpty()) IconButton(onClick = ::clear) {
                        Icon(Icons.Outlined.Close, stringResource(R.string.settings_search_clear))
                    }
                }
            },
        )
        if (!searching) {
            Column(Modifier.verticalScroll(rootScroll).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                defaultContent()
            }
        } else {
            Text(
                if (results.isEmpty()) stringResource(R.string.settings_search_empty)
                else stringResource(R.string.settings_search_count, results.size),
                modifier = Modifier.padding(start = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
            )
            Column(Modifier.verticalScroll(scroll).padding(bottom = 20.dp)) {
                Card(Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                    results.forEachIndexed { position, result ->
                        if (position > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = colors.outlineVariant.copy(alpha = 0.4f))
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
                                Text(result.title, style = MaterialTheme.typography.titleMedium)
                                Text(result.section, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
