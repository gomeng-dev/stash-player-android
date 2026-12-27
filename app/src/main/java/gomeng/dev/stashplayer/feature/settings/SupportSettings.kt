package gomeng.dev.stashplayer.feature.settings

import androidx.compose.ui.platform.LocalResources
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.network.AppUpdateChecker
import gomeng.dev.stashplayer.core.network.AppUpdateInstaller
import gomeng.dev.stashplayer.core.network.AppUpdateNotice
import gomeng.dev.stashplayer.core.network.isUpdateStorageFailure
import gomeng.dev.stashplayer.core.ui.components.openSupportUrl
import gomeng.dev.stashplayer.design.LocalSnackbarHostState
import gomeng.dev.stashplayer.design.StashAction
import gomeng.dev.stashplayer.design.StashDialog
import gomeng.dev.stashplayer.design.StashTextAction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun SupportSettingsContent(
    availableUpdateNotice: AppUpdateNotice?,
    onUpdateNoticeChange: (AppUpdateNotice?) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val version = remember(context) { currentAppVersionName(context) }
    val scope = rememberCoroutineScope()
    val checker = remember { AppUpdateChecker() }
    val host = LocalSnackbarHostState.current
    val divider = MiuixTheme.colorScheme.dividerLine
    var checking by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf<AppUpdateNotice?>(null) }
    var downloading by remember { mutableStateOf(false) }
    fun show(message: String) {
        scope.launch {
            host.newestSnackbarData()?.dismiss()
            host.showSnackbar(message)
        }
    }
    fun open(url: String) {
        openSupportUrl(context, url)?.let(::show)
    }
    fun check() {
        if (checking || downloading) return
        checking = true
        scope.launch {
            try {
                val notice = checker.checkForUpdate(version)
                onUpdateNoticeChange(notice)
                show(
                    if (notice == null) resources.getString(R.string.settings_support_update_current, version)
                    else resources.getString(R.string.settings_support_update_available, notice.latestVersionName, version),
                )
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                show(resources.getString(R.string.settings_support_update_failed))
            } finally {
                checking = false
            }
        }
    }

    PhoneSettingCard {
        PhoneSettingAction(
            SupportSettingCopy.versionTitle,
            icon = Icons.Outlined.Inventory2,
            value = "v$version",
        ) {
            if (availableUpdateNotice == null) open(SupportSettingCopy.releasesUrl) else notes = availableUpdateNotice
        }
        HorizontalDivider(Modifier.padding(start = 50.dp, end = 16.dp), color = divider)
        PhoneSettingAction(
            SupportSettingCopy.updateCheckTitle,
            enabled = !checking && !downloading,
            value = when {
                checking -> stringResource(R.string.settings_support_update_checking)
                availableUpdateNotice != null -> stringResource(R.string.settings_new_version)
                else -> null
            },
            icon = Icons.Outlined.Refresh, onClick = ::check,
        )
        HorizontalDivider(Modifier.padding(start = 50.dp, end = 16.dp), color = divider)
        PhoneSettingAction(SupportSettingCopy.issueTitle, icon = Icons.Outlined.Feedback) { open(SupportSettingCopy.issuesUrl) }
    }
    if (availableUpdateNotice != null) {
        UpdateActions(
            availableUpdateNotice, onOpenNotes = { notes = availableUpdateNotice },
            onOpenRelease = { open(availableUpdateNotice.releaseUrl) },
            onTransfer = { downloading = it }, show = ::show,
        )
    }
    notes?.let { notice ->
        AppUpdateChangelogDialog(
            notice, onOpenRelease = {
                notes = null
                open(notice.releaseUrl)
            },
            onDismiss = { notes = null },
        )
    }
}

@Composable
private fun UpdateActions(
    notice: AppUpdateNotice,
    onOpenNotes: () -> Unit,
    onOpenRelease: () -> Unit,
    onTransfer: (Boolean) -> Unit,
    show: (String) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val installer = remember { AppUpdateInstaller() }
    val progress = remember(notice) { MutableStateFlow<Int?>(null) }
    val percent by progress.collectAsStateWithLifecycle()
    var transfer by remember { mutableStateOf<Job?>(null) }
    var permission by remember { mutableStateOf(false) }
    var awaitingPermission by remember { mutableStateOf(false) }
    LifecycleResumeEffect(context, installer) {
        if (awaitingPermission) {
            awaitingPermission = false
            val allowed = installer.canRequestPackageInstalls(context)
            val result = if (allowed) R.string.settings_update_install_ready else R.string.settings_support_update_install_permission_required
            show(resources.getString(result))
        }
        onPauseOrDispose { }
    }
    fun download() {
        if (transfer != null) return
        val asset = notice.apkAsset ?: return onOpenRelease()
        if (!installer.canRequestPackageInstalls(context)) {
            permission = true
            return
        }
        progress.value = null
        onTransfer(true)
        transfer = scope.launch {
            var failure = R.string.settings_support_update_download_failed
            try {
                val apk = installer.downloadApk(context, asset) { progress.value = it }
                failure = R.string.settings_update_install_failed
                installer.launchInstaller(context, apk)
                show(resources.getString(R.string.settings_support_update_install_started))
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                if (error.isUpdateStorageFailure()) failure = R.string.settings_update_storage_full
                if (isActive) show(resources.getString(failure))
            } finally {
                transfer = null
                onTransfer(false)
            }
        }
    }
    PhoneSettingCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.settings_support_update_available, notice.latestVersionName, notice.currentVersionName),
                style = MiuixTheme.textStyles.main,
            )
            if (transfer != null) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), progress = percent?.div(100f))
                Text(
                    percent?.let { stringResource(R.string.settings_update_progress, it) }
                        ?: stringResource(R.string.settings_support_update_downloading),
                    style = MiuixTheme.textStyles.body2,
                )
                StashTextAction({
                    transfer?.cancel()
                    show(resources.getString(R.string.settings_update_cancelled))
                }) { Text(stringResource(R.string.settings_update_cancel)) }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StashTextAction(onOpenNotes, Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_support_update_changelog_action))
                    }
                    StashAction(::download, Modifier.weight(1f), cornerRadius = 25.dp) {
                        Text(
                            stringResource(
                                if (notice.apkAsset == null) R.string.settings_support_update_open_action
                                else R.string.settings_update_install,
                            ),
                        )
                    }
                }
            }
        }
    }
    if (permission) StashDialog(
        onDismissRequest = { permission = false },
        title = { Text(stringResource(R.string.settings_update_install)) },
        text = { Text(stringResource(R.string.settings_update_permission)) },
        confirmButton = {
            StashAction({
                permission = false
                try {
                    installer.openUnknownAppSourcesSettings(context)
                    awaitingPermission = true
                } catch (_: RuntimeException) {
                    show(resources.getString(R.string.settings_support_link_open_failed))
                }
            }) { Text(stringResource(R.string.lan_settings)) }
        },
        dismissButton = {
            StashTextAction({ permission = false }) { Text(stringResource(R.string.renewal_cancel)) }
        },
    )
}

internal fun currentAppVersionName(context: Context): String {
    val fallback = context.getString(R.string.settings_support_unknown_version)
    return runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: fallback
    }.getOrDefault(fallback)
}

@Composable
internal fun AppUpdateChangelogDialog(
    notice: AppUpdateNotice,
    onOpenRelease: () -> Unit,
    onDismiss: () -> Unit,
) {
    StashDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    R.string.settings_support_update_changelog_title,
                    notice.latestVersionName,
                ),
            )
        },
        text = {
            Text(
                text = notice.changelog?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.settings_support_update_changelog_empty),
            )
        },
        confirmButton = {
            StashTextAction(onClick = onOpenRelease) {
                Text(stringResource(R.string.settings_support_update_open_action))
            }
        },
        dismissButton = {
            StashTextAction(onClick = onDismiss) {
                Text(stringResource(R.string.settings_support_update_changelog_close))
            }
        },
    )
}
