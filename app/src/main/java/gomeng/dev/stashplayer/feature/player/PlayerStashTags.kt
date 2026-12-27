package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.core.network.STASH_TAG_DEFAULT_REVIEW_THRESHOLD
import gomeng.dev.stashplayer.core.network.STASH_TAG_MAX_REVIEW_THRESHOLD
import gomeng.dev.stashplayer.core.network.STASH_TAG_MIN_REVIEW_THRESHOLD
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashJobStatus
import gomeng.dev.stashplayer.core.network.StashStream
import gomeng.dev.stashplayer.core.network.StashTagFailureGuidance
import gomeng.dev.stashplayer.core.network.StashTagPrediction
import gomeng.dev.stashplayer.core.network.StashTagSuggestionResult
import gomeng.dev.stashplayer.core.network.classifyStashTagFailureForGuidance
import gomeng.dev.stashplayer.core.network.excludeStashTagPrediction
import gomeng.dev.stashplayer.core.network.normalizeStashTagReviewThreshold
import gomeng.dev.stashplayer.core.network.redactStashCredentialText
import gomeng.dev.stashplayer.core.network.selectStashTagPredictionsForReview
import gomeng.dev.stashplayer.core.player.PlayerWatchPageController
import gomeng.dev.stashplayer.core.player.StashTagResourceGenerationTerminalAction
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.i18n.stashQuantityString
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.design.ModalBottomSheet
import gomeng.dev.stashplayer.design.StashTextAction
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val STASH_TAG_RESOURCE_GENERATION_POLL_INTERVAL_MS = 2_000L
private const val STASH_TAG_RESOURCE_GENERATION_MAX_POLLS = 90

private sealed interface StashTagDialogState {
    data object Hidden : StashTagDialogState
    data object Loading : StashTagDialogState
    data class Review(
        val result: StashTagSuggestionResult,
        val threshold: Float = STASH_TAG_DEFAULT_REVIEW_THRESHOLD,
        val excludedTagNames: Set<String> = emptySet(),
        val applying: Boolean = false,
        val errorMessage: String? = null,
    ) : StashTagDialogState
    data class Error(
        val guidance: StashTagFailureGuidance,
        val message: String,
        val resourceGenerationState: StashTagResourceGenerationState = StashTagResourceGenerationState.Idle,
    ) : StashTagDialogState
}

private enum class StashTagResourceGenerationState {
    Idle,
    Running,
    Failed,
}


internal class PlayerStashTags(
    val visible: Boolean,
    val predicting: Boolean,
    val generating: Boolean,
    val open: () -> Unit,
    val Dialog: @Composable () -> Unit,
)

@Composable
internal fun rememberPlayerStashTags(
    stream: StashStream,
    client: StashGraphQlClient,
    notices: PlayerNoticeState,
    onRefreshStream: () -> Unit,
    onInteraction: () -> Unit,
): PlayerStashTags {
    val sceneId = stream.sceneId
    val scope = rememberCoroutineScope()
    var stashTagDialogState by remember(sceneId) { mutableStateOf<StashTagDialogState>(StashTagDialogState.Hidden) }
    var stashTagRequestSerial by remember(sceneId) { mutableIntStateOf(0) }
    var stashTagResourceGenerationInFlight by remember(sceneId) { mutableStateOf(false) }
    val dismissStashTagDialog: () -> Unit = {
        stashTagRequestSerial += 1
        stashTagDialogState = StashTagDialogState.Hidden
    }
    val openStashTag: () -> Unit = {
        onInteraction()
        stashTagRequestSerial += 1
        val requestSerial = stashTagRequestSerial
        stashTagDialogState = StashTagDialogState.Loading
        scope.launch {
            runCatching { client.suggestStashTagsForScene(sceneId) }
                .onSuccess { result ->
                    if (PlayerWatchPageController.isStashTagRequestCurrent(requestSerial, stashTagRequestSerial)) {
                        stashTagDialogState = StashTagDialogState.Review(result = result)
                    }
                }
                .onFailure { throwable ->
                    if (throwable is CancellationException) throw throwable
                    if (PlayerWatchPageController.isStashTagRequestCurrent(requestSerial, stashTagRequestSerial)) {
                        stashTagDialogState = StashTagDialogState.Error(
                            guidance = classifyStashTagFailureForGuidance(throwable),
                            message = redactStashCredentialText(throwable.message ?: throwable::class.simpleName.orEmpty()),
                        )
                    }
                }
        }
    }
    val generateStashTagResourcesAndRetry: () -> Unit = generate@{
        if (stashTagResourceGenerationInFlight) return@generate
        onInteraction()
        stashTagRequestSerial += 1
        val requestSerial = stashTagRequestSerial
        stashTagResourceGenerationInFlight = true
        stashTagDialogState = StashTagDialogState.Error(
            guidance = StashTagFailureGuidance.MissingGeneratedResources,
            message = "",
            resourceGenerationState = StashTagResourceGenerationState.Running,
        )
        scope.launch {
            try {
                runCatching {
                    val jobId = client.generateStashTagResourcesForScene(sceneId)
                    val terminalStatus = waitForStashTagResourceGeneration(client, jobId)
                    val terminalAction = PlayerWatchPageController.resolveStashTagResourceGenerationTerminalAction(terminalStatus)
                    if (terminalAction != StashTagResourceGenerationTerminalAction.RetryPrediction) {
                        error("Stash metadata generation job ended with $terminalStatus")
                    }
                    client.suggestStashTagsForScene(sceneId)
                }.onSuccess { result ->
                    if (PlayerWatchPageController.isStashTagRequestCurrent(requestSerial, stashTagRequestSerial)) {
                        stashTagDialogState = StashTagDialogState.Review(result = result)
                    }
                }.onFailure { throwable ->
                    if (throwable is CancellationException) throw throwable
                    if (PlayerWatchPageController.isStashTagRequestCurrent(requestSerial, stashTagRequestSerial)) {
                        stashTagDialogState = StashTagDialogState.Error(
                            guidance = StashTagFailureGuidance.MissingGeneratedResources,
                            message = redactStashCredentialText(throwable.message ?: throwable::class.simpleName.orEmpty()),
                            resourceGenerationState = StashTagResourceGenerationState.Failed,
                        )
                    }
                }
            } finally {
                stashTagResourceGenerationInFlight = false
            }
        }
    }
    val stashTagPredictionRunning = stashTagDialogState is StashTagDialogState.Loading
    val stashTagResourceGenerationRunning = stashTagResourceGenerationInFlight ||
        (stashTagDialogState as? StashTagDialogState.Error)
            ?.resourceGenerationState == StashTagResourceGenerationState.Running
    return PlayerStashTags(
        visible = stashTagDialogState != StashTagDialogState.Hidden,
        predicting = stashTagPredictionRunning,
        generating = stashTagResourceGenerationRunning,
        open = openStashTag,
    ) {
        StashTagDialog(
            state = stashTagDialogState,
            stream = stream,
            onRetry = openStashTag,
            onDismiss = dismissStashTagDialog,
            onGenerateResourcesAndRetry = generateStashTagResourcesAndRetry,
            onThresholdChange = { threshold ->
                val current = stashTagDialogState
                if (current is StashTagDialogState.Review) {
                    stashTagDialogState = current.copy(threshold = threshold, errorMessage = null)
                }
            },
            onTogglePrediction = { tagName ->
                val current = stashTagDialogState
                if (current is StashTagDialogState.Review && !current.applying) {
                    stashTagDialogState = current.copy(
                        excludedTagNames = when {
                            tagName == null -> emptySet()
                            tagName.trim().lowercase() in current.excludedTagNames ->
                                current.excludedTagNames - tagName.trim().lowercase()
                            else -> excludeStashTagPrediction(current.excludedTagNames, tagName)
                        },
                        errorMessage = null,
                    )
                }
            },
            onApply = { predictions ->
                val current = stashTagDialogState
                if (current is StashTagDialogState.Review && !current.applying) {
                    stashTagDialogState = current.copy(applying = true, errorMessage = null)
                    scope.launch {
                        runCatching { client.applyStashTagPredictions(sceneId, predictions) }
                            .onSuccess { result ->
                                notices.show(if (result.addedTagNames.isEmpty()) {
                                    stashString(R.string.player_stash_tag_already_applied)
                                } else {
                                    val count = result.addedTagNames.size
                                    stashQuantityString(R.plurals.player_stash_tag_applied_count, count, count)
                                })
                                stashTagDialogState = StashTagDialogState.Hidden
                                onRefreshStream()
                            }
                            .onFailure { throwable ->
                                if (throwable is CancellationException) throw throwable
                                stashTagDialogState = current.copy(
                                    applying = false,
                                    errorMessage = redactStashCredentialText(throwable.message ?: throwable::class.simpleName.orEmpty()),
                                )
                            }
                    }
                }
            },
        )
    }
}

private suspend fun waitForStashTagResourceGeneration(
    client: StashGraphQlClient,
    jobId: String,
): StashJobStatus {
    repeat(STASH_TAG_RESOURCE_GENERATION_MAX_POLLS) { attempt ->
        val status = client.findJobStatus(jobId)
        val action = PlayerWatchPageController.resolveStashTagResourceGenerationTerminalAction(status)
        if (action != StashTagResourceGenerationTerminalAction.KeepPolling) return status
        if (attempt < STASH_TAG_RESOURCE_GENERATION_MAX_POLLS - 1) {
            delay(STASH_TAG_RESOURCE_GENERATION_POLL_INTERVAL_MS)
        }
    }
    error("Stash metadata generation job timed out")
}

@Composable
private fun StashTagDialog(
    state: StashTagDialogState,
    stream: StashStream,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onThresholdChange: (Float) -> Unit,
    onTogglePrediction: (String?) -> Unit,
    onGenerateResourcesAndRetry: () -> Unit,
    onApply: (List<StashTagPrediction>) -> Unit,
) {
    if (state == StashTagDialogState.Hidden) return
    val colors = MiuixTheme.colorScheme
    val review = state as? StashTagDialogState.Review
    val error = state as? StashTagDialogState.Error
    val generating = error?.resourceGenerationState == StashTagResourceGenerationState.Running
    val busy = review?.applying == true || generating
    val candidates = review?.let {
        selectStashTagPredictionsForReview(it.result.predictions, it.threshold, emptySet())
    }.orEmpty()
    val selected = review?.let {
        selectStashTagPredictionsForReview(it.result.predictions, it.threshold, it.excludedTagNames)
    }.orEmpty()
    ModalBottomSheet(onDismissRequest = { if (!busy) onDismiss() }, containerColor = colors.background) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stashString(R.string.player_stash_tag_action_label), fontWeight = FontWeight.Bold, fontSize = 22.sp)
            Column(
                Modifier.fillMaxWidth().heightIn(max = playerWindowSize().height * .56f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when {
                    state == StashTagDialogState.Loading || generating -> {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            InfiniteProgressIndicator(Modifier.size(26.dp), color = colors.primary)
                            Text(stashString(
                                if (generating) R.string.player_stash_tag_generating_resources_message
                                else R.string.player_stash_tag_loading_message,
                            ))
                        }
                    }
                    error != null -> {
                        val missing = error.guidance == StashTagFailureGuidance.MissingGeneratedResources
                        Text(
                            stashString(if (missing) R.string.player_stash_tag_missing_resources_title else R.string.player_stash_tag_error_title),
                            fontWeight = FontWeight.SemiBold,
                        )
                        val detail = error.message.ifBlank { stashString(R.string.player_stash_tag_generic_error) }
                        Text(
                            when {
                                error.resourceGenerationState == StashTagResourceGenerationState.Failed ->
                                    stashString(R.string.player_stash_tag_generate_resources_failed_message, detail)
                                missing -> stashString(R.string.player_stash_tag_missing_resources_message)
                                else -> detail
                            },
                            fontSize = 15.sp, color = colors.onSurfaceSecondary,
                        )
                        TextButton(
                            text = stashString(if (missing) R.string.player_stash_tag_generate_resources_button else R.string.player_v5_retry),
                            onClick = if (missing) onGenerateResourcesAndRetry else onRetry,
                            colors = ButtonDefaults.textButtonColorsPrimary(), modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    review != null -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AsyncImage(
                                model = rememberStashThumbnailModel(stream.thumbnailUrl, LocalStashSession.current.active),
                                contentDescription = null, contentScale = ContentScale.Crop,
                                modifier = Modifier.size(94.dp, 61.dp).clip(RoundedCornerShape(12.dp)).background(colors.surfaceContainer),
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(stream.title, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                                Text(stashString(R.string.playback_tags_saved, stream.tags.size), fontSize = 13.sp,
                                    color = colors.onSurfaceSecondary)
                            }
                        }
                        Column(
                            Modifier.fillMaxWidth().background(colors.surfaceContainer, RoundedCornerShape(20.dp)).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(stashString(R.string.playback_tags_confidence, (review.threshold * 100).roundToInt()))
                            Slider(
                                value = review.threshold,
                                onValueChange = { onThresholdChange(normalizeStashTagReviewThreshold(it)) },
                                valueRange = STASH_TAG_MIN_REVIEW_THRESHOLD..STASH_TAG_MAX_REVIEW_THRESHOLD,
                                steps = 8,
                                enabled = !busy,
                            )
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(stashString(R.string.playback_tags_proposed, selected.size), Modifier.weight(1f),
                                fontWeight = FontWeight.SemiBold)
                            if (review.excludedTagNames.isNotEmpty()) {
                                StashTextAction(enabled = !busy, onClick = { onTogglePrediction(null) }) {
                                    Text(stashString(R.string.playback_tags_undo), color = colors.primary)
                                }
                            }
                        }
                        if (candidates.isEmpty()) {
                            Text(stashString(if (review.result.predictions.isEmpty()) R.string.player_stash_tag_no_predictions
                            else R.string.playback_tags_no_match), color = colors.onSurfaceSecondary)
                        } else {
                            Column(Modifier.background(colors.surfaceContainer, RoundedCornerShape(18.dp)).padding(horizontal = 14.dp)) {
                                candidates.forEach { prediction ->
                                    val existing = stream.tags.any { it.label.trim().equals(prediction.name.trim(), ignoreCase = true) }
                                    val excluded = prediction !in selected
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            stashString(R.string.player_stash_tag_candidate_label,
                                                prediction.name, (prediction.probability * 100).roundToInt()),
                                            Modifier.weight(1f), color = if (excluded) colors.onSurfaceSecondary else colors.onSurface,
                                            textDecoration = if (excluded) TextDecoration.LineThrough else TextDecoration.None,
                                        )
                                        if (existing) Text(stashString(R.string.playback_tags_existing),
                                            color = colors.onSurfaceSecondary, fontSize = 12.sp)
                                        StashTextAction(enabled = !busy, onClick = { onTogglePrediction(prediction.name) }) {
                                            Text(stashString(if (excluded) R.string.playback_tags_restore
                                            else R.string.player_stash_tag_remove_candidate_button), color = colors.primary)
                                        }
                                    }
                                }
                            }
                        }
                        review.errorMessage?.takeIf { it.isNotBlank() }?.let { Text(it, color = colors.error) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    text = stashString(if (review != null) R.string.player_v5_cancel else R.string.player_v5_close),
                    onClick = onDismiss, enabled = !busy, modifier = Modifier.weight(1f),
                )
                if (review != null) {
                    TextButton(
                        text = stashString(if (busy) R.string.player_stash_tag_applying_button else R.string.player_stash_tag_apply_button),
                        onClick = { onApply(selected) }, enabled = !busy && selected.isNotEmpty(),
                        colors = ButtonDefaults.textButtonColorsPrimary(), modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
