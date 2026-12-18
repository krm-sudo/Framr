package com.app.framr.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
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
import com.app.framr.ui.components.PeekHoldAction
import com.app.framr.ui.components.MediaPeekOverlay
import com.app.framr.data.AlbumFolder
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import com.app.framr.data.SmartCategory
import com.app.framr.ui.components.GlassCircleButton
import com.app.framr.ui.components.IosIcons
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
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.runtime.LaunchedEffect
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
    onPullToUnlockVault: (() -> Unit)? = null,
    onDockCollapseChange: (Boolean) -> Unit = {},
    onBack: (() -> Unit)? = null,
    hazeState: HazeState? = null,
    scrollDateMode: ScrollDateMode = ScrollDateMode.MONTH_YEAR,
    liquidGlassEnabled: Boolean = true,
    reduceDynamicBlur: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bg = MaterialTheme.colorScheme.background
    val isDark = bg.luminance() < 0.5f
    val cols = columns.coerceIn(2, 6)
    val inSelectionMode = selectedPaths.isNotEmpty() || forceSelectionMode
    var showMainMenu by remember { mutableStateOf(false) }
    var peekItem by remember { mutableStateOf<MediaItem?>(null) }
    var peekHoveredAction by remember { mutableStateOf<PeekHoldAction?>(null) }
    var peekVideoScrubFrac by remember { mutableStateOf<Float?>(null) }
    val peekActionBounds = remember { mutableMapOf<PeekHoldAction, Rect>() }
    var peekCardBounds by remember { mutableStateOf<Rect?>(null) }
    var gridOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    val peekBgBlur by animateDpAsState(
        targetValue = if (peekItem != null && !reduceDynamicBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 14.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 420f),
        label = "peekBgBlur"
    )
    val gridState = rememberLazyGridState()
    val gridHazeState = remember { HazeState() }
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val monthSections = remember(items) { groupMediaByMonth(items) }
    val appContext = LocalContext.current
    LaunchedEffect(gridState, items, cols) {
        if (items.isEmpty()) return@LaunchedEffect
        val imageLoader = Coil.imageLoader(appContext)
        val decodePx = if (cols >= 6) 128 else 200
        snapshotFlow {
            val info = gridState.layoutInfo
            info.visibleItemsInfo.lastOrNull()?.index ?: 0
        }
            .distinctUntilChanged()
            .collect { lastIdx ->
                val aheadCount = (cols * 2).coerceAtMost(12)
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
    val keyToMediaIndex = remember(orderedMedia) {
        HashMap<Any, Int>(orderedMedia.size * 2).apply {
            orderedMedia.forEachIndexed { idx, m ->
                put(m.id * 2 + if (m.isVideo) 1 else 0, idx)
            }
        }
    }
    val latestSelectedPaths by rememberUpdatedState(selectedPaths)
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
    val gridIndexToMedia = remember(leadingHeaderCount, showMonthHeaders, monthSections, items) {
        val list = ArrayList<MediaItem?>()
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
    val animatedPullPx by animateFloatAsState(
        targetValue = pullPx,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
        label = "vaultPull"
    )

    val vaultNestedScroll = remember(pullEnabled, unlockThresholdPx, maxPullPx) {
        object : NestedScrollConnection {
            private var scrollAccumY = 0f
            private var lastCollapsed = false

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) {
                    val atTopNow = gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset < 40
                    if (atTopNow) {
                        scrollAccumY = 0f
                        if (lastCollapsed) {
                            lastCollapsed = false
                            onDockCollapseChange(false)
                        }
                    } else {
                        if ((available.y < 0f && scrollAccumY > 0f) || (available.y > 0f && scrollAccumY < 0f)) {
                            scrollAccumY = 0f
                        }
                        scrollAccumY += available.y
                        if (scrollAccumY < -48f && !lastCollapsed) {
                            lastCollapsed = true
                            onDockCollapseChange(true)
                        } else if (scrollAccumY > 36f && lastCollapsed) {
                            lastCollapsed = false
                            onDockCollapseChange(false)
                        }
                    }
                }
                if (!pullEnabled) return Offset.Zero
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
                if (!pullEnabled || source != NestedScrollSource.UserInput) return Offset.Zero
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
                if (pullEnabled && pullPx > 0f) {
                    val shouldUnlock = pullPx >= unlockThresholdPx
                    pullPx = 0f
                    reachedUnlock = false
                    if (shouldUnlock) {
                        onPullToUnlockVault?.invoke()
                    }
                }
                return Velocity.Zero
            }
        }
    }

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
                .then(if (peekBgBlur > 0.dp) Modifier.blur(peekBgBlur) else Modifier)
                .hazeSource(gridHazeState)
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
                        .offset { IntOffset(0, (animatedPullPx * 0.48f).roundToInt()) }
                        .let { base ->
                            if (inSelectionMode) {
                                base.pointerInput(Unit) {
                                    val touchSlop = viewConfiguration.touchSlop
                                    val holdStartMs = 200L
                                    val autoScrollZonePx = 88.dp.toPx()
                                    val maxAutoScrollPx = 26.dp.toPx()

                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val downId = down.id
                                        val downPos = down.position
                                        val anchorHit = hitTestMediaAt(downPos) ?: return@awaitEachGesture

                                        var dragActivated = false
                                        var currentPos = downPos

                                        // Activate iOS-style range drag-select either by:
                                        // (a) sliding horizontally past touchSlop immediately, OR
                                        // (b) holding briefly (~200ms) then sliding in any direction.
                                        // Immediate vertical swipes pass through untouched to scroll the grid!
                                        val waitResult = withTimeoutOrNull(holdStartMs) {
                                            while (true) {
                                                val ev = awaitPointerEvent(PointerEventPass.Initial)
                                                val pressed = ev.changes.filter { it.pressed }
                                                if (pressed.size != 1) return@withTimeoutOrNull false
                                                val ch = ev.changes.firstOrNull { it.id == downId }
                                                if (ch == null || !ch.pressed) return@withTimeoutOrNull false
                                                currentPos = ch.position
                                                val dx = abs(ch.position.x - downPos.x)
                                                val dy = abs(ch.position.y - downPos.y)
                                                val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                                                if (dist > touchSlop) {
                                                    if (dx > dy * 1.15f) {
                                                        ch.consume()
                                                        return@withTimeoutOrNull true
                                                    } else {
                                                        // Vertical scroll gesture — let LazyVerticalGrid scroll normally
                                                        return@withTimeoutOrNull false
                                                    }
                                                }
                                            }
                                        }

                                        dragActivated = when (waitResult) {
                                            true -> true
                                            false -> false
                                            null -> true // 200ms hold elapsed cleanly
                                        }
                                        if (!dragActivated) return@awaitEachGesture

                                        val anchorIdx = anchorHit.first
                                        val anchorMedia = anchorHit.second
                                        val baseSelection = latestSelectedPaths
                                        val selectMode = anchorMedia.path !in baseSelection
                                        var lastRangeEndIdx = anchorIdx

                                        fun applyRange(endIdx: Int) {
                                            val list = latestOrderedMedia
                                            val lo = minOf(anchorIdx, endIdx).coerceIn(0, (list.size - 1).coerceAtLeast(0))
                                            val hi = maxOf(anchorIdx, endIdx).coerceIn(0, (list.size - 1).coerceAtLeast(0))
                                            val cb = latestOnSelectionChange
                                            if (cb != null) {
                                                val updated = baseSelection.toMutableSet()
                                                if (selectMode) {
                                                    for (i in lo..hi) updated.add(list[i].path)
                                                } else {
                                                    for (i in lo..hi) updated.remove(list[i].path)
                                                }
                                                cb(updated)
                                            } else {
                                                for (i in lo..hi) latestOnDragSelectPath(list[i].path)
                                            }
                                        }

                                        applyRange(anchorIdx)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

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
                                                        val h = hitTestMediaAt(currentPos)
                                                        if (h != null && h.first != lastRangeEndIdx) {
                                                            lastRangeEndIdx = h.first
                                                            applyRange(h.first)
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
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
                                                val h = hitTestMediaAt(currentPos)
                                                if (h != null && h.first != lastRangeEndIdx) {
                                                    lastRangeEndIdx = h.first
                                                    applyRange(h.first)
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                        } finally {
                                            autoScrollJob?.cancel()
                                        }
                                    }
                                }
                            } else {
                                base
                                    .onGloballyPositioned { gridOriginInRoot = it.positionInRoot() }
                                    .pointerInput(gridIndexToMedia) {
                                        val touchSlop = viewConfiguration.touchSlop
                                        val holdTimeoutMs = 340L
                                        val hitPadPx = 20.dp.toPx()
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val downPos = down.position
                                            val downId = down.id

                                            // Wait for steady single-finger hold (~340ms) without moving past touchSlop
                                            var cancelled = false
                                            val waited = withTimeoutOrNull(holdTimeoutMs) {
                                                while (true) {
                                                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                                                    val pressed = ev.changes.filter { it.pressed }
                                                    if (pressed.size != 1) {
                                                        cancelled = true
                                                        return@withTimeoutOrNull true
                                                    }
                                                    val ch = ev.changes.firstOrNull { it.id == downId }
                                                    if (ch == null || !ch.pressed) {
                                                        cancelled = true
                                                        return@withTimeoutOrNull true
                                                    }
                                                    val dist = hypot(
                                                        (ch.position.x - downPos.x).toDouble(),
                                                        (ch.position.y - downPos.y).toDouble()
                                                    ).toFloat()
                                                    if (dist > touchSlop) {
                                                        cancelled = true
                                                        return@withTimeoutOrNull true
                                                    }
                                                }
                                            }
                                            if (cancelled || waited != null) return@awaitEachGesture

                                            // Long-press fired! Find the exact grid item under downPos
                                            val heldMedia = hitTestMediaAt(downPos)?.second
                                                ?: return@awaitEachGesture

                                            peekActionBounds.clear()
                                            peekCardBounds = null
                                            peekHoveredAction = null
                                            peekVideoScrubFrac = null
                                            peekItem = heldMedia
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                            var lastHovered: PeekHoldAction? = null
                                            try {
                                                // Intercept in PointerEventPass.Initial so LazyVerticalGrid scroll & child clicks
                                                // NEVER steal or cancel the gesture while sliding to the action pills!
                                                while (true) {
                                                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                                                    val ch = ev.changes.firstOrNull { it.id == downId }
                                                    ev.changes.forEach { it.consume() }
                                                    if (ch == null || !ch.pressed) break

                                                    val fingerRoot = ch.position + gridOriginInRoot
                                                    var hovered: PeekHoldAction? = null
                                                    for ((act, rect) in peekActionBounds) {
                                                        if (fingerRoot.x in (rect.left - 8f)..(rect.right + 8f) &&
                                                            fingerRoot.y in (rect.top - hitPadPx)..(rect.bottom + hitPadPx)
                                                        ) {
                                                            hovered = act
                                                            break
                                                        }
                                                    }
                                                    if (hovered != lastHovered) {
                                                        lastHovered = hovered
                                                        peekHoveredAction = hovered
                                                        if (hovered != null) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    }

                                                    // If holding a video and finger is over the preview card, scrub horizontally live!
                                                    val cardRect = peekCardBounds
                                                    if (heldMedia.isVideo && hovered == null && cardRect != null &&
                                                        fingerRoot.y in cardRect.top..cardRect.bottom &&
                                                        cardRect.width > 1f
                                                    ) {
                                                        val frac = ((fingerRoot.x - cardRect.left) / cardRect.width).coerceIn(0f, 1f)
                                                        peekVideoScrubFrac = frac
                                                    } else {
                                                        peekVideoScrubFrac = null
                                                    }
                                                }
                                            } finally {
                                                val chosen = lastHovered
                                                peekItem = null
                                                peekHoveredAction = null
                                                peekVideoScrubFrac = null
                                                if (chosen != null) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    when (chosen) {
                                                        PeekHoldAction.MOVE -> onMoveToFolder(heldMedia)
                                                        PeekHoldAction.FAVORITE -> onToggleFavorite(heldMedia)
                                                        PeekHoldAction.SELECT -> onItemLongClick(heldMedia)
                                                        PeekHoldAction.TRASH -> onMoveToTrash(heldMedia)
                                                    }
                                                }
                                            }
                                        }
                                    }
                            }
                        },
                    contentPadding = PaddingValues(
                        start = 2.dp,
                        end = 2.dp,
                        top = if (onBack != null || inSelectionMode) 60.dp else 0.dp,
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
                                            imageVector = Icons.Rounded.PushPin,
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
                                    text = "Belum ada foto atau video ditemukan.",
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
                                    onLongClick = { if (inSelectionMode) onItemLongClick(item) }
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
                                onLongClick = { if (inSelectionMode) onItemLongClick(item) }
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
                    modifier = Modifier.fillMaxHeight(),
                    contentAlignment = Alignment.TopEnd
                ) {
                    val thumbHeightDp = 44.dp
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

                        // iOS 26 Liquid Glass pill drag handle sticking cleanly to the right edge
                        val handleShape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp)
                        Box(
                            modifier = Modifier
                                .size(width = 36.dp, height = thumbHeightDp)
                                .shadow(14.dp, handleShape, ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.16f))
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
                                imageVector = Icons.Rounded.UnfoldMore,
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
                        text = if (isUnlockedState) "Lepas untuk buka Brankas" else "Tarik untuk Brankas Privat",
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                }
            }
        }

        // Subtle status bar gradient fade ornament
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(bg.copy(alpha = 0.80f), bg.copy(alpha = 0f))
                    )
                )
        )

        // Main Gallery top-right iOS 26 Liquid Glass '...' button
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
            GlassCircleButton(
                icon = IosIcons.Ellipsis,
                contentDescription = "Menu",
                hazeState = gridHazeState,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                onClick = { showMainMenu = !showMainMenu },
                size = 42.dp,
                iconSize = 21.dp
            )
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

        // iOS 26 Liquid Glass Popover Menu (Select / Favorites / Settings / Trash)
        AnimatedVisibility(
            visible = showMainMenu && isMainLibrary && !inSelectionMode,
            enter = fadeIn(tween(150)) + scaleIn(
                initialScale = 0.22f,
                transformOrigin = TransformOrigin(0.92f, 0.04f),
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f)
            ),
            exit = fadeOut(tween(130)) + scaleOut(
                targetScale = 0.26f,
                transformOrigin = TransformOrigin(0.92f, 0.04f),
                animationSpec = tween(130)
            ),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 58.dp, end = 16.dp)
        ) {
            val menuShape = RoundedCornerShape(22.dp)
            val menuFg = if (isDark) Color.White else Color(0xFF111113)
            val dividerColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
            Column(
                modifier = Modifier
                    .width(214.dp)
                    .shadow(
                        elevation = if (isDark) 24.dp else 14.dp,
                        shape = menuShape,
                        ambientColor = Color.Black.copy(alpha = 0.45f),
                        spotColor = Color.Black.copy(alpha = 0.45f)
                    )
                    .let { m ->
                        if (true) {
                            m.liquidGlass(
                                hazeState = gridHazeState,
                                liquidGlassEnabled = liquidGlassEnabled,
                                reduceDynamicBlur = reduceDynamicBlur,
                                shape = menuShape,
                                elevatedPopover = true
                            )
                        } else {
                            m.clip(menuShape).background(MaterialTheme.colorScheme.surface)
                        }
                    }
                    .padding(vertical = 6.dp)
            ) {
                if (onStartSelectMode != null) {
                    IosMenuRow(
                        label = "Pilih Item",
                        icon = Icons.Rounded.CheckCircle,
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
                        label = "Swipe Sortir",
                        icon = Icons.Rounded.AutoAwesome,
                        tint = Color(0xFF0A84FF),
                        labelColor = menuFg,
                        onClick = {
                            showMainMenu = false
                            onOpenSwipeCleaner()
                        }
                    )
                    HorizontalDivider(thickness = 0.6.dp, color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
                }
                if (onOpenScreenshotCleaner != null) {
                    IosMenuRow(
                        label = "Bersihkan SS",
                        icon = Icons.Rounded.CleaningServices,
                        tint = Color(0xFFFF9F0A),
                        labelColor = menuFg,
                        onClick = {
                            showMainMenu = false
                            onOpenScreenshotCleaner()
                        }
                    )
                    HorizontalDivider(thickness = 0.6.dp, color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
                }
                if (onOpenFavorites != null) {
                    IosMenuRow(
                        label = "Favorit",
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
                        label = "Setelan",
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
                        label = "Trash",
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
                        icon = Icons.Rounded.Close,
                        contentDescription = "Batal Pilih",
                        hazeState = gridHazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        onClick = onClearSelection,
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    GlassPillButton(
                        text = "${selectedPaths.size} dipilih",
                        hazeState = gridHazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        onClick = {}
                    )
                }
                val allSelected = items.isNotEmpty() && selectedPaths.size >= items.size
                GlassPillButton(
                    text = if (allSelected) "Batal Semua" else "Pilih Semua",
                    hazeState = gridHazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    onClick = onToggleSelectAll
                )
            }
        }

        // iOS 26 Liquid Glass Hold-Slide-Release Peek & Video Scrub Overlay
        MediaPeekOverlay(
            item = peekItem,
            isFavorite = peekItem?.let { it.path in favorites } == true,
            hoveredAction = peekHoveredAction,
            videoScrubFraction = peekVideoScrubFrac,
            hazeState = gridHazeState,
            liquidGlassEnabled = liquidGlassEnabled,
            reduceDynamicBlur = reduceDynamicBlur,
            onActionBoundsChanged = { action, rect -> peekActionBounds[action] = rect },
            onCardBoundsChanged = { rect -> peekCardBounds = rect }
        )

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
                contentDescription = "Kembali",
                hazeState = gridHazeState,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                onClick = { onBack?.invoke() }
            )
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
    onLongClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val tileScale = if (inSelectionMode) {
        animateFloatAsState(
            targetValue = if (isSelected) 0.90f else 1f,
            animationSpec = spring(dampingRatio = 0.6f, stiffness = 420f),
            label = "selectScale"
        ).value
    } else 1f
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
        modifier = Modifier
            .aspectRatio(1f)
            .clip(if (isSelected) TileCornerSelected else TileCornerRest)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        if (!isScrubbing || !item.isVideo) {
            val imgMod = if (inSelectionMode && tileScale != 1f) {
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = tileScale
                        scaleY = tileScale
                    }
                    .clip(TileCornerSelected)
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
            val checkPopScale by animateFloatAsState(
                targetValue = if (isSelected) 1.08f else 0.94f,
                animationSpec = spring(dampingRatio = 0.48f, stiffness = 520f),
                label = "checkPop"
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = checkPopScale
                        scaleY = checkPopScale
                    },
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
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
                    .bouncyClickable(pressedScale = 0.92f) { onSelect(cat) }
            ) {
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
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
                    softWrap = false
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

private fun formatScrollDateLabel(ms: Long, mode: ScrollDateMode): String {
    if (ms <= 0L || mode == ScrollDateMode.OFF) return ""
    val idLocale = Locale("id", "ID")
    val pattern = when (mode) {
        ScrollDateMode.MONTH_YEAR -> "MMM yyyy"
        ScrollDateMode.FULL_DATE -> "d MMM yyyy"
        ScrollDateMode.OFF -> return ""
    }
    val raw = SimpleDateFormat(pattern, idLocale).format(Date(ms))
    return raw.replace(".", "")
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
            .bouncyClickable(pressedScale = 0.96f, onClick = onClick)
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
            maxLines = 1
        )
    }
}
