package gomeng.dev.stashplayer.feature.settings

import gomeng.dev.stashplayer.app.stashSettings
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.core.network.StashServerAuthMode
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.ui.components.DEVELOPER_GOOGLE_PLAY_URL
import gomeng.dev.stashplayer.core.ui.components.openSupportUrl
import gomeng.dev.stashplayer.design.LocalSnackbarHostState
import gomeng.dev.stashplayer.design.R as DesignR
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val groups = listOf(
    listOf(SettingsSection.Server, SettingsSection.Security),
    listOf(SettingsSection.Playback, SettingsSection.Shorts, SettingsSection.Appearance, SettingsSection.Interface),
    listOf(SettingsSection.Support, SettingsSection.Development, SettingsSection.About),
)

private fun SettingsSection.symbol(): Pair<Int, Long> = when (this) {
    SettingsSection.Server -> DesignR.drawable.setting_server to 0xFF3785FF
    SettingsSection.Security -> DesignR.drawable.setting_security to 0xFF1ABB83
    SettingsSection.Playback -> DesignR.drawable.setting_playback to 0xFFFF646B
    SettingsSection.Shorts -> DesignR.drawable.setting_shorts to 0xFFFD9637
    SettingsSection.Appearance -> DesignR.drawable.setting_appearance to 0xFF8964F4
    SettingsSection.Interface -> DesignR.drawable.setting_interface to 0xFF24B5CC
    SettingsSection.Support -> DesignR.drawable.setting_support to 0xFF3E95FA
    SettingsSection.Development -> DesignR.drawable.setting_development to 0xFF8994AA
    SettingsSection.About -> DesignR.drawable.setting_about to 0xFF737E92
}

@Composable
internal fun SettingsGroups(
    hasAvailableUpdate: Boolean,
    onOpen: (String) -> Unit,
) {
    val context = LocalContext.current
    val repository = context.stashSettings
    val session = LocalStashSession.current
    val profile = session.saved
    val serverInfo = profile?.let { server ->
        val authLabel = when {
            session.active == null -> R.string.settings_offline
            session.active.normalizedBaseUrl() != server.normalizedBaseUrl() -> R.string.settings_fallback
            server.authMode == StashServerAuthMode.ApiKey -> R.string.settings_key_auth
            server.authMode == StashServerAuthMode.SessionCookie -> R.string.settings_id_auth
            else -> R.string.settings_link_auth
        }
        server.name + " · " + stringResource(authLabel)
    }
    val locked by repository.biometricAppLockEnabled.collectAsStateWithLifecycle(false)
    val theme by repository.themeMode.collectAsStateWithLifecycle(StashSettingsRepository.DEFAULT_THEME_MODE)
    val language by repository.appLanguage.collectAsStateWithLifecycle(StashSettingsRepository.DEFAULT_APP_LANGUAGE)
    val duration by repository.shortsMaxDurationSeconds.collectAsStateWithLifecycle(
        StashSettingsRepository.DEFAULT_SHORTS_MAX_DURATION_SECONDS,
    )
    val version = remember(context) { currentAppVersionName(context) }
    groups.forEach { group ->
        Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 21.dp) {
            group.forEachIndexed { index, section ->
                if (index > 0) HorizontalDivider(
                    modifier = Modifier.padding(start = 61.dp, end = 16.dp),
                    color = MiuixTheme.colorScheme.dividerLine,
                )
                val (icon, tone) = section.symbol()
                val value = when (section) {
                    SettingsSection.Security -> if (locked) stringResource(R.string.settings_lock_enabled) else null
                    SettingsSection.Shorts -> stringResource(ShortsMaxDurationSettingCopy.valueLabel, duration)
                    SettingsSection.Appearance -> stringResource(ThemeModeSettingCopy.labelFor(theme))
                    SettingsSection.Interface -> stringResource(LanguageSettingCopy.labelFor(language))
                    SettingsSection.Support -> if (hasAvailableUpdate) stringResource(R.string.settings_new_version) else null
                    SettingsSection.About -> "v$version"
                    else -> null
                }
                PreferenceRow(
                    title = stringResource(section.title),
                    icon = icon,
                    tone = Color(tone),
                    summary = serverInfo.takeIf { section == SettingsSection.Server },
                    value = value,
                    badge = hasAvailableUpdate && section == SettingsSection.Support,
                    onClick = { onOpen(section.route) },
                )
            }
        }
    }
    val snackbar = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()
    val action = stringResource(R.string.developer_promo_google_play)
    Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 21.dp) {
        PreferenceRow(
            title = stringResource(R.string.developer_promo_title),
            summary = stringResource(R.string.settings_promo_subtitle),
            icon = DesignR.drawable.setting_promo,
            tone = Color(0xFF04A785),
            modifier = Modifier.semantics { contentDescription = action },
            onClick = {
                openSupportUrl(context, DEVELOPER_GOOGLE_PLAY_URL)?.let { error ->
                    scope.launch { snackbar.showSnackbar(error) }
                }
            },
        )
    }
}

@Composable
internal fun PreferenceRow(
    title: String,
    @DrawableRes icon: Int,
    tone: Color,
    modifier: Modifier = Modifier,
    summary: String? = null,
    value: String? = null,
    badge: Boolean = false,
    onClick: () -> Unit,
) {
    val secondary = MiuixTheme.colorScheme.onSurfaceSecondary
    Row(
        modifier.fillMaxWidth().heightIn(min = 60.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp).background(tone, RoundedCornerShape(10.dp)), Alignment.Center) {
            Icon(painterResource(icon), null, Modifier.size(19.dp), tint = Color.White)
        }
        val hasValue = value != null || badge
        FlowRow(
            Modifier.weight(1f).padding(start = 13.dp, end = if (hasValue) 6.dp else 13.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.padding(end = if (hasValue) 13.dp else 0.dp)) {
                Text(title, style = MiuixTheme.textStyles.main, fontWeight = FontWeight.Medium)
                if (!summary.isNullOrBlank()) {
                    Text(summary, color = secondary, style = MiuixTheme.textStyles.body2)
                }
            }
            if (hasValue) Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (badge) Box(Modifier.size(8.dp).background(MiuixTheme.colorScheme.error, CircleShape))
                if (value != null) Text(value, style = MiuixTheme.textStyles.body1, color = secondary)
            }
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, modifier = Modifier.size(19.dp), tint = secondary)
    }
}
