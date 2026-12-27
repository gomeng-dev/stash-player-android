package gomeng.dev.stashplayer.feature.gallery

import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.GalleryCardModel
import gomeng.dev.stashplayer.core.model.GalleryImageModel
import gomeng.dev.stashplayer.core.model.label

/** Only draw suggestions from this server and the currently filtered records. */
internal fun gallerySuggestions(
    input: String,
    recent: List<String>,
    galleries: List<GalleryCardModel>,
    images: List<GalleryImageModel>,
): List<Pair<String, Int>> {
    val query = input.trim()
    val keys = linkedMapOf<String, Pair<String, Int>>()
    fun offer(raw: String?, type: Int) {
        val text = raw?.trim().orEmpty()
        if (text.isNotEmpty() && !text.equals(query, ignoreCase = true) && text.contains(query, ignoreCase = true)) {
            keys.putIfAbsent(text.lowercase(), text to type)
        }
    }
    recent.forEach { offer(it, R.string.gallery_v5_recent) }
    galleries.forEach { item ->
        item.tagChips.forEach { offer(it.label, R.string.gallery_v5_tag) }
        offer(item.studio, R.string.gallery_v5_studio)
        item.performerChips.forEach { offer(it.label, R.string.gallery_v5_performer) }
        offer(item.title, R.string.gallery_v5_title)
    }
    images.forEach { item ->
        item.tagChips.forEach { offer(it.label, R.string.gallery_v5_tag) }
        offer(item.studio, R.string.gallery_v5_studio)
        item.performerChips.forEach { offer(it.label, R.string.gallery_v5_performer) }
        offer(item.title, R.string.gallery_v5_title)
    }
    return keys.values.sortedBy { !it.first.startsWith(query, ignoreCase = true) }.take(5)
}
