package gomeng.dev.stashplayer.feature.settings

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.stashSettings
import gomeng.dev.stashplayer.core.security.DeviceAuthenticationAvailability
import gomeng.dev.stashplayer.core.security.RecentsPrivacyProtection
import gomeng.dev.stashplayer.core.security.resolveRecentsPrivacyProtection
import gomeng.dev.stashplayer.design.LocalSnackbarHostState
import gomeng.dev.stashplayer.design.ModalBottomSheet
import gomeng.dev.stashplayer.feature.security.deviceAuthenticationAvailabilityDescriptionRes
import gomeng.dev.stashplayer.feature.security.rememberDeviceAuthenticationAvailability
import gomeng.dev.stashplayer.feature.security.rememberDeviceAuthenticationLauncher
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class SecurityPage { Preview, Backup }

@Composable
internal fun SecuritySettingsContent(onLockNow: (() -> Unit)? = null) {
    val context = LocalContext.current
    val repository = context.stashSettings
    val lock by repository.biometricAppLockEnabled.collectAsStateWithLifecycle(initialValue = null)
    val hideRecent by repository.recentAppsPrivacyEnabled.collectAsStateWithLifecycle(initialValue = null)
    val availability = rememberDeviceAuthenticationAvailability()
    val available = availability == DeviceAuthenticationAvailability.Available
    val snackbar = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()
    var page by rememberSaveable { mutableStateOf<SecurityPage?>(null) }
    val save = rememberPreferenceWriter()
    val enabledStatus = stringResource(R.string.settings_biometric_app_lock_enabled_status)
    val disabledStatus = stringResource(R.string.settings_biometric_app_lock_disabled_status)
    val authenticate = rememberDeviceAuthenticationLauncher(
        onAuthenticated = {
            save {
                repository.setBiometricAppLockEnabled(true)
                snackbar.showSnackbar(enabledStatus)
            }
        },
        onAuthenticationError = { message -> scope.launch { snackbar.showSnackbar(message.toString()) } },
    )
    val setHidden: (Boolean) -> Unit = { enabled -> save { repository.setRecentAppsPrivacyEnabled(enabled) } }

    PhoneSettingCard {
        PhoneSettingSwitch(
            title = R.string.renewal_preferences_app_lock,
            modifier = Modifier.settingTarget(BiometricAppLockSettingCopy.title),
            description = if (available) R.string.renewal_preferences_auth_required
                else deviceAuthenticationAvailabilityDescriptionRes(availability),
            checked = lock == true,
            enabled = lock == true || lock != null && available && authenticate != null,
            icon = Icons.Outlined.Lock,
        ) { enabled ->
            if (enabled) {
                authenticate?.invoke()
            } else {
                save {
                    repository.setBiometricAppLockEnabled(false)
                    snackbar.showSnackbar(disabledStatus)
                }
            }
        }
        if (lock == true && onLockNow != null) {
            PhoneSettingAction(
                title = R.string.renewal_preferences_lock_now, icon = Icons.Outlined.Fingerprint,
                enabled = available, onClick = onLockNow,
            )
        }
        PhoneSettingSwitch(
            title = RecentAppsPrivacySettingCopy.title,
            checked = hideRecent == true,
            enabled = hideRecent != null,
            icon = Icons.Outlined.VisibilityOff,
            onCheckedChange = setHidden,
        )
        PhoneSettingAction(
            title = R.string.renewal_preferences_recent_preview, icon = Icons.Outlined.Apps,
        ) { page = SecurityPage.Preview }
        PhoneSettingAction(
            title = R.string.renewal_preferences_backup,
            modifier = Modifier.settingTarget(R.string.settings_backup_exclusion),
            value = stringResource(R.string.renewal_preferences_exclusions), icon = Icons.Outlined.CloudOff,
        ) { page = SecurityPage.Backup }
    }
    when (page) {
        SecurityPage.Preview -> SecuritySheet(R.string.renewal_preferences_recent_preview, { page = null }) {
            RecentPreview(hideRecent, setHidden)
        }
        SecurityPage.Backup -> SecuritySheet(R.string.renewal_preferences_backup, { page = null }) {
            BackupExclusions()
        }
        null -> Unit
    }
}

@Composable
private fun SecuritySheet(
    @StringRes title: Int,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.background) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp).padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(title), Modifier.weight(1f).padding(start = 6.dp),
                    fontSize = 20.sp, color = colors.onSurface, fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, stringResource(R.string.settings_support_update_changelog_close))
                }
            }
            content()
        }
    }
}

@Composable
private fun ColumnScope.RecentPreview(hidden: Boolean?, onChange: (Boolean) -> Unit) {
    val colors = MiuixTheme.colorScheme
    val protection = resolveRecentsPrivacyProtection(hidden == true, Build.VERSION.SDK_INT)
    val description = when (protection) {
        RecentsPrivacyProtection.None -> R.string.renewal_preferences_recent_visible
        RecentsPrivacyProtection.RecentsScreenshotDisabled -> R.string.renewal_preferences_recent_hidden
        RecentsPrivacyProtection.SecureWindowFlag -> R.string.renewal_preferences_recent_secure
    }
    // Never capture a real screen or use a private library thumbnail for this illustration.
    Column(
        Modifier.align(Alignment.CenterHorizontally).size(155.dp, 177.dp)
            .background(colors.surface, RoundedCornerShape(21.dp)).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        if (hidden != false) {
            Icon(Icons.Outlined.VisibilityOff, null, Modifier.size(34.dp), tint = colors.primary)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.ic_launcher), null, Modifier.size(19.dp).clip(RoundedCornerShape(5.dp)))
                Text(stringResource(R.string.renewal_library_brand), fontWeight = FontWeight.Bold)
            }
            Box(
                Modifier.size(128.dp, 80.dp).background(
                    Brush.linearGradient(listOf(colors.primary.copy(alpha = .58f), colors.primary)),
                    RoundedCornerShape(12.dp),
                ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.PlayCircleOutline, null, Modifier.size(32.dp), tint = Color.White)
            }
        }
    }
    PhoneSettingCard {
        PhoneSettingSwitch(
            title = RecentAppsPrivacySettingCopy.title,
            modifier = Modifier.testTag("settings-recents-preview-switch"),
            checked = hidden == true, enabled = hidden != null,
            icon = Icons.Outlined.VisibilityOff, onCheckedChange = onChange,
        )
    }
    Text(
        stringResource(description), Modifier.padding(horizontal = 10.dp), style = MiuixTheme.textStyles.body2,
        color = colors.onSurfaceVariantSummary,
    )
}

@Composable
private fun BackupExclusions() {
    var transfer by rememberSaveable { mutableStateOf(false) }
    val auto = R.string.renewal_preferences_auto_backup
    val device = R.string.renewal_preferences_transfer
    PhoneSettingCard {
        PhoneSettingChoice(
            title = R.string.renewal_preferences_exclusions,
            labels = listOf(auto, device), selected = if (transfer) device else auto,
            description = if (transfer) R.string.renewal_preferences_transfer_excluded
                else R.string.renewal_preferences_backup_excluded,
        ) { selected -> transfer = selected == device }
    }
}
