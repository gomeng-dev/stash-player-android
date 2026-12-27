package gomeng.dev.stashplayer.core.network

import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.SceneBulkDeleteResult
import gomeng.dev.stashplayer.core.model.StashSceneDeleteOptions
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

internal fun buildScenesDestroyVariables(
    sceneIds: List<String>,
    deleteOptions: StashSceneDeleteOptions = StashSceneDeleteOptions(),
): Map<String, Any?> = mapOf(
    "input" to mapOf(
        "ids" to sceneIds.distinct(),
        "delete_file" to deleteOptions.deleteFile,
        "delete_generated" to deleteOptions.deleteGenerated,
    ),
)

internal fun parseScenesDestroyResponse(json: String): Boolean =
    parseMutationData(json)?.scenesDestroy == true

// scenesDestroy returns one Boolean for every ID in its input. Limit concurrent
// requests while keeping an independent, unambiguous acknowledgment for each ID.
private const val MAX_CONCURRENT_DELETES = 4

internal suspend fun deleteScenesIndividually(
    sceneIds: List<String>,
    delete: suspend (String) -> Boolean,
): SceneBulkDeleteResult = coroutineScope {
    val requested = sceneIds.distinct()
    val deleted = linkedSetOf<String>()
    val failed = linkedMapOf<String, String>()
    for (batch in requested.chunked(MAX_CONCURRENT_DELETES)) {
        val results = batch.map { id ->
            async {
                try {
                    if (id.isNotBlank() && delete(id)) null else stashString(R.string.auto_kr_0174)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    redactStashCredentialText(failure.message).ifBlank { stashString(R.string.auto_kr_0174) }
                }
            }
        }.awaitAll()
        for ((index, message) in results.withIndex()) {
            val id = batch[index]
            if (message == null) deleted.add(id) else failed[id] = message
        }
    }
    SceneBulkDeleteResult(requested, deleted, failed)
}
