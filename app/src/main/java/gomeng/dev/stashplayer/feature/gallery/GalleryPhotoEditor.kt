package gomeng.dev.stashplayer.feature.gallery

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.GalleryImageModel
import gomeng.dev.stashplayer.core.model.GalleryImageOCounterAction
import gomeng.dev.stashplayer.core.model.optimisticGalleryImageOCounter
import gomeng.dev.stashplayer.core.model.shouldStartGalleryImageMutation
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.player.PlayerRatingState
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** The optimistic values belong to the photo ID, even as pages are merged or reordered. */
internal class GalleryPhotoEditor(
    private val session: GalleryPhotoSession,
    private val scope: CoroutineScope,
    private val onFeedback: (String, String) -> Unit,
) {
    private val client = StashGraphQlClient(session.profile)
    private val ratings = mutableStateMapOf<String, PlayerRatingState>()
    private var pendingCounter by mutableStateOf<Pair<String, Int>?>(null)

    val counterUpdating: Boolean get() = pendingCounter != null

    fun rating(image: GalleryImageModel): PlayerRatingState = ratings[image.id] ?: PlayerRatingState(image.rating100)

    fun counter(image: GalleryImageModel): Int =
        pendingCounter?.takeIf { it.first == image.id }?.second ?: image.oCounter ?: 0

    fun selectRating(image: GalleryImageModel, ratingStep: Int) {
        if (!session.isCurrent()) return
        val currentState = rating(image)
        if (image.id.isBlank() || currentState.isUpdating || ratingStep == currentState.ratingStep) return
        val optimistic = currentState.optimisticallySelectRatingStep(ratingStep)
        ratings[image.id] = optimistic
        scope.launch {
            val result = try {
                if (client.updateImageRating(image.id, optimistic.rating100)) {
                    if (!session.isCurrent()) return@launch
                    session.source.update(image.id) { it.copy(rating100 = optimistic.rating100) }
                    optimistic.completeUpdate()
                } else {
                    optimistic.failUpdate(stashString(R.string.gallery_photo_viewer_rating_save_failed))
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                optimistic.failUpdate(stashString(R.string.gallery_photo_viewer_rating_save_failed))
            }
            ratings[image.id] = result
        }
    }

    fun changeCounter(image: GalleryImageModel, action: GalleryImageOCounterAction) {
        if (!session.isCurrent() || !shouldStartGalleryImageMutation(counterUpdating, image.id)) return
        pendingCounter = image.id to optimisticGalleryImageOCounter(image.oCounter, action)
        scope.launch {
            try {
                val count = when (action) {
                    GalleryImageOCounterAction.Increment -> client.incrementImageO(image.id)
                    GalleryImageOCounterAction.Decrement -> client.decrementImageO(image.id)
                    GalleryImageOCounterAction.Reset -> client.resetImageO(image.id)
                }
                if (session.isCurrent()) {
                    session.source.update(image.id) { it.copy(oCounter = count) }
                    onFeedback(image.id, stashString(R.string.gallery_renewal_counter_saved, count))
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                if (session.isCurrent()) onFeedback(image.id, stashString(R.string.gallery_v5_counter_error))
            } finally {
                pendingCounter = null
            }
        }
    }
}
