package gomeng.dev.stashplayer.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.network.SavedServerState
import gomeng.dev.stashplayer.core.network.ServerCredentialIssue
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.design.StashAction
import gomeng.dev.stashplayer.design.StashTextAction
import gomeng.dev.stashplayer.feature.setup.ServerSetupRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private sealed interface Access {
    data object Pending : Access
    data object RequestLan : Access
    data class Connected(val profile: StashServerProfile?) : Access
}

/** Resolve permission before probing a local primary, and before using a selected local backup. */
private fun StashSettingsRepository.resolveAccess(profile: StashServerProfile?, lan: LocalNetworkAccess): Flow<Access> =
    flow {
        if (profile != null && lan.blocked(profile.baseUrl)) {
            emit(Access.RequestLan)
            return@flow
        }
        // Show the selected tab and its local data while the primary is being probed.
        if (profile != null && profile.fallbackBaseUrl.isNotBlank()) emit(Access.Connected(null))
        reachableProfile(profile).distinctUntilChanged().collect { active ->
            if (active != null && active.baseUrl != profile?.baseUrl && lan.blocked(active.baseUrl)) {
                emit(Access.RequestLan)
            } else {
                emit(Access.Connected(active))
            }
        }
    }

@Composable
internal fun ServerAccessGate(
    state: SavedServerState,
    repository: StashSettingsRepository,
    isFoldLikeLayout: Boolean,
    save: suspend (StashServerProfile, Boolean) -> Unit,
    content: @Composable (StashServerProfile?) -> Unit,
) {
    when (state.issue) {
        ServerCredentialIssue.StorageUnavailable -> {
            AccessMessage(stringResource(R.string.connection_title), stringResource(R.string.credentials_locked)) {
                StashAction(repository::retryServerCredentials, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.renewal_retry))
                }
            }
            return
        }
        ServerCredentialIssue.ReauthenticationRequired -> {
            ServerSetupRoute(isFoldLikeLayout, save, onContinue = {}, recovering = true)
            return
        }
        null -> Unit
    }
    val lan = rememberLocalNetworkAccess()
    val access by remember(state.profile, lan.granted, repository) {
        repository.resolveAccess(state.profile, lan)
    }.collectAsStateWithLifecycle(initialValue = Access.Pending)
    when (val resolved = access) {
        Access.Pending -> Unit
        is Access.Connected -> content(resolved.profile)
        Access.RequestLan -> {
            var switching by rememberSaveable { mutableStateOf(false) }
            if (switching) {
                BackHandler { switching = false }
                ServerSetupRoute(
                    isFoldLikeLayout, save, onContinue = { switching = false },
                    onCancel = { switching = false },
                )
            } else {
                AccessMessage(
                    stringResource(R.string.lan_access_title),
                    stringResource(if (lan.denied) R.string.lan_access_denied else R.string.lan_access_reason),
                ) {
                    StashAction(lan.request, Modifier.fillMaxWidth()) { Text(stringResource(R.string.lan_allow)) }
                    if (lan.denied) StashTextAction(lan.openSettings, Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.lan_settings))
                    }
                    StashTextAction({ switching = true }, Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.lan_change_server))
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessMessage(title: String, message: String, actions: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState()).padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Card(Modifier.widthIn(max = 520.dp).fillMaxWidth(), cornerRadius = 21.dp) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(title, style = MiuixTheme.textStyles.title3)
                Text(message, style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceSecondary)
                actions()
            }
        }
    }
}
