package gomeng.dev.stashplayer.feature.gallery

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import gomeng.dev.stashplayer.core.model.GalleryImageModel
import gomeng.dev.stashplayer.core.model.GalleryPhotoViewerPagePolicy
import gomeng.dev.stashplayer.core.model.StashGalleryGlobalImageGridPageState
import gomeng.dev.stashplayer.core.model.StashGalleryImageGridPageState
import gomeng.dev.stashplayer.core.model.StashImagePage
import gomeng.dev.stashplayer.core.network.StashServerProfile
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Server pages are one-based. Keep a distant chapter at its real index even when
 * intervening pages are missing. Never allocate a placeholder per server item.
 */
internal class GalleryPhotoWindow(
    val pageSize: Int,
    private val pages: Map<Int, List<GalleryImageModel>> = emptyMap(),
    val serverTotal: Int = 0,
) {
    init {
        require(pageSize > 0)
    }

    val nextPage: Int = generateSequence(1) { it + 1 }.first { it !in pages }
    val hasMore = (nextPage - 1).toLong() * pageSize < serverTotal
    private val slots = buildMap<Int, GalleryImageModel> {
        val seen = hashSetOf<String>()
        var previous = 0
        var offset = 0
        pages.toSortedMap().forEach { (page, photos) ->
            if (previous + 1 != page) offset = (page - 1) * pageSize
            // A sparse chapter can overlap an earlier page that is still missing. Only
            // cap the deduplicated list once the server's remaining pages are loaded.
            photos.forEach { if ((hasMore || offset < serverTotal) && seen.add(it.id)) put(offset++, it) }
            previous = page
        }
    }
    private val positions = slots.entries.associate { (index, image) -> image.id to index }
    val total = if (hasMore) maxOf(serverTotal, (slots.keys.lastOrNull() ?: -1) + 1) else slots.size
    val prefix = slots.entries.takeWhile { it.key < (nextPage - 1) * pageSize }.map { it.value }
    private val loadedRanges = buildList {
        var start = -1
        var previous = -1
        for (position in slots.keys) {
            if (start < 0 || position != previous + 1) {
                if (start >= 0) add(start..previous)
                start = position
            }
            previous = position
        }
        if (start >= 0) add(start..previous)
    }

    operator fun get(index: Int): GalleryImageModel? = slots[index]

    fun indexOf(id: String): Int? = positions[id]

    /** Bound the filmstrip to this chapter's loaded neighbors. A gap becomes one load action. */
    fun loadedRangeAt(index: Int): IntRange? = loadedRanges.firstOrNull { index in it }

    fun containsPage(page: Int) = page in pages

    fun pageContaining(id: String): Int? {
        if (id !in positions) return null
        return pages.entries.firstOrNull { (_, photos) -> photos.any { it.id == id } }?.key
    }

    fun append(page: Int, result: StashImagePage): GalleryPhotoWindow {
        require(page > 0)
        check(result.images.isNotEmpty() || result.totalCount <= (page - 1).toLong() * pageSize)
        // A distant chapter can be edited before its preceding page arrives. A
        // stale copy from the earlier page must keep that edit when slots merge.
        val images = result.images.map { incoming ->
            positions[incoming.id]?.let(slots::get) ?: incoming
        }
        // A retry may report a shorter album. A previously visited distant chapter
        // must not be appended to the new last page or reused after another growth.
        val updated = (pages + (page to images)).filterKeys {
            it == 1 || (it - 1).toLong() * pageSize < result.totalCount
        }
        return GalleryPhotoWindow(pageSize, updated, result.totalCount)
    }

    fun edit(id: String, change: (GalleryImageModel) -> GalleryImageModel) = GalleryPhotoWindow(
        pageSize,
        pages.mapValues { (_, photos) ->
            if (photos.none { it.id == id }) photos else photos.map { if (it.id == id) change(it) else it }
        },
        serverTotal,
    )

    fun requestAt(index: Int): Int? {
        if (!hasMore || index !in 0 until total) return null
        fun missingPage(position: Int): Int? {
            if (position !in 0 until total || position in slots) return null
            val page = position / pageSize + 1
            return if (containsPage(page)) nextPage else page
        }
        missingPage(index)?.let { return it }
        for (step in 1..4) missingPage(index + step)?.let { return it }
        for (step in 1..4) missingPage(index - step)?.let { return it }
        return null
    }

    fun pagePolicy(index: Int, chromeVisible: Boolean): GalleryPhotoViewerPagePolicy {
        val current = index.coerceIn(0, (total - 1).coerceAtLeast(0))
        val image = slots[current]
        return GalleryPhotoViewerPagePolicy(
            currentIndex = current,
            totalCount = total,
            indexLabel = "${if (total == 0) 0 else current + 1} / $total",
            chromeVisible = chromeVisible,
            hasPrevious = current > 0,
            hasNext = current + 1 < total,
            image = image,
            viewerImageUrl = image?.bestViewerImageUrl,
        )
    }
}

/** Owned by a single server + query + sort + filter combination. */
internal class GalleryPhotoSource(
    pageSize: Int,
    private val fetch: suspend (Int) -> StashImagePage,
) {
    private val mutex = Mutex()
    var window by mutableStateOf(GalleryPhotoWindow(pageSize))
        private set

    suspend fun load(page: Int): GalleryPhotoWindow = mutex.withLock {
        require(page > 0)
        if (!window.containsPage(page)) {
            val result = fetch(page)
            currentCoroutineContext().ensureActive()
            // A shorter album can lose the requested page or leave a previously opened
            // last page with different photos. A count alone cannot identify survivors.
            val last = (result.totalCount - 1).coerceAtLeast(0) / window.pageSize + 1
            val disappeared = result.images.isEmpty() && result.totalCount > 0 && last < page
            val shorterTail = last > page && result.totalCount < window.serverTotal && window.containsPage(last)
            if (disappeared || shorterTail) {
                val survivor = fetch(last)
                currentCoroutineContext().ensureActive()
                // Resolve surviving edits before trimming the old slots. Publish once,
                // so a failed refresh leaves both the old window and its retry intact.
                val refreshed = window.append(last, survivor)
                window = if (disappeared) refreshed else refreshed.append(
                    page, result.copy(totalCount = survivor.totalCount),
                )
            } else {
                window = window.append(page, result)
            }
        }
        window
    }

    /** A missing media path can be repaired without replacing the active ordering or edits. */
    suspend fun refreshImage(id: String) = mutex.withLock {
        val page = window.pageContaining(id) ?: return@withLock
        val fresh = fetch(page).images.firstOrNull { it.id == id } ?: return@withLock
        currentCoroutineContext().ensureActive()
        update(id) { it.copy(imageUrl = fresh.imageUrl, previewUrl = fresh.previewUrl, thumbnailUrl = fresh.thumbnailUrl) }
    }

    fun update(id: String, transform: (GalleryImageModel) -> GalleryImageModel) {
        window = window.edit(id, transform)
    }
}

class GalleryPhotoSession internal constructor(
    internal val source: GalleryPhotoSource,
    internal val profile: StashServerProfile,
    internal val initialIndex: Int,
    internal val galleryId: String? = null,
    internal val isCurrent: () -> Boolean,
)

internal fun StashGalleryGlobalImageGridPageState.withWindow(window: GalleryPhotoWindow) = copy(
    images = window.prefix,
    totalCount = window.total,
    nextPage = window.nextPage,
    hasMore = window.hasMore,
    isLoading = false,
    error = null,
)

internal fun StashGalleryImageGridPageState.withWindow(window: GalleryPhotoWindow) = copy(
    images = window.prefix,
    totalCount = window.total,
    nextPage = window.nextPage,
    hasMore = window.hasMore,
    isLoading = false,
    error = null,
)
