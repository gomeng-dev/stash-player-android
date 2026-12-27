package gomeng.dev.stashplayer.feature.setup

import androidx.compose.ui.platform.LocalResources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.rememberLocalNetworkAccess
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashLoginClient
import gomeng.dev.stashplayer.core.network.StashServerAuthMode
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.design.LocalSnackbarHostState
import gomeng.dev.stashplayer.design.StashAction
import gomeng.dev.stashplayer.design.StashDialog
import gomeng.dev.stashplayer.design.StashTextAction
import gomeng.dev.stashplayer.feature.settings.settingTarget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import androidx.compose.ui.text.font.FontWeight
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Kept in memory only. No password, key, session or username can reach a saved instance bundle. */
private class ConnectionFields(private val initial: StashServerProfile?) {
    val name = TextFieldState(initial?.name ?: "Home")
    val url = TextFieldState(initial?.baseUrl.orEmpty())
    val backup = TextFieldState(initial?.fallbackBaseUrl.orEmpty())
    val key = TextFieldState(initial?.apiKey.orEmpty())
    val username = TextFieldState(initial?.username.orEmpty())
    val password = TextFieldState(initial?.password.orEmpty())
    var mode by mutableStateOf(
        when (initial?.authMode) {
            StashServerAuthMode.None -> SetupAuthMode.LinkOnly
            StashServerAuthMode.SessionCookie -> SetupAuthMode.Password
            else -> SetupAuthMode.ApiKey
        },
    )

    fun snapshot() = StashServerProfile(
        name = name.text.toString(),
        baseUrl = url.text.toString(),
        fallbackBaseUrl = backup.text.toString(),
        apiKey = key.text.toString(),
        username = username.text.toString(),
        password = password.text.toString(),
        allowInsecureLocalApiKey = initial?.allowInsecureLocalApiKey ?: true,
    ).selectedCredentials(mode)
}

private enum class Operation { VerifyAndSave, Save, Test }

@Composable
internal fun ServerConnectionForm(
    setup: Boolean,
    initial: StashServerProfile?,
    requireVerification: Boolean = false,
    save: suspend (StashServerProfile, Boolean) -> Unit,
) {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val feedback = LocalSnackbarHostState.current
    val access = rememberLocalNetworkAccess()
    val focusManager = LocalFocusManager.current
    // An automatic cookie rotation must not replace an edit in progress.
    val fields = remember(initial?.copy(sessionCookie = "")) { ConnectionFields(initial) }
    val mode = fields.mode
    val profile = fields.snapshot()
    var busy by remember { mutableStateOf(false) }
    var error by remember(profile) { mutableStateOf<Int?>(null) }
    var status by remember(profile) { mutableStateOf<String?>(null) }
    var confirmation by remember(profile) { mutableStateOf<Operation?>(null) }
    var pending by remember(profile) { mutableStateOf<Operation?>(null) }
    val colors = MiuixTheme.colorScheme

    fun submit(operation: Operation, confirmed: Boolean = false) {
        if (busy) return
        status = null
        pending = null
        error = profile.connectionError()
        if (error != null) return
        if (!confirmed && profile.newCredentialDestinations(initial, operation != Operation.Test).isNotEmpty()) {
            // The address editor must not reopen the keyboard beneath a repeated confirmation.
            focusManager.clearFocus()
            confirmation = operation
            return
        }
        val test = operation != Operation.Save
        val login = mode == SetupAuthMode.Password
        busy = true
        scope.launch {
            var failure = R.string.connection_unavailable
            try {
                if ((test || login) && access.blocked(profile.baseUrl)) {
                    pending = operation
                    return@launch
                }
                status = resources.getString(
                    if (login || test) R.string.settings_connection_testing else R.string.settings_save_in_progress,
                )
                val authenticated = if (login) {
                    failure = R.string.connection_login_error
                    val session = StashLoginClient().loginWithPassword(profile.baseUrl, profile.username, profile.password)
                    profile.copy(sessionCookie = session.sessionCookie)
                } else profile
                if (test) {
                    failure = R.string.connection_unavailable
                    val version = StashGraphQlClient(authenticated).testConnection()
                    status = resources.getString(R.string.settings_connection_success, version)
                }
                if (operation != Operation.Test) {
                    failure = R.string.credentials_save_error
                    save(authenticated, test)
                    status = null
                    // Setup navigates away. An editor remains open and must not stay busy
                    // while the user reads confirmation of the previous save.
                    if (!setup) scope.launch { feedback.showSnackbar(resources.getString(R.string.connection_saved)) }
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                // Network errors may embed a URL or credentials. Use the stage-specific local message.
                status = null
                error = failure
            } finally {
                busy = false
            }
        }
    }

    LaunchedEffect(access.granted, pending) {
        if (access.granted) pending?.let { submit(it, confirmed = true) }
    }

    confirmation?.let { operation ->
        val recipients = profile.newCredentialDestinations(initial, operation != Operation.Test)
        StashDialog(
            onDismissRequest = { confirmation = null },
            title = { Text(stringResource(R.string.connection_redirect_confirm), style = MiuixTheme.textStyles.title3) },
            text = { Text(stringResource(R.string.connection_redirect_body, recipients.joinToString("\n"))) },
            confirmButton = {
                StashAction({
                    confirmation = null
                    submit(operation, confirmed = true)
                }) { Text(stringResource(R.string.connection_continue)) }
            },
            dismissButton = {
                StashTextAction({ confirmation = null }) { Text(stringResource(R.string.renewal_cancel)) }
            },
        )
    }

    Text(
        stringResource(if (setup) R.string.connection_start else R.string.connection_profile),
        modifier = Modifier.padding(horizontal = 6.dp).settingTarget(R.string.settings_stash_server_section_title),
        style = MiuixTheme.textStyles.body2,
        fontWeight = FontWeight.Medium,
        color = colors.onSurfaceSecondary,
    )
    Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 21.dp) {
        ServerField(fields.name, R.string.connection_name, R.string.settings_server_name_label, !busy, divider = false)
        ServerField(
            fields.url, R.string.connection_location, R.string.settings_server_url_label,
            !busy, hint = "home.example", keyboardType = KeyboardType.Uri,
        )
        if (!setup) ServerField(
            fields.backup, R.string.connection_backup, R.string.settings_fallback_server_url_label,
            !busy, hint = stringResource(R.string.connection_optional), keyboardType = KeyboardType.Uri,
        )
    }
    AuthenticationChoices(mode, !busy) { fields.mode = it }
    if (setup || mode != SetupAuthMode.LinkOnly) {
        Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 21.dp) {
            if (mode == SetupAuthMode.ApiKey) {
                ServerField(
                    fields.key, R.string.settings_api_key_label, R.string.settings_api_key_label,
                    !busy, secret = true, divider = false,
                )
            } else {
                ServerField(
                    fields.username, R.string.connection_user, R.string.setup_username_label,
                    !busy, divider = false,
                )
                ServerField(fields.password, R.string.setup_password_label, R.string.setup_password_label, !busy, secret = true)
            }
        }
    }
    Text(
        stringResource(
            when (mode) {
                SetupAuthMode.LinkOnly -> R.string.setup_auth_mode_link_only_description
                SetupAuthMode.ApiKey -> R.string.setup_auth_mode_api_key_description
                SetupAuthMode.Password -> R.string.setup_auth_mode_password_description
            },
        ),
        modifier = Modifier.padding(horizontal = 6.dp),
        color = colors.onSurfaceSecondary,
        style = MiuixTheme.textStyles.footnote1,
    )
    if (mode != SetupAuthMode.LinkOnly &&
        listOf(profile.normalizedBaseUrl(), profile.normalizedFallbackBaseUrl()).any { it.startsWith("http://") }
    ) {
        Text(stringResource(R.string.connection_insecure), color = colors.error, style = MiuixTheme.textStyles.footnote1)
    }
    if (pending != null && !access.granted) {
        Text(
            stringResource(if (access.denied) R.string.lan_access_denied else R.string.lan_access_reason),
            color = colors.onSurfaceSecondary, style = MiuixTheme.textStyles.body2,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StashAction(access.request) { Text(stringResource(R.string.lan_allow)) }
            if (access.denied) StashTextAction(access.openSettings) { Text(stringResource(R.string.lan_settings)) }
        }
    }
    val note = error?.let { stringResource(it) } ?: status
    if (note != null) {
        Text(
            note, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = if (error != null) colors.error else colors.primary,
            style = MiuixTheme.textStyles.body2,
        )
    }
    val primary: @Composable (Modifier) -> Unit = { modifier ->
        StashAction(
            onClick = {
                submit(if (setup || mode == SetupAuthMode.Password) Operation.VerifyAndSave else Operation.Save)
            },
            enabled = !busy, cornerRadius = 26.dp,
            modifier = modifier.settingTarget(R.string.settings_save_button),
            insideMargin = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
        ) {
            Text(
                stringResource(if (setup) R.string.connection_test_save else R.string.settings_save_button),
                textAlign = TextAlign.Center, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            )
        }
    }
    val secondary: @Composable (Modifier) -> Unit = { modifier ->
        StashAction(
            colors = ButtonDefaults.buttonColors(
                color = colors.surfaceContainerHigh, contentColor = colors.onSurface,
                disabledColor = colors.surfaceContainerHigh, disabledContentColor = colors.disabledOnSurface,
            ),
            onClick = { submit(if (setup) Operation.Save else Operation.Test) },
            enabled = !busy && (!setup || (shouldAllowUntestedSetupSave(mode) && profile.isConfigured())),
            modifier = modifier.settingTarget(R.string.settings_connection_test_button),
            insideMargin = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
            cornerRadius = 26.dp,
        ) {
            Text(
                stringResource(if (setup) R.string.connection_skip else R.string.settings_connection_test_button),
                textAlign = TextAlign.Center, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            )
        }
    }
    if (requireVerification) {
        primary(Modifier.fillMaxWidth())
    } else if (LocalDensity.current.fontScale > 1.3f) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            primary(Modifier.fillMaxWidth())
            secondary(Modifier.fillMaxWidth())
        }
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            primary(Modifier.weight(if (setup) 1.05f else 0.89f))
            secondary(Modifier.weight(if (setup) 0.95f else 1.11f))
        }
    }
}
