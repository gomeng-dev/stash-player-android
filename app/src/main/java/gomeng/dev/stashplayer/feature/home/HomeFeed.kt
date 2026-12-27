package gomeng.dev.stashplayer.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.EditedScene
import gomeng.dev.stashplayer.app.LocalEditedScenes
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.ShortsInteractionRecord
import gomeng.dev.stashplayer.core.model.StashMainTabSection
import gomeng.dev.stashplayer.core.model.StashVideoFilterState
import gomeng.dev.stashplayer.core.model.buildShortsVideoFilter
import gomeng.dev.stashplayer.core.model.nextStashRandomSortSeed
import gomeng.dev.stashplayer.core.model.withStashRandomShuffleSeed
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.buildSimilarScenesRepository
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.feature.library.withLibraryUpdates
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal data class HomeFeed(
    val sections: List<StashMainTabSection> = emptyList(),
    val shorts: List<SceneCardModel> = emptyList(),
    val recommended: List<SceneCardModel> = emptyList(),
    val refreshing: Boolean = false,
    // A successful empty response is content too. Keep its place during the next refresh.
    val sectionsLoaded: Boolean = false,
    val error: String? = null,
) {
    fun updated(edits: Map<String, EditedScene>, deletedIds: Set<String>): HomeFeed {
        if (edits.isEmpty() && deletedIds.isEmpty()) return this
        return copy(
            sections = sections.mapNotNull { section ->
                section.copy(scenes = section.scenes.withLibraryUpdates(edits, deletedIds)).takeIf { it.shouldRender }
            },
            shorts = shorts.withLibraryUpdates(edits, deletedIds),
            recommended = recommended.withLibraryUpdates(edits, deletedIds),
        )
    }
}

/** Keep the shelf contents and shuffle seed while the user opens the player. */
internal class HomeFeedViewModel : ViewModel() {
    val seed = nextStashRandomSortSeed()
    var refreshToken by mutableIntStateOf(0)
        private set
    var feed by mutableStateOf(HomeFeed(refreshing = true))
        private set

    fun refresh() {
        if (feed.refreshing) return
        feed = feed.copy(refreshing = true)
        ++refreshToken
    }

    suspend fun loadSections(profile: StashServerProfile) {
        feed = feed.copy(refreshing = true, error = null)
        val result = runCatching { StashGraphQlClient(profile).findMainTabSections() }
        currentCoroutineContext().ensureActive()
        feed = result.fold(
            onSuccess = { sections ->
                feed.copy(
                    sections = sections.map { it.copy(scenes = it.scenes.distinctBy(SceneCardModel::id)) },
                    refreshing = false,
                    sectionsLoaded = true,
                )
            },
            onFailure = {
                feed.copy(
                    refreshing = false, sectionsLoaded = false,
                    error = homeHubErrorText(it.message) ?: stashString(R.string.auto_kr_0447),
                )
            },
        )
    }

    suspend fun loadShorts(profile: StashServerProfile, maxSeconds: Int) {
        val result = runCatching {
            StashGraphQlClient(profile).findSceneCardsPage(
                perPage = 20, sort = "random", videoFilter = buildShortsVideoFilter(seed, maxSeconds),
            ).scenes
        }
        currentCoroutineContext().ensureActive()
        feed = feed.copy(shorts = result.getOrDefault(emptyList()))
    }

    suspend fun loadRecommendations(
        profile: StashServerProfile,
        anchors: List<HomeRecommendationAnchor>,
        sections: List<StashMainTabSection>,
    ) {
        if (anchors.isEmpty() || sections.isEmpty()) {
            feed = feed.copy(recommended = emptyList())
            return
        }
        val client = StashGraphQlClient(profile)
        val repository = buildSimilarScenesRepository(graphQlClient = client, stashServerProfile = profile)
        val hybrid = anchors.take(3).flatMap { anchor ->
            currentCoroutineContext().ensureActive()
            repository.getSimilarScenes(sceneId = anchor.sceneId, limit = 12).getOrDefault(emptyList())
        }
        currentCoroutineContext().ensureActive()
        val candidates = runCatching {
            client.findSceneCardsPage(
                perPage = 100, sort = "random",
                videoFilter = StashVideoFilterState().withStashRandomShuffleSeed(seed),
            ).scenes
        }.getOrDefault(emptyList())
        currentCoroutineContext().ensureActive()
        feed = feed.copy(
            recommended = rankHomeRecommendedScenes(
                candidates = homeRecommendationCandidatePool(candidates, sections.flatMap { it.scenes }),
                anchors = anchors,
                hybridRecommendations = hybrid,
            ),
        )
    }
}

@Composable
internal fun rememberHomeFeed(
    profile: StashServerProfile?,
    favorites: List<SceneCardModel>,
    interactions: List<ShortsInteractionRecord>,
    maxShortSeconds: Int,
    deletedIds: Set<String>,
    libraryReady: Boolean,
): Pair<HomeFeedViewModel, HomeFeed> {
    val state: HomeFeedViewModel = viewModel()
    val anchors = remember(favorites, interactions, deletedIds) {
        buildHomeRecommendationAnchors(favorites, interactions).filterNot { it.sceneId in deletedIds }
    }
    LaunchedEffect(profile, state.refreshToken) {
        if (profile != null) state.loadSections(profile)
    }
    LaunchedEffect(profile, state.refreshToken, maxShortSeconds) {
        if (profile != null) state.loadShorts(profile, maxShortSeconds)
    }
    LaunchedEffect(profile, state.refreshToken, anchors, state.feed.sections, libraryReady) {
        // Retain the prior shelf while local favorites and feedback reload after a tab change.
        if (profile != null && libraryReady) state.loadRecommendations(profile, anchors, state.feed.sections)
    }
    val edits = LocalEditedScenes.current
    val visible = remember(profile, state.feed, edits, deletedIds) {
        if (profile == null) HomeFeed() else state.feed.updated(edits, deletedIds)
    }
    return state to visible
}
