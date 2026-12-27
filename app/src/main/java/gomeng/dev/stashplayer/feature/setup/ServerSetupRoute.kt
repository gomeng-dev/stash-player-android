package gomeng.dev.stashplayer.feature.setup

import gomeng.dev.stashplayer.app.stashSettings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.security.DeviceAuthenticationAvailability
import gomeng.dev.stashplayer.core.security.shouldShowBiometricOnboardingPrompt
import gomeng.dev.stashplayer.design.StashAction
import gomeng.dev.stashplayer.design.StashDialog
import gomeng.dev.stashplayer.design.StashTextAction
import gomeng.dev.stashplayer.feature.security.deviceAuthenticationAvailabilityDescriptionRes
import gomeng.dev.stashplayer.feature.security.rememberDeviceAuthenticationAvailability
import gomeng.dev.stashplayer.feature.security.rememberDeviceAuthenticationLauncher
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ServerSetupRoute(
    isFoldLikeLayout: Boolean,
    onSaveVerified: suspend (StashServerProfile, Boolean) -> Unit,
    onContinue: () -> Unit,
    initial: StashServerProfile? = null,
    recovering: Boolean = false,
    onCancel: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val repository = context.stashSettings
    val lock by repository.biometricAppLockEnabled.collectAsStateWithLifecycle(initialValue = null)
    val authentication = rememberDeviceAuthenticationAvailability()
    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (isFoldLikeLayout) 32.dp else 18.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 580.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                stringResource(R.string.connection_title),
                fontSize = 30.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 6.dp),
            )
            if (recovering) Text(stringResource(R.string.connection_recover), color = MiuixTheme.colorScheme.error)
            ServerConnectionForm(setup = true, initial = initial, requireVerification = recovering) { profile, verified ->
                val offer = shouldShowBiometricOnboardingPrompt(
                    connectionSaved = verified,
                    appLockEnabled = lock != false,
                    deviceAuthenticationAvailability = authentication,
                )
                onSaveVerified(profile, offer)
                onContinue()
            }
            if (onCancel != null) {
                StashTextAction(onCancel, Modifier.fillMaxWidth()) { Text(stringResource(R.string.renewal_cancel)) }
            }
        }
    }
}

@Composable
internal fun BiometricOnboardingOffer(
    repository: StashSettingsRepository,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val availability = rememberDeviceAuthenticationAvailability()
    var message by remember { mutableStateOf<String?>(null) }
    val authenticate = rememberDeviceAuthenticationLauncher(
        onAuthenticated = {
            scope.launch {
                repository.setBiometricAppLockEnabled(true)
                onDismiss()
            }
        },
        onAuthenticationError = { message = it.toString() },
    )
    StashDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.setup_biometric_offer_title), style = MiuixTheme.textStyles.title3) },
        text = {
            Text(
                message ?: stringResource(deviceAuthenticationAvailabilityDescriptionRes(availability)),
                style = MiuixTheme.textStyles.body2,
                color = if (message == null) MiuixTheme.colorScheme.onSurfaceSecondary else MiuixTheme.colorScheme.error,
            )
        },
        confirmButton = {
            StashAction(
                onClick = { authenticate?.invoke() },
                enabled = availability == DeviceAuthenticationAvailability.Available && authenticate != null,
            ) { Text(stringResource(R.string.setup_biometric_offer_enable_button)) }
        },
        dismissButton = {
            StashTextAction(onDismiss) { Text(stringResource(R.string.setup_biometric_offer_later_button)) }
        },
    )
}
