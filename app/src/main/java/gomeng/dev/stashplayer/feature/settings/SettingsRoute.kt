package gomeng.dev.stashplayer.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.core.network.AppUpdateNotice
import gomeng.dev.stashplayer.design.StashIcons
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun SettingsRoute(
    isFoldLikeLayout: Boolean,
    hasAvailableUpdate: Boolean = false,
    onOpenSetting: (SettingsSection, String) -> Unit = { _, _ -> },
    onOpenSection: (String) -> Unit,
) {
    // Keep the settings list, query and scroll position mounted behind the two media sheets.
    var sheet by rememberSaveable { mutableStateOf<SettingsSection?>(null) }
    var focus by rememberSaveable { mutableStateOf<String?>(null) }
    fun open(section: SettingsSection, target: String?) {
        when {
            section.isMediaSheet -> {
                sheet = section
                focus = target
            }
            target != null -> onOpenSetting(section, target)
            else -> onOpenSection(section.route)
        }
    }
    SettingsSearchPanel(isFoldLikeLayout, ::open) {
        SettingsGroups(hasAvailableUpdate) { open(it, null) }
    }
    sheet?.let { section ->
        SettingsDetailRoute(
            section, isFoldLikeLayout, focusSetting = focus,
            onNavigateBack = { sheet = null }, onOpenOnboarding = {},
        )
    }
}

private val SettingsSection.isMediaSheet: Boolean
    get() = this == SettingsSection.Playback || this == SettingsSection.Shorts

@Composable
fun SettingsDetailRoute(
    section: SettingsSection,
    isFoldLikeLayout: Boolean,
    availableUpdateNotice: AppUpdateNotice? = null,
    onUpdateNoticeChange: (AppUpdateNotice?) -> Unit = {},
    onNavigateBack: () -> Unit,
    onOpenOnboarding: () -> Unit,
    focusSetting: String? = null,
    serverPage: ServerPage = ServerPage.Profile,
    onServerPage: (ServerPage) -> Unit = {},
) {
    val resources = LocalResources.current
    val target = remember(section, focusSetting, resources) {
        if (focusSetting == null) null else settingTargets.firstOrNull {
            it.section == section && resources.getResourceEntryName(it.title) == focusSetting
        }
    }
    val page = target?.page ?: serverPage
    val title = when (page) {
        ServerPage.Profile -> section.title
        ServerPage.Status -> R.string.connection_status
        ServerPage.Scan -> R.string.connection_scan
        ServerPage.Recommendations -> R.string.connection_plugin
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalSettingTarget provides target?.title) {
        val content: @Composable ColumnScope.() -> Unit = {
            when (section) {
                SettingsSection.Server -> when (page) {
                    ServerPage.Profile -> ServerSettingsContent(onOpenOnboarding, onServerPage)
                    ServerPage.Status -> ServerStatusContent()
                    ServerPage.Scan -> ServerScanContent()
                    ServerPage.Recommendations -> RecommendationSettings()
                }
                SettingsSection.Security -> SecuritySettingsContent(LocalStashSession.current.lockNow)
                SettingsSection.Playback -> PlaybackSettingsContent(onCloseSettings = onNavigateBack)
                SettingsSection.Shorts -> ShortsSettingsContent()
                SettingsSection.About -> AboutSettingsContent()
                SettingsSection.Appearance -> AppearanceSettingsContent()
                SettingsSection.Interface -> InterfaceSettingsContent()
                SettingsSection.Development -> DevelopmentSettingsContent()
                SettingsSection.Support -> SupportSettingsContent(
                    availableUpdateNotice = availableUpdateNotice,
                    onUpdateNoticeChange = onUpdateNoticeChange,
                )
            }
        }
        if (section.isMediaSheet) {
            val sheetTitle = if (section == SettingsSection.Playback) R.string.playback_player_settings else R.string.shorts_settings
            PhoneSettingsSheet(sheetTitle, onNavigateBack, content = content)
        } else {
            SettingsScreenScaffold(stringResource(title), isFoldLikeLayout, onNavigateBack, content)
        }
    }
}

@Composable
private fun SettingsScreenScaffold(
    title: String,
    isFoldLikeLayout: Boolean,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier.widthIn(max = 780.dp).fillMaxWidth().heightIn(min = 64.dp)
                .padding(start = if (isFoldLikeLayout) 12.dp else 5.dp, end = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    StashIcons.ChevronLeft,
                    stringResource(R.string.settings_back_button),
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                title, modifier = Modifier.weight(1f).semantics { heading() },
                fontWeight = FontWeight.Bold, fontSize = 22.sp,
            )
        }
        val scroll = rememberScrollState()
        val viewport = remember(scroll) { SettingsViewport(scroll) }
        androidx.compose.runtime.CompositionLocalProvider(LocalSettingsViewport provides viewport) {
            Column(
                modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()
                    .onGloballyPositioned { viewport.coordinates = it }
                    .verticalScroll(scroll)
                    .padding(horizontal = if (isFoldLikeLayout) 24.dp else 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(15.dp),
                content = content,
            )
        }
    }
}
