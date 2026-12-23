package com.app.framr.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.Coil
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import coil.size.Precision
import com.app.framr.R
import com.app.framr.data.MediaItem
import com.app.framr.data.AlbumFolder
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import com.app.framr.data.SmartCategory
import androidx.compose.runtime.CompositionLocalProvider
import com.app.framr.ui.components.GlassCircleButton
import com.app.framr.ui.components.MorphingLiquidGlassMenu
import com.app.framr.ui.components.PopupMenuController
import androidx.compose.runtime.collectAsState
import com.app.framr.ui.components.liquidMenuTriggerFeedback
import com.app.framr.ui.components.LocalLiquidBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.app.framr.ui.components.IosIcons
import com.app.framr.ui.i18n.LocalStrings
import com.app.framr.ui.components.GlassPillButton
import com.app.framr.ui.components.bouncyClickable
import com.app.framr.ui.components.liquidGlass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.runtime.produceState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.app.framr.data.ScrollDateMode
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun LibraryGrid(
    title: String,
    subtitle: String,
    items: List<MediaItem>,
    columns: Int = 3,
    onColumnsChange: ((Int) -> Unit)? = null,
    isMainLibrary: Boolean = false,
    isLoading: Boolean = false,
    selectedPaths: Set<String> = emptySet(),
    favorites: Set<String> = emptySet(),
    forceSelectionMode: Boolean = false,
    smartCategories: List<SmartCategory> = emptyList(),
    onSmartCategoryClick: (SmartCategory) -> Unit = {},
    pinnedAlbums: List<AlbumFolder> = emptyList(),
    onPinnedAlbumClick: (AlbumFolder) -> Unit = {},
    onStartSelectMode: (() -> Unit)? = null,
    onOpenSwipeCleaner: (() -> Unit)? = null,
    onOpenScreenshotCleaner: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    onOpenTrash: (() -> Unit)? = null,
    onOpenFavorites: (() -> Unit)? = null,
    onToggleFavorite: (MediaItem) -> Unit = {},
    onMoveToTrash: (MediaItem) -> Unit = {},
    onMoveToFolder: (MediaItem) -> Unit = {},
    onDragSelectPath: (String) -> Unit = {},
    onSelectionChange: ((Set<String>) -> Unit)? = null,
    onItemClick: (MediaItem) -> Unit,
    onItemLongClick: (MediaItem) -> Unit = {},
    onToggleSelectAll: () -> Unit = {},
    onClearSelection: () -> Unit = {},
    onBatchShare: (() -> Unit)? = null,
    onBatchToggleFavorite: (() -> Unit)? = null,
    onBatchMoveFolder: (() -> Unit)? = null,
    onBatchHideToVault: (() -> Unit)? = null,
    onBatchMoveToTrash: (() -> Unit)? = null,
    onPullToUnlockVault: (() -> Unit)? = null,
    onDockCollapseChange: (Boolean) -> Unit = {},
    onBack: (() -> Unit)? = null,
    hazeState: HazeState? = null,
    scrollDateMode: ScrollDateMode = ScrollDateMode.MONTH_YEAR,
    liquidGlassEnabled: Boolean = true,
    reduceDynamicBlur: Boolean = false,
    profileName: String = "",
    profileAvatarPath: String = "",
    profileAvatarVersion: Long = 0L,
    onOpenProfile: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val bg = MaterialTheme.colorScheme.background
    val isDark = bg.luminance() < 0.5f
    val cols = columns.coerceIn(2, 6)
    val inSelectionMode = selectedPaths.isNotEmpty() || forceSelectionMode
    val strings = LocalStrings.current
    var showMainMenu by remember { mutableStateOf(false) }
    var showSelectionMenu by remember { mutableStateOf(false) }
    val menuDismissNonce by PopupMenuController.dismissNonce.collectAsState()
    LaunchedEffect(menuDismissNonce) {
        if (menuDismissNonce > 0) {
            showMainMenu = false
            showSelectionMenu = false
        }
    }
    LaunchedEffect(inSelectionMode) {
        if (!inSelectionMode) showSelectionMenu = false
    }
    val gridState = rememberLazyGridState()
    val gridHazeState = remember { HazeState() }
    val gridBackdrop = rememberLayerBackdrop {
        drawRect(bg)
        drawContent()
    }
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val monthSections = remember(items) { groupMediaByMonth(items) }
    val appContext = LocalContext.current
    LaunchedEffect(gridState, items, cols) {
        if (items.isEmpty()) return@LaunchedEffect
        // Let the initial visible viewport thumbnails decode first before offscreen prefetch
        delay(180L)
        val imageLoader = Coil.imageLoader(appContext)
        val decodePx = if (cols >= 6) 128 else 200
        snapshotFlow {
            val info = gridState.layoutInfo
            info.visibleItemsInfo.lastOrNull()?.index ?: 0
        }
            .distinctUntilChanged()
            .collect { lastIdx ->
                val aheadCount = (cols * 3).coerceAtMost(18)
                val start = (lastIdx + 1).coerceAtLeast(0)
                val end = (start + aheadCount).coerceAtMost(items.size)
                for (i in start until end) {
                    val m = items[i]
                    if (!m.isVideo) {
                        val req = ImageRequest.Builder(appContext)
                            .data(m.uri)
                            .size(decodePx)
                            .precision(Precision.INEXACT)
                            .allowRgb565(true)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .build()
                        imageLoader.enqueue(req)
                    }
                }
            }
    }
    val showMonthHeaders = isMainLibrary && monthSections.isNotEmpty()
    // Precompute linear grid index -> MediaItem? so fast-scroll bubble reflects exact visible date
    val leadingHeaderCount = remember(isMainLibrary, inSelectionMode, smartCategories.size, pinnedAlbums.size) {
        1 +
            (if (isMainLibrary && smartCategories.isNotEmpty()) 1 else 0) +
            (if (isMainLibrary && !inSelectionMode && pinnedAlbums.isNotEmpty()) 1 else 0)
    }
    val orderedMedia = remember(showMonthHeaders, monthSections, items) {
        if (showMonthHeaders) monthSections.flatMap { it.items } else items
    }
    val keyToMediaIndex by produceState<Map<Any, Int>>(initialValue = emptyMap(), orderedMedia) {
        value = if (orderedMedia.isEmpty()) {
            emptyMap()
        } else {
            withContext(Dispatchers.Default) {
                HashMap<Any, Int>(orderedMedia.size * 2).apply {
                    orderedMedia.forEachIndexed { idx, m ->
                        put(m.id * 2 + if (m.isVideo) 1 else 0, idx)
                    }
                }
            }
        }
    }
    val latestSelectedPaths by rememberUpdatedState(selectedPaths)
    val latestInSelectionMode by rememberUpdatedState(inSelectionMode)
    val latestOnSelectionChange by rememberUpdatedState(onSelectionChange)
    val latestOnDragSelectPath by rememberUpdatedState(onDragSelectPath)
    val latestOrderedMedia by rememberUpdatedState(orderedMedia)
    val latestKeyToMediaIndex by rememberUpdatedState(keyToMediaIndex)

    fun hitTestMediaAt(pos: Offset): Pair<Int, MediaItem>? {
        val layoutInfo = gridState.layoutInfo
        val adjX = pos.x.toInt()
        val adjY = pos.y.toInt() - layoutInfo.beforeContentPadding
        val hit = layoutInfo.visibleItemsInfo.firstOrNull { info ->
            adjX in info.offset.x..(info.offset.x + info.size.width) &&
                adjY in info.offset.y..(info.offset.y + info.size.height)
        } ?: return null
        val idx = latestKeyToMediaIndex[hit.key] ?: return null
        val media = latestOrderedMedia.getOrNull(idx) ?: return null
        return idx to media
    }
    val totalGridItemCount = remember(leadingHeaderCount, showMonthHeaders, monthSections, items.size) {
        if (showMonthHeaders) {
            leadingHeaderCount + monthSections.sumOf { 1 + it.items.size }
        } else {
            leadingHeaderCount + items.size
        }
    }
    val gridIndexToMedia by produceState<List<MediaItem?>>(
        initialValue = emptyList(),
        leadingHeaderCount,
        showMonthHeaders,
        monthSections,
        items
    ) {
        value = if (items.isEmpty()) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                val list = ArrayList<MediaItem?>(leadingHeaderCount + items.size + monthSections.size)
                repeat(leadingHeaderCount) { list.add(items.firstOrNull()) }
                if (showMonthHeaders) {
                    for (sec in monthSections) {
                        list.add(sec.items.firstOrNull())
                        list.addAll(sec.items)
                    }
                } else {
                    list.addAll(items)
                }
                list
            }
        }
    }

    var isDraggingScrollbar by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var showScrollbar by remember { mutableStateOf(false) }
    val canFastScroll = scrollDateMode != ScrollDateMode.OFF && items.size >= cols * 6 && !inSelectionMode

    val scrollFractionState = remember(totalGridItemCount) {
        derivedStateOf {
            val total = (totalGridItemCount - 1).coerceAtLeast(1)
            val idx = gridState.firstVisibleItemIndex
            (idx.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }
    }

    // Single conflated coroutine drives grid jumping while scrubbing (zero coroutine spam, 1:1 finger tracking!)
    LaunchedEffect(isDraggingScrollbar, totalGridItemCount) {
        if (!isDraggingScrollbar) return@LaunchedEffect
        val maxIdx = (totalGridItemCount - 1).coerceAtLeast(1)
        var lastIdx = -1
        snapshotFlow { (dragFraction * maxIdx).roundToInt().coerceIn(0, maxIdx) }
            .distinctUntilChanged()
            .collect { targetIdx ->
                if (targetIdx != lastIdx) {
                    lastIdx = targetIdx
                    gridState.scrollToItem(targetIdx)
                }
            }
    }

    val currentDateLabelState = remember(gridIndexToMedia, scrollDateMode, totalGridItemCount) {
        derivedStateOf {
            if (gridIndexToMedia.isEmpty()) return@derivedStateOf ""
            val idx = if (isDraggingScrollbar) {
                (dragFraction * gridIndexToMedia.lastIndex).roundToInt().coerceIn(0, gridIndexToMedia.lastIndex)
            } else {
                gridState.firstVisibleItemIndex.coerceIn(0, gridIndexToMedia.lastIndex)
            }
            val m = gridIndexToMedia[idx] ?: items.firstOrNull() ?: return@derivedStateOf ""
            formatScrollDateLabel(m.dateModifiedSec * 1000L, scrollDateMode)
        }
    }

    LaunchedEffect(gridState, canFastScroll) {
        if (!canFastScroll) {
            showScrollbar = false
            return@LaunchedEffect
        }
        snapshotFlow { gridState.isScrollInProgress || isDraggingScrollbar }
            .distinctUntilChanged()
            .collectLatest { scrolling ->
                if (scrolling) {
                    showScrollbar = true
                } else {
                    delay(1300L)
                    showScrollbar = false
                }
            }
    }

    // Pull-down-to-unlock Private Vault state (active only on main gallery when not selecting)
    val unlockThresholdPx = with(density) { 108.dp.toPx() }
    val maxPullPx = with(density) { 150.dp.toPx() }
    var pullPx by remember { mutableFloatStateOf(0f) }
    var reachedUnlock by remember { mutableStateOf(false) }

    val pullEnabled = isMainLibrary && onPullToUnlockVault != null && !inSelectionMode
    val latestPullEnabled by rememberUpdatedState(pullEnabled)
    val latestOnDockCollapseChange by rememberUpdatedState(onDockCollapseChange)
    val latestOnPullToUnlockVault by rememberUpdatedState(onPullToUnlockVault)
    var dockCollapsedLocal by remember { mutableStateOf(false) }

    // Ensure dock state never gets stuck collapsed when exiting selection mode
    LaunchedEffect(inSelectionMode) {
        if (!inSelectionMode) {
            dockCollapsedLocal = false
            latestOnDockCollapseChange(false)
        }
    }

    val animatedPullPx by animateFloatAsState(
        targetValue = pullPx,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
        label = "vaultPull"
    )

    val vaultNestedScroll = remember(unlockThresholdPx, maxPullPx) {
        object : NestedScrollConnection {
            private var scrollAccumY = 0f

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) {
                    val atTopNow = gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset < 40
                    if (atTopNow) {
                        scrollAccumY = 0f
                        dockCollapsedLocal = false
                        latestOnDockCollapseChange(false)
                    } else {
                        if ((available.y < 0f && scrollAccumY > 0f) || (available.y > 0f && scrollAccumY < 0f)) {
                            scrollAccumY = 0f
                        }
                        scrollAccumY += available.y
                        if (scrollAccumY < -48f) {
                            if (!dockCollapsedLocal) {
                                dockCollapsedLocal = true
                                latestOnDockCollapseChange(true)
                            }
                        } else if (scrollAccumY > 32f) {
                            dockCollapsedLocal = false
                            latestOnDockCollapseChange(false)
                        }
                    }
                }
                if (!latestPullEnabled) return Offset.Zero
                // If user is pushing back up while pulled, retract the pull indicator smoothly
                if (available.y < 0f && pullPx > 0f) {
                    val consumed = available.y.coerceAtLeast(-pullPx)
                    pullPx = (pullPx + consumed).coerceAtLeast(0f)
                    if (pullPx < unlockThresholdPx) reachedUnlock = false
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (!latestPullEnabled || source != NestedScrollSource.UserInput) return Offset.Zero
                val atTop = gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                if (atTop && available.y > 0f) {
                    val damped = available.y * 0.52f
                    val next = (pullPx + damped).coerceIn(0f, maxPullPx)
                    val nowReached = next >= unlockThresholdPx
                    if (nowReached && !reachedUnlock) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    reachedUnlock = nowReached
                    pullPx = next
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (latestPullEnabled && pullPx > 0f) {
                    val shouldUnlock = pullPx >= unlockThresholdPx
                    pullPx = 0f
                    reachedUnlock = false
                    if (shouldUnlock) {
                        latestOnPullToUnlockVault?.invoke()
                    }
                }
                return Velocity.Zero
            }
        }
    }

    CompositionLocalProvider(LocalLiquidBackdrop provides gridBackdrop) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .nestedScroll(vaultNestedScroll)
    ) {
        val showSkeleton = isLoading && items.isEmpty()
        AnimatedContent(
            targetState = showSkeleton,
            transitionSpec = {
                fadeIn(tween(240, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(tween(150, easing = FastOutSlowInEasing))
            },
            label = "libraryLoadFade",
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(gridBackdrop)
                .then(if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) Modifier.hazeSource(gridHazeState) else Modifier)
        ) { loadingSkeleton ->
            val gridGap = if (cols >= 6) 1.dp else 2.dp
            if (loadingSkeleton) {
                val pulseAlpha = rememberSkeletonPulseAlpha()
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    userScrollEnabled = false,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 2.dp,
                        end = 2.dp,
                        top = if (onBack != null) 60.dp else 0.dp,
                        bottom = 126.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(gridGap),
                    verticalArrangement = Arrangement.spacedBy(gridGap)
                ) {
                    item(span = { GridItemSpan(cols) }, contentType = "header") {
                        LibraryHeaderContent(
                            isMainLibrary = isMainLibrary,
                            inSelectionMode = inSelectionMode,
                            isDark = isDark,
                            title = title,
                            subtitle = "Memuat..."
                        )
                    }
                    item(span = { GridItemSpan(cols) }, contentType = "skeleton_header_1") {
                        SkeletonPillHeader(widthDp = 86, pulseAlpha = pulseAlpha)
                    }
                    items(count = cols * 2, contentType = { "skeleton_tile" }) {
                        SkeletonGridTile(pulseAlpha = pulseAlpha)
                    }
                    item(span = { GridItemSpan(cols) }, contentType = "skeleton_header_2") {
                        SkeletonPillHeader(widthDp = 68, pulseAlpha = pulseAlpha)
                    }
                    items(count = cols * 5, contentType = { "skeleton_tile" }) {
                        SkeletonGridTile(pulseAlpha = pulseAlpha)
                    }
                }
            } else {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(cols),
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { translationY = animatedPullPx * 0.48f }
                        .pointerInput(Unit) {
                            val touchSlop = viewConfiguration.touchSlop
                            val inSelectHoldMs = 220L
                            val enterSelectHoldMs = maxOf(450L, viewConfiguration.longPressTimeoutMillis)
                            val holdMoveCancelPx = (touchSlop * 0.65f).coerceAtLeast(10f)
                            val autoScrollZonePx = 88.dp.toPx()
                            val maxAutoScrollPx = 26.dp.toPx()

                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                // Never enter selection mode when touching to stop/brake a fling scroll
                                if (gridState.isScrollInProgress) return@awaitEachGesture
                                val downId = down.id
                                val downPos = down.position
                                val anchorHit = hitTestMediaAt(downPos) ?: return@awaitEachGesture

                                var currentPos = downPos
                                val wasInSelectMode = latestInSelectionMode

                                // Decide whether to enter Paint/Brush Drag-Select:
                                // - If ALREADY in selection mode: slide clearly horizontally past touchSlop OR hold 220ms.
                                //   Vertical/diagonal swipes pass straight through to LazyVerticalGrid scroll!
                                // - If NOT in selection mode: hold steady >= 450ms (standard gallery long-press) with
                                //   minimal finger drift -> enters select mode and lets you keep sliding without lifting!
                                val holdTimeout = if (wasInSelectMode) inSelectHoldMs else enterSelectHoldMs
                                val waitResult = withTimeoutOrNull(holdTimeout) {
                                    while (true) {
                                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                                        val pressed = ev.changes.filter { it.pressed }
                                        if (pressed.size != 1) return@withTimeoutOrNull false
                                        val ch = ev.changes.firstOrNull { it.id == downId }
                                        if (ch == null || !ch.pressed) return@withTimeoutOrNull false
                                        if (gridState.isScrollInProgress) return@withTimeoutOrNull false
                                        currentPos = ch.position
                                        val dx = abs(ch.position.x - downPos.x)
                                        val dy = abs(ch.position.y - downPos.y)
                                        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                                        if (!wasInSelectMode && dist > holdMoveCancelPx) {
                                            return@withTimeoutOrNull false
                                        }
                                        if (wasInSelectMode && dist > touchSlop) {
                                            if (dx > dy * 1.4f) {
                                                ch.consume()
                                                return@withTimeoutOrNull true
                                            } else {
                                                return@withTimeoutOrNull false
                                            }
                                        }
                                    }
                                }

                                val dragActivated = waitResult != false
                                if (!dragActivated) return@awaitEachGesture

                                val anchorMedia = anchorHit.second
                                val selectMode = if (wasInSelectMode) {
                                    anchorMedia.path !in latestSelectedPaths
                                } else {
                                    true
                                }

                                // Paint/Brush mode: ONLY tiles directly touched by your finger change state (once per stroke).
                                // Never unselects upper rows or auto-selects skipped side tiles!
                                val visited = HashSet<String>()
                                var workingSet = latestSelectedPaths.toMutableSet()

                                fun paintMedia(media: MediaItem) {
                                    if (!visited.add(media.path)) return
                                    val changed = if (selectMode) {
                                        workingSet.add(media.path)
                                    } else {
                                        workingSet.remove(media.path)
                                    }
                                    val cb = latestOnSelectionChange
                                    if (cb != null) {
                                        cb(workingSet.toSet())
                                    } else if (selectMode) {
                                        latestOnDragSelectPath(media.path)
                                    }
                                    if (changed) {
                                        haptic.performHapticFeedback(
                                            if (!wasInSelectMode && visited.size == 1) HapticFeedbackType.LongPress
                                            else HapticFeedbackType.TextHandleMove
                                        )
                                    }
                                }

                                paintMedia(anchorMedia)

                                var autoScrollJob: kotlinx.coroutines.Job? = null
                                try {
                                    autoScrollJob = scope.launch {
                                        while (true) {
                                            val vpH = size.height.toFloat()
                                            val y = currentPos.y
                                            val scrollDelta = when {
                                                y > vpH - autoScrollZonePx && vpH > 0f -> {
                                                    val t = ((y - (vpH - autoScrollZonePx)) / autoScrollZonePx).coerceIn(0f, 1f)
                                                    maxAutoScrollPx * t
                                                }
                                                y < autoScrollZonePx -> {
                                                    val t = ((autoScrollZonePx - y) / autoScrollZonePx).coerceIn(0f, 1f)
                                                    -maxAutoScrollPx * t
                                                }
                                                else -> 0f
                                            }
                                            if (scrollDelta != 0f) {
                                                gridState.scrollBy(scrollDelta)
                                                hitTestMediaAt(currentPos)?.second?.let { paintMedia(it) }
                                            }
                                            kotlinx.coroutines.delay(16L)
                                        }
                                    }

                                    while (true) {
                                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                                        val ch = ev.changes.firstOrNull { it.id == downId }
                                        ev.changes.forEach { it.consume() }
                                        if (ch == null || !ch.pressed) break
                                        currentPos = ch.position
                                        hitTestMediaAt(currentPos)?.second?.let { paintMedia(it) }
                                    }
                                } finally {
                                    autoScrollJob?.cancel()
                                }
                            }
                        },
                    contentPadding = PaddingValues(
                        start = 2.dp,
                        end = 2.dp,
                        top = if (onBack != null) 60.dp else 0.dp,
                        bottom = 126.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    item(span = { GridItemSpan(cols) }, contentType = "header") {
                        val headerAlpha by animateFloatAsState(
                            targetValue = if (inSelectionMode) 0f else 1f,
                            animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
                            label = "headerAlpha"
                        )
                        val headerScale by animateFloatAsState(
                            targetValue = if (inSelectionMode) 0.94f else 1f,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                            label = "headerScale"
                        )
                        Box(
                            modifier = Modifier.graphicsLayer {
                                alpha = headerAlpha
                                scaleX = headerScale
                                scaleY = headerScale
                            }
                        ) {
                            LibraryHeaderContent(
                                isMainLibrary = isMainLibrary,
                                inSelectionMode = false,
                                isDark = isDark,
                                title = title,
                                subtitle = subtitle
                            )
                        }
                    }

                    if (isMainLibrary && smartCategories.isNotEmpty()) {
                        item(span = { GridItemSpan(cols) }, contentType = "smart_categories") {
                            val stripAlpha by animateFloatAsState(
                                targetValue = if (inSelectionMode) 0.25f else 1f,
                                animationSpec = spring(dampingRatio = 0.85f, stiffness = 400f),
                                label = "stripAlpha"
                            )
                            val stripScale by animateFloatAsState(
                                targetValue = if (inSelectionMode) 0.96f else 1f,
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 400f),
                                label = "stripScale"
                            )
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    alpha = stripAlpha
                                    scaleX = stripScale
                                    scaleY = stripScale
                                }
                            ) {
                                SmartCategoryStrip(
                                    categories = smartCategories,
                                    onSelect = { cat -> if (!inSelectionMode) onSmartCategoryClick(cat) }
                                )
                            }
                        }
                    }

                    if (isMainLibrary && !inSelectionMode && pinnedAlbums.isNotEmpty()) {
                        item(span = { GridItemSpan(cols) }, contentType = "pinned_albums") {
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                lazyRowItems(pinnedAlbums, key = { "pin_${it.name}" }) { album ->
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (isDark) Color.White.copy(alpha = 0.09f)
                                                else Color.Black.copy(alpha = 0.06f)
                                            )
                                            .border(
                                                0.7.dp,
                                                if (isDark) Color.White.copy(alpha = 0.16f)
                                                else Color.Black.copy(alpha = 0.09f),
                                                CircleShape
                                            )
                                            .bouncyClickable(pressedScale = 0.90f) { onPinnedAlbumClick(album) }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = IosIcons.PinFill,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = album.name,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (items.isEmpty()) {
                        item(span = { GridItemSpan(cols) }, contentType = "empty") {
                            Box(
                                modifier = Modifier.padding(top = 100.dp, start = 24.dp, end = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.emptyMedia,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    } else if (showMonthHeaders) {
                        for (section in monthSections) {
                            item(
                                key = "month_${section.key}",
                                span = { GridItemSpan(cols) },
                                contentType = "month_header"
                            ) {
                                Text(
                                    text = section.label,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 8.dp)
                                )
                            }
                            items(
                                items = section.items,
                                key = { it.id * 2 + if (it.isVideo) 1 else 0 },
                                contentType = { if (it.isVideo) "video" else "image" }
                            ) { item ->
                                MediaThumbTile(
                                    item = item,
                                    inSelectionMode = inSelectionMode,
                                    isSelected = item.path in selectedPaths,
                                    isFavorite = item.path in favorites,
                                    isScrubbing = isDraggingScrollbar,
                                    compactMode = cols >= 6,
                                    onClick = { onItemClick(item) },
                                    onLongClick = { if (inSelectionMode) onItemLongClick(item) },
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = null,
                                        placementSpec = spring(dampingRatio = 0.84f, stiffness = 340f),
                                        fadeOutSpec = null
                                    )
                                )
                            }
                        }
                    } else {
                        items(
                            items = items,
                            key = { it.id * 2 + if (it.isVideo) 1 else 0 },
                            contentType = { if (it.isVideo) "video" else "image" }
                        ) { item ->
                            MediaThumbTile(
                                item = item,
                                inSelectionMode = inSelectionMode,
                                isSelected = item.path in selectedPaths,
                                isFavorite = item.path in favorites,
                                isScrubbing = isDraggingScrollbar,
                                compactMode = cols >= 6,
                                onClick = { onItemClick(item) },
                                onLongClick = { if (inSelectionMode) onItemLongClick(item) },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = null,
                                    placementSpec = spring(dampingRatio = 0.84f, stiffness = 340f),
                                    fadeOutSpec = null
                                )
                            )
                        }
                    }
                }
            }
        }

        // Google-Gallery-style right-edge fast-scroll thumb with customizable date bubble!
        if (canFastScroll) {
            AnimatedVisibility(
                visible = showScrollbar,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(260)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .statusBarsPadding()
                    .padding(top = 84.dp, bottom = 112.dp)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(end = 10.dp),
                    contentAlignment = Alignment.TopEnd
                ) {
                    val thumbHeightDp = 46.dp
                    val trackPx = with(density) { (maxHeight - thumbHeightDp).coerceAtLeast(1.dp).toPx() }

                    Row(
                        modifier = Modifier
                            .offset {
                                val frac = if (isDraggingScrollbar) dragFraction else scrollFractionState.value
                                IntOffset(0, (frac * trackPx).roundToInt())
                            }
                            .pointerInput(trackPx) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        dragFraction = scrollFractionState.value
                                        isDraggingScrollbar = true
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                    onDragEnd = { isDraggingScrollbar = false },
                                    onDragCancel = { isDraggingScrollbar = false },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        dragFraction = ((dragFraction * trackPx + dragAmount) / trackPx).coerceIn(0f, 1f)
                                    }
                                )
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val labelNow = currentDateLabelState.value
                        if (labelNow.isNotEmpty() && (isDraggingScrollbar || showScrollbar)) {
                            Box(
                                modifier = Modifier
                                    .shadow(14.dp, CircleShape, ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.16f))
                                    .let { m ->
                                        if (true) {
                                            m.liquidGlass(
                                                hazeState = gridHazeState,
                                                liquidGlassEnabled = liquidGlassEnabled,
                                                reduceDynamicBlur = reduceDynamicBlur,
                                                shape = CircleShape
                                            )
                                        } else {
                                            m.clip(CircleShape).background(
                                                if (isDark) Color(0xFF1C1C20).copy(alpha = 0.72f)
                                                else Color.White.copy(alpha = 0.78f)
                                            )
                                        }
                                    }
                                    .padding(horizontal = 13.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = labelNow,
                                    color = if (isDark) Color.White else Color(0xFF111113),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // iOS 26 floating full-rounded Liquid Glass capsule drag handle (detached from right edge)
                        val handleShape = CircleShape
                        Box(
                            modifier = Modifier
                                .size(width = 34.dp, height = thumbHeightDp)
                                .let { m ->
                                    if (true) {
                                        m.liquidGlass(
                                            hazeState = gridHazeState,
                                            liquidGlassEnabled = liquidGlassEnabled,
                                            reduceDynamicBlur = reduceDynamicBlur,
                                            shape = handleShape
                                        )
                                    } else {
                                        m.clip(handleShape).background(
                                            if (isDark) Color(0xFF1C1C20).copy(alpha = 0.72f)
                                            else Color.White.copy(alpha = 0.78f)
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = IosIcons.ChevronUpDown,
                                contentDescription = "Scroll cepat",
                                tint = if (isDark) Color.White.copy(alpha = 0.88f) else Color(0xFF2C2C2E),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Pull-down Private Vault padlock indicator (animates Lock -> LockOpen!)
        if (pullEnabled && animatedPullPx > 8f) {
            val progress = (animatedPullPx / unlockThresholdPx).coerceIn(0f, 1f)
            val isUnlockedState = animatedPullPx >= unlockThresholdPx
            val pillScale by animateFloatAsState(
                targetValue = if (isUnlockedState) 1.08f else 0.86f + (0.14f * progress),
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
                label = "vaultPillScale"
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 10.dp)
                    .graphicsLayer {
                        alpha = progress
                        scaleX = pillScale
                        scaleY = pillScale
                    }
            ) {
                Box(
                    modifier = Modifier
                        .shadow(
                            elevation = if (isDark) 12.dp else 8.dp,
                            shape = CircleShape,
                            clip = true,
                            ambientColor = Color.Black.copy(alpha = if (isDark) 0.36f else 0.12f),
                            spotColor = Color.Black.copy(alpha = if (isDark) 0.36f else 0.14f)
                        )
                        .clip(CircleShape)
                        .background(
                            if (isDark) Color(0xFF1C1C22).copy(alpha = 0.90f)
                            else Color.White.copy(alpha = 0.96f)
                        )
                        .border(
                            width = 0.85.dp,
                            color = if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.08f),
                            shape = CircleShape
                        )
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedContent(targetState = isUnlockedState, label = "lockIcon") { unlocked ->
                        Icon(
                            imageVector = if (unlocked) IosIcons.LockOpen else IosIcons.Lock,
                            contentDescription = "Brankas Privat",
                            tint = if (unlocked) Color(0xFF34C759) else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = if (isUnlockedState) strings.releaseToOpenVault else strings.pullForVault,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                }
            }
        }

        // Feather-light status bar readability scrim (clean & clear, no milky haze band over photos)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(10.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(bg.copy(alpha = if (isDark) 0.42f else 0.28f), bg.copy(alpha = 0f))
                    )
                )
        )

        // Main Gallery top-right iOS 26 Profile Avatar + Liquid Glass '...' button
        AnimatedVisibility(
            visible = isMainLibrary && onBack == null && !inSelectionMode && (onStartSelectMode != null || onOpenSettings != null || onOpenTrash != null || onOpenFavorites != null),
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.78f,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f)
            ),
            exit = fadeOut(tween(130)) + scaleOut(
                targetScale = 0.80f,
                animationSpec = tween(130)
            ),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 8.dp, end = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onOpenProfile != null) {
                    FramrProfileAvatar(
                        name = profileName,
                        avatarPath = profileAvatarPath,
                        avatarVersion = profileAvatarVersion,
                        size = 46.dp,
                        borderColor = if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.10f),
                        modifier = Modifier.bouncyClickable(pressedScale = 0.88f) {
                            onOpenProfile()
                        }
                    )
                }
                GlassCircleButton(
                    icon = IosIcons.Ellipsis,
                    contentDescription = strings.menu,
                    hazeState = gridHazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    onClick = { showMainMenu = !showMainMenu },
                    size = 48.dp,
                    iconSize = 25.dp,
                    modifier = Modifier.liquidMenuTriggerFeedback(expanded = showMainMenu, direction = 1f)
                )
            }
        }

        // Outside scrim to dismiss menu smoothly
        if (showMainMenu) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showMainMenu = false }
            )
        }

        // iOS 26 Liquid Glass Morphing Menu (expands directly out of the ... circle button!)
        val mainMenuFg = if (isDark) Color.White else Color(0xFF111113)
        val mainDividerColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
        MorphingLiquidGlassMenu(
            expanded = showMainMenu && isMainLibrary && !inSelectionMode,
            hazeState = gridHazeState,
            liquidGlassEnabled = liquidGlassEnabled,
            reduceDynamicBlur = reduceDynamicBlur,
            buttonSize = 48.dp,
            menuWidth = 216.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 8.dp, end = 16.dp)
        ) {
            val menuFg = mainMenuFg
            val dividerColor = mainDividerColor
            run {
                if (onStartSelectMode != null) {
                    IosMenuRow(
                        label = strings.selectItems,
                        icon = IosIcons.CheckCircleFill,
                        tint = menuFg,
                        onClick = {
                            showMainMenu = false
                            onStartSelectMode()
                        }
                    )
                    HorizontalDivider(thickness = 0.6.dp, color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
                }
                if (onOpenSwipeCleaner != null) {
                    IosMenuRow(
                        label = strings.swipeSort,
                        icon = IosIcons.Sparkles,
                        tint = Color(0xFF0A84FF),
                        labelColor = menuFg,
                        onClick = {
                            showMainMenu = false
                            onOpenSwipeCleaner()
                        }
                    )
                    HorizontalDivider(thickness = 0.6.dp, color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
                }
                if (onOpenFavorites != null) {
                    IosMenuRow(
                        label = strings.favorites,
                        icon = IosIcons.HeartFilled,
                        tint = Color(0xFFFF375F),
                        labelColor = menuFg,
                        onClick = {
                            showMainMenu = false
                            onOpenFavorites()
                        }
                    )
                    HorizontalDivider(thickness = 0.6.dp, color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
                }
                if (onOpenSettings != null) {
                    IosMenuRow(
                        label = strings.tabSettings,
                        icon = IosIcons.Settings,
                        tint = menuFg,
                        onClick = {
                            showMainMenu = false
                            onOpenSettings()
                        }
                    )
                    HorizontalDivider(thickness = 0.6.dp, color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
                }
                if (onOpenTrash != null) {
                    IosMenuRow(
                        label = strings.trash,
                        icon = IosIcons.Trash,
                        tint = Color(0xFFFF453A),
                        onClick = {
                            showMainMenu = false
                            onOpenTrash()
                        }
                    )
                }
            }
        }

        // Floating Liquid Glass Selection Bar when multi-selecting
        AnimatedVisibility(
            visible = inSelectionMode,
            enter = slideInVertically(
                initialOffsetY = { -it / 2 },
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f)
            ) + fadeIn(tween(180)) + scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(dampingRatio = 0.74f, stiffness = 420f)
            ),
            exit = slideOutVertically(
                targetOffsetY = { -it / 2 },
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 480f)
            ) + fadeOut(tween(140)) + scaleOut(
                targetScale = 0.94f,
                animationSpec = tween(140)
            ),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassCircleButton(
                        icon = IosIcons.Close,
                        contentDescription = strings.cancel,
                        hazeState = gridHazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        onClick = {
                            showSelectionMenu = false
                            onClearSelection()
                        },
                        size = 46.dp,
                        iconSize = 22.dp
                    )
                    GlassPillButton(
                        text = strings.selectedCount(selectedPaths.size),
                        hazeState = gridHazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        onClick = {}
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedVisibility(
                        visible = selectedPaths.isNotEmpty() && onBatchMoveToTrash != null,
                        enter = fadeIn(tween(140)) + scaleIn(
                            initialScale = 0.55f,
                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f)
                        ),
                        exit = fadeOut(tween(110)) + scaleOut(
                            targetScale = 0.65f,
                            animationSpec = tween(110)
                        )
                    ) {
                        GlassPillButton(
                            text = strings.delete,
                            hazeState = gridHazeState,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            contentColor = Color(0xFFFF453A),
                            onClick = {
                                showSelectionMenu = false
                                onBatchMoveToTrash?.invoke()
                            }
                        )
                    }
                    GlassCircleButton(
                        icon = IosIcons.Ellipsis,
                        contentDescription = strings.more,
                        hazeState = gridHazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        onClick = { showSelectionMenu = !showSelectionMenu },
                        size = 48.dp,
                        iconSize = 25.dp,
                        modifier = Modifier.liquidMenuTriggerFeedback(expanded = showSelectionMenu, direction = 1f)
                    )
                }
            }
        }

        // Scrim to dismiss Selection Action Menu
        if (showSelectionMenu && inSelectionMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showSelectionMenu = false }
            )
        }

        // Liquid Glass Morphing Selection Actions Menu (morphs out of the ... circle!)
        MorphingLiquidGlassMenu(
            expanded = showSelectionMenu && inSelectionMode,
            hazeState = gridHazeState,
            liquidGlassEnabled = liquidGlassEnabled,
            reduceDynamicBlur = reduceDynamicBlur,
            buttonSize = 48.dp,
            menuWidth = 226.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 12.dp, end = 16.dp)
        ) {
            val menuFg = if (isDark) Color.White else Color(0xFF111113)
            val dividerColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
            val allSelected = items.isNotEmpty() && items.all { it.path in selectedPaths }
            val hasSelected = selectedPaths.isNotEmpty()
            run {
                IosMenuRow(
                    label = if (allSelected) strings.deselectAll else strings.selectAll,
                    icon = IosIcons.CheckCircleFill,
                    tint = menuFg,
                    onClick = {
                        showSelectionMenu = false
                        onToggleSelectAll()
                    }
                )
                if (hasSelected) {
                    if (onBatchShare != null) {
                        HorizontalDivider(thickness = 0.6.dp, color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
                        IosMenuRow(
                            label = strings.share,
                            icon = IosIcons.Share,
                            tint = menuFg,
                            onClick = {
                                showSelectionMenu = false
                                onBatchShare()
                            }
                        )
                    }
                    if (onBatchToggleFavorite != null) {
                        HorizontalDivider(thickness = 0.6.dp, color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
                        IosMenuRow(
                            label = strings.favorite,
                            icon = IosIcons.HeartFilled,
                            tint = Color(0xFFFF375F),
                            labelColor = menuFg,
                            onClick = {
                                showSelectionMenu = false
                                onBatchToggleFavorite()
                            }
                        )
                    }
                    if (onBatchMoveFolder != null) {
                        HorizontalDivider(thickness = 0.6.dp, color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
                        IosMenuRow(
                            label = strings.moveToFolder,
                            icon = IosIcons.FolderMove,
                            tint = menuFg,
                            onClick = {
                                showSelectionMenu = false
                                onBatchMoveFolder()
                            }
                        )
                    }
                    if (onBatchHideToVault != null) {
                        HorizontalDivider(thickness = 0.6.dp, color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
                        IosMenuRow(
                            label = strings.hideToVault,
                            icon = IosIcons.Lock,
                            tint = menuFg,
                            onClick = {
                                showSelectionMenu = false
                                onBatchHideToVault()
                            }
                        )
                    }
                }
            }
        }

        // Floating circular Liquid Glass back button inside Albums (when not selecting)
        AnimatedVisibility(
            visible = onBack != null && !inSelectionMode,
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.78f,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f)
            ),
            exit = fadeOut(tween(130)) + scaleOut(
                targetScale = 0.80f,
                animationSpec = tween(130)
            ),
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 16.dp, top = 12.dp)
        ) {
            GlassCircleButton(
                icon = IosIcons.ChevronLeft,
                contentDescription = strings.back,
                hazeState = gridHazeState,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                onClick = { onBack?.invoke() }
            )
        }
    }
    }
}

private val TileCornerRest = RoundedCornerShape(3.dp)
private val TileCornerSelected = RoundedCornerShape(10.dp)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaThumbTile(
    item: MediaItem,
    inSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    isFavorite: Boolean = false,
    isScrubbing: Boolean = false,
    compactMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tileScaleState = if (inSelectionMode) {
        animateFloatAsState(
            targetValue = if (isSelected) 0.90f else 1f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = 460f),
            label = "selectScale"
        )
    } else null
    val decodeSize = if (compactMode) 128 else 200
    val request = remember(item.uri, item.isVideo, decodeSize) {
        ImageRequest.Builder(context)
            .data(item.uri)
            .size(decodeSize)
            .precision(Precision.INEXACT)
            .allowRgb565(true)
            .crossfade(false)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .apply {
                if (item.isVideo) videoFrameMillis(0L)
            }
            .build()
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(if (isSelected) TileCornerSelected else TileCornerRest)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        if (!isScrubbing || !item.isVideo) {
            val imgMod = if (tileScaleState != null) {
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = tileScaleState.value
                        scaleX = s
                        scaleY = s
                    }
                    .clip(if (isSelected) TileCornerSelected else TileCornerRest)
            } else {
                Modifier.fillMaxSize()
            }
            AsyncImage(
                model = request,
                contentDescription = item.displayName,
                contentScale = ContentScale.Crop,
                modifier = imgMod
            )
        }

        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.22f))
            )
        }

        if (inSelectionMode) {
            val checkPopScaleState = animateFloatAsState(
                targetValue = if (isSelected) 1.08f else 0.94f,
                animationSpec = spring(dampingRatio = 0.50f, stiffness = 540f),
                label = "checkPop"
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(22.dp)
                    .graphicsLayer {
                        val s = checkPopScaleState.value
                        scaleX = s
                        scaleY = s
                    },
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = IosIcons.CheckCircleFill,
                        contentDescription = "Dipilih",
                        tint = Color(0xFF0A84FF),
                        modifier = Modifier
                            .size(22.dp)
                            .background(Color.White, CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.28f))
                            .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                    )
                }
            }
        }

        if (isFavorite && !inSelectionMode && !compactMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
            ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.42f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = IosIcons.HeartFilled,
                    contentDescription = "Favorit",
                    tint = Color(0xFFFF375F),
                    modifier = Modifier.size(12.dp)
                )
            }
            }
        }

        if (item.isVideo && !compactMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(28.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.48f))
                        )
                    )
            )
            Text(
                text = formatDuration(item.durationMs),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.1.sp,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.60f),
                        offset = Offset(0f, 1f),
                        blurRadius = 4f
                    )
                ),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 4.dp)
            )
        }
    }
}


@Composable
private fun LibraryHeaderContent(
    isMainLibrary: Boolean,
    inSelectionMode: Boolean,
    isDark: Boolean,
    title: String,
    subtitle: String
) {
    if (isMainLibrary && !inSelectionMode) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 14.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(
                        if (isDark) R.drawable.ic_framr_fg_light_ink else R.drawable.ic_framr_fg_dark_ink
                    ),
                    contentDescription = "Framr",
                    modifier = Modifier.size(30.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "Framr",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    } else if (!inSelectionMode) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 14.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        Spacer(Modifier.statusBarsPadding().height(8.dp))
    }
}

/**
 * Calm, unified breathing opacity shared across all skeleton tiles (zero harsh per-tile spotlights!).
 */
@Composable
private fun rememberSkeletonPulseAlpha(): Float {
    val transition = rememberInfiniteTransition(label = "gallerySkeletonPulse")
    val alpha by transition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.84f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 880, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeletonAlpha"
    )
    return alpha
}

@Composable
private fun SkeletonPillHeader(widthDp: Int, pulseAlpha: Float) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val fill = if (isDark) Color(0xFF1E1E22) else Color(0xFFE6E6EC)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, top = 14.dp, bottom = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .width(widthDp.dp)
                .height(15.dp)
                .clip(CircleShape)
                .background(fill.copy(alpha = pulseAlpha))
        )
    }
}

@Composable
private fun SkeletonGridTile(pulseAlpha: Float) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val fill = if (isDark) Color(0xFF1A1A1E) else Color(0xFFE8E8EE)
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .background(fill.copy(alpha = pulseAlpha))
    )
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600
    val min = (totalSec % 3600) / 60
    val sec = totalSec % 60
    return if (hrs > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hrs, min, sec)
    } else {
        String.format(Locale.US, "%d:%02d", min, sec)
    }
}

@Composable
private fun SmartCategoryStrip(
    categories: List<SmartCategory>,
    onSelect: (SmartCategory) -> Unit
) {
    val context = LocalContext.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        lazyRowItems(
            items = categories,
            key = { it.id }
        ) { cat ->
            val coverUri = cat.cover?.uri
            val request = remember(coverUri) {
                ImageRequest.Builder(context)
                    .data(coverUri)
                    .size(180)
                    .precision(Precision.INEXACT)
                    .allowRgb565(true)
                    .crossfade(140)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .build()
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .width(78.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(cat) }
            ) {
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    AsyncImage(
                        model = request,
                        contentDescription = cat.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Text(
                    text = cat.name,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private data class MonthSection(
    val key: String,
    val label: String,
    val items: List<MediaItem>
)

private fun groupMediaByMonth(items: List<MediaItem>): List<MonthSection> {
    if (items.isEmpty()) return emptyList()
    val idLocale = Locale("id", "ID")
    val cal = Calendar.getInstance()
    val currentYear = cal.get(Calendar.YEAR)
    val monthFmt = SimpleDateFormat("MMMM", idLocale)
    val monthYearFmt = SimpleDateFormat("MMMM yyyy", idLocale)

    val map = LinkedHashMap<String, Pair<String, ArrayList<MediaItem>>>()
    for (item in items) {
        val ms = item.dateModifiedSec * 1000L
        cal.timeInMillis = ms
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH)
        val key = "$y-$m"
        val existing = map[key]
        if (existing != null) {
            existing.second.add(item)
        } else {
            val rawLabel = if (y == currentYear) monthFmt.format(Date(ms)) else monthYearFmt.format(Date(ms))
            val label = rawLabel.replaceFirstChar { if (it.isLowerCase()) it.titlecase(idLocale) else it.toString() }
            map[key] = label to arrayListOf(item)
        }
    }
    return map.entries.map { (k, v) -> MonthSection(key = k, label = v.first, items = v.second) }
}

private val scrollMonthYearFmt = ThreadLocal.withInitial { SimpleDateFormat("MMM yyyy", Locale("id", "ID")) }
private val scrollFullDateFmt = ThreadLocal.withInitial { SimpleDateFormat("d MMM yyyy", Locale("id", "ID")) }

private fun formatScrollDateLabel(ms: Long, mode: ScrollDateMode): String {
    if (ms <= 0L || mode == ScrollDateMode.OFF) return ""
    val fmt = when (mode) {
        ScrollDateMode.MONTH_YEAR -> scrollMonthYearFmt.get()
        ScrollDateMode.FULL_DATE -> scrollFullDateFmt.get()
        ScrollDateMode.OFF -> return ""
    } ?: return ""
    return fmt.format(Date(ms)).replace(".", "")
}

@Composable
private fun IosMenuRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    labelColor: Color = tint,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            color = labelColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
