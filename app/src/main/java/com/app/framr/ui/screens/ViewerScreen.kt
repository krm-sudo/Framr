package com.app.framr.ui.screens

import android.app.Activity
import androidx.core.view.WindowCompat
import android.app.WallpaperManager
import android.content.Context
import android.hardware.SensorManager
import android.view.OrientationEventListener
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.content.Intent
import android.content.ContentValues
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import java.io.FileOutputStream
import android.view.LayoutInflater
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.scaleIn
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.scaleOut
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import coil.compose.AsyncImage
import com.app.framr.R
import com.app.framr.data.AlbumFolder
import com.app.framr.data.MediaItem
import com.app.framr.data.OcrHelper
import com.app.framr.data.OcrResult
import com.app.framr.data.OcrWord
import com.app.framr.ui.components.LocalLiquidBackdrop
import com.app.framr.ui.i18n.LocalStrings
import com.app.framr.data.PrivacyShareHelper
import com.app.framr.ui.components.GlassCircleButton
import com.app.framr.ui.components.MorphingLiquidGlassMenu
import com.app.framr.ui.components.PopupMenuController
import androidx.compose.runtime.collectAsState
import com.app.framr.ui.components.liquidMenuTriggerFeedback
import com.app.framr.ui.components.LiquidMetaballUpwardMenu
import com.app.framr.ui.components.liquidElasticInteractive
import com.app.framr.ui.components.GlassPillButton
import com.app.framr.ui.components.VideoLiquidGlassOrb
import com.app.framr.ui.components.VideoSeekLiquidGlassOrb
import com.app.framr.ui.components.IosIcons
import com.app.framr.ui.components.LiquidGlassConfirmOverlay
import com.app.framr.ui.components.LiquidGlassModalOverlay
import com.app.framr.ui.components.LiquidGlassMoveFolderOverlay
import com.app.framr.ui.components.bouncyClickable
import com.app.framr.ui.components.liquidGlass
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ViewerScreen(
    items: List<MediaItem>,
    initialIndex: Int,
    favorites: Set<String>,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    videoSeekSeconds: Int = 10,
    isPausedByOverlay: Boolean = false,
    albums: List<AlbumFolder>,
    onClose: () -> Unit,
    onToggleFavorite: (MediaItem) -> Unit,
    onMoveToFolder: (MediaItem, File) -> Unit,
    onMoveToTrash: (MediaItem) -> Unit,
    onHideToVault: (MediaItem) -> Unit,
    onEditItem: (MediaItem) -> Unit = {},
    onMediaCreated: () -> Unit = {}
) {
    if (items.isEmpty()) {
        onClose()
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hazeState = remember { HazeState() }

    val safeStart = initialIndex.coerceIn(0, items.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeStart, pageCount = { items.size })
    val currentItem = items[pagerState.currentPage.coerceIn(0, items.lastIndex)]
    val isFavorite = currentItem.path in favorites

    var chromeVisible by remember { mutableStateOf(true) }
    var showMoreMenu by remember { mutableStateOf(false) }
    val menuDismissNonce by PopupMenuController.dismissNonce.collectAsState()
    LaunchedEffect(menuDismissNonce) {
        if (menuDismissNonce > 0) {
            showMoreMenu = false
        }
    }
    var showSpeedPicker by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var showWallpaperDialog by remember { mutableStateOf(false) }
    var showHdUpscale by remember { mutableStateOf(false) }
    var showMoveDialog by remember { mutableStateOf(false) }
    var showTrashConfirm by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var isCurrentZoomed by remember { mutableStateOf(false) }
    var isVideoScrubbing by remember { mutableStateOf(false) }
    // Apple iOS 26 Filmstrip auto-hide & swipe-to-reveal with elastic liquid bounce (for BOTH photos & videos!)
    var showFilmstrip by remember { mutableStateOf(true) }
    var isDraggingFilmstrip by remember { mutableStateOf(false) }
    var filmstripRevealNonce by remember { mutableIntStateOf(0) }
    LaunchedEffect(pagerState.currentPage, pagerState.isScrollInProgress, isDraggingFilmstrip) {
        showFilmstrip = true
        filmstripRevealNonce++
    }
    LaunchedEffect(filmstripRevealNonce, pagerState.isScrollInProgress, isDraggingFilmstrip) {
        if (!pagerState.isScrollInProgress && !isDraggingFilmstrip) {
            kotlinx.coroutines.delay(2800L)
            showFilmstrip = false
        }
    }

    // Reset speed when switching pages
    LaunchedEffect(pagerState.currentPage) {
        playbackSpeed = 1f
        showSpeedPicker = false
        showMoreMenu = false
        isCurrentZoomed = false
        isVideoScrubbing = false
    }

    // Live Text OCR state (hoisted here so BackHandler & Clean Focus Mode share it seamlessly)
    var ocrResult by remember(currentItem.uri) { mutableStateOf<OcrResult?>(null) }
    var liveTextActive by remember(currentItem.uri) { mutableStateOf(false) }
    var ocrSelStart by remember(currentItem.uri) { mutableIntStateOf(-1) }
    var ocrSelEnd by remember(currentItem.uri) { mutableIntStateOf(-1) }
    var showWordSelectSheet by remember(currentItem.uri) { mutableStateOf(false) }

    // Shared 1:1 photo zoom/pan state (updated directly by ZoomablePhotoPage with zero drift)
    val photoScaleState = remember(currentItem.uri) { mutableFloatStateOf(1f) }
    val photoOffsetXState = remember(currentItem.uri) { mutableFloatStateOf(0f) }
    val photoOffsetYState = remember(currentItem.uri) { mutableFloatStateOf(0f) }

    // Intercept system back button gracefully!
    BackHandler {
        when {
            liveTextActive -> {
                liveTextActive = false
                ocrSelStart = -1
                ocrSelEnd = -1
            }
            showInfo -> showInfo = false
            showHdUpscale -> showHdUpscale = false
            showWallpaperDialog -> showWallpaperDialog = false
            showMoveDialog -> showMoveDialog = false
            showMoreMenu -> {
                showMoreMenu = false
                showSpeedPicker = false
            }
            else -> onClose()
        }
    }

    fun shareItem(media: MediaItem) {
        val file = File(media.path)
        if (file.exists()) {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = media.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Bagikan"))
        }
    }

    var activeVideoHasPlayed by remember(pagerState.currentPage) { mutableStateOf(false) }
    var activeVideoIsPlaying by remember(pagerState.currentPage) { mutableStateOf(false) }
    val activeVideoPositionMsRef = remember(pagerState.currentPage) { LongArray(1) }
    var isCapturingFrame by remember { mutableStateOf(false) }
    val aiScanProgress = remember { Animatable(1f) }
    var isAiScanning by remember { mutableStateOf(false) }
    val liquidScanShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LIQUID_WHITE_SWEEP_AGSL) }.getOrNull()
        } else null
    }
    val strings = LocalStrings.current
    val haptic = LocalHapticFeedback.current
    val clipboardManager = LocalClipboardManager.current
    val viewerBackdrop = rememberLayerBackdrop()
    val showVideoScreenshotBtn = currentItem.isVideo && activeVideoHasPlayed && !activeVideoIsPlaying

    // Background offline ML Kit OCR on settled photo or paused video frame
    LaunchedEffect(currentItem.uri, currentItem.isVideo, showVideoScreenshotBtn) {
        if (!currentItem.isVideo) {
            delay(260L)
            ocrResult = OcrHelper.recognizePhoto(context, currentItem.uri)
        } else if (showVideoScreenshotBtn) {
            delay(220L)
            ocrResult = OcrHelper.recognizeVideoFrame(context, currentItem.uri, activeVideoPositionMsRef[0])
        } else {
            liveTextActive = false
            ocrSelStart = -1
            ocrSelEnd = -1
            ocrResult = null
        }
    }

    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val themeBgColor = MaterialTheme.colorScheme.background
    // Clean OCR Focus Mode: hide solid frame bars & switch stage cleanly to pure black so photo + text shine!
    val showNormalChrome = chromeVisible && !liveTextActive
    val viewerBgColor by animateColorAsState(
        targetValue = if (showNormalChrome) themeBgColor else Color.Black,
        animationSpec = tween(220),
        label = "viewerBgFrame"
    )
    val chromeFg = if (isDarkTheme) Color.White else Color(0xFF111113)
    val chromeMuted = if (isDarkTheme) Color.White.copy(alpha = 0.80f) else Color(0xFF1C1C1E).copy(alpha = 0.88f)
    val frameBarAlpha by animateFloatAsState(
        targetValue = if (showNormalChrome) 1f else 0f,
        animationSpec = tween(200),
        label = "viewerFrameBarAlpha"
    )

    // Sync system status bar icon contrast with Light/Dark Viewer top frame
    val currentView = LocalView.current
    DisposableEffect(isDarkTheme, showNormalChrome, showHdUpscale) {
        val window = (context.findHostActivity())?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, currentView)
            controller.isAppearanceLightStatusBars = !isDarkTheme && showNormalChrome && !showHdUpscale
            controller.isAppearanceLightNavigationBars = !isDarkTheme && showNormalChrome && !showHdUpscale
        }
        onDispose {
            val w = (context.findHostActivity())?.window
            if (w != null) {
                val controller = WindowCompat.getInsetsController(w, currentView)
                controller.isAppearanceLightStatusBars = !isDarkTheme
                controller.isAppearanceLightNavigationBars = !isDarkTheme
            }
        }
    }

    CompositionLocalProvider(LocalLiquidBackdrop provides viewerBackdrop) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(viewerBgColor)
    ) {
        // Backdrop-captured stage: includes viewerBgColor + HorizontalPager + iOS 26 Top/Bottom Frames
        // so Light Mode glass buttons ALWAYS refract crisp white/theme glass, never black photo edges!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(viewerBgColor)
                .layerBackdrop(viewerBackdrop)
                .hazeSource(hazeState)
        ) {
        // HorizontalPager for seamless swipe left/right between photos & videos!
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !isCurrentZoomed && !liveTextActive && !isVideoScrubbing,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        isAiScanning &&
                        liquidScanShader != null &&
                        size.width > 1f &&
                        size.height > 1f
                    ) {
                        val p = aiScanProgress.value
                        if (p < 0.998f) {
                            liquidScanShader.setFloatUniform("resolution", size.width, size.height)
                            liquidScanShader.setFloatUniform("progress", p)
                            renderEffect = AndroidRenderEffect
                                .createRuntimeShaderEffect(liquidScanShader, "image")
                                .asComposeRenderEffect()
                        } else {
                            renderEffect = null
                        }
                    } else {
                        renderEffect = null
                    }
                }
        ) { page ->
            CompositionLocalProvider(LocalLiquidBackdrop provides null) {
            val media = items[page]
            val isActivePage = page == pagerState.currentPage
            if (media.isVideo) {
                CustomGlassVideoPlayer(
                    item = media,
                    isActivePage = isActivePage && !isPausedByOverlay,
                    playbackSpeed = if (isActivePage) playbackSpeed else 1f,
                    videoSeekSeconds = videoSeekSeconds,
                    chromeVisible = showNormalChrome,
                    filmstripVisible = showFilmstrip && items.size > 1 && !liveTextActive,
                    hazeState = hazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    isDarkTheme = isDarkTheme,
                    onToggleChrome = { chromeVisible = !chromeVisible },
                    onScrubbingChange = { scrubbing ->
                        if (isActivePage) isVideoScrubbing = scrubbing
                    },
                    onPlaybackStateChange = { playing, posMs ->
                        if (isActivePage) {
                            activeVideoPositionMsRef[0] = posMs
                            if (activeVideoIsPlaying != playing) {
                                activeVideoIsPlaying = playing
                            }
                            if (playing && !activeVideoHasPlayed) {
                                activeVideoHasPlayed = true
                            }
                        }
                    }
                )
            } else {
                ZoomablePhotoPage(
                    item = media,
                    liveTextActive = isActivePage && liveTextActive,
                    ocrWords = if (isActivePage && liveTextActive) (ocrResult?.words ?: emptyList()) else emptyList(),
                    ocrImageWidth = if (isActivePage && liveTextActive) (ocrResult?.imageWidth ?: 0) else 0,
                    ocrImageHeight = if (isActivePage && liveTextActive) (ocrResult?.imageHeight ?: 0) else 0,
                    ocrSelStart = if (isActivePage) ocrSelStart else -1,
                    ocrSelEnd = if (isActivePage) ocrSelEnd else -1,
                    onOcrSelectionChange = { st, en ->
                        if (isActivePage) {
                            ocrSelStart = st
                            ocrSelEnd = en
                        }
                    },
                    onTransformChange = { s, tx, ty ->
                        if (isActivePage) {
                            photoScaleState.floatValue = s
                            photoOffsetXState.floatValue = tx
                            photoOffsetYState.floatValue = ty
                        }
                    },
                    onZoomChange = { zoomed ->
                        if (isActivePage) isCurrentZoomed = zoomed
                    },
                    onTap = {
                        if (!liveTextActive) chromeVisible = !chromeVisible
                    },
                    onSwipeDownDismiss = onClose
                )
            }
            }
        }

        // Authentic iPhone Photos Razor-Sharp SOLID Top & Bottom Frame Bars (zero gradient/blur!)
        // Matches iOS 26 Photos exactly: crisp solid bar behind top half of header buttons & behind bottom action dock
        if (frameBarAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .graphicsLayer { alpha = frameBarAlpha }
                    .background(themeBgColor)
                    .statusBarsPadding()
                    .height(37.dp)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .graphicsLayer { alpha = frameBarAlpha }
                    .background(themeBgColor)
                    .navigationBarsPadding()
                    .height(80.dp)
            )
        }
        } // End viewerBackdrop stage

        // Top Liquid Glass Bar: < Back (left), Date Pill (center), ... More Menu (right)
        // In Clean OCR Focus Mode: hides Date Pill & More Menu, keeping ONLY clean < Back button!
        AnimatedVisibility(
            visible = chromeVisible || liveTextActive,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircleButton(
                    icon = IosIcons.ChevronLeft,
                    contentDescription = strings.back,
                    hazeState = hazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    darkOverride = if (liveTextActive) true else isDarkTheme,
                    size = 50.dp,
                    iconSize = 26.dp,
                    onClick = {
                        if (liveTextActive) {
                            liveTextActive = false
                            ocrSelStart = -1
                            ocrSelEnd = -1
                        } else {
                            onClose()
                        }
                    }
                )

                // iOS 26 Floating Liquid Glass Date & Time Capsule Pill (hidden in Clean OCR Focus Mode)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !liveTextActive,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(140))
                    ) {
                        val (dateTitle, timeSub) = remember(currentItem.dateModifiedSec, strings.language) {
                            strings.formatViewerDateHeader(currentItem.dateModifiedSec)
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .height(50.dp)
                                .shadow(
                                    elevation = if (isDarkTheme) 16.dp else 5.dp,
                                    shape = CircleShape,
                                    ambientColor = Color.Black.copy(alpha = if (isDarkTheme) 0.45f else 0.09f),
                                    spotColor = Color.Black.copy(alpha = if (isDarkTheme) 0.45f else 0.11f)
                                )
                                .liquidGlass(
                                    hazeState = hazeState,
                                    liquidGlassEnabled = liquidGlassEnabled,
                                    reduceDynamicBlur = reduceDynamicBlur,
                                    shape = CircleShape,
                                    darkOverride = isDarkTheme,
                                    elevatedPopover = !isDarkTheme
                                )
                                .padding(horizontal = 20.dp)
                        ) {
                            Text(
                                text = dateTitle,
                                color = chromeFg,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 18.sp,
                                maxLines = 1
                            )
                            Text(
                                text = timeSub,
                                color = chromeMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 14.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !liveTextActive,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(140))
                ) {
                    GlassCircleButton(
                        icon = IosIcons.Ellipsis,
                        contentDescription = strings.more,
                        hazeState = hazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        darkOverride = isDarkTheme,
                        size = 50.dp,
                        iconSize = 26.dp,
                        modifier = Modifier.liquidMenuTriggerFeedback(expanded = showMoreMenu, direction = 1f),
                        onClick = {
                            showSpeedPicker = false
                            showMoreMenu = !showMoreMenu
                        }
                    )
                }
            }
        }

        // Bottom iOS 26 Filmstrip Scrubber + 3-Piece Liquid Glass Action Bar (hidden in Clean OCR Focus Mode!)
        AnimatedVisibility(
            visible = showNormalChrome,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Apple iOS 26 Filmstrip Scrubber for BOTH Photos & Videos:
                // Appears on open & when swiping with elastic liquid bounce, auto-hides after 2.8s idle!
                AnimatedVisibility(
                    visible = showFilmstrip && items.size > 1,
                    enter = fadeIn(tween(180)) + expandVertically(
                        expandFrom = Alignment.Bottom,
                        animationSpec = spring(dampingRatio = 0.58f, stiffness = 300f)
                    ) + slideInVertically(
                        initialOffsetY = { it / 2 },
                        animationSpec = spring(dampingRatio = 0.58f, stiffness = 300f)
                    ),
                    exit = fadeOut(tween(200)) + shrinkVertically(
                        shrinkTowards = Alignment.Bottom,
                        animationSpec = spring(dampingRatio = 0.86f, stiffness = 340f)
                    ) + slideOutVertically(
                        targetOffsetY = { it / 2 },
                        animationSpec = spring(dampingRatio = 0.86f, stiffness = 340f)
                    )
                ) {
                    val stripState = rememberLazyListState(
                        initialFirstVisibleItemIndex = initialIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
                    )
                    val isUserDraggingStrip by stripState.interactionSource.collectIsDraggedAsState()
                    LaunchedEffect(isUserDraggingStrip) {
                        isDraggingFilmstrip = isUserDraggingStrip
                    }
                    var isProgrammaticStripScroll by remember { mutableStateOf(false) }
                    val slotWidthDp = 46.dp
                    val slotGapDp = 6.dp
                    val density = LocalDensity.current
                    val slotStridePx = remember(density) { with(density) { (slotWidthDp + slotGapDp).toPx() } }

                    // Filmstrip -> Main photo live scrub (ONLY when the user's finger actually drags the strip!)
                    LaunchedEffect(stripState) {
                        snapshotFlow {
                            val layout = stripState.layoutInfo
                            val vpCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
                            layout.visibleItemsInfo.minByOrNull { item ->
                                kotlin.math.abs((item.offset + item.size / 2) - vpCenter)
                            }?.index
                        }
                            .distinctUntilChanged()
                            .collectLatest { closestIdx ->
                                if (isUserDraggingStrip && !isProgrammaticStripScroll && closestIdx != null && closestIdx in items.indices && closestIdx != pagerState.currentPage) {
                                    pagerState.scrollToPage(closestIdx)
                                }
                            }
                    }

                    // Main photo -> Filmstrip continuous pixel-accurate sync (identical smoothness left AND right!)
                    LaunchedEffect(pagerState, slotStridePx) {
                        snapshotFlow { pagerState.currentPage to pagerState.currentPageOffsetFraction }
                            .collect { (page, offsetFrac) ->
                                if (!isUserDraggingStrip) {
                                    isProgrammaticStripScroll = true
                                    try {
                                        val continuousPos = (page + offsetFrac).coerceIn(0f, (items.size - 1).coerceAtLeast(0).toFloat())
                                        val baseIndex = kotlin.math.floor(continuousPos.toDouble()).toInt().coerceIn(0, (items.size - 1).coerceAtLeast(0))
                                        val fracPx = ((continuousPos - baseIndex) * slotStridePx).roundToInt().coerceAtLeast(0)
                                        stripState.scrollToItem(baseIndex, scrollOffset = fracPx)
                                    } finally {
                                        isProgrammaticStripScroll = false
                                    }
                                }
                            }
                    }

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .padding(bottom = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val sideCenterPad = ((maxWidth - slotWidthDp) / 2f).coerceAtLeast(16.dp)
                        LazyRow(
                            state = stripState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = sideCenterPad),
                            horizontalArrangement = Arrangement.spacedBy(slotGapDp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                        itemsIndexed(
                            items = items,
                            key = { _, m -> m.id * 2 + if (m.isVideo) 1 else 0 }
                        ) { idx, thumb ->
                            val isCurrent = idx == pagerState.currentPage
                            val scaleXAnim by animateFloatAsState(
                                targetValue = if (isCurrent) 1.04f else 0.84f,
                                animationSpec = spring(dampingRatio = 0.74f, stiffness = 360f),
                                label = "stripSX"
                            )
                            val scaleYAnim by animateFloatAsState(
                                targetValue = if (isCurrent) 1.08f else 0.80f,
                                animationSpec = spring(dampingRatio = 0.74f, stiffness = 360f),
                                label = "stripSY"
                            )
                            val shape = RoundedCornerShape(8.dp)
                            val req = remember(thumb.uri) {
                                ImageRequest.Builder(context)
                                    .data(thumb.uri)
                                    .size(128)
                                    .precision(Precision.INEXACT)
                                    .allowRgb565(true)
                                    .crossfade(false)
                                    .memoryCachePolicy(CachePolicy.ENABLED)
                                    .diskCachePolicy(CachePolicy.ENABLED)
                                    .build()
                            }
                            // Fixed outer slot guarantees zero LazyRow coordinate jumps on left OR right swipe!
                            Box(
                                modifier = Modifier
                                    .width(slotWidthDp)
                                    .height(52.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .bouncyClickable(pressedScale = 0.88f) {
                                            scope.launch { pagerState.animateScrollToPage(idx) }
                                        }
                                        .width(44.dp)
                                        .height(48.dp)
                                        .graphicsLayer {
                                            scaleX = scaleXAnim
                                            scaleY = scaleYAnim
                                            alpha = if (isCurrent) 1f else 0.80f
                                        }
                                        .clip(shape)
                                        .background(if (isDarkTheme) Color(0xFF1E1E22) else Color(0xFFE5E5EA))
                                ) {
                                    AsyncImage(
                                        model = req,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                    }
                }

                // 3-Piece iOS 26 Floating Liquid Glass Action Row with auto-responsive proportions
                // and single-spring liquid morph (zero double-animation stutter or side-orb collision!)
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    val isWideScreen = maxWidth >= 380.dp
                    val orbSize = if (isWideScreen) 58.dp else 54.dp
                    val orbIconSize = if (isWideScreen) 30.dp else 28.dp
                    val maxCenterWidth = (maxWidth - orbSize * 2 - 20.dp).coerceAtLeast(172.dp)
                    val pillHPad = 8.dp
                    val slotWidth = ((maxCenterWidth - pillHPad * 2) / 3.6f).coerceIn(44.dp, 54.dp)
                    val slotIconSize = if (isWideScreen) 27.dp else 25.dp

                    // Single unified liquid spring drives width + scale + alpha in lockstep (60fps silky morph)
                    val screenshotReveal by animateFloatAsState(
                        targetValue = if (showVideoScreenshotBtn) 1f else 0f,
                        animationSpec = spring(dampingRatio = 0.66f, stiffness = 250f),
                        label = "screenshotLiquidMorph"
                    )
                    val revealClamped = screenshotReveal.coerceIn(0f, 1f)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left detached circular Share button
                        GlassCircleButton(
                            icon = IosIcons.Share,
                            contentDescription = strings.share,
                            hazeState = hazeState,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            darkOverride = isDarkTheme,
                            size = orbSize,
                            iconSize = orbIconSize,
                            onClick = { shareItem(currentItem) }
                        )

                        // Center Liquid Glass pill: Favorit · Info · Edit · (+Screenshot Frame saat video di-pause)
                        Row(
                            modifier = Modifier
                                .height(orbSize)
                                .shadow(
                                    elevation = if (isDarkTheme) 18.dp else 5.dp,
                                    shape = CircleShape,
                                    ambientColor = Color.Black.copy(alpha = if (isDarkTheme) 0.58f else 0.09f),
                                    spotColor = Color.Black.copy(alpha = if (isDarkTheme) 0.58f else 0.11f)
                                )
                                .liquidGlass(
                                    hazeState = hazeState,
                                    liquidGlassEnabled = liquidGlassEnabled,
                                    reduceDynamicBlur = reduceDynamicBlur,
                                    shape = CircleShape,
                                    darkOverride = isDarkTheme,
                                    elevatedPopover = !isDarkTheme
                                )
                                .padding(horizontal = pillHPad),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ViewerDockIcon(
                                icon = if (isFavorite) IosIcons.HeartFilled else IosIcons.Heart,
                                contentDescription = strings.favorite,
                                tint = if (isFavorite) Color(0xFFFF375F) else chromeFg,
                                slotSize = slotWidth,
                                iconSize = slotIconSize
                            ) {
                                onToggleFavorite(currentItem)
                            }
                            ViewerDockIcon(
                                icon = IosIcons.InfoCircle,
                                contentDescription = strings.mediaInfo,
                                tint = chromeFg,
                                slotSize = slotWidth,
                                iconSize = slotIconSize
                            ) {
                                showInfo = true
                            }
                            ViewerDockIcon(
                                icon = IosIcons.Settings,
                                contentDescription = if (currentItem.isVideo) strings.trimVideo else strings.editPhoto,
                                tint = chromeFg,
                                slotSize = slotWidth,
                                iconSize = slotIconSize
                            ) {
                                onEditItem(currentItem)
                            }
                            if (screenshotReveal > 0.01f) {
                                Box(
                                    modifier = Modifier
                                        .width(slotWidth * revealClamped)
                                        .height(slotWidth)
                                        .graphicsLayer {
                                            val s = (0.45f + 0.55f * screenshotReveal).coerceIn(0.3f, 1.12f)
                                            scaleX = s
                                            scaleY = s
                                            alpha = revealClamped
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    ViewerDockIcon(
                                        icon = IosIcons.CameraFrame,
                                        contentDescription = strings.screenshotFrame,
                                        tint = chromeFg,
                                        slotSize = slotWidth,
                                        iconSize = slotIconSize
                                    ) {
                                        if (!isCapturingFrame && showVideoScreenshotBtn) {
                                            isCapturingFrame = true
                                            scope.launch {
                                                launch {
                                                    isAiScanning = true
                                                    try {
                                                        aiScanProgress.snapTo(0f)
                                                        aiScanProgress.animateTo(
                                                            targetValue = 1f,
                                                            animationSpec = tween(durationMillis = 1050, easing = LinearEasing)
                                                        )
                                                    } finally {
                                                        isAiScanning = false
                                                    }
                                                }
                                                val savedSize = captureVideoFrameToGallery(
                                                    context = context,
                                                    videoUri = currentItem.uri,
                                                    positionMs = activeVideoPositionMsRef[0]
                                                )
                                                if (savedSize != null) {
                                                    onMediaCreated()
                                                    Toast.makeText(
                                                        context,
                                                        "Frame tersimpan (${savedSize.first}×${savedSize.second})",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                } else {
                                                    Toast.makeText(
                                                        context,
                                                        "Gagal mengambil frame video",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                                isCapturingFrame = false
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Right detached circular Trash button
                        GlassCircleButton(
                            icon = IosIcons.Trash,
                            contentDescription = strings.moveToTrash,
                            hazeState = hazeState,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            darkOverride = isDarkTheme,
                            size = orbSize,
                            iconSize = orbIconSize,
                            onClick = { showTrashConfirm = true }
                        )
                    }
                }
            }
        }

        // Top-Right Liquid Glass "..." Popover Menu with iOS 26 elastic button-origin morph
        if (showMoreMenu) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.22f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        showMoreMenu = false
                        showSpeedPicker = false
                    }
            )
        }
        MorphingLiquidGlassMenu(
            expanded = showMoreMenu,
            hazeState = hazeState,
            liquidGlassEnabled = liquidGlassEnabled,
            reduceDynamicBlur = reduceDynamicBlur,
            buttonSize = 50.dp,
            menuWidth = 264.dp,
            darkOverride = isDarkTheme,
            verticalPadding = 8.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 12.dp, end = 16.dp)
        ) {
            run {
                run {
                    val iosBlue = if (isDarkTheme) Color(0xFF0A84FF) else Color(0xFF007AFF)
                    if (currentItem.isVideo) {
                        GlassMenuRow(
                            icon = Icons.Rounded.Speed,
                            label = strings.speed,
                            trailingText = if (playbackSpeed == 1f) strings.normal else "${playbackSpeed}×",
                            tint = chromeFg,
                            onClick = { showSpeedPicker = !showSpeedPicker }
                        )
                        AnimatedVisibility(visible = showSpeedPicker) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0.5f, 1f, 1.25f, 1.5f, 2f).forEach { spd ->
                                    val active = playbackSpeed == spd
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(CircleShape)
                                            .background(
                                                if (active) iosBlue else chromeFg.copy(alpha = 0.12f)
                                            )
                                            .bouncyClickable(pressedScale = 0.88f) {
                                                playbackSpeed = spd
                                                showMoreMenu = false
                                                showSpeedPicker = false
                                            }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (spd == 1f) "1×" else "${spd}×",
                                            color = if (active) Color.White else chromeFg,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        GlassMenuRow(
                            icon = Icons.Rounded.AutoAwesome,
                            label = strings.enhanceHd,
                            tint = chromeFg,
                            onClick = {
                                showMoreMenu = false
                                showHdUpscale = true
                            }
                        )
                        GlassMenuDivider(isDarkTheme)
                        GlassMenuRow(
                            icon = Icons.Rounded.Wallpaper,
                            label = strings.setAsWallpaper,
                            tint = chromeFg,
                            onClick = {
                                showMoreMenu = false
                                showWallpaperDialog = true
                            }
                        )
                    }

                    GlassMenuDivider(isDarkTheme)
                    GlassMenuRow(
                        icon = IosIcons.FolderMove,
                        label = strings.moveToFolder,
                        tint = chromeFg,
                        onClick = {
                            showMoreMenu = false
                            showMoveDialog = true
                        }
                    )
                    GlassMenuDivider(isDarkTheme)
                    GlassMenuRow(
                        icon = IosIcons.Lock,
                        label = strings.hideToVault,
                        tint = chromeFg,
                        onClick = {
                            showMoreMenu = false
                            onHideToVault(currentItem)
                        }
                    )
                    GlassMenuDivider(isDarkTheme)
                    GlassMenuRow(
                        icon = IosIcons.Share,
                        label = strings.share,
                        tint = chromeFg,
                        onClick = {
                            showMoreMenu = false
                            shareItem(currentItem)
                        }
                    )
                    GlassMenuDivider(isDarkTheme)
                    GlassMenuRow(
                        icon = Icons.Rounded.VerifiedUser,
                        label = strings.shareClean,
                        tint = chromeFg,
                        onClick = {
                            showMoreMenu = false
                            scope.launch {
                                val ok = PrivacyShareHelper.shareWithoutMetadata(context, currentItem)
                                if (!ok) {
                                    Toast.makeText(context, "Gagal memproses foto bersih", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                    GlassMenuDivider(isDarkTheme)
                    GlassMenuRow(
                        icon = IosIcons.Trash,
                        label = strings.moveToTrash,
                        tint = Color(0xFFFF453A),
                        onClick = {
                            showMoreMenu = false
                            showTrashConfirm = true
                        }
                    )
                }
            }
        }

        // Liquid Glass Info Media Card (replaces solid white AlertDialog from Photo 6!)
        LiquidGlassModalOverlay(
            visible = showInfo,
            hazeState = hazeState,
            liquidGlassEnabled = liquidGlassEnabled,
            reduceDynamicBlur = reduceDynamicBlur,
            darkOverride = true,
            onDismiss = { showInfo = false }
        ) {
            val dateStr = remember(currentItem.dateModifiedSec) {
                SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
                    .format(Date(currentItem.dateModifiedSec * 1000L))
            }
            val sizeMb = String.format(Locale.US, "%.2f MB", currentItem.sizeBytes / 1_048_576.0)

            Text(
                text = "Info Media",
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = currentItem.displayName,
                color = Color.White.copy(alpha = 0.68f),
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(14.dp))
            GlassInfoRow("Folder", currentItem.bucketName)
            GlassMenuDivider()
            GlassInfoRow("Resolusi", "${currentItem.width} × ${currentItem.height}")
            GlassMenuDivider()
            GlassInfoRow("Ukuran", sizeMb)
            GlassMenuDivider()
            GlassInfoRow("Tanggal", dateStr)
            GlassMenuDivider()
            Spacer(Modifier.height(8.dp))
            Text(
                text = currentItem.path,
                color = Color.White.copy(alpha = 0.52f),
                fontSize = 11.5.sp,
                lineHeight = 15.sp
            )
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .bouncyClickable { showInfo = false }
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text("Tutup", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                }
            }
        }

        // Liquid Glass Move Folder Modal
        LiquidGlassMoveFolderOverlay(
            visible = showMoveDialog,
            title = "Pindah ke Folder",
            currentParentPath = remember(currentItem.path) { File(currentItem.path).parentFile?.absolutePath },
            albums = albums,
            hazeState = hazeState,
            liquidGlassEnabled = liquidGlassEnabled,
            reduceDynamicBlur = reduceDynamicBlur,
            darkOverride = true,
            onDismiss = { showMoveDialog = false },
            onSelectFolder = { dir -> onMoveToFolder(currentItem, dir) }
        )

        // Liquid Glass Confirm Trash Modal
        LiquidGlassConfirmOverlay(
            visible = showTrashConfirm,
            title = "Pindahkan ke Trash?",
            message = "Item ini akan disembunyikan dari semua galeri dan dihapus permanen otomatis setelah 15 hari.",
            confirmLabel = strings.moveToTrash,
            cancelLabel = strings.cancel,
            isDestructive = true,
            hazeState = hazeState,
            liquidGlassEnabled = liquidGlassEnabled,
            reduceDynamicBlur = reduceDynamicBlur,
            darkOverride = true,
            onDismiss = { showTrashConfirm = false },
            onConfirm = { onMoveToTrash(currentItem) }
        )

        // Liquid Glass Wallpaper Modal
        LiquidGlassModalOverlay(
            visible = showWallpaperDialog,
            hazeState = hazeState,
            liquidGlassEnabled = liquidGlassEnabled,
            reduceDynamicBlur = reduceDynamicBlur,
            darkOverride = true,
            onDismiss = { showWallpaperDialog = false }
        ) {
            Text(
                text = strings.setAsWallpaper,
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))
            listOf(
                strings.homeScreen to WallpaperManager.FLAG_SYSTEM,
                strings.lockScreen to WallpaperManager.FLAG_LOCK,
                strings.bothScreens to (WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
            ).forEachIndexed { idx, (label, flag) ->
                if (idx > 0) GlassMenuDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .bouncyClickable {
                            showWallpaperDialog = false
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val bmp = BitmapFactory.decodeFile(currentItem.path) ?: return@runCatching false
                                        WallpaperManager.getInstance(context).setBitmap(bmp, null, true, flag)
                                        true
                                    }.getOrDefault(false)
                                }
                                Toast.makeText(
                                    context,
                                    if (ok) "Wallpaper diterapkan ($label)" else "Gagal menerapkan wallpaper",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                        .padding(vertical = 13.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    text = "Batal",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .bouncyClickable { showWallpaperDialog = false }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Interactive HD Photo Upscale Before/After Liquid Glass Overlay
        AnimatedVisibility(
            visible = showHdUpscale && !currentItem.isVideo,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180))
        ) {
            HdUpscaleOverlay(
                item = currentItem,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                onDismiss = { showHdUpscale = false },
                onSaved = onMediaCreated
            )
        }

        // Google Lens-style Floating Selection Toolbar + Bottom Quick-Action OCR Menu
        val activeOcr = ocrResult
        if (liveTextActive && activeOcr != null && activeOcr.hasText) {
            val isIdLang = strings.language == com.app.framr.data.AppLanguage.INDONESIAN
            val ocrWords = activeOcr.words
            val hasWordSel = ocrSelStart >= 0 && ocrSelEnd >= 0 && ocrWords.isNotEmpty()
            val selMin = if (hasWordSel) minOf(ocrSelStart, ocrSelEnd).coerceIn(0, ocrWords.lastIndex) else -1
            val selMax = if (hasWordSel) maxOf(ocrSelStart, ocrSelEnd).coerceIn(0, ocrWords.lastIndex) else -1

            val selectedText = remember(activeOcr, selMin, selMax) {
                if (selMin < 0 || selMax < 0 || ocrWords.isEmpty()) ""
                else {
                    val sb = StringBuilder()
                    var prevLine = -1
                    for (i in selMin..selMax) {
                        val w = ocrWords[i]
                        if (sb.isNotEmpty()) {
                            sb.append(if (w.lineId != prevLine) "\n" else " ")
                        }
                        sb.append(w.text)
                        prevLine = w.lineId
                    }
                    sb.toString()
                }
            }

            // Paused Video Frame OCR fallback (photos render 1:1 zoom-synced OCR directly inside ZoomablePhotoPage)
            val resolvedOcrW = activeOcr.imageWidth.takeIf { it > 0 } ?: currentItem.width
            val resolvedOcrH = activeOcr.imageHeight.takeIf { it > 0 } ?: currentItem.height
            if (currentItem.isVideo && ocrWords.isNotEmpty()) {
                GoogleLensOcrWordCanvas(
                    itemWidth = resolvedOcrW,
                    itemHeight = resolvedOcrH,
                    words = ocrWords,
                    selStart = selMin,
                    selEnd = selMax,
                    scale = 1f,
                    offsetX = 0f,
                    offsetY = 0f,
                    onSelectionChange = { st, en ->
                        ocrSelStart = st
                        ocrSelEnd = en
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Floating Google Lens Selection Action Bar (Salin · Terjemahkan · Pilih Semua)
            if (hasWordSel && selectedText.isNotBlank()) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val cw = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                    val ch = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                    val imgAspect = if (resolvedOcrW > 0 && resolvedOcrH > 0) {
                        resolvedOcrW.toFloat() / resolvedOcrH.toFloat()
                    } else cw / ch
                    val containerAspect = cw / ch
                    val drawW = if (imgAspect > containerAspect) cw else ch * imgAspect
                    val drawH = if (imgAspect > containerAspect) cw / imgAspect else ch
                    val originY = (ch - drawH) * 0.5f

                    val s = if (currentItem.isVideo) 1f else photoScaleState.floatValue
                    val ty = if (currentItem.isVideo) 0f else photoOffsetYState.floatValue
                    val firstWord = ocrWords[selMin]
                    val baseTopY = originY + firstWord.normTop * drawH
                    val screenTopY = ch * 0.5f + (baseTopY - ch * 0.5f) * s + ty

                    val densityLocal = LocalDensity.current
                    val minTopPx = with(densityLocal) { 104.dp.toPx() }
                    val maxTopPx = (ch - with(densityLocal) { 156.dp.toPx() }).coerceAtLeast(minTopPx)
                    val pillOffsetY = (screenTopY - with(densityLocal) { 64.dp.toPx() }).coerceIn(minTopPx, maxTopPx)

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset { IntOffset(0, pillOffsetY.toInt()) }
                            .shadow(18.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.55f))
                            .clip(CircleShape)
                            .background(Color(0xFF1F2125).copy(alpha = 0.95f))
                            .border(0.6.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (isIdLang) "Salin" else "Copy",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    clipboardManager.setText(AnnotatedString(selectedText))
                                    Toast.makeText(context, strings.copiedTextToast, Toast.LENGTH_SHORT).show()
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    ocrSelStart = -1
                                    ocrSelEnd = -1
                                }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                        Box(
                            modifier = Modifier
                                .width(0.8.dp)
                                .height(18.dp)
                                .background(Color.White.copy(alpha = 0.16f))
                        )
                        Text(
                            text = if (isIdLang) "Terjemahkan" else "Translate",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    val encoded = Uri.encode(selectedText.take(600))
                                    val targetLang = if (isIdLang) "id" else "en"
                                    val url = "https://translate.google.com/?sl=auto&tl=$targetLang&text=$encoded&op=translate"
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                        if (selMin > 0 || selMax < ocrWords.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .width(0.8.dp)
                                    .height(18.dp)
                                    .background(Color.White.copy(alpha = 0.16f))
                            )
                            Text(
                                text = if (isIdLang) "Pilih Semua" else "Select All",
                                color = Color(0xFF8AB4F8),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        ocrSelStart = 0
                                        ocrSelEnd = ocrWords.lastIndex
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            // Bottom Quick-Action OCR Menu (Salin Semua, Salin No. Telp, Kunjungi Situs, Kirim Email, Terjemahkan)
            var showOcrMenu by remember(currentItem.uri, liveTextActive) { mutableStateOf(false) }
            LaunchedEffect(menuDismissNonce) {
                if (menuDismissNonce > 0) showOcrMenu = false
            }
            val ocrChevronRot by animateFloatAsState(
                targetValue = if (showOcrMenu) 180f else 0f,
                animationSpec = spring(dampingRatio = 0.56f, stiffness = 360f),
                label = "ocrMenuChevron"
            )

            LiquidMetaballUpwardMenu(
                expanded = showOcrMenu,
                hazeState = hazeState,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                menuWidth = 236.dp,
                pillHeight = 46.dp,
                darkOverride = true,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 28.dp),
                menuContent = {
                    GlassMenuRow(
                        icon = Icons.Rounded.ContentCopy,
                        label = strings.copyAll,
                        tint = Color(0xFF64D2FF)
                    ) {
                        showOcrMenu = false
                        clipboardManager.setText(AnnotatedString(activeOcr.fullText))
                        Toast.makeText(context, strings.copiedTextToast, Toast.LENGTH_SHORT).show()
                        liveTextActive = false
                        ocrSelStart = -1
                        ocrSelEnd = -1
                    }
                    activeOcr.phones.firstOrNull()?.let { phone ->
                        GlassMenuRow(
                            icon = Icons.Rounded.Phone,
                            label = if (isIdLang) "Salin No. Telp" else "Copy Phone"
                        ) {
                            showOcrMenu = false
                            clipboardManager.setText(AnnotatedString(phone))
                            Toast.makeText(
                                context,
                                if (isIdLang) "No. telp disalin: $phone" else "Copied phone: $phone",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                    activeOcr.urls.firstOrNull()?.let { url ->
                        GlassMenuRow(
                            icon = Icons.Rounded.OpenInBrowser,
                            label = if (isIdLang) "Kunjungi Situs" else "Visit Site"
                        ) {
                            showOcrMenu = false
                            val fixed = if (url.startsWith("http")) url else "https://$url"
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fixed))) }
                        }
                    }
                    activeOcr.emails.firstOrNull()?.let { mail ->
                        GlassMenuRow(
                            icon = Icons.Rounded.Email,
                            label = strings.sendEmail
                        ) {
                            showOcrMenu = false
                            runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$mail"))) }
                        }
                    }
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.12f),
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                    )
                    GlassMenuRow(
                        icon = Icons.Rounded.Translate,
                        label = strings.translate
                    ) {
                        showOcrMenu = false
                        val txtToTranslate = if (selectedText.isNotBlank()) selectedText else activeOcr.fullText
                        val encoded = Uri.encode(txtToTranslate.take(600))
                        val targetLang = if (isIdLang) "id" else "en"
                        val url = "https://translate.google.com/?sl=auto&tl=$targetLang&text=$encoded&op=translate"
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    }
                },
                triggerPill = {
                    Row(
                        modifier = Modifier
                            .height(46.dp)
                            .liquidElasticInteractive(maxDragDp = 8.dp) {
                                showOcrMenu = !showOcrMenu
                            }
                            .shadow(14.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.45f))
                            .liquidGlass(
                                hazeState = hazeState,
                                liquidGlassEnabled = liquidGlassEnabled,
                                reduceDynamicBlur = reduceDynamicBlur,
                                shape = CircleShape,
                                darkOverride = true
                            )
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = IosIcons.LiveText,
                            contentDescription = null,
                            tint = Color(0xFF64D2FF),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isIdLang) "Aksi Cepat" else "Quick Actions",
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.82f),
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer { rotationZ = ocrChevronRot }
                        )
                    }
                }
            )
        }

        // Floating iOS Live Text Liquid Glass orb — stays visible cleanly at bottom-right in OCR Focus Mode!
        val ocrOrbBottomPad by animateDpAsState(
            targetValue = when {
                liveTextActive -> 28.dp
                currentItem.isVideo -> 158.dp
                else -> 152.dp
            },
            animationSpec = spring(dampingRatio = 0.68f, stiffness = 340f),
            label = "ocrOrbBottomPad"
        )
        AnimatedVisibility(
            visible = (chromeVisible || liveTextActive) && !showHdUpscale && ocrResult?.hasText == true,
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.78f,
                animationSpec = spring(dampingRatio = 0.66f, stiffness = 420f)
            ),
            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.84f, animationSpec = tween(140)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = ocrOrbBottomPad)
        ) {
            GlassCircleButton(
                icon = IosIcons.LiveText,
                contentDescription = strings.liveText,
                hazeState = hazeState,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                darkOverride = if (liveTextActive) true else isDarkTheme,
                size = 54.dp,
                iconSize = 26.dp,
                iconTintOverride = if (liveTextActive) Color(0xFF0A84FF) else chromeFg,
                onClick = {
                    val nextActive = !liveTextActive
                    liveTextActive = nextActive
                    if (!nextActive) {
                        ocrSelStart = -1
                        ocrSelEnd = -1
                    } else {
                        showMoreMenu = false
                        showSpeedPicker = false
                        scope.launch {
                            isAiScanning = true
                            try {
                                aiScanProgress.snapTo(0f)
                                aiScanProgress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 1180, easing = LinearEasing)
                                )
                            } finally {
                                isAiScanning = false
                            }
                        }
                    }
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            )
        }

        // Single root orientation manager for ViewerScreen (never overwritten by inactive pager pages!)
        val viewerHostActivity = remember(context) { context.findHostActivity() }
        val viewerConfig = androidx.compose.ui.platform.LocalConfiguration.current
        val isViewerLandscape = viewerConfig.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        var sensorWantsLandscape by remember { mutableStateOf(false) }

        DisposableEffect(Unit) {
            onDispose {
                viewerHostActivity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }

        DisposableEffect(context) {
            val listener = object : OrientationEventListener(context, SensorManager.SENSOR_DELAY_NORMAL) {
                override fun onOrientationChanged(orientation: Int) {
                    if (orientation == ORIENTATION_UNKNOWN) return
                    val tiltedLandscape = orientation in 60..120 || orientation in 240..300
                    val tiltedPortrait = orientation in 0..30 || orientation in 330..360 || orientation in 150..210
                    if (tiltedLandscape && !sensorWantsLandscape) sensorWantsLandscape = true
                    else if (tiltedPortrait && sensorWantsLandscape) sensorWantsLandscape = false
                }
            }
            if (listener.canDetectOrientation()) listener.enable()
            onDispose { listener.disable() }
        }

        if (isAiScanning && liquidScanShader == null) {
            WhiteLiquidSweepFallback(
                progressProvider = { aiScanProgress.value },
                modifier = Modifier.fillMaxSize()
            )
        }

        val showRotateOrb = chromeVisible && currentItem.isVideo && !liveTextActive && !isVideoScrubbing &&
            (isViewerLandscape || sensorWantsLandscape)

        AnimatedVisibility(
            visible = showRotateOrb,
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.80f,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f)
            ),
            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.86f, animationSpec = tween(140)),
            modifier = Modifier
                .align(if (isViewerLandscape) Alignment.BottomEnd else Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(
                    start = if (isViewerLandscape) 0.dp else 16.dp,
                    end = if (isViewerLandscape) (if (ocrResult?.hasText == true) 72.dp else 16.dp) else 0.dp,
                    bottom = if (isViewerLandscape) 154.dp else (if (showFilmstrip && items.size > 1) 226.dp else 168.dp)
                )
        ) {
            GlassCircleButton(
                icon = IosIcons.RotateScreen,
                contentDescription = if (isViewerLandscape) strings.rotatePortrait else strings.rotateLandscape,
                hazeState = hazeState,
                liquidGlassEnabled = liquidGlassEnabled,
                reduceDynamicBlur = reduceDynamicBlur,
                darkOverride = isDarkTheme,
                size = 44.dp,
                iconSize = 20.dp,
                iconTintOverride = chromeFg,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewerHostActivity?.requestedOrientation = if (isViewerLandscape) {
                        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    }
                }
            )
        }

        // Native word-level selectable text sheet (Liquid Glass modal)
        LiquidGlassModalOverlay(
            visible = showWordSelectSheet && ocrResult?.hasText == true,
            hazeState = hazeState,
            liquidGlassEnabled = liquidGlassEnabled,
            reduceDynamicBlur = reduceDynamicBlur,
            darkOverride = true,
            onDismiss = { showWordSelectSheet = false }
        ) {
            Text(
                text = strings.liveText,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(12.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                SelectionContainer {
                    Text(
                        text = ocrResult?.fullText.orEmpty(),
                        color = Color.White,
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.copyAll,
                    color = Color(0xFF64D2FF),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .bouncyClickable {
                            clipboardManager.setText(AnnotatedString(ocrResult?.fullText.orEmpty()))
                            Toast.makeText(context, strings.copiedTextToast, Toast.LENGTH_SHORT).show()
                            showWordSelectSheet = false
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
                Text(
                    text = strings.close,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .bouncyClickable { showWordSelectSheet = false }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
    }
}

@Composable
private fun ZoomablePhotoPage(
    item: MediaItem,
    liveTextActive: Boolean = false,
    ocrWords: List<OcrWord> = emptyList(),
    ocrImageWidth: Int = 0,
    ocrImageHeight: Int = 0,
    ocrSelStart: Int = -1,
    ocrSelEnd: Int = -1,
    onOcrSelectionChange: (Int, Int) -> Unit = { _, _ -> },
    onTransformChange: (Float, Float, Float) -> Unit = { _, _, _ -> },
    onZoomChange: (Boolean) -> Unit,
    onTap: () -> Unit,
    onSwipeDownDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val scaleAnim = remember(item.uri) { Animatable(1f) }
    val offsetXAnim = remember(item.uri) { Animatable(0f) }
    val offsetYAnim = remember(item.uri) { Animatable(0f) }
    var isZoomed by remember(item.uri) { mutableStateOf(false) }

    val latestLiveText by rememberUpdatedState(liveTextActive)
    val latestWords by rememberUpdatedState(ocrWords)
    val latestOcrW by rememberUpdatedState(if (ocrImageWidth > 0) ocrImageWidth else item.width)
    val latestOcrH by rememberUpdatedState(if (ocrImageHeight > 0) ocrImageHeight else item.height)
    val latestSelStart by rememberUpdatedState(ocrSelStart)
    val latestSelEnd by rememberUpdatedState(ocrSelEnd)
    val latestOnOcrSel by rememberUpdatedState(onOcrSelectionChange)
    val latestOnTransform by rememberUpdatedState(onTransformChange)

    LaunchedEffect(isZoomed) {
        onZoomChange(isZoomed)
    }

    LaunchedEffect(scaleAnim.value, offsetXAnim.value, offsetYAnim.value) {
        latestOnTransform(scaleAnim.value, offsetXAnim.value, offsetYAnim.value)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(item.uri) {
                detectTapGestures(
                    onTap = { tapOffset ->
                        if (latestLiveText && latestWords.isNotEmpty()) {
                            val hit = hitTestOcrWord(
                                screenX = tapOffset.x,
                                screenY = tapOffset.y,
                                cw = size.width.toFloat(),
                                ch = size.height.toFloat(),
                                itemW = latestOcrW,
                                itemH = latestOcrH,
                                scale = scaleAnim.value,
                                offsetX = offsetXAnim.value,
                                offsetY = offsetYAnim.value,
                                words = latestWords,
                                maxSnapDistPx = 18.dp.toPx()
                            )
                            if (hit >= 0) {
                                latestOnOcrSel(hit, hit)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else if (latestSelStart >= 0) {
                                latestOnOcrSel(-1, -1)
                            }
                        } else {
                            onTap()
                        }
                    },
                    onDoubleTap = { tapOffset ->
                        val curScale = scaleAnim.value
                        val zoomSpec = spring<Float>(dampingRatio = 0.86f, stiffness = 360f)
                        if (curScale > 1.15f) {
                            isZoomed = false
                            scope.launch {
                                launch { scaleAnim.animateTo(1f, zoomSpec) }
                                launch { offsetXAnim.animateTo(0f, zoomSpec) }
                                launch { offsetYAnim.animateTo(0f, zoomSpec) }
                            }
                        } else {
                            val targetScale = 2.6f
                            val maxX = (size.width * (targetScale - 1f)) / 2f
                            val maxY = (size.height * (targetScale - 1f)) / 2f
                            val targetX = ((size.width / 2f - tapOffset.x) * (targetScale - 1f)).coerceIn(-maxX, maxX)
                            val targetY = ((size.height / 2f - tapOffset.y) * (targetScale - 1f)).coerceIn(-maxY, maxY)
                            isZoomed = true
                            scope.launch {
                                launch { scaleAnim.animateTo(targetScale, zoomSpec) }
                                launch { offsetXAnim.animateTo(targetX, zoomSpec) }
                                launch { offsetYAnim.animateTo(targetY, zoomSpec) }
                            }
                        }
                    }
                )
            }
            .pointerInput(item.uri) {
                val handleHitRadiusPx = 36.dp.toPx()
                val touchSlopPx = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downTimeMs = System.currentTimeMillis()
                    val downPos = down.position

                    var dragMode = 0 // 0=none, 1=startHandle, 2=endHandle, 3=longPressSelect, 4=zoomPan
                    var anchorIdx = -1
                    var curStart = latestSelStart
                    var curEnd = latestSelEnd
                    var lastHapticIdx = -1

                    // Check if user grabbed one of the two Google Lens blue teardrop handles
                    if (latestLiveText && latestWords.isNotEmpty() && curStart >= 0 && curEnd >= 0) {
                        val sMin = minOf(curStart, curEnd).coerceIn(0, latestWords.lastIndex)
                        val sMax = maxOf(curStart, curEnd).coerceIn(0, latestWords.lastIndex)
                        val (shx, shy) = ocrHandleScreenPos(
                            word = latestWords[sMin], isStart = true,
                            cw = size.width.toFloat(), ch = size.height.toFloat(),
                            itemW = latestOcrW, itemH = latestOcrH,
                            scale = scaleAnim.value, offsetX = offsetXAnim.value, offsetY = offsetYAnim.value,
                            handleDropPx = 12.dp.toPx()
                        )
                        val (ehx, ehy) = ocrHandleScreenPos(
                            word = latestWords[sMax], isStart = false,
                            cw = size.width.toFloat(), ch = size.height.toFloat(),
                            itemW = latestOcrW, itemH = latestOcrH,
                            scale = scaleAnim.value, offsetX = offsetXAnim.value, offsetY = offsetYAnim.value,
                            handleDropPx = 12.dp.toPx()
                        )
                        val dStart = kotlin.math.hypot(downPos.x - shx, downPos.y - shy)
                        val dEnd = kotlin.math.hypot(downPos.x - ehx, downPos.y - ehy)
                        if (dStart <= handleHitRadiusPx || dEnd <= handleHitRadiusPx) {
                            curStart = sMin
                            curEnd = sMax
                            dragMode = if (dStart <= dEnd) 1 else 2
                            down.consume()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }

                    var stillPressing = true
                    var hasMovedBeyondSlop = false
                    do {
                        val elapsedBefore = System.currentTimeMillis() - downTimeMs
                        val waitLongPress = dragMode == 0 && !hasMovedBeyondSlop && latestLiveText && latestWords.isNotEmpty() && elapsedBefore < 220L
                        val event = if (waitLongPress) {
                            withTimeoutOrNull((220L - elapsedBefore).coerceAtLeast(16L)) {
                                awaitPointerEvent()
                            }
                        } else {
                            awaitPointerEvent()
                        }
                        if (event == null) {
                            // Finger held completely still for 220ms -> trigger Google Lens word selection immediately!
                            val hit = hitTestOcrWord(
                                screenX = downPos.x, screenY = downPos.y,
                                cw = size.width.toFloat(), ch = size.height.toFloat(),
                                itemW = latestOcrW, itemH = latestOcrH,
                                scale = scaleAnim.value, offsetX = offsetXAnim.value, offsetY = offsetYAnim.value,
                                words = latestWords,
                                maxSnapDistPx = 42.dp.toPx()
                            )
                            if (hit >= 0) {
                                dragMode = 3
                                anchorIdx = hit
                                lastHapticIdx = hit
                                latestOnOcrSel(hit, hit)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            } else {
                                hasMovedBeyondSlop = true
                            }
                            continue
                        }
                        val pressed = event.changes.filter { it.pressed }
                        val pressedCount = pressed.size
                        stillPressing = pressedCount > 0

                        // 2+ fingers ALWAYS switch cleanly to 1:1 pinch-to-zoom & pan!
                        if (pressedCount >= 2) {
                            dragMode = 4
                        }

                        when (dragMode) {
                            1, 2 -> {
                                val pos = pressed.firstOrNull()?.position ?: continue
                                val hit = hitTestOcrWord(
                                    screenX = pos.x, screenY = pos.y,
                                    cw = size.width.toFloat(), ch = size.height.toFloat(),
                                    itemW = latestOcrW, itemH = latestOcrH,
                                    scale = scaleAnim.value, offsetX = offsetXAnim.value, offsetY = offsetYAnim.value,
                                    words = latestWords,
                                    maxSnapDistPx = 120.dp.toPx()
                                )
                                if (hit >= 0) {
                                    if (dragMode == 1) curStart = hit else curEnd = hit
                                    if (hit != lastHapticIdx) {
                                        lastHapticIdx = hit
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    latestOnOcrSel(minOf(curStart, curEnd), maxOf(curStart, curEnd))
                                }
                                event.changes.forEach { it.consume() }
                            }
                            3 -> {
                                val pos = pressed.firstOrNull()?.position ?: continue
                                val hit = hitTestOcrWord(
                                    screenX = pos.x, screenY = pos.y,
                                    cw = size.width.toFloat(), ch = size.height.toFloat(),
                                    itemW = latestOcrW, itemH = latestOcrH,
                                    scale = scaleAnim.value, offsetX = offsetXAnim.value, offsetY = offsetYAnim.value,
                                    words = latestWords,
                                    maxSnapDistPx = 120.dp.toPx()
                                )
                                if (hit >= 0 && anchorIdx >= 0) {
                                    if (hit != lastHapticIdx) {
                                        lastHapticIdx = hit
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    latestOnOcrSel(minOf(anchorIdx, hit), maxOf(anchorIdx, hit))
                                }
                                event.changes.forEach { it.consume() }
                            }
                            else -> {
                                val firstPos = pressed.firstOrNull()?.position
                                val elapsed = System.currentTimeMillis() - downTimeMs
                                val moved = if (firstPos != null) kotlin.math.hypot(firstPos.x - downPos.x, firstPos.y - downPos.y) else 0f
                                if (moved > touchSlopPx * 2.5f) hasMovedBeyondSlop = true

                                // Google Lens Long-Press & Drag across words!
                                if (dragMode == 0 && pressedCount == 1 && latestLiveText && latestWords.isNotEmpty() && elapsed >= 220L && moved < touchSlopPx * 2.5f && firstPos != null) {
                                    val hit = hitTestOcrWord(
                                        screenX = firstPos.x, screenY = firstPos.y,
                                        cw = size.width.toFloat(), ch = size.height.toFloat(),
                                        itemW = latestOcrW, itemH = latestOcrH,
                                        scale = scaleAnim.value, offsetX = offsetXAnim.value, offsetY = offsetYAnim.value,
                                        words = latestWords,
                                        maxSnapDistPx = 42.dp.toPx()
                                    )
                                    if (hit >= 0) {
                                        dragMode = 3
                                        anchorIdx = hit
                                        lastHapticIdx = hit
                                        latestOnOcrSel(hit, hit)
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        event.changes.forEach { it.consume() }
                                        continue
                                    }
                                }

                                val curScale = scaleAnim.value
                                if (pressedCount >= 2 || (curScale > 1.02f && moved > touchSlopPx)) {
                                    dragMode = 4
                                    val zoom = event.calculateZoom()
                                    val pan = event.calculatePan()
                                    val newScale = (curScale * zoom).coerceIn(1f, 5f)
                                    val maxX = (size.width * (newScale - 1f)) / 2f
                                    val maxY = (size.height * (newScale - 1f)) / 2f
                                    val newX = if (newScale > 1.02f) (offsetXAnim.value + pan.x).coerceIn(-maxX, maxX) else 0f
                                    val newY = if (newScale > 1.02f) (offsetYAnim.value + pan.y).coerceIn(-maxY, maxY) else 0f
                                    val nowZoomed = newScale > 1.02f
                                    if (nowZoomed != isZoomed) isZoomed = nowZoomed
                                    scope.launch {
                                        scaleAnim.snapTo(newScale)
                                        offsetXAnim.snapTo(newX)
                                        offsetYAnim.snapTo(newY)
                                    }
                                    if (pressedCount >= 2 || (curScale > 1.02f && (pan.x != 0f || pan.y != 0f))) {
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            }
                        }
                    } while (stillPressing)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = item.uri,
            contentDescription = item.displayName,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = scaleAnim.value
                    scaleX = s
                    scaleY = s
                    translationX = offsetXAnim.value
                    translationY = offsetYAnim.value
                }
        )

        // 1:1 Zoom & Pan-Synced Google Lens Word Highlights + Two Blue Teardrop Handles!
        if (liveTextActive && ocrWords.isNotEmpty()) {
            GoogleLensOcrWordCanvas(
                itemWidth = latestOcrW,
                itemHeight = latestOcrH,
                words = ocrWords,
                selStart = ocrSelStart,
                selEnd = ocrSelEnd,
                scale = scaleAnim.value,
                offsetX = offsetXAnim.value,
                offsetY = offsetYAnim.value,
                onSelectionChange = null,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private fun computeImageDrawRect(cw: Float, ch: Float, itemW: Int, itemH: Int): FloatArray {
    val safeCw = cw.coerceAtLeast(1f)
    val safeCh = ch.coerceAtLeast(1f)
    val imgAspect = if (itemW > 0 && itemH > 0) itemW.toFloat() / itemH.toFloat() else safeCw / safeCh
    val containerAspect = safeCw / safeCh
    val drawW: Float
    val drawH: Float
    if (imgAspect > containerAspect) {
        drawW = safeCw
        drawH = safeCw / imgAspect
    } else {
        drawH = safeCh
        drawW = safeCh * imgAspect
    }
    val originX = (safeCw - drawW) * 0.5f
    val originY = (safeCh - drawH) * 0.5f
    return floatArrayOf(originX, originY, drawW, drawH)
}

private fun ocrHandleScreenPos(
    word: OcrWord,
    isStart: Boolean,
    cw: Float,
    ch: Float,
    itemW: Int,
    itemH: Int,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    handleDropPx: Float
): Pair<Float, Float> {
    val rect = computeImageDrawRect(cw, ch, itemW, itemH)
    val ox = rect[0]; val oy = rect[1]; val dw = rect[2]; val dh = rect[3]
    val bx = ox + (if (isStart) word.normLeft else word.normRight) * dw
    val by = oy + word.normBottom * dh
    val sx = cw * 0.5f + (bx - cw * 0.5f) * scale + offsetX
    val sy = ch * 0.5f + (by - ch * 0.5f) * scale + offsetY + handleDropPx
    return sx to sy
}

private fun hitTestOcrWord(
    screenX: Float,
    screenY: Float,
    cw: Float,
    ch: Float,
    itemW: Int,
    itemH: Int,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    words: List<OcrWord>,
    maxSnapDistPx: Float
): Int {
    if (words.isEmpty()) return -1
    val safeScale = scale.coerceAtLeast(0.01f)
    val baseX = cw * 0.5f + (screenX - offsetX - cw * 0.5f) / safeScale
    val baseY = ch * 0.5f + (screenY - offsetY - ch * 0.5f) / safeScale
    val rect = computeImageDrawRect(cw, ch, itemW, itemH)
    val ox = rect[0]; val oy = rect[1]; val dw = rect[2]; val dh = rect[3]
    val maxDistBase = maxSnapDistPx / safeScale

    var bestIdx = -1
    var bestDist = Float.MAX_VALUE
    for (i in words.indices) {
        val w = words[i]
        val l = ox + w.normLeft * dw
        val t = oy + w.normTop * dh
        val r = ox + w.normRight * dw
        val b = oy + w.normBottom * dh
        val dx = when {
            baseX < l -> l - baseX
            baseX > r -> baseX - r
            else -> 0f
        }
        val dy = when {
            baseY < t -> t - baseY
            baseY > b -> baseY - b
            else -> 0f
        }
        val dist = kotlin.math.hypot(dx, dy)
        if (dist <= maxDistBase && dist < bestDist) {
            bestDist = dist
            bestIdx = i
        }
    }
    return bestIdx
}

@Composable
private fun GoogleLensOcrWordCanvas(
    itemWidth: Int,
    itemHeight: Int,
    words: List<OcrWord>,
    selStart: Int,
    selEnd: Int,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    onSelectionChange: ((Int, Int) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val latestWords by rememberUpdatedState(words)
    val latestSelStart by rememberUpdatedState(selStart)
    val latestSelEnd by rememberUpdatedState(selEnd)

    val gestureMod = if (onSelectionChange != null) {
        Modifier.pointerInput(words) {
            detectTapGestures { pos ->
                val hit = hitTestOcrWord(
                    pos.x, pos.y, size.width.toFloat(), size.height.toFloat(),
                    itemWidth, itemHeight, 1f, 0f, 0f, latestWords, 20.dp.toPx()
                )
                if (hit >= 0) {
                    onSelectionChange(hit, hit)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else if (latestSelStart >= 0) {
                    onSelectionChange(-1, -1)
                }
            }
        }
    } else Modifier

    Canvas(modifier = modifier.then(gestureMod)) {
        val cw = size.width
        val ch = size.height
        if (cw <= 1f || ch <= 1f) return@Canvas

        // Subtle dark focus scrim so white/blue text highlights pop like Google Lens
        drawRect(color = Color.Black.copy(alpha = 0.16f))

        val rect = computeImageDrawRect(cw, ch, itemWidth, itemHeight)
        val ox = rect[0]; val oy = rect[1]; val dw = rect[2]; val dh = rect[3]
        val hasSel = selStart >= 0 && selEnd >= 0 && words.isNotEmpty()
        val sMin = if (hasSel) minOf(selStart, selEnd).coerceIn(0, words.lastIndex) else -1
        val sMax = if (hasSel) maxOf(selStart, selEnd).coerceIn(0, words.lastIndex) else -1
        val padPx = 2.dp.toPx()
        val cornerPx = 4.dp.toPx()

        for (i in words.indices) {
            val w = words[i]
            val bl = ox + w.normLeft * dw
            val bt = oy + w.normTop * dh
            val br = ox + w.normRight * dw
            val bb = oy + w.normBottom * dh

            val sl = cw * 0.5f + (bl - cw * 0.5f) * scale + offsetX - padPx
            val st = ch * 0.5f + (bt - ch * 0.5f) * scale + offsetY - padPx
            val sr = cw * 0.5f + (br - cw * 0.5f) * scale + offsetX + padPx
            val sb = ch * 0.5f + (bb - ch * 0.5f) * scale + offsetY + padPx
            val boxW = (sr - sl).coerceAtLeast(6f)
            val boxH = (sb - st).coerceAtLeast(6f)

            val isSelected = hasSel && i in sMin..sMax
            drawRoundRect(
                color = if (isSelected) Color(0xFF4285F4).copy(alpha = 0.44f) else Color.White.copy(alpha = 0.24f),
                topLeft = Offset(sl, st),
                size = androidx.compose.ui.geometry.Size(boxW, boxH),
                cornerRadius = CornerRadius(cornerPx, cornerPx)
            )
            if (isSelected) {
                drawRoundRect(
                    color = Color(0xFF8AB4F8).copy(alpha = 0.82f),
                    topLeft = Offset(sl, st),
                    size = androidx.compose.ui.geometry.Size(boxW, boxH),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        // Draw two Google Lens-style Blue Teardrop Selection Handles (constant ergonomic size regardless of zoom!)
        if (hasSel) {
            val r = 11.dp.toPx()
            val startW = words[sMin]
            val endW = words[sMax]
            val sTipX = cw * 0.5f + ((ox + startW.normLeft * dw) - cw * 0.5f) * scale + offsetX
            val sTipY = ch * 0.5f + ((oy + startW.normBottom * dh) - ch * 0.5f) * scale + offsetY + 2.dp.toPx()
            val eTipX = cw * 0.5f + ((ox + endW.normRight * dw) - cw * 0.5f) * scale + offsetX
            val eTipY = ch * 0.5f + ((oy + endW.normBottom * dh) - ch * 0.5f) * scale + offsetY + 2.dp.toPx()

            // Start handle (teardrop pointing up-right toward start word edge)
            val sCx = sTipX - r * 0.72f
            val sCy = sTipY + r * 0.92f
            drawCircle(color = Color.Black.copy(alpha = 0.30f), radius = r + 1.5.dp.toPx(), center = Offset(sCx, sCy + 2.dp.toPx()))
            val sDrop = Path().apply {
                moveTo(sTipX, sTipY)
                lineTo(sCx + r * 0.92f, sCy - r * 0.15f)
                lineTo(sCx - r * 0.15f, sCy - r * 0.92f)
                close()
            }
            drawPath(sDrop, color = Color(0xFF4285F4))
            drawCircle(color = Color(0xFF4285F4), radius = r, center = Offset(sCx, sCy))
            drawCircle(color = Color.White.copy(alpha = 0.35f), radius = r, center = Offset(sCx, sCy), style = Stroke(width = 1.dp.toPx()))

            // End handle (teardrop pointing up-left toward end word edge)
            val eCx = eTipX + r * 0.72f
            val eCy = eTipY + r * 0.92f
            drawCircle(color = Color.Black.copy(alpha = 0.30f), radius = r + 1.5.dp.toPx(), center = Offset(eCx, eCy + 2.dp.toPx()))
            val eDrop = Path().apply {
                moveTo(eTipX, eTipY)
                lineTo(eCx + r * 0.15f, eCy - r * 0.92f)
                lineTo(eCx - r * 0.92f, eCy - r * 0.15f)
                close()
            }
            drawPath(eDrop, color = Color(0xFF4285F4))
            drawCircle(color = Color(0xFF4285F4), radius = r, center = Offset(eCx, eCy))
            drawCircle(color = Color.White.copy(alpha = 0.35f), radius = r, center = Offset(eCx, eCy), style = Stroke(width = 1.dp.toPx()))
        }
    }
}

/**
 * Custom iOS 26/27 Liquid Glass video player:
 * - Native SurfaceView playback (zero TextureView resampling blur, full 4K/60fps/HDR HW support)
 * - Single-Active-Decoder allocation (only the active page holds a hardware MediaCodec, eliminating black screens)
 * - Automatic decoder fallback + ON_RESUME & onPlayerError recovery when switching apps
 * - True Kyant0 Refractive Liquid Glass dock-style scrubber bar & refined iOS 26 controls
 */
@OptIn(UnstableApi::class)
@Composable
private fun CustomGlassVideoPlayer(
    item: MediaItem,
    isActivePage: Boolean,
    playbackSpeed: Float,
    videoSeekSeconds: Int,
    chromeVisible: Boolean,
    filmstripVisible: Boolean = false,
    hazeState: HazeState,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    isDarkTheme: Boolean = true,
    onToggleChrome: () -> Unit,
    onScrubbingChange: (Boolean) -> Unit = {},
    onPlaybackStateChange: (Boolean, Long) -> Unit = { _, _ -> }
) {
    val barFg = if (isDarkTheme) Color.White else Color(0xFF111113)
    val barMuted = if (isDarkTheme) Color.White.copy(alpha = 0.68f) else Color(0xFF3C3C43).copy(alpha = 0.72f)
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var isPlaying by remember(item.uri) { mutableStateOf(false) }
    var isMuted by remember(item.uri) { mutableStateOf(false) }
    var positionMs by remember(item.uri) { mutableLongStateOf(0L) }
    var savedPositionMs by remember(item.uri) { mutableLongStateOf(0L) }
    var durationMs by remember(item.uri) { mutableLongStateOf(item.durationMs.coerceAtLeast(1L)) }
    var isScrubbing by remember(item.uri) { mutableStateOf(false) }
    var scrubMs by remember(item.uri) { mutableLongStateOf(0L) }
    var seekFeedbackLabel by remember(item.uri) { mutableStateOf<String?>(null) }
    var firstFrameRendered by remember(item.uri) { mutableStateOf(false) }
    var playerViewRef by remember(item.uri) { mutableStateOf<PlayerView?>(null) }

    val videoHazeState = remember { HazeState() }
    val videoBackdrop = rememberLayerBackdrop {
        drawRect(Color.Black)
        drawContent()
    }

    // ONLY allocate & hold a hardware ExoPlayer when this video is the active page!
    // Prevents Android MediaCodec pool exhaustion (black screen on high-res 4K / long videos).
    val player: ExoPlayer? = remember(item.uri, isActivePage) {
        if (!isActivePage) {
            null
        } else {
            val renderersFactory = DefaultRenderersFactory(context)
                .setEnableDecoderFallback(true)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build()
            ExoPlayer.Builder(context, renderersFactory)
                .setAudioAttributes(audioAttrs, true)
                .setHandleAudioBecomingNoisy(true)
                .build()
                .apply {
                    setMediaItem(ExoMediaItem.fromUri(item.uri))
                    repeatMode = Player.REPEAT_MODE_ONE
                    if (savedPositionMs > 0L) {
                        seekTo(savedPositionMs)
                    }
                    prepare()
                    playWhenReady = true
                }
        }
    }

    LaunchedEffect(player, playbackSpeed) {
        player?.setPlaybackSpeed(playbackSpeed)
    }

    LaunchedEffect(player, isMuted) {
        player?.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(seekFeedbackLabel) {
        if (seekFeedbackLabel != null) {
            delay(650L)
            seekFeedbackLabel = null
        }
    }

    LaunchedEffect(player, isActivePage) {
        if (player == null) {
            isPlaying = false
            firstFrameRendered = false
            if (isScrubbing) {
                isScrubbing = false
                onScrubbingChange(false)
            }
            return@LaunchedEffect
        }
        while (true) {
            isPlaying = player.isPlaying
            val d = player.duration
            if (d > 0L) durationMs = d
            if (!isScrubbing) {
                val cur = player.currentPosition.coerceAtLeast(0L)
                positionMs = cur
                savedPositionMs = cur
            }
            onPlaybackStateChange(isPlaying, if (isScrubbing) scrubMs else positionMs)
            delay(120L)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, player) {
        if (player == null) {
            onDispose { }
        } else {
            var errorRetryCount = 0
            val playerListener = object : Player.Listener {
                override fun onRenderedFirstFrame() {
                    firstFrameRendered = true
                    errorRetryCount = 0
                }
                override fun onPlayerError(error: PlaybackException) {
                    // Auto-recover if hardware codec was revoked or hiccuped during app switch / seek
                    if (errorRetryCount < 2) {
                        errorRetryCount++
                        val resumeAt = savedPositionMs.coerceAtLeast(0L)
                        player.stop()
                        player.setMediaItem(ExoMediaItem.fromUri(item.uri))
                        if (resumeAt > 0L) player.seekTo(resumeAt)
                        player.prepare()
                        player.playWhenReady = false
                    }
                }
            }
            player.addListener(playerListener)

            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                        val cur = player.currentPosition.coerceAtLeast(0L)
                        if (cur > 0L) savedPositionMs = cur
                        player.pause()
                        isPlaying = false
                        onPlaybackStateChange(false, savedPositionMs)
                    }
                    Lifecycle.Event.ON_RESUME -> {
                        // Recover seamlessly if Android reclaimed MediaCodec while user was in another app!
                        if (player.playerError != null || player.playbackState == Player.STATE_IDLE) {
                            val resumeAt = savedPositionMs.coerceAtLeast(0L)
                            player.setMediaItem(ExoMediaItem.fromUri(item.uri))
                            if (resumeAt > 0L) player.seekTo(resumeAt)
                            player.prepare()
                            player.playWhenReady = false
                        }
                        playerViewRef?.player = player
                    }
                    else -> {}
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                player.removeListener(playerListener)
                val cur = player.currentPosition.coerceAtLeast(0L)
                if (cur > 0L) savedPositionMs = cur
                playerViewRef?.player = null
                player.pause()
                player.release()
                if (isScrubbing) {
                    isScrubbing = false
                    onScrubbingChange(false)
                }
            }
        }
    }

    // Crisp video frame thumbnail — renders on inactive pages AND provides rich ambient colors
    // inside videoBackdrop so Kyant0 Refractive Liquid Glass refracts real video tones cleanly!
    val thumbRequest = remember(item.uri) {
        ImageRequest.Builder(context)
            .data(item.uri)
            .size(960)
            .precision(Precision.INEXACT)
            .crossfade(false)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(item.uri, player, durationMs, videoSeekSeconds) {
                val safeSeekSec = videoSeekSeconds.coerceIn(3, 30)
                val seekDeltaMs = safeSeekSec * 1000L
                detectTapGestures(
                    onTap = { onToggleChrome() },
                    onDoubleTap = { tapOffset ->
                        val p = player ?: return@detectTapGestures
                        val isLeft = tapOffset.x < size.width * 0.42f
                        val isRight = tapOffset.x > size.width * 0.58f
                        if (isLeft || isRight) {
                            val delta = if (isLeft) -seekDeltaMs else seekDeltaMs
                            val target = (p.currentPosition + delta).coerceIn(0L, durationMs)
                            p.seekTo(target)
                            positionMs = target
                            savedPositionMs = target
                            seekFeedbackLabel = if (isLeft) "−$safeSeekSec dtk" else "+$safeSeekSec dtk"
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else {
                            if (p.isPlaying) {
                                p.pause()
                                isPlaying = false
                            } else {
                                if (p.playbackState == Player.STATE_IDLE) p.prepare()
                                p.play()
                                isPlaying = true
                            }
                        }
                    }
                )
            }
    ) {
        // Live Video Canvas wrapped in layerBackdrop(videoBackdrop) + hazeSource(videoHazeState)
        // so ALL video controls (Play/Pause, ±Ns, Scrubber Bar, Top/Bottom Dock, Rotate, OCR)
        // get authentic 60fps Kyant0 Refractive Liquid Glass over the live playing video!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(videoBackdrop)
                .hazeSource(videoHazeState)
        ) {
            // Instant thumbnail while swiping / before first frame renders (zero black flash)
            if (player == null || !firstFrameRendered) {
                AsyncImage(
                    model = thumbRequest,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Single-active-decoder TextureView PlayerView (full 60fps Liquid Glass refraction + decoder fallback!)
            if (player != null) {
                AndroidView(
                    factory = { ctx ->
                        (LayoutInflater.from(ctx).inflate(R.layout.framr_player_view, null, false) as PlayerView).apply {
                            this.player = player
                            useController = false
                            keepScreenOn = true
                            playerViewRef = this
                        }
                    },
                    update = { view ->
                        if (view.player !== player) {
                            view.player = player
                        }
                        view.keepScreenOn = isPlaying
                        playerViewRef = view
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Provide videoBackdrop to ALL video controls so the scrubber bar & orbs render authentic
        // Kyant0 Refractive Liquid Glass (exact same glass material as the main dock!)
        CompositionLocalProvider(LocalLiquidBackdrop provides videoBackdrop) {
            // iOS 26/27 Liquid Glass Center Video Controls: [-Ns] [Play / Pause] [+Ns]
            val safeSeekSec = videoSeekSeconds.coerceIn(3, 30)
            val seekDeltaMs = safeSeekSec * 1000L
            AnimatedVisibility(
                visible = chromeVisible && !isScrubbing,
                enter = fadeIn(tween(160)) + scaleIn(
                    initialScale = 0.84f,
                    animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f)
                ),
                exit = fadeOut(tween(130)) + scaleOut(
                    targetScale = 0.88f,
                    animationSpec = tween(130)
                ),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VideoSeekLiquidGlassOrb(
                        seconds = safeSeekSec,
                        forward = false,
                        contentDescription = "Mundur $safeSeekSec detik",
                        backdrop = videoBackdrop,
                        hazeState = videoHazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        size = 52.dp,
                        onClick = {
                            val p = player ?: return@VideoSeekLiquidGlassOrb
                            val target = (p.currentPosition - seekDeltaMs).coerceAtLeast(0L)
                            p.seekTo(target)
                            positionMs = target
                            savedPositionMs = target
                            seekFeedbackLabel = "−$safeSeekSec dtk"
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    )

                    VideoLiquidGlassOrb(
                        icon = if (isPlaying) IosIcons.PauseFill else IosIcons.PlayFill,
                        contentDescription = if (isPlaying) "Jeda" else "Putar",
                        backdrop = videoBackdrop,
                        hazeState = videoHazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        size = 68.dp,
                        iconSize = 31.dp,
                        onClick = {
                            val p = player ?: return@VideoLiquidGlassOrb
                            if (p.isPlaying) {
                                p.pause()
                                isPlaying = false
                            } else {
                                if (p.playbackState == Player.STATE_IDLE || p.playerError != null) {
                                    p.seekTo(savedPositionMs)
                                    p.prepare()
                                }
                                p.play()
                                isPlaying = true
                            }
                            onPlaybackStateChange(isPlaying, p.currentPosition.coerceAtLeast(0L))
                        }
                    )

                    VideoSeekLiquidGlassOrb(
                        seconds = safeSeekSec,
                        forward = true,
                        contentDescription = "Maju $safeSeekSec detik",
                        backdrop = videoBackdrop,
                        hazeState = videoHazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        size = 52.dp,
                        onClick = {
                            val p = player ?: return@VideoSeekLiquidGlassOrb
                            val target = (p.currentPosition + seekDeltaMs).coerceAtMost(durationMs)
                            p.seekTo(target)
                            positionMs = target
                            savedPositionMs = target
                            seekFeedbackLabel = "+$safeSeekSec dtk"
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    )
                }
            }

            // Double-tap ±Ns seek feedback pill (Refractive Liquid Glass)
            AnimatedVisibility(
                visible = seekFeedbackLabel != null,
                enter = fadeIn(tween(100)),
                exit = fadeOut(tween(180)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 108.dp)
            ) {
                Box(
                    modifier = Modifier
                        .shadow(12.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.45f))
                        .liquidGlass(
                            hazeState = videoHazeState,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            shape = CircleShape,
                            darkOverride = true
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = seekFeedbackLabel ?: "",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            val scrubberBottomPad by animateDpAsState(
                targetValue = if (filmstripVisible) 154.dp else 96.dp,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 310f),
                label = "videoScrubberBottomPad"
            )

            // Authentic Apple iOS 26 Floating Liquid Glass Video Control Bar (taller pill, no idle timestamps!)
            AnimatedVisibility(
                visible = chromeVisible || isScrubbing,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(140)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = scrubberBottomPad)
            ) {
                val shownPos = if (isScrubbing) scrubMs else positionMs
                val progress = (shownPos.toFloat() / durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Live floating seek timestamp preview pill while scrubbing (dock-style Liquid Glass)
                    AnimatedVisibility(
                        visible = isScrubbing,
                        enter = fadeIn(tween(90)) + scaleIn(initialScale = 0.90f, animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f)),
                        exit = fadeOut(tween(120))
                    ) {
                        Box(
                            modifier = Modifier
                                .shadow(14.dp, CircleShape, ambientColor = Color.Black.copy(alpha = if (isDarkTheme) 0.48f else 0.16f))
                                .liquidGlass(
                                    hazeState = videoHazeState,
                                    liquidGlassEnabled = liquidGlassEnabled,
                                    reduceDynamicBlur = reduceDynamicBlur,
                                    shape = CircleShape,
                                    darkOverride = isDarkTheme
                                )
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${formatTime(shownPos)}  /  ${formatTime(durationMs)}",
                                color = barFg,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(62.dp)
                            .shadow(
                                elevation = if (isDarkTheme) 18.dp else 6.dp,
                                shape = CircleShape,
                                ambientColor = Color.Black.copy(alpha = if (isDarkTheme) 0.55f else 0.10f),
                                spotColor = Color.Black.copy(alpha = if (isDarkTheme) 0.55f else 0.12f)
                            )
                            .liquidGlass(
                                hazeState = videoHazeState,
                                liquidGlassEnabled = liquidGlassEnabled,
                                reduceDynamicBlur = reduceDynamicBlur,
                                shape = CircleShape,
                                darkOverride = isDarkTheme,
                                elevatedPopover = !isDarkTheme
                            )
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Apple iOS 26 chunky Play/Pause toggle
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .bouncyClickable(pressedScale = 0.84f) {
                                    val p = player ?: return@bouncyClickable
                                    if (p.isPlaying) {
                                        p.pause()
                                        isPlaying = false
                                    } else {
                                        if (p.playbackState == Player.STATE_IDLE || p.playerError != null) {
                                            p.seekTo(savedPositionMs)
                                            p.prepare()
                                        }
                                        p.play()
                                        isPlaying = true
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) IosIcons.PauseFill else IosIcons.PlayFill,
                                contentDescription = if (isPlaying) "Jeda" else "Putar",
                                tint = barFg,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        // Apple iOS 26 clean thick pill scrubber (no idle timestamps, no protruding circle knob!)
                        IosScrubberBar(
                            progress = progress,
                            isScrubbing = isScrubbing,
                            tintColor = barFg,
                            isDarkTheme = isDarkTheme,
                            onScrub = { frac ->
                                if (!isScrubbing) {
                                    isScrubbing = true
                                    onScrubbingChange(true)
                                }
                                scrubMs = (frac * durationMs).toLong()
                            },
                            onScrubFinished = {
                                player?.seekTo(scrubMs)
                                positionMs = scrubMs
                                savedPositionMs = scrubMs
                                isScrubbing = false
                                onScrubbingChange(false)
                            },
                            modifier = Modifier.weight(1f)
                        )

                        // Apple iOS 26 bold solid speaker icon
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .bouncyClickable(pressedScale = 0.84f) { isMuted = !isMuted },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isMuted) IosIcons.VolumeOff else IosIcons.VolumeOn,
                                contentDescription = "Suara",
                                tint = barFg,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewerDockIcon(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    slotSize: androidx.compose.ui.unit.Dp = 42.dp,
    iconSize: androidx.compose.ui.unit.Dp = 24.dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(slotSize)
            .bouncyClickable(pressedScale = 0.84f, onClick = onClick)
            .clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun GlassMenuRow(
    icon: ImageVector,
    label: String,
    trailingText: String? = null,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable(pressedScale = 0.96f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailingText != null) {
            Text(
                text = trailingText,
                color = tint.copy(alpha = 0.62f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun GlassMenuDivider(isDark: Boolean = true) {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.10f),
        modifier = Modifier.padding(horizontal = 14.dp)
    )
}

@Composable
private fun GlassInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White.copy(alpha = 0.62f), fontSize = 13.5.sp)
        Text(value, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
    }
}


@Composable
private fun IosScrubberBar(
    progress: Float,
    isScrubbing: Boolean,
    tintColor: Color = Color.White,
    isDarkTheme: Boolean = true,
    onScrub: (Float) -> Unit,
    onScrubFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Authentic Apple iOS 26 thick pill scrubber: expands with elastic liquid bounce while dragging, zero protruding dot!
    val trackHeight by animateDpAsState(
        targetValue = if (isScrubbing) 13.dp else 8.dp,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 360f),
        label = "scrubberHeight"
    )
    val clamped = progress.coerceIn(0f, 1f)
    val latestOnScrub by rememberUpdatedState(onScrub)
    val latestOnScrubFinished by rememberUpdatedState(onScrubFinished)
    val trackBg = if (isDarkTheme) tintColor.copy(alpha = 0.22f) else tintColor.copy(alpha = 0.14f)
    val fillBg = if (isDarkTheme) {
        tintColor.copy(alpha = if (isScrubbing) 0.96f else 0.78f)
    } else {
        tintColor.copy(alpha = if (isScrubbing) 0.72f else 0.48f)
    }
    BoxWithConstraints(
        modifier = modifier
            .height(38.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val widthPx = size.width.coerceAtLeast(1).toFloat()
                    latestOnScrub((down.position.x / widthPx).coerceIn(0f, 1f))
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        change.consume()
                        latestOnScrub((change.position.x / widthPx).coerceIn(0f, 1f))
                    }
                    latestOnScrubFinished()
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(CircleShape)
                .background(trackBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped.coerceAtLeast(if (clamped > 0f) 0.02f else 0f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(fillBg)
            )
        }
    }
}

private fun formatTime(ms: Long): String {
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


private fun formatViewerDateHeader(epochSec: Long): Pair<String, String> {
    val idLocale = Locale("id", "ID")
    val itemCal = Calendar.getInstance().apply { timeInMillis = epochSec * 1000L }
    val nowCal = Calendar.getInstance()
    val sameYear = itemCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR)
    val dayDiff = nowCal.get(Calendar.DAY_OF_YEAR) - itemCal.get(Calendar.DAY_OF_YEAR)
    val dateTitle = when {
        sameYear && dayDiff == 0 -> "Hari ini"
        sameYear && dayDiff == 1 -> "Kemarin"
        sameYear -> SimpleDateFormat("d MMMM", idLocale).format(Date(epochSec * 1000L))
        else -> SimpleDateFormat("d MMM yyyy", idLocale).format(Date(epochSec * 1000L))
    }
    val timeSub = SimpleDateFormat("HH:mm", idLocale).format(Date(epochSec * 1000L))
    return dateTitle to timeSub
}


/**
 * Extracts the exact paused video frame at its native resolution & aspect ratio
 * (zero black bars!) via MediaMetadataRetriever and saves it directly into Pictures/Framr.
 */
private suspend fun captureVideoFrameToGallery(
    context: android.content.Context,
    videoUri: Uri,
    positionMs: Long
): Pair<Int, Int>? = withContext(Dispatchers.IO) {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(context, videoUri)
        val timeUs = (positionMs * 1000L).coerceAtLeast(0L)
        val rawBitmap = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
            ?: retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: return@withContext null

        val bitmap = trimBlackBars(rawBitmap)
        if (bitmap !== rawBitmap) rawBitmap.recycle()

        val width = bitmap.width
        val height = bitmap.height
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "Framr_Frame_$stamp.jpg"

        val saved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Framr")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val insertedUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (insertedUri != null) {
                resolver.openOutputStream(insertedUri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 98, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(insertedUri, values, null, null)
                true
            } else {
                false
            }
        } else {
            val picturesDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "Framr"
            )
            if (!picturesDir.exists()) picturesDir.mkdirs()
            val outFile = File(picturesDir, fileName)
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 98, out)
            }
            MediaScannerConnection.scanFile(
                context,
                arrayOf(outFile.absolutePath),
                arrayOf("image/jpeg"),
                null
            )
            true
        }
        bitmap.recycle()
        if (saved) width to height else null
    } catch (_: Throwable) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}


/**
 * Automatically detects and crops baked-in black letterbox (top/bottom) or pillarbox (left/right)
 * bars from extracted video frames so screenshots are 100% borderless without manual cropping.
 * Safeguarded so dark/night scenes (>65% dark) are never over-cropped.
 */
private fun trimBlackBars(src: Bitmap): Bitmap {
    val w = src.width
    val h = src.height
    if (w < 64 || h < 64) return src

    fun isDarkPixel(px: Int): Boolean {
        val r = (px shr 16) and 0xFF
        val g = (px shr 8) and 0xFF
        val b = px and 0xFF
        val maxC = maxOf(r, maxOf(g, b))
        val luma = (r * 299 + g * 587 + b * 114) / 1000
        return luma <= 18 && maxC <= 28
    }

    fun isDarkRow(y: Int): Boolean {
        val samples = 28
        var dark = 0
        for (i in 0 until samples) {
            val x = ((i + 0.5f) * w / samples).toInt().coerceIn(0, w - 1)
            if (isDarkPixel(src.getPixel(x, y))) dark++
        }
        return dark >= (samples * 0.92f).toInt()
    }

    fun isDarkCol(x: Int, topY: Int, bottomY: Int): Boolean {
        val span = (bottomY - topY).coerceAtLeast(1)
        val samples = 28
        var dark = 0
        for (i in 0 until samples) {
            val y = (topY + (i + 0.5f) * span / samples).toInt().coerceIn(topY, bottomY)
            if (isDarkPixel(src.getPixel(x, y))) dark++
        }
        return dark >= (samples * 0.92f).toInt()
    }

    var top = 0
    while (top < h / 2 && isDarkRow(top)) top++
    var bottom = h - 1
    while (bottom > top && isDarkRow(bottom)) bottom--

    var left = 0
    while (left < w / 2 && isDarkCol(left, top, bottom)) left++
    var right = w - 1
    while (right > left && isDarkCol(right, top, bottom)) right--

    // Add tiny 1px inward safety shave on trimmed edges to remove JPEG compression fringe
    if (top > 4) top = (top + 1).coerceAtMost(bottom)
    if (bottom < h - 5) bottom = (bottom - 1).coerceAtLeast(top)
    if (left > 4) left = (left + 1).coerceAtMost(right)
    if (right < w - 5) right = (right - 1).coerceAtLeast(left)

    val cropW = right - left + 1
    val cropH = bottom - top + 1

    // Only apply if real bars were detected (>= 4px) AND content remains >= 35% of frame
    val trimmedAnything = top > 3 || bottom < h - 4 || left > 3 || right < w - 4
    if (!trimmedAnything || cropW < (w * 0.35f).toInt() || cropH < (h * 0.35f).toInt()) {
        return src
    }

    return runCatching {
        Bitmap.createBitmap(src, left, top, cropW, cropH)
    }.getOrDefault(src)
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}


/**
 * Apple Intelligence / iOS Visual Intelligence Luminous Liquid Scanning Wave:
 * - Soft iridescent expanding liquid ripple radiating from the trigger button (OCR orb or Video Frame button)
 * - Rotating Apple Intelligence perimeter glow (Sky Cyan -> Indigo -> Purple -> Rose Pink -> Warm Amber)
 * - Pure 60fps Jetpack Compose Canvas with zero extra APK size!
 */
private const val LIQUID_WHITE_SWEEP_AGSL = """
uniform shader image;
uniform float2 resolution;
uniform float progress;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / resolution;

    // Smooth cubic ease-in-out glide from bottom (1.22) up past top (-0.25)
    float t = progress * progress * (3.0 - 2.0 * progress);
    float waveY = mix(1.22, -0.25, t);

    // Organic flowing water meniscus curve so the wave looks like real liquid sweeping across glass
    float curve = sin(uv.x * 4.5 + t * 5.2) * 0.032
                + sin(uv.x * 10.5 - t * 7.0) * 0.014
                + cos(uv.x * 2.4 + t * 2.8) * 0.020;
    float dist = (uv.y - waveY) + curve;

    // Silky fade-in and fade-out envelope
    float env = smoothstep(0.0, 0.12, progress) * (1.0 - smoothstep(0.76, 1.0, progress));

    // 1. Real liquid water refraction displacement (Gaussian wave packet + harmonic ripple)
    float packet = exp(-dist * dist * 58.0);
    float ripple = sin(dist * 34.0 - t * 6.0);
    float dispStrength = (packet * (1.0 + 0.45 * ripple)) * env;

    float dx = cos(uv.x * 4.5 + t * 5.2) * 8.0 * dispStrength;
    float dy = (-dist * 165.0) * dispStrength;
    float2 sampleCoord = clamp(fragCoord + float2(dx, dy), float2(0.0), resolution - float2(1.0));
    half4 color = image.eval(sampleCoord);

    // 2. Pure luminous white liquid specular sheen (glossy meniscus crest + soft milky wake)
    float crest = exp(-dist * dist * 160.0);
    float wake = exp(-max(0.0, dist) * 7.5) * smoothstep(-0.08, 0.02, dist);
    float specular = (crest * 0.52 + wake * 0.20 + max(0.0, ripple) * packet * 0.14) * env;

    color.rgb = min(half3(1.0), color.rgb + half3(specular) * color.a);
    return color;
}
"""

@Composable
private fun WhiteLiquidSweepFallback(
    progressProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val rawP = progressProvider().coerceIn(0f, 1f)
        if (rawP >= 0.998f) return@Canvas
        val t = rawP * rawP * (3f - 2f * rawP)
        val env = when {
            rawP < 0.12f -> rawP / 0.12f
            rawP > 0.76f -> ((1f - rawP) / 0.24f).coerceIn(0f, 1f)
            else -> 1f
        }
        val h = size.height
        val bandY = h * (1.20f - 1.44f * t)
        val halfH = h * 0.24f
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to Color.Transparent,
                    0.40f to Color.White.copy(alpha = 0.16f * env),
                    0.50f to Color.White.copy(alpha = 0.46f * env),
                    0.66f to Color.White.copy(alpha = 0.18f * env),
                    1.00f to Color.Transparent
                ),
                startY = bandY - halfH,
                endY = bandY + halfH
            ),
            blendMode = BlendMode.Screen
        )
    }
}
