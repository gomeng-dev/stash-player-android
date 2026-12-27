package gomeng.dev.stashplayer.feature.settings

import androidx.compose.ui.platform.LocalResources
import gomeng.dev.stashplayer.app.stashSettings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashLoginClient
import gomeng.dev.stashplayer.core.network.StashPluginRecommendationStatusClient
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.network.toSettingsStatusCopy
import gomeng.dev.stashplayer.design.R as DesignR
import gomeng.dev.stashplayer.design.StashAction
import gomeng.dev.stashplayer.design.StashDialog
import gomeng.dev.stashplayer.design.StashTextAction
import gomeng.dev.stashplayer.feature.setup.ServerConnectionForm
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.IOException

@Composable
internal fun ServerSettingsContent(onOpenOnboarding: () -> Unit, open: (ServerPage) -> Unit) {
    val context = LocalContext.current
    val repository = context.stashSettings
    val session = LocalStashSession.current
    val primary = session.saved
    val active = session.active
    val scope = rememberCoroutineScope()
    var confirmClear by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var clearing by remember { mutableStateOf(false) }
    val colors = MiuixTheme.colorScheme

    Card(Modifier.fillMaxWidth(), cornerRadius = 21.dp) {
        PreferenceRow(
            stringResource(R.string.connection_status), DesignR.drawable.setting_activity, Color(0xFF3785FF),
            value = stringResource(
                when {
                    active == null -> R.string.settings_offline
                    active.normalizedBaseUrl() == primary?.normalizedBaseUrl() -> R.string.connection_primary
                    else -> R.string.settings_fallback
                },
            ),
        ) { open(ServerPage.Status) }
        HorizontalDivider(Modifier.padding(start = 61.dp, end = 16.dp), color = colors.dividerLine)
        PreferenceRow(stringResource(R.string.connection_scan), DesignR.drawable.setting_scan, Color(0xFF1ABB83)) {
            open(ServerPage.Scan)
        }
        HorizontalDivider(Modifier.padding(start = 61.dp, end = 16.dp), color = colors.dividerLine)
        PreferenceRow(stringResource(R.string.connection_plugin), DesignR.drawable.setting_recommendations, Color(0xFF8964F4)) {
            open(ServerPage.Recommendations)
        }
    }
    ServerConnectionForm(setup = false, initial = primary) { profile, _ ->
        repository.saveServerProfile(profile)
    }
    Card(Modifier.fillMaxWidth(), cornerRadius = 21.dp) {
        StashTextAction(
            onClick = onOpenOnboarding,
            modifier = Modifier.fillMaxWidth().settingTarget(R.string.settings_open_onboarding_button),
        ) { Text(stringResource(R.string.settings_open_onboarding_button)) }
        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = colors.dividerLine)
        StashTextAction(
            onClick = { confirmClear = true },
            enabled = primary != null && !clearing,
            modifier = Modifier.fillMaxWidth().settingTarget(R.string.settings_server_clear_button),
        ) { Text(stringResource(R.string.settings_server_clear_button), color = colors.error) }
    }
    if (failed) Text(stringResource(R.string.credentials_save_error), color = colors.error)
    if (confirmClear) StashDialog(
        onDismissRequest = { confirmClear = false },
        title = { Text(stringResource(R.string.settings_server_clear_button), style = MiuixTheme.textStyles.title3) },
        text = { Text(stringResource(R.string.connection_clear_explain)) },
        dismissButton = {
            StashTextAction({ confirmClear = false }) { Text(stringResource(R.string.renewal_cancel)) }
        },
        confirmButton = {
            StashTextAction({
                confirmClear = false
                clearing = true
                scope.launch {
                    try {
                        repository.clearServerProfile()
                    } catch (_: IOException) {
                        failed = true
                    } finally {
                        clearing = false
                    }
                }
            }) { Text(stringResource(R.string.settings_server_clear_button), color = colors.error) }
        },
    )
}

@Composable
internal fun ServerStatusContent() {
    val context = LocalContext.current
    val resources = LocalResources.current
    val session = LocalStashSession.current
    val primary = session.saved ?: return
    val active = session.active
    val scope = rememberCoroutineScope()
    val repository = context.stashSettings
    var checking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }

    fun check(refresh: Boolean) {
        if (checking) return
        checking = true
        error = false
        result = resources.getString(R.string.settings_connection_testing)
        scope.launch {
            try {
                result = if (refresh) {
                    val cookie = StashLoginClient().loginWithPassword(primary.baseUrl, primary.username, primary.password)
                    val updated = repository.updateSessionCookieIfCurrent(primary, cookie.sessionCookie)
                    error = !updated
                    resources.getString(if (updated) R.string.connection_refreshed else R.string.credentials_save_error)
                } else {
                    val version = StashGraphQlClient(primary).testConnection()
                    resources.getString(R.string.settings_connection_success, version)
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                error = true
                result = resources.getString(if (refresh) R.string.connection_login_error else R.string.connection_unavailable)
            } finally {
                checking = false
            }
        }
    }

    val colors = MiuixTheme.colorScheme
    Card(Modifier.fillMaxWidth().settingTarget(R.string.connection_status), cornerRadius = 21.dp) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(primary.name, style = MiuixTheme.textStyles.title3)
            Text(active?.normalizedBaseUrl() ?: stringResource(R.string.settings_offline), color = colors.onSurfaceSecondary)
            if (primary.fallbackBaseUrl.isNotBlank()) {
                Text(stringResource(R.string.connection_backup) + " · " + primary.normalizedFallbackBaseUrl())
                Text(stringResource(R.string.connection_restore_note), style = MiuixTheme.textStyles.body2)
            }
            StashAction({ check(false) }, Modifier.fillMaxWidth(), enabled = !checking) {
                Text(stringResource(R.string.connection_retry))
            }
            if (primary.hasPasswordSessionCredentials()) {
                StashTextAction({ check(true) }, Modifier.fillMaxWidth(), enabled = !checking) {
                    Text(stringResource(R.string.connection_refresh))
                }
            }
            result?.let { Text(it, color = if (error) colors.error else colors.primary) }
        }
    }
    Text(stringResource(R.string.connection_credentials_note), style = MiuixTheme.textStyles.body2, color = colors.onSurfaceSecondary)
}

@Composable
internal fun RecommendationSettings() {
    val context = LocalContext.current
    val resources = LocalResources.current
    val active = LocalStashSession.current.active
    val scope = rememberCoroutineScope()
    var result by remember(active) { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val colors = MiuixTheme.colorScheme
    val copy = HybridRecommendationSettingCopy
    Card(Modifier.fillMaxWidth().settingTarget(copy.sectionTitle), cornerRadius = 21.dp) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.settings_recommendation_status_description))
            Text(stringResource(R.string.settings_recommendation_fallback_description), color = colors.onSurfaceSecondary)
            StashAction(
                onClick = {
                    if (active == null) {
                        result = resources.getString(R.string.settings_recommendation_no_stash_server)
                        failed = true
                    } else {
                        checking = true
                        failed = false
                        result = resources.getString(R.string.settings_recommendation_testing)
                        scope.launch {
                            try {
                                val status = StashPluginRecommendationStatusClient(StashGraphQlClient(active))
                                    .check().toSettingsStatusCopy()
                                result = status.message
                                failed = !status.isSuccess
                            } catch (cancel: CancellationException) {
                                throw cancel
                            } catch (_: Exception) {
                                failed = true
                                result = resources.getString(R.string.connection_unavailable)
                            } finally {
                                checking = false
                            }
                        }
                    }
                },
                enabled = !checking,
                modifier = Modifier.fillMaxWidth().settingTarget(copy.testButton),
            ) { Text(stringResource(copy.testButton)) }
            result?.let { Text(it, color = if (failed) colors.error else colors.primary) }
        }
    }
}
