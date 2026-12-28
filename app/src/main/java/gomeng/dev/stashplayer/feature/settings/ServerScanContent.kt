package gomeng.dev.stashplayer.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.app.findHostActivity
import gomeng.dev.stashplayer.app.stashSettings
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashJob
import gomeng.dev.stashplayer.core.network.StashJobStatus
import gomeng.dev.stashplayer.core.network.StashScanFavorites
import gomeng.dev.stashplayer.core.network.StashScanOptions
import gomeng.dev.stashplayer.core.network.StashServerDirectory
import gomeng.dev.stashplayer.core.network.StashServerLibrarySettings
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.network.isValidStashScanPath
import gomeng.dev.stashplayer.core.ui.components.AdaptiveActionPair
import gomeng.dev.stashplayer.core.network.localStorageScope
import gomeng.dev.stashplayer.core.network.redactStashCredentialText
import gomeng.dev.stashplayer.design.ModalBottomSheet
import gomeng.dev.stashplayer.design.StashAction
import gomeng.dev.stashplayer.design.StashDialog
import gomeng.dev.stashplayer.design.StashSwitch
import gomeng.dev.stashplayer.design.StashTextAction
import java.io.IOException
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class ScanPrompt { Full, Pick }

private data class ScanSubmission(
    val id: String,
    val paths: List<String>?,
    val settings: StashServerLibrarySettings,
    val status: StashJobStatus = StashJobStatus.Ready,
)

// A metadata scan can outlive its settings screen. Retain only its submission state per
// account, so returning through a different tab or fallback URL cannot submit it twice.
private class ScanRequests : ViewModel() {
    val submitting = mutableStateOf(false)
    val submitError = mutableStateOf<Int?>(null)
    val submissions = mutableStateOf<List<ScanSubmission>>(emptyList())
    val refreshQueue = mutableIntStateOf(0)
}

/** One lifetime for the server, its fallback address, and the requests made on its behalf. */
private class ServerScanState(
    private val scope: CoroutineScope,
    private val repository: StashSettingsRepository,
    private val requests: ScanRequests,
    val profile: StashServerProfile?,
    runtime: StashServerProfile?,
) {
    val client = runtime?.takeIf {
        profile != null && profile.isConfigured() && it.isConfigured() &&
            (profile == it || it == profile.fallbackProfile())
    }?.let { StashGraphQlClient(it) }

    var settings by mutableStateOf<StashServerLibrarySettings?>(null)
        private set
    var loadFailed by mutableStateOf(false)
        private set
    var saving by mutableStateOf(false)
        private set
    var saveMessage by mutableStateOf<Int?>(null)
        private set
    var favorites by mutableStateOf<List<String>>(emptyList())
        private set
    var favoritesReady by mutableStateOf(false)
        private set
    var favoriteFailed by mutableStateOf(false)
        private set
    var favoriteSaving by mutableStateOf(false)
        private set
    var jobs by mutableStateOf<List<StashJob>>(emptyList())
        private set
    private var observedRevision by mutableIntStateOf(-1)
    val queueReady: Boolean get() = observedRevision == refreshQueue
    var queueFailed by mutableStateOf(false)
        private set
    var submitting by requests.submitting
        private set
    var submitError by requests.submitError
        private set
    var submissions by requests.submissions
        private set
    var refreshSettings by mutableIntStateOf(0)
    var refreshFavorites by mutableIntStateOf(0)
    var refreshQueue by requests.refreshQueue
    var prompt by mutableStateOf<ScanPrompt?>(null)
    private var missingJobId: String? = null

    val canEdit: Boolean get() = client != null && settings != null && !saving && !submitting
    val canScan: Boolean get() = canEdit && StashScanFavorites.canSubmit(
        running = submitting,
        pendingJob = submissions.firstOrNull { it.status.active }?.id,
        queueLoading = !queueReady,
        queueError = if (queueFailed) "unavailable" else null,
        jobs = jobs,
    )

    suspend fun load() {
        if (client == null) return
        loadFailed = false
        try {
            val loaded = client.findServerLibrarySettings()
            currentCoroutineContext().ensureActive()
            settings = loaded.copy(libraryPaths = loaded.libraryPaths.distinct())
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            loadFailed = true
        }
    }

    suspend fun observeFavorites() {
        if (profile == null) return
        favoriteFailed = false
        try {
            repository.scanFavorites(profile).collect {
                favorites = it
                favoritesReady = true
            }
        } catch (_: IOException) {
            favoriteFailed = true
        }
    }

    fun toggleFavorite(path: String) {
        if (profile == null || client == null || favoriteSaving || !favoritesReady) return
        if (!isValidStashScanPath(path)) {
            favoriteFailed = true
            return
        }
        val add = path !in favorites
        favoriteSaving = true
        favoriteFailed = false
        scope.launch {
            try {
                repository.setScanFavorite(profile, path, add)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                favoriteFailed = true
            } finally {
                favoriteSaving = false
            }
        }
    }

    suspend fun observeQueue() {
        if (client == null) return
        val revision = refreshQueue
        observedRevision = -1
        queueFailed = false
        while (true) {
            val pending = submissions.firstOrNull { it.status.active }
            try {
                val latest = client.findJobQueue()
                // Completed jobs often leave the queue. Ask for this exact submitted ID
                // before deciding its status or enabling any further scans.
                val status = pending?.let { request ->
                    latest.firstOrNull { it.id == request.id }?.status ?: client.findJobStatus(request.id)
                }
                currentCoroutineContext().ensureActive()
                if (refreshQueue != revision) return
                if (pending != null && status != null) {
                    // A just-created job may be missing from both reads on a busy server.
                    if (status == StashJobStatus.Missing && missingJobId != pending.id) {
                        missingJobId = pending.id
                    } else {
                        missingJobId = null
                        submissions = submissions.map { if (it.id == pending.id) it.copy(status = status) else it }
                    }
                }
                jobs = latest
                observedRevision = revision
                queueFailed = false
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                queueFailed = true
            }
            delay(2_000)
        }
    }

    fun save(updated: StashServerLibrarySettings) {
        val previous = settings ?: return
        if (client == null || !canEdit || previous == updated) return
        val folderPolicyChanged = previous.createGalleriesFromFolders != updated.createGalleriesFromFolders
        saving = true
        saveMessage = null
        settings = updated
        scope.launch {
            try {
                if (folderPolicyChanged) {
                    val saved = client.setCreateGalleriesFromFolders(updated.createGalleriesFromFolders)
                    settings = updated.copy(createGalleriesFromFolders = saved.createGalleriesFromFolders)
                } else {
                    client.setScanOptions(updated.scanOptions)
                }
                saveMessage = R.string.settings_server_library_update_saved
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                settings = previous
                saveMessage = R.string.renewal_scan_restored
            } finally {
                saving = false
            }
        }
    }

    fun open(type: ScanPrompt) {
        if (!canScan) return
        submitError = null
        prompt = type
    }

    fun submit(paths: List<String>? = null) {
        val snapshot = settings ?: return
        if (!canScan || client == null) return
        val selection = paths?.distinct()
        if (selection != null && (selection.isEmpty() || !selection.all(::isValidStashScanPath))) {
            submitError = R.string.renewal_scan_invalid_path
            return
        }
        submitting = true
        submitError = null
        requests.viewModelScope.launch {
            try {
                val id = client.scanMetadata(snapshot.scanOptions, selection)
                currentCoroutineContext().ensureActive()
                submissions = listOf(ScanSubmission(id, selection, snapshot)) + submissions.filterNot { it.id == id }.take(7)
                missingJobId = null
                prompt = null
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                submitError = R.string.settings_server_metadata_scan_failed
            } finally {
                // A failed response can follow an accepted mutation. Invalidate even a newly
                // opened screen's pre-submission queue and refresh reads, never the mutation.
                refreshQueue++
                submitting = false
            }
        }
    }
}

@Composable
internal fun ServerScanContent() {
    val session = LocalStashSession.current
    val context = LocalContext.current
    val owner = LocalView.current.context.findHostActivity() as? ViewModelStoreOwner
        ?: checkNotNull(LocalViewModelStoreOwner.current)
    val requests = viewModel<ScanRequests>(owner, key = "metadata-scan:${session.saved?.localStorageScope()}") {
        ScanRequests()
    }
    key(session.saved, session.active) {
        val scope = rememberCoroutineScope()
        val state = remember { ServerScanState(scope, context.stashSettings, requests, session.saved, session.active) }
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        LaunchedEffect(state, state.refreshSettings) { state.load() }
        LaunchedEffect(state, state.refreshFavorites) { state.observeFavorites() }
        LaunchedEffect(state, lifecycle, state.refreshQueue) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { state.observeQueue() }
        }

        ScanActions(state)
        FavoriteFolders(state)
        ServerJobQueue(state)
        ScanSettings(state)
        when (state.prompt) {
            ScanPrompt.Full -> ConfirmFullScan(state)
            ScanPrompt.Pick -> ScanFolderPicker(state)
            null -> Unit
        }
    }
}

@Composable
private fun ScanActions(state: ServerScanState) {
    val profileName = state.profile?.name?.takeIf(String::isNotBlank)
        ?: stringResource(R.string.settings_server_library_section_title)
    Card(Modifier.fillMaxWidth().settingTarget(R.string.settings_server_library_section_title)) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.Dns, contentDescription = null, tint = MiuixTheme.colorScheme.primary)
                Text(
                    when {
                        state.client == null -> stringResource(R.string.settings_recommendation_no_stash_server)
                        state.loadFailed -> profileName
                        state.settings == null -> stringResource(R.string.settings_server_library_loading)
                        else -> stringResource(R.string.renewal_scan_online, profileName)
                    },
                    style = MiuixTheme.textStyles.main,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (state.loadFailed) {
                RetryScanRead(R.string.settings_server_library_load_failed) { state.refreshSettings++ }
            } else if (state.client != null && state.settings == null) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            ScanButtons(
                enabled = state.canScan,
                onFull = { state.open(ScanPrompt.Full) },
                onPick = { state.open(ScanPrompt.Pick) },
            )
            val submitted = state.submissions.firstOrNull()
            when {
                state.submitError != null -> ScanMessage(stringResource(requireNotNull(state.submitError)), error = true)
                state.submitting -> ScanMessage(stringResource(R.string.settings_server_metadata_scan_starting))
                submitted != null -> ScanMessage(stringResource(R.string.settings_server_metadata_scan_started, submitted.id))
                state.settings != null && !state.queueReady && !state.queueFailed ->
                    ScanMessage(stringResource(R.string.renewal_scan_check_queue))
                state.jobs.any { it.status.active } -> ScanMessage(stringResource(R.string.renewal_scan_queue_blocked))
            }
        }
    }
}

@Composable
internal fun ScanButtons(enabled: Boolean, onFull: () -> Unit, onPick: () -> Unit) {
    val padding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
    AdaptiveActionPair {
        StashAction(
            onClick = onFull,
            modifier = Modifier.heightIn(min = 48.dp).settingTarget(R.string.settings_server_scan_all_button),
            enabled = enabled,
            insideMargin = padding,
        ) {
            Text(stringResource(R.string.settings_server_scan_all_button), textAlign = TextAlign.Center)
        }
        Button(
            onClick = onPick,
            modifier = Modifier.heightIn(min = 48.dp).settingTarget(R.string.settings_server_selective_scan_button),
            enabled = enabled,
            insideMargin = padding,
        ) {
            Text(stringResource(R.string.settings_server_selective_scan_button), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ConfirmFullScan(state: ServerScanState) {
    StashDialog(
        onDismissRequest = { state.prompt = null },
        title = { Text(stringResource(ServerLibrarySettingsCopy.scanConfirmTitle)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.settings_server_metadata_scan_confirm_message))
                if (!state.canScan) ScanBlockReason(state)
            }
        },
        confirmButton = {
            StashAction(
                enabled = state.canScan,
                onClick = {
                    state.prompt = null
                    state.submit()
                },
            ) { Text(stringResource(ServerLibrarySettingsCopy.scanConfirm)) }
        },
        dismissButton = {
            StashTextAction(onClick = { state.prompt = null }) {
                Text(stringResource(ServerLibrarySettingsCopy.scanCancel))
            }
        },
    )
}

@Composable
private fun ScanBlockReason(state: ServerScanState) {
    when {
        state.submitting -> ScanMessage(stringResource(R.string.renewal_scan_confirm_submitting))
        state.queueFailed -> RetryScanRead(R.string.settings_server_job_queue_failed) { state.refreshQueue++ }
        !state.queueReady -> ScanMessage(stringResource(R.string.renewal_scan_check_queue))
        !state.canScan -> ScanMessage(stringResource(R.string.renewal_scan_queue_blocked))
    }
}

@Composable
private fun ScanMessage(label: String, error: Boolean = false) {
    Text(
        label,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MiuixTheme.textStyles.body2,
        color = if (error) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.onSurfaceSecondary,
    )
}

@Composable
private fun RetryScanRead(@StringRes failure: Int, retry: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { ScanMessage(stringResource(failure), error = true) }
        StashTextAction(onClick = retry, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.renewal_retry))
        }
    }
}

@Composable
private fun ScanHeading(@StringRes title: Int) {
    Text(
        text = stringResource(title),
        modifier = Modifier.settingTarget(title).semantics { heading() }.padding(start = 8.dp, top = 8.dp),
        style = MiuixTheme.textStyles.title4,
    )
}

@Composable
private fun FavoriteFolders(state: ServerScanState) {
    ScanHeading(R.string.settings_scan_favorites_title)
    Card(Modifier.fillMaxWidth(), insideMargin = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
        when {
            state.favoriteFailed -> RetryScanRead(R.string.settings_scan_favorite_failed) { state.refreshFavorites++ }
            state.profile != null && !state.favoritesReady -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            state.favorites.isEmpty() -> Text(
                stringResource(R.string.settings_scan_favorites_empty),
                modifier = Modifier.padding(vertical = 4.dp),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
        }
        state.favorites.forEach { path ->
            key(path) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(path, Modifier.weight(1f), style = MiuixTheme.textStyles.body1, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    val scan = stringResource(R.string.settings_scan_favorite_scan)
                    val action = pathAction(scan, path)
                    StashTextAction(
                        onClick = { state.submit(listOf(path)) },
                        enabled = state.canScan,
                        modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = action },
                    ) { Text(scan) }
                    FavoriteStar(path, state)
                }
            }
        }
    }
}

@Composable
private fun pathAction(action: String, path: String): String =
    stringResource(R.string.renewal_scan_path_action, action, path)

@Composable
private fun FavoriteStar(path: String, state: ServerScanState) {
    val favorite = path in state.favorites
    val label = stringResource(if (favorite) R.string.settings_scan_unfavorite else R.string.settings_scan_favorite)
    IconButton(
        onClick = { state.toggleFavorite(path) },
        modifier = Modifier.size(48.dp),
        enabled = state.favoritesReady && !state.favoriteSaving && state.client != null && isValidStashScanPath(path),
    ) {
        Icon(
            if (favorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
            contentDescription = pathAction(label, path),
            tint = if (favorite) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceSecondary,
        )
    }
}

@Composable
private fun ServerJobQueue(state: ServerScanState) {
    ScanHeading(R.string.settings_server_job_queue_title)
    Card(Modifier.fillMaxWidth(), insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
        val pending = state.submissions.filter { request -> state.jobs.none { it.id == request.id } }
        when {
            state.queueFailed -> RetryScanRead(R.string.settings_server_job_queue_failed) { state.refreshQueue++ }
            state.client != null && !state.queueReady -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            state.jobs.isEmpty() && pending.isEmpty() ->
                Text(
                    stringResource(R.string.settings_server_job_queue_empty),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                )
        }
        state.jobs.forEach { job ->
            key(job.id) { ServerJobRow(job, state.submissions.firstOrNull { it.id == job.id }) }
        }
        pending.forEach { request ->
            key(request.id) { ServerJobRow(null, request) }
        }
    }
}

@Composable
private fun ServerJobRow(job: StashJob?, request: ScanSubmission?) {
    val status = job?.status ?: requireNotNull(request).status
    val statusLabel = when (status) {
        StashJobStatus.Ready -> R.string.settings_server_job_status_ready
        StashJobStatus.Running -> R.string.settings_server_job_status_running
        StashJobStatus.Stopping -> R.string.settings_server_job_status_stopping
        StashJobStatus.Finished -> R.string.settings_server_job_status_finished
        StashJobStatus.Failed -> R.string.settings_server_job_status_failed
        StashJobStatus.Cancelled -> R.string.settings_server_job_status_cancelled
        StashJobStatus.Missing -> R.string.settings_server_job_status_unknown
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                when {
                    job == null -> stringResource(R.string.renewal_scan_task, requireNotNull(request).id)
                    job.description.isBlank() -> stringResource(R.string.renewal_scan_task, job.id)
                    else -> stringResource(R.string.renewal_scan_job_id, redactStashCredentialText(job.description), job.id)
                },
                modifier = Modifier.weight(1f),
                style = MiuixTheme.textStyles.main,
            )
            Text(
                stringResource(statusLabel),
                style = MiuixTheme.textStyles.body2,
                color = when (status) {
                    StashJobStatus.Failed -> MiuixTheme.colorScheme.error
                    StashJobStatus.Running -> MiuixTheme.colorScheme.primary
                    else -> MiuixTheme.colorScheme.onSurfaceSecondary
                },
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        request?.let {
            Text(
                it.paths?.joinToString(", ") ?: stringResource(R.string.renewal_scan_all_libraries),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
        }
        if (job?.progress != null) {
            val progress = job.progress
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LinearProgressIndicator(progress = progress, modifier = Modifier.weight(1f))
                Text(
                    stringResource(R.string.settings_server_job_progress, (progress * 100).roundToInt()),
                    style = MiuixTheme.textStyles.footnote1,
                )
            }
        } else if (status.active) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        job?.subTasks?.firstOrNull()?.let { Text(redactStashCredentialText(it), style = MiuixTheme.textStyles.body2) }
        job?.error?.let { Text(redactStashCredentialText(it), style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.error) }
        if (request != null) {
            var expanded by remember(request.id) { mutableStateOf(false) }
            ScanDisclosure(
                title = stringResource(R.string.renewal_scan_submitted_options),
                expanded = expanded,
                onClick = { expanded = !expanded },
                inside = PaddingValues(vertical = 10.dp),
            )
            if (expanded) {
                val selected = scanOptions(request.settings.scanOptions).filter { it.checked }
                if (request.settings.createGalleriesFromFolders) {
                    Text(stringResource(R.string.renewal_scan_folder_album), style = MiuixTheme.textStyles.body2)
                }
                selected.forEach { Text(stringResource(it.title), style = MiuixTheme.textStyles.body2) }
                if (selected.isEmpty() && !request.settings.createGalleriesFromFolders) {
                    Text(stringResource(R.string.renewal_scan_no_options), style = MiuixTheme.textStyles.body2)
                }
            }
        }
    }
}

private class ScanOption(
    @StringRes val title: Int,
    val checked: Boolean,
    val available: Boolean = true,
    val change: (Boolean) -> StashScanOptions,
)

private fun scanOptions(v: StashScanOptions) = listOf(
    ScanOption(R.string.settings_server_scan_generate_covers, v.scanGenerateCovers) { v.copy(scanGenerateCovers = it) },
    ScanOption(R.string.settings_server_scan_generate_previews, v.scanGeneratePreviews) { v.copy(scanGeneratePreviews = it) },
    ScanOption(R.string.settings_server_scan_generate_image_previews, v.scanGenerateImagePreviews, v.scanGeneratePreviews) {
        v.copy(scanGenerateImagePreviews = it)
    },
    ScanOption(R.string.settings_server_scan_generate_sprites, v.scanGenerateSprites) { v.copy(scanGenerateSprites = it) },
    ScanOption(R.string.settings_server_scan_generate_video_phashes, v.scanGeneratePhashes) { v.copy(scanGeneratePhashes = it) },
    ScanOption(R.string.settings_server_scan_generate_thumbnails, v.scanGenerateThumbnails) { v.copy(scanGenerateThumbnails = it) },
    ScanOption(R.string.settings_server_scan_generate_image_phashes, v.scanGenerateImagePhashes) { v.copy(scanGenerateImagePhashes = it) },
    ScanOption(R.string.settings_server_scan_generate_clip_previews, v.scanGenerateClipPreviews) { v.copy(scanGenerateClipPreviews = it) },
    ScanOption(R.string.settings_server_scan_force_rescan, v.rescan) { v.copy(rescan = it) },
)

@Composable
private fun ScanSettings(state: ServerScanState) {
    val target = LocalSettingTarget.current
    val settings = state.settings ?: StashServerLibrarySettings(false)
    val options = remember(settings.scanOptions) { scanOptions(settings.scanOptions) }
    var expanded by rememberSaveable(target) {
        mutableStateOf(target == R.string.settings_server_scan_options_show || options.any { it.title == target })
    }
    ScanHeading(R.string.renewal_scan_metadata)
    Card(Modifier.fillMaxWidth()) {
        ScanSwitch(
            target = ServerLibrarySettingsCopy.createGalleriesTitle,
            title = stringResource(R.string.renewal_scan_folder_album),
            summary = stringResource(ServerLibrarySettingsCopy.createGalleriesDescription),
            checked = settings.createGalleriesFromFolders,
            enabled = state.canEdit,
        ) { state.save(settings.copy(createGalleriesFromFolders = it)) }
        ScanDisclosure(
            title = stringResource(
                if (expanded) R.string.settings_server_scan_options_hide else R.string.settings_server_scan_options_show,
            ),
            expanded = expanded,
            modifier = Modifier.settingTarget(R.string.settings_server_scan_options_show),
            onClick = { expanded = !expanded },
        )
        if (expanded) {
            options.forEach { option ->
                key(option.title) {
                    ScanSwitch(
                        target = option.title,
                        title = stringResource(option.title),
                        summary = if (!option.available) stringResource(R.string.renewal_scan_preview_dependency) else null,
                        checked = option.checked,
                        enabled = state.canEdit && option.available,
                    ) { state.save(settings.copy(scanOptions = option.change(it))) }
                }
            }
        }
        val message = if (state.saving) R.string.settings_server_library_update_saving else state.saveMessage
        if (message != null) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                ScanMessage(stringResource(message), error = message == R.string.renewal_scan_restored)
            }
        }
    }
}

@Composable
private fun ScanSwitch(
    @StringRes target: Int,
    title: String,
    summary: String?,
    checked: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val fromSearch = target == LocalSettingTarget.current
    val focus = remember { FocusRequester() }
    var focused by rememberSaveable(target, fromSearch) { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(fromSearch, enabled) {
        if (fromSearch && enabled && !focused) {
            keyboard?.hide()
            withFrameNanos { }
            focused = focus.requestFocus()
        }
    }
    BasicComponent(
        title = title,
        summary = summary,
        modifier = Modifier.settingTarget(target).focusRequester(focus)
            .focusProperties { if (fromSearch) canFocus = enabled }
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
        endActions = { StashSwitch(checked = checked, enabled = enabled, onCheckedChange = null) },
        enabled = enabled,
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    )
}

@Composable
private fun ScanDisclosure(
    title: String,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    inside: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
) {
    val action = stringResource(if (expanded) R.string.renewal_scan_collapse else R.string.renewal_scan_expand)
    BasicComponent(
        title = title,
        modifier = modifier,
        insideMargin = inside,
        role = Role.Button,
        onClickLabel = action,
        onClick = onClick,
        endActions = {
            Icon(
                if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
        },
    )
}

@Composable
private fun ScanFolderPicker(state: ServerScanState) {
    val client = state.client ?: return
    val roots = state.settings?.libraryPaths.orEmpty()
    val title = stringResource(R.string.settings_server_selective_scan_title)
    var selected by remember { mutableStateOf(emptyList<String>()) }
    var requested by remember { mutableStateOf<String?>(null) }
    var loaded by remember { mutableStateOf<StashServerDirectory?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    val list = rememberLazyListState()
    val directory = loaded
    val loading = requested != null && directory == null && !failed
    val parent = directory?.parent?.takeIf { it != directory.path && isValidStashScanPath(it) }
    val close = { if (!state.submitting) state.prompt = null }

    fun browse(path: String?) {
        if (state.submitting) return
        loaded = null
        failed = false
        requested = path
        retry++
    }

    fun select(path: String) {
        if (!state.submitting && path !in selected && isValidStashScanPath(path)) selected = selected + path
    }

    // Closing the sheet or changing directories cancels the previous read. A slow
    // response can never insert its children into a later picker or another server.
    LaunchedEffect(requested, retry) {
        list.scrollToItem(0)
        val path = requested ?: return@LaunchedEffect
        try {
            val result = client.findDirectory(path)
            currentCoroutineContext().ensureActive()
            require(isValidStashScanPath(result.path))
            loaded = result.copy(directories = result.directories.distinct().filterNot { it == result.path })
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            failed = true
        }
    }

    ModalBottomSheet(
        onDismissRequest = close,
        allowDismiss = !state.submitting,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } * 0.86f)
            .navigationBarsPadding()
            .semantics { paneTitle = title }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp && event.key == Key.Escape) {
                    close()
                    true
                } else false
            },
    ) {
        Text(
            title,
            modifier = Modifier.semantics { heading() }.padding(horizontal = 22.dp, vertical = 12.dp),
            style = MiuixTheme.textStyles.title3,
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            state = list,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item(key = "current") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (requested != null) {
                        IconButton(onClick = { browse(parent) }, enabled = !state.submitting, modifier = Modifier.size(48.dp)) {
                            Icon(
                                Icons.Outlined.ArrowUpward,
                                contentDescription = stringResource(
                                    if (parent == null) R.string.renewal_scan_parent_roots else R.string.settings_server_parent_directory,
                                ),
                            )
                        }
                    }
                    val display = directory?.path ?: requested ?: stringResource(R.string.settings_server_scan_library_roots)
                    Text(
                        text = display,
                        modifier = Modifier.weight(1f).padding(vertical = 10.dp).semantics { heading() },
                        style = MiuixTheme.textStyles.title4,
                    )
                    if (directory != null) FavoriteStar(directory.path, state)
                }
            }
            if (directory != null) {
                item(key = "add-current") {
                    val added = directory.path in selected
                    Button(
                        onClick = { select(directory.path) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        enabled = !added && !state.submitting,
                    ) {
                        Text(stringResource(if (added) R.string.renewal_scan_added else R.string.settings_server_add_scan_path))
                    }
                }
            }
            if (state.favoriteFailed) {
                item(key = "favorite-failed") {
                    RetryScanRead(R.string.settings_scan_favorite_failed) { state.refreshFavorites++ }
                }
            }
            if (selected.isNotEmpty()) {
                item(key = "selection-count") {
                    Text(
                        stringResource(R.string.renewal_scan_select_count, selected.size),
                        modifier = Modifier.semantics { heading() }.padding(vertical = 8.dp),
                        style = MiuixTheme.textStyles.title4,
                        color = MiuixTheme.colorScheme.primary,
                    )
                }
                items(selected, key = { "chosen:$it" }) { path ->
                    ScanPathRow(
                        path, state,
                        onOpen = null,
                        chosen = true,
                        onChange = { selected = selected - path },
                    )
                }
            }
            val folders = if (requested == null) roots else directory?.directories.orEmpty()
            when {
                failed -> item(key = "directory-failed") {
                    RetryScanRead(R.string.settings_server_directory_load_failed) { browse(requested) }
                }
                loading -> item(key = "directory-loading") {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    ScanMessage(stringResource(R.string.settings_server_directory_loading))
                }
                folders.isEmpty() -> item(key = "empty") {
                    Text(
                        stringResource(
                            if (requested == null) R.string.settings_server_scan_no_library_paths else R.string.renewal_scan_empty_folder,
                        ),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    )
                }
                else -> items(folders, key = { "folder:$it" }) { path ->
                    ScanPathRow(
                        path, state,
                        onOpen = { browse(path) },
                        chosen = path in selected,
                        onChange = { select(path) },
                    )
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            state.submitError?.let { ScanMessage(stringResource(it), error = true) }
            ScanBlockReason(state)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = close, enabled = !state.submitting, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(ServerLibrarySettingsCopy.scanCancel))
                }
                StashAction(
                    onClick = { state.submit(selected) },
                    enabled = selected.isNotEmpty() && !loading && state.canScan,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.renewal_scan_submit_count, selected.size)) }
            }
        }
    }
}

@Composable
private fun ScanPathRow(
    path: String,
    state: ServerScanState,
    onOpen: (() -> Unit)?,
    chosen: Boolean,
    onChange: () -> Unit,
) {
    val enabled = !state.submitting && isValidStashScanPath(path)
    val remove = onOpen == null
    val action = when {
        remove -> R.string.settings_server_remove_scan_path
        chosen -> R.string.renewal_scan_added
        else -> R.string.settings_server_add_scan_path
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val open = pathAction(stringResource(R.string.settings_server_browse_scan_path), path)
        val browse = if (onOpen == null) Modifier else Modifier
            .clickable(enabled = enabled, role = Role.Button, onClick = onOpen)
            .semantics { contentDescription = open }
        Row(
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).then(browse),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                if (remove) Icons.Outlined.Check else Icons.Outlined.Folder,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = if (remove) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceSecondary,
            )
            Text(path, style = MiuixTheme.textStyles.body1, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        FavoriteStar(path, state)
        IconButton(onClick = onChange, enabled = enabled && (remove || !chosen), modifier = Modifier.size(48.dp)) {
            Icon(
                when {
                    remove -> Icons.Outlined.Close
                    chosen -> Icons.Outlined.Check
                    else -> Icons.Outlined.Add
                },
                contentDescription = pathAction(stringResource(action), path),
            )
        }
    }
}
