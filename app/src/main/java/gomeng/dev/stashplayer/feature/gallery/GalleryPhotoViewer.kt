package gomeng.dev.stashplayer.feature.gallery

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CropOriginal
import androidx.compose.material.icons.outlined.FitScreen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.stashSettings
import gomeng.dev.stashplayer.core.model.ContentScalePolicy
import gomeng.dev.stashplayer.core.model.GalleryAppreciationModeState
import gomeng.dev.stashplayer.core.model.GalleryImageModel
import gomeng.dev.stashplayer.core.model.GalleryPhotoDisplayMode
import gomeng.dev.stashplayer.core.model.GalleryPhotoSlideshowAction
import gomeng.dev.stashplayer.core.model.GalleryPhotoSlideshowTrigger
import gomeng.dev.stashplayer.core.model.GalleryPhotoTapAction
import gomeng.dev.stashplayer.core.model.GalleryPhotoZoomState
import gomeng.dev.stashplayer.core.model.galleryPhotoPageChangeHudBottomPaddingDp
import gomeng.dev.stashplayer.core.model.galleryPhotoViewerChromePolicy
import gomeng.dev.stashplayer.core.model.galleryPhotoViewerOCounterToolbarActions
import gomeng.dev.stashplayer.core.model.galleryPhotoViewerPagerSwipeEnabled
import gomeng.dev.stashplayer.core.model.resolveGalleryPhotoSlideshowAction
import gomeng.dev.stashplayer.core.model.resolveGalleryPhotoTapAction
import gomeng.dev.stashplayer.core.model.shouldAutoHideGalleryPhotoChrome
import gomeng.dev.stashplayer.core.model.shouldRevealGalleryPhotoChromeAfterTap
import gomeng.dev.stashplayer.core.model.shouldShowGalleryPhotoPageChangeHud
import gomeng.dev.stashplayer.core.model.toContentScalePolicy
import gomeng.dev.stashplayer.core.model.toggleGalleryPhotoDisplayMode
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.player.ImageViewerTransportVisualPolicy
import gomeng.dev.stashplayer.core.player.PlayerOverlayTransportUiState
import gomeng.dev.stashplayer.core.player.buildImageViewerTransportButtonVisualStyles
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashSecondaryButton
import gomeng.dev.stashplayer.core.ui.theme.StashPlayerTheme
import gomeng.dev.stashplayer.feature.player.PlayerOverlayTransportControls
import gomeng.dev.stashplayer.feature.player.PlayerRatingControls
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val GALLERY_PHOTO_CHROME_AUTO_HIDE_MS = 3_000L
private const val GALLERY_PHOTO_BOUNDARY_FEEDBACK_MS = 1_500L
private const val GALLERY_PHOTO_TRANSIENT_HUD_MS = 1_300L

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun GalleryPhotoViewerOverlay(
    session: GalleryPhotoSession,
    serverProfile: StashServerProfile?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenLinkedGallery: (String) -> Unit = {},
) {
    val resources = LocalResources.current
    val settingsRepository = LocalContext.current.stashSettings
    val persistedGalleryPhotoDisplayMode by settingsRepository.galleryPhotoDisplayMode.collectAsStateWithLifecycle(initialValue = null)
    if (serverProfile == null || serverProfile != session.profile || !session.isCurrent()) {
        LaunchedEffect(session) { onDismiss() }
        return
    }
    val window = session.source.window
    val pagerState = rememberPagerState(initialPage = session.initialIndex) { window.total }
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val resumed = lifecycleState == Lifecycle.State.RESUMED
    val dragging by pagerState.interactionSource.collectIsDraggedAsState()
    val (interval, setInterval) = galleryPreference("slideshow_seconds", 3, slideIntervals)
    var linkedAlbumsOpen by remember { mutableStateOf(false) }
    var failedPage by remember { mutableStateOf<Int?>(null) }
    var refreshingImageId by remember { mutableStateOf<String?>(null) }
    val decoded = remember(session) { mutableStateMapOf<String, Boolean>() }
    val retries = remember(session) { mutableStateMapOf<String, Int>() }
    var lastPhoto by remember { mutableStateOf<GalleryImageModel?>(null) }
    val scope = rememberCoroutineScope()
    var chromeVisible by remember { mutableStateOf(true) }
    var detailsDialogOpen by remember { mutableStateOf(false) }
    var appreciationModeEnabled by remember { mutableStateOf(false) }
    var tapNavigationEnabled by remember { mutableStateOf(true) }
    var bottomToolsExpanded by rememberSaveable { mutableStateOf(false) }
    var slideshowPlaying by remember { mutableStateOf(false) }
    var photoDisplayMode by remember { mutableStateOf(GalleryPhotoDisplayMode.FitToScreen) }
    var photoDisplayModeRestored by remember { mutableStateOf(false) }
    var boundaryFeedbackMessage by remember { mutableStateOf<String?>(null) }
    var transientHudVisible by remember { mutableStateOf(false) }
    var suppressNextPageChangeHud by remember { mutableStateOf(false) }
    var slideshowTarget by remember(session) { mutableStateOf<Int?>(null) }
    var previousPage by remember(session) { mutableIntStateOf(pagerState.currentPage) }
    var chromeIdleGeneration by remember { mutableLongStateOf(0L) }
    val editor = remember(session, pagerState) {
        GalleryPhotoEditor(session, scope) { id, message ->
            if (session.source.window[pagerState.currentPage]?.id == id) boundaryFeedbackMessage = message
        }
    }
    var viewerViewportSize by remember { mutableStateOf(IntSize.Zero) }
    val zoomStates = remember(session) { mutableStateMapOf<String, GalleryPhotoZoomState>() }
    val activeImageId = window[pagerState.currentPage]?.id
    val activeZoomState = activeImageId?.let { zoomStates[it] } ?: GalleryPhotoZoomState()
    val pagerSwipeEnabled = galleryPhotoViewerPagerSwipeEnabled(activeZoomState)
    val policy = window.pagePolicy(pagerState.currentPage, chromeVisible)
    val activeImage = policy.image
    val activeLinks = remember(activeImage) {
        activeImage?.linkedGalleries.orEmpty().filter { it.id.isNotBlank() }.distinctBy { it.id }
    }
    val neededPage = window.requestAt(policy.currentIndex)
    // requestAt also preloads nearby pages. Keep a loaded photo usable until the
    // viewer actually enters the missing page, then offer an explicit retry.
    val pageError = activeImage == null && failedPage != null && neededPage == failedPage
    val imageError = activeImage != null && (activeImage.bestViewerImageUrl.isNullOrBlank() || decoded[activeImage.id] == false)
    val imageReady = activeImage != null && decoded[activeImage.id] == true
    val refreshing = activeImage != null && activeImage.id == refreshingImageId
    val activeRatingState = activeImage?.let(editor::rating)
    val activeOCounter = activeImage?.let(editor::counter) ?: 0
    val photoContentScale = when (photoDisplayMode.toContentScalePolicy()) {
        ContentScalePolicy.Fit -> ContentScale.Fit
        ContentScalePolicy.None -> ContentScale.None
    }
    val appreciationState = GalleryAppreciationModeState(
        enabled = appreciationModeEnabled,
        tapNavigationEnabled = tapNavigationEnabled,
        chromeVisible = chromeVisible,
        modalOpen = detailsDialogOpen || linkedAlbumsOpen || bottomToolsExpanded || pageError || imageError,
    )
    val viewerChromePolicy = galleryPhotoViewerChromePolicy(appreciationState)
    val firstImageFeedback = stringResource(R.string.gallery_photo_viewer_first_image_feedback)
    val lastImageFeedback = stringResource(R.string.gallery_photo_viewer_last_image_feedback)

    LaunchedEffect(persistedGalleryPhotoDisplayMode) {
        val restoredMode = persistedGalleryPhotoDisplayMode ?: return@LaunchedEffect
        if (!photoDisplayModeRestored) {
            photoDisplayMode = restoredMode
            photoDisplayModeRestored = true
        }
    }

    fun refreshChrome(show: Boolean = true) {
        chromeVisible = show
        chromeIdleGeneration += 1L
    }

    fun showTransientHud() {
        transientHudVisible = true
        chromeIdleGeneration += 1L
    }

    fun openLinkedGallery(id: String) {
        slideshowPlaying = false
        linkedAlbumsOpen = false
        detailsDialogOpen = false
        if (id == session.galleryId) onDismiss() else onOpenLinkedGallery(id)
    }

    LaunchedEffect(session, neededPage, failedPage, resumed) {
        if (!resumed || neededPage == null || failedPage == neededPage) return@LaunchedEffect
        try {
            val before = session.source.window
            val loaded = session.source.load(neededPage)
            if (!session.isCurrent()) return@LaunchedEffect
            // A page fetched before an already visible chapter may overlap it.
            // Anchor by the visible ID when the deduplicated indices shift.
            val current = pagerState.currentPage
            val position = before[current]?.id?.let(loaded::indexOf)
            if (position != null && position != current && !pagerState.isScrollInProgress) {
                pagerState.requestScrollToPage(position)
            }
            failedPage = null
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            failedPage = neededPage
        }
    }

    LaunchedEffect(pageError, imageError, resumed, dragging) {
        if (pageError || imageError || !resumed || dragging) slideshowPlaying = false
        if (pageError || imageError) {
            bottomToolsExpanded = false
            refreshChrome()
        }
    }

    LaunchedEffect(imageReady, activeImage, pagerState.settledPage) {
        if (imageReady && pagerState.settledPage == policy.currentIndex) lastPhoto = activeImage
    }

    fun pauseSlideshowForManualNavigation() {
        val action = resolveGalleryPhotoSlideshowAction(
            playing = slideshowPlaying,
            currentIndex = policy.currentIndex,
            totalCount = policy.totalCount,
            trigger = GalleryPhotoSlideshowTrigger.ManualNavigation,
        )
        if (action is GalleryPhotoSlideshowAction.PauseForManualNavigation) {
            slideshowPlaying = false
        }
    }

    fun navigateToPhotoIndex(targetIndex: Int) {
        if (targetIndex !in 0 until window.total) return
        pauseSlideshowForManualNavigation()
        boundaryFeedbackMessage = null
        refreshChrome(show = true)
        showTransientHud()
        bottomToolsExpanded = false
        zoomStates.clear()
        scope.launch {
            if (kotlin.math.abs(targetIndex - pagerState.currentPage) <= 1) {
                pagerState.animateScrollToPage(targetIndex)
            } else {
                pagerState.scrollToPage(targetIndex)
            }
        }
    }

    LaunchedEffect(
        appreciationModeEnabled,
        chromeVisible,
        activeZoomState,
        boundaryFeedbackMessage,
        appreciationState.modalOpen,
        chromeIdleGeneration,
    ) {
        val canAutoHide = shouldAutoHideGalleryPhotoChrome(
            state = appreciationState,
            zoomState = activeZoomState,
            idleElapsedMs = GALLERY_PHOTO_CHROME_AUTO_HIDE_MS,
            autoHideDelayMs = GALLERY_PHOTO_CHROME_AUTO_HIDE_MS,
            boundaryFeedbackVisible = boundaryFeedbackMessage != null,
        )
        if (canAutoHide) {
            delay(GALLERY_PHOTO_CHROME_AUTO_HIDE_MS)
            chromeVisible = false
            transientHudVisible = false
        }
    }

    LaunchedEffect(boundaryFeedbackMessage) {
        if (boundaryFeedbackMessage != null) {
            delay(GALLERY_PHOTO_BOUNDARY_FEEDBACK_MS)
            boundaryFeedbackMessage = null
            chromeIdleGeneration += 1L
        }
    }

    LaunchedEffect(transientHudVisible, policy.indexLabel) {
        if (transientHudVisible) {
            delay(GALLERY_PHOTO_TRANSIENT_HUD_MS)
            transientHudVisible = false
        }
    }

    LaunchedEffect(chromeVisible, appreciationModeEnabled, detailsDialogOpen) {
        if (!chromeVisible || appreciationModeEnabled || detailsDialogOpen) {
            bottomToolsExpanded = false
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        zoomStates.clear()
        bottomToolsExpanded = false
        boundaryFeedbackMessage = null
        val changed = pagerState.currentPage != previousPage
        previousPage = pagerState.currentPage
        val automatic = pagerState.currentPage == slideshowTarget
        slideshowTarget = null
        if (changed && !automatic && shouldShowGalleryPhotoPageChangeHud(appreciationState, suppressNextPageChangeHud)) {
            showTransientHud()
        } else {
            transientHudVisible = false
        }
        suppressNextPageChangeHud = false
    }

    fun handleTap(action: GalleryPhotoTapAction) {
        val reveal = shouldRevealGalleryPhotoChromeAfterTap(appreciationState, action)
        when (action) {
            GalleryPhotoTapAction.ToggleChrome -> {
                boundaryFeedbackMessage = null
                refreshChrome(show = !chromeVisible)
            }
            GalleryPhotoTapAction.PreviousImage, GalleryPhotoTapAction.NextImage -> {
                val page = policy.currentIndex
                val target = page + if (action == GalleryPhotoTapAction.NextImage) 1 else -1
                if (reveal) {
                    navigateToPhotoIndex(target)
                } else {
                    pauseSlideshowForManualNavigation()
                    boundaryFeedbackMessage = null
                    suppressNextPageChangeHud = true
                    scope.launch {
                        try {
                            pagerState.animateScrollToPage(target)
                        } finally {
                            if (pagerState.currentPage == page) suppressNextPageChangeHud = false
                        }
                    }
                }
            }
            GalleryPhotoTapAction.PreviousBoundaryNoOp, GalleryPhotoTapAction.NextBoundaryNoOp -> {
                if (reveal) {
                    refreshChrome()
                    boundaryFeedbackMessage = if (action == GalleryPhotoTapAction.PreviousBoundaryNoOp) {
                        firstImageFeedback
                    } else {
                        lastImageFeedback
                    }
                    showTransientHud()
                } else {
                    boundaryFeedbackMessage = null
                }
            }
            GalleryPhotoTapAction.Ignore -> Unit
        }
    }

    GallerySlideshow(
        playing = slideshowPlaying,
        seconds = interval,
        page = policy,
        ready = resumed && imageReady && !pagerState.isScrollInProgress && !appreciationState.modalOpen,
        onAdvance = { target ->
            slideshowTarget = target
            scope.launch {
                try {
                    pagerState.animateScrollToPage(target)
                } finally {
                    // A cancelled slideshow animation must not silence the next manual swipe.
                    if (pagerState.currentPage != target && slideshowTarget == target) slideshowTarget = null
                }
            }
        },
        onEnd = {
            slideshowPlaying = false
            boundaryFeedbackMessage = lastImageFeedback
        },
    )
    if (resumed && !imageError) {
        GalleryPreloadNextPhoto(window[policy.currentIndex + 1]?.bestViewerImageUrl, serverProfile, viewerViewportSize)
    }

    BackHandler {
        if (bottomToolsExpanded) bottomToolsExpanded = false else onDismiss()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { viewerViewportSize = it }
            .background(Color.Black),
    ) {
        if (window.total == 0) {
            Text(
                text = stringResource(R.string.gallery_photo_viewer_empty_message),
                modifier = Modifier.align(Alignment.Center),
                style = MiuixTheme.textStyles.main,
                color = Color.White,
            )
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = pagerSwipeEnabled,
                key = { page -> window[page]?.id ?: page },
            ) { page ->
                val image = window[page]
                if (image == null) {
                    val fallback = rememberStashThumbnailModel(lastPhoto?.bestViewerImageUrl, serverProfile)
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (fallback != null) {
                            AsyncImage(model = fallback, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = photoContentScale)
                        }
                        if (!pageError) {
                            Text(
                                stringResource(R.string.gallery_v5_loading, page + 1),
                                Modifier.background(Color.Black.copy(alpha = 0.76f), RoundedCornerShape(20.dp))
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                color = Color.White,
                            )
                        }
                    }
                    return@HorizontalPager
                }
                GalleryPhotoCanvas(
                    image = image,
                    profile = serverProfile,
                    contentScale = photoContentScale,
                    attempt = retries[image.id] ?: 0,
                    zoomStates = zoomStates,
                    decoded = decoded,
                    onTap = { x, width ->
                        if (page == pagerState.currentPage) {
                            handleTap(resolveGalleryPhotoTapAction(
                                state = appreciationState,
                                tapX = x,
                                viewportWidth = width,
                                zoomState = zoomStates[image.id] ?: GalleryPhotoZoomState(),
                                hasPrevious = policy.hasPrevious,
                                hasNext = policy.hasNext,
                            ))
                        }
                    },
                    onZoom = {
                        slideshowPlaying = false
                        boundaryFeedbackMessage = null
                        refreshChrome()
                    },
                )
            }
        }
        if (refreshing) {
            CircularProgressIndicator(Modifier.align(Alignment.Center), colors = top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults.progressIndicatorColors(foregroundColor = Color.White))
        } else if (pageError || imageError) {
            GalleryViewerRetry(
                text = stringResource(if (pageError) R.string.gallery_v5_page_error else R.string.gallery_v5_image_error),
                modifier = Modifier.align(Alignment.Center).padding(16.dp),
            ) {
                if (pageError) {
                    failedPage = null
                } else if (activeImage != null) {
                    val id = activeImage.id
                    decoded.remove(id)
                    if (activeImage.bestViewerImageUrl.isNullOrBlank()) {
                        refreshingImageId = id
                        scope.launch {
                            try {
                                session.source.refreshImage(id)
                            } catch (cancel: CancellationException) {
                                throw cancel
                            } catch (_: Exception) {
                                decoded[id] = false
                            } finally {
                                if (refreshingImageId == id) refreshingImageId = null
                            }
                        }
                    } else {
                        retries[id] = (retries[id] ?: 0) + 1
                    }
                }
            }
        }
        val hudMessage = policy.indexLabel.takeIf { transientHudVisible && !policy.chromeVisible && boundaryFeedbackMessage == null }
        if (hudMessage != null) {
            Text(
                text = hudMessage,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = galleryPhotoPageChangeHudBottomPaddingDp().dp)
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                style = MiuixTheme.textStyles.title3,
                color = Color.White,
            )
        }

        if (policy.chromeVisible && viewerChromePolicy.showTopChrome) {
            Row(
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.82f), Color.Transparent)))
                    .statusBarsPadding().padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, stringResource(R.string.gallery_photo_viewer_close_content_description), tint = Color.White)
                }
                Text(
                    text = if (viewerChromePolicy.showPersistentMetadataChrome) activeImage?.title.orEmpty() else "",
                    modifier = Modifier.weight(1f),
                    style = MiuixTheme.textStyles.title3,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (viewerChromePolicy.showAppreciationModeToggleInTopChrome) {
                    IconButton(onClick = {
                        appreciationModeEnabled = true
                        refreshChrome()
                    }) {
                        Icon(Icons.Outlined.Visibility, stringResource(R.string.gallery_photo_viewer_appreciation_mode_content_description), tint = Color.White)
                    }
                }
                IconButton(
                    onClick = {
                        slideshowPlaying = false
                        detailsDialogOpen = true
                        refreshChrome()
                    },
                    enabled = activeImage != null,
                ) {
                    Icon(Icons.Outlined.Info, stringResource(R.string.gallery_photo_viewer_details_content_description), tint = Color.White)
                }
            }
        }

        if (policy.chromeVisible) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))))
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val transportState = PlayerOverlayTransportUiState(
                    visible = true,
                    previousContentDescription = stringResource(R.string.gallery_photo_viewer_previous_content_description),
                    playPauseContentDescription = if (slideshowPlaying) {
                        stringResource(R.string.gallery_photo_viewer_slideshow_pause)
                    } else {
                        stringResource(R.string.gallery_photo_viewer_slideshow_play)
                    },
                    nextContentDescription = stringResource(R.string.gallery_photo_viewer_next_content_description),
                    previousEnabled = policy.hasPrevious,
                    playPauseEnabled = policy.totalCount > 1 && !imageError && !pageError && activeImage != null,
                    nextEnabled = policy.hasNext,
                )
                if (!bottomToolsExpanded && !appreciationModeEnabled && policy.totalCount > 1) {
                    GalleryFilmstrip(window, policy.currentIndex, serverProfile, ::navigateToPhotoIndex)
                }
                if (bottomToolsExpanded) {
                    GalleryPhotoTools(Modifier.weight(1f, fill = false)) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            StashSecondaryButton(
                                text = stringResource(
                                    if (appreciationModeEnabled) R.string.gallery_photo_viewer_appreciation_mode_on
                                    else R.string.gallery_photo_viewer_appreciation_mode_off,
                                ),
                                onClick = {
                                    appreciationModeEnabled = !appreciationModeEnabled
                                    refreshChrome()
                                },
                                selected = appreciationModeEnabled,
                                contentDescription = stringResource(R.string.gallery_photo_viewer_appreciation_mode_content_description),
                            )
                            StashSecondaryButton(
                                text = stringResource(
                                    if (tapNavigationEnabled) R.string.gallery_photo_viewer_tap_navigation_on
                                    else R.string.gallery_photo_viewer_tap_navigation_off,
                                ),
                                onClick = { tapNavigationEnabled = !tapNavigationEnabled },
                                enabled = appreciationModeEnabled,
                                selected = appreciationModeEnabled && tapNavigationEnabled,
                                contentDescription = stringResource(R.string.gallery_photo_viewer_tap_navigation_content_description),
                            )
                            if (appreciationModeEnabled) {
                                IconButton(onClick = onDismiss) {
                                    Icon(Icons.Outlined.Close, stringResource(R.string.gallery_photo_viewer_close_content_description), tint = Color.White)
                                }
                            }
                        }
                        GalleryInterval(interval) { seconds ->
                            setInterval(seconds)
                            refreshChrome()
                            boundaryFeedbackMessage = resources.getString(R.string.gallery_renewal_interval_changed, seconds)
                        }
                        if (viewerChromePolicy.showEditingControls && activeRatingState != null) {
                            PlayerRatingControls(
                                ratingStep = activeRatingState.ratingStep,
                                ratingMessage = activeRatingState.message,
                                ratingUpdating = activeRatingState.isUpdating,
                                onSelectRatingStep = { step ->
                                    refreshChrome()
                                    editor.selectRating(activeImage, step)
                                },
                            )
                        }
                        if (viewerChromePolicy.showEditingControls) {
                            Row(
                                Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    stringResource(R.string.gallery_image_o_counter_label, activeOCounter),
                                    style = MiuixTheme.textStyles.subtitle,
                                    color = Color.White,
                                )
                                galleryPhotoViewerOCounterToolbarActions().forEach { action ->
                                    StashSecondaryButton(
                                        text = stringResource(R.string.gallery_photo_viewer_o_increment),
                                        onClick = {
                                            refreshChrome()
                                            activeImage?.let { editor.changeCounter(it, action) }
                                        },
                                        enabled = activeImage != null && !editor.counterUpdating,
                                        contentDescription = stringResource(R.string.gallery_photo_viewer_o_increment_content_description),
                                    )
                                }
                                if (viewerChromePolicy.showLinkedGalleryShortcut && activeLinks.isNotEmpty()) {
                                    val only = activeLinks.singleOrNull()
                                    StashSecondaryButton(
                                        text = if (only != null) only.title.ifBlank { only.id }
                                        else pluralStringResource(R.plurals.gallery_v5_choose_album, activeLinks.size, activeLinks.size),
                                        onClick = {
                                            slideshowPlaying = false
                                            if (only == null) linkedAlbumsOpen = true else openLinkedGallery(only.id)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            val update = toggleGalleryPhotoDisplayMode(photoDisplayMode, activeZoomState)
                            photoDisplayMode = update.displayMode
                            scope.launch {
                                try {
                                    settingsRepository.setGalleryPhotoDisplayMode(update.displayMode)
                                } catch (_: IOException) {
                                    boundaryFeedbackMessage = resources.getString(R.string.gallery_renewal_save_failed)
                                }
                            }
                            activeImageId?.let { zoomStates[it] = update.zoomState }
                            refreshChrome()
                        },
                    ) {
                        Icon(
                            if (photoDisplayMode == GalleryPhotoDisplayMode.FitToScreen) Icons.Outlined.CropOriginal else Icons.Outlined.FitScreen,
                            stringResource(
                                if (photoDisplayMode == GalleryPhotoDisplayMode.FitToScreen) R.string.gallery_photo_viewer_original_mode
                                else R.string.gallery_photo_viewer_fit_mode,
                            ),
                            tint = Color.White,
                        )
                    }
                    PlayerOverlayTransportControls(
                        state = transportState,
                        isPlaying = slideshowPlaying,
                        onPreviousTransport = { navigateToPhotoIndex(policy.currentIndex - 1) },
                        onPlayPause = {
                            if (!slideshowPlaying && !policy.hasNext) {
                                boundaryFeedbackMessage = lastImageFeedback
                            } else {
                                bottomToolsExpanded = false
                                slideshowPlaying = !slideshowPlaying
                                refreshChrome()
                            }
                        },
                        onNextTransport = { navigateToPhotoIndex(policy.currentIndex + 1) },
                        visualStyles = buildImageViewerTransportButtonVisualStyles(
                            previousEnabled = transportState.previousEnabled,
                            playPauseEnabled = transportState.playPauseEnabled,
                            nextEnabled = transportState.nextEnabled,
                        ),
                        containerAlpha = ImageViewerTransportVisualPolicy.ContainerAlpha,
                        buttonSpacingDp = ImageViewerTransportVisualPolicy.ButtonSpacingDp,
                    )
                    IconButton(
                        onClick = {
                            bottomToolsExpanded = !bottomToolsExpanded
                            refreshChrome(show = true)
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = stringResource(R.string.gallery_photo_viewer_more_tools_content_description),
                            tint = Color.White,
                        )
                    }
                }
                Text(
                    listOfNotNull(
                        policy.indexLabel,
                        if (slideshowPlaying) stringResource(R.string.gallery_v5_seconds, interval) else null,
                        if (activeZoomState.scale > 1f) {
                            stringResource(R.string.gallery_renewal_zoom, activeZoomState.scale)
                        } else null,
                        boundaryFeedbackMessage,
                    ).joinToString(" · "),
                    modifier = Modifier.semantics {
                        if (boundaryFeedbackMessage != null) liveRegion = LiveRegionMode.Polite
                    },
                    style = MiuixTheme.textStyles.footnote1,
                    color = Color.White,
                )
            }
        }
        boundaryFeedbackMessage?.takeUnless { policy.chromeVisible }?.let { feedback ->
            Text(
                feedback,
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 24.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .background(Color.Black.copy(alpha = 0.78f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                color = Color.White,
                style = MiuixTheme.textStyles.body1,
            )
        }
        if (linkedAlbumsOpen) {
            GalleryAlbumPicker(activeLinks, serverProfile, ::openLinkedGallery, onDismiss = { linkedAlbumsOpen = false })
        }
        if (detailsDialogOpen) {
            activeImage?.let { image ->
                GalleryPhotoDetailDialog(
                    image = image,
                    onDismiss = { detailsDialogOpen = false },
                    onOpenLinkedGallery = ::openLinkedGallery,
                )
            }
        }
    }
}

@Composable
internal fun GalleryPhotoTools(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    // This panel sits on a fixed dark scrim even when the gallery uses the light theme.
    StashPlayerTheme(darkTheme = true) {
        CompositionLocalProvider(LocalContentColor provides MiuixTheme.colorScheme.onSurface) {
            Column(
                modifier = modifier.fillMaxWidth().heightIn(max = 240.dp)
                    .background(Color(0xF122242A), RoundedCornerShape(22.dp))
                    .verticalScroll(rememberScrollState()).padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                content = content,
            )
        }
    }
}
