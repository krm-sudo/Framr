package com.app.framr

import android.Manifest
import android.content.Intent
import android.app.Activity
import android.content.ClipData
import androidx.compose.foundation.layout.statusBarsPadding
import com.app.framr.ui.components.liquidGlass
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Job
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.zIndex
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.app.framr.data.AlbumFolder
import com.app.framr.data.AppIconSwitcher
import com.app.framr.data.AppIconVariant
import com.app.framr.data.AppPreferences
import com.app.framr.data.HdTaskManager
import com.app.framr.data.FramrSettings
import com.app.framr.data.MediaItem
import com.app.framr.data.MediaRepository
import com.app.framr.data.TrashManager
import com.app.framr.data.TrashedItem
import com.app.framr.data.VaultItem
import com.app.framr.data.VaultManager
import com.app.framr.data.AppLanguage
import com.app.framr.ui.components.FloatingGlassDock
import com.app.framr.ui.components.LocalLiquidBackdrop
import com.app.framr.ui.components.PopupMenuController
import com.app.framr.ui.i18n.LocalStrings
import com.app.framr.ui.i18n.stringsFor
import com.app.framr.ui.components.IosIcons
import com.app.framr.ui.components.LiquidGlassConfirmOverlay
import com.app.framr.ui.components.LiquidGlassModalOverlay
import com.app.framr.ui.components.LiquidGlassMoveFolderOverlay
import com.app.framr.ui.components.bouncyClickable
import com.app.framr.ui.components.MainTab
import com.app.framr.ui.screens.AlbumsScreen
import com.app.framr.ui.screens.AppearanceScreen
import com.app.framr.ui.screens.HdManagerScreen
import android.os.SystemClock
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.app.framr.data.AppLockManager
import com.app.framr.data.AppLockType
import com.app.framr.ui.screens.AppLockOverlay
import com.app.framr.ui.screens.PinSetupModalOverlay
import com.app.framr.ui.screens.LanguageScreen
import com.app.framr.ui.screens.LibraryGrid
import com.app.framr.ui.screens.SearchOverlay
import com.app.framr.ui.screens.IosProfileSheetOverlay
import com.app.framr.ui.screens.IosShareSheetOverlay
import com.app.framr.ui.screens.SettingsScreen
import com.app.framr.ui.screens.SwipeFilter
import com.app.framr.ui.screens.SwipeCleanerScreen
import com.app.framr.ui.screens.TrashScreen
import com.app.framr.ui.screens.VaultScreen
import com.app.framr.ui.screens.ViewerScreen
import com.app.framr.ui.screens.VideoEditorScreen
import com.app.framr.ui.screens.PhotoEditorScreen
import com.app.framr.ui.theme.FramrTheme
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import com.app.framr.data.SocialShareDiscovery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private data class PickerRequest(
    val mimeType: String,
    val allowMultiple: Boolean
)

class MainActivity : FragmentActivity() {

    private lateinit var prefs: AppPreferences
    private val externalViewRequestState = mutableStateOf<Pair<Uri, String?>?>(null)
    private val pickerRequestState = mutableStateOf<PickerRequest?>(null)

    private fun handleIncomingIntent(incoming: Intent?) {
        when (incoming?.action) {
            Intent.ACTION_VIEW -> {
                val uri = incoming.data ?: return
                pickerRequestState.value = null
                externalViewRequestState.value = uri to incoming.type
            }
            Intent.ACTION_PICK, Intent.ACTION_GET_CONTENT -> {
                val mime = (incoming.type ?: "*/*").lowercase()
                val allowMultiple = incoming.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false)
                pickerRequestState.value = PickerRequest(mimeType = mime, allowMultiple = allowMultiple)
            }
            Intent.ACTION_MAIN -> {
                pickerRequestState.value = null
            }
        }
    }

    fun completePickerSelection(items: List<MediaItem>) {
        val uris = items.mapNotNull { item ->
            if (item.uri.scheme == "content") {
                item.uri
            } else {
                runCatching {
                    val f = File(item.path)
                    if (f.exists()) FileProvider.getUriForFile(this, "$packageName.fileprovider", f) else null
                }.getOrNull()
            }
        }
        if (uris.isEmpty()) {
            cancelPickerSelection()
            return
        }
        val resultIntent = Intent().apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            data = uris.first()
            val clip = ClipData.newRawUri("media", uris.first()).apply {
                for (i in 1 until uris.size) {
                    addItem(ClipData.Item(uris[i]))
                }
            }
            clipData = clip
        }
        pickerRequestState.value = null
        setResult(Activity.RESULT_OK, resultIntent)
        finish()
    }

    fun cancelPickerSelection() {
        pickerRequestState.value = null
        setResult(Activity.RESULT_CANCELED)
        finish()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private var highRefreshRateEnabled: Boolean = false

    fun applyRefreshRate(highRefreshRate: Boolean) {
        highRefreshRateEnabled = highRefreshRate
        runCatching {
            val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return
            val currentMode = activeDisplay.mode
            val nativeModes = activeDisplay.supportedModes.filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }.ifEmpty { activeDisplay.supportedModes.toList() }

            val targetMode = if (highRefreshRate) {
                nativeModes.maxByOrNull { it.refreshRate }
            } else {
                nativeModes.minByOrNull { kotlin.math.abs(it.refreshRate - 60f) }
            } ?: return

            val lp = window.attributes
            if (lp.preferredDisplayModeId != targetMode.modeId || lp.preferredRefreshRate != targetMode.refreshRate) {
                lp.preferredDisplayModeId = targetMode.modeId
                lp.preferredRefreshRate = targetMode.refreshRate
                window.attributes = lp
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                window.frameRateBoostOnTouchEnabled = highRefreshRate
            }
        }
    }

    override fun onStart() {
        super.onStart()
        HdTaskManager.onAppForegroundChanged(applicationContext, true)
    }

    override fun onStop() {
        super.onStop()
        HdTaskManager.onAppForegroundChanged(applicationContext, false)
    }

    override fun onResume() {
        super.onResume()
        applyRefreshRate(highRefreshRateEnabled)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        applyRefreshRate(false)
        prefs = AppPreferences(applicationContext)
        lifecycleScope.launch(Dispatchers.IO) {
            delay(2500L)
            TrashManager.cleanupExpired(applicationContext)
        }
        handleIncomingIntent(intent)

        setContent {
            val loadedSettings by prefs.settingsFlow.collectAsState(initial = null)
            val settings = loadedSettings ?: FramrSettings()
            var liveDarknessOverride by remember { mutableStateOf<Float?>(null) }
            LaunchedEffect(settings.darknessLevel) {
                liveDarknessOverride = null
            }
            LaunchedEffect(settings.highRefreshRate) {
                applyRefreshRate(settings.highRefreshRate)
            }
            FramrTheme(
                themeMode = settings.themeMode,
                darknessLevel = liveDarknessOverride ?: settings.darknessLevel
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground
                ) {
                    if (loadedSettings != null) {
                        FramrRoot(
                            activity = this,
                            prefs = prefs,
                            settings = settings,
                            externalViewRequest = externalViewRequestState.value,
                            onConsumeExternalView = { externalViewRequestState.value = null },
                            pickerRequest = pickerRequestState.value,
                            onPickComplete = { picked -> completePickerSelection(picked) },
                            onPickCancel = { cancelPickerSelection() },
                            onDarknessPreview = { liveDarknessOverride = it }
                        )
                    }
                }
            }
        }
    }

    fun authenticateVault(onSuccess: () -> Unit) {
        if (!AppLockManager.canUseDeviceLock(this)) {
            Toast.makeText(this, "Aktifkan kunci layar HP terlebih dulu", Toast.LENGTH_LONG).show()
            onSuccess()
            return
        }
        AppLockManager.authenticateWithDeviceLock(
            activity = this,
            title = "Buka Brankas Privat",
            subtitle = "Gunakan Face ID, sidik jari, atau PIN/pola layar kunci HP",
            onSuccess = onSuccess,
            onError = { msg ->
                if (!msg.isNullOrBlank()) {
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}

private fun hasFullStoragePermission(activity: FragmentActivity): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        ContextCompat.checkSelfPermission(
            activity,
            Manifest.permission.READ_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
    }
}

@Composable
private fun FramrRoot(
    activity: MainActivity,
    prefs: AppPreferences,
    settings: FramrSettings,
    externalViewRequest: Pair<Uri, String?>? = null,
    onConsumeExternalView: () -> Unit = {},
    pickerRequest: PickerRequest? = null,
    onPickComplete: (List<MediaItem>) -> Unit = {},
    onPickCancel: () -> Unit = {},
    onDarknessPreview: (Float) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val hazeState = remember { HazeState() }
    val rootBgColor = MaterialTheme.colorScheme.background
    val rootBackdrop = rememberLayerBackdrop {
        drawRect(rootBgColor)
        drawContent()
    }
    val strings = stringsFor(settings.language)
    val isId = settings.language == AppLanguage.INDONESIAN

    var permissionGranted by remember { mutableStateOf(hasFullStoragePermission(activity)) }
    var selectedTab by remember { mutableStateOf(MainTab.LIBRARY) }
    var mediaItems by remember { mutableStateOf(MediaRepository.getCachedMedia()) }
    var isLoading by remember { mutableStateOf(mediaItems.isEmpty()) }
    var trashItems by remember { mutableStateOf<List<TrashedItem>>(emptyList()) }
    var vaultItems by remember { mutableStateOf<List<VaultItem>>(emptyList()) }

    var activeAlbumName by remember { mutableStateOf<String?>(null) }
    var activeSmartCategoryId by remember { mutableStateOf<String?>(null) }
    var viewerItems by remember { mutableStateOf<List<MediaItem>?>(null) }
    var editingItem by remember { mutableStateOf<MediaItem?>(null) }
    var viewerInitialIndex by remember { mutableIntStateOf(0) }
    var viewerIsVault by remember { mutableStateOf(false) }
    var selectedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var forceSelectionMode by remember { mutableStateOf(false) }
    var showBatchMoveDialog by remember { mutableStateOf(false) }
    var showBatchTrashConfirm by remember { mutableStateOf(false) }
    var showResetSettingsConfirm by remember { mutableStateOf(false) }
    var showSwipeCleaner by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var isDockCollapsed by remember { mutableStateOf(false) }
    var swipeInitialFilter by remember { mutableStateOf(SwipeFilter.ALL) }
    var pendingPeekTrashItem by remember { mutableStateOf<MediaItem?>(null) }

    var showAppearance by remember { mutableStateOf(false) }
    var showHdManager by remember { mutableStateOf(false) }
    var showLanguage by remember { mutableStateOf(false) }
    var showTrash by remember { mutableStateOf(false) }
    var showVault by remember { mutableStateOf(false) }
    var showAppLockSheet by remember { mutableStateOf(false) }
    var showPinSetup by remember { mutableStateOf(false) }
    var showVaultPinOverlay by remember { mutableStateOf(false) }
    var isAppLocked by remember {
        mutableStateOf(
            settings.appLockType != AppLockType.NONE &&
                (settings.appLockType != AppLockType.CUSTOM_PIN || settings.appLockPinHash.isNotBlank())
        )
    }
    var backgroundedAtMs by remember { mutableStateOf(0L) }

    val latestAppLockType = androidx.compose.runtime.rememberUpdatedState(settings.appLockType)
    val latestPinHash = androidx.compose.runtime.rememberUpdatedState(settings.appLockPinHash)

    LaunchedEffect(settings.appLockType) {
        if (settings.appLockType == AppLockType.NONE) {
            isAppLocked = false
        }
    }

    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (!AppLockManager.suppressNextRelock) {
                        backgroundedAtMs = SystemClock.elapsedRealtime()
                    }
                }
                Lifecycle.Event.ON_START -> {
                    val lockMode = latestAppLockType.value
                    val bgAt = backgroundedAtMs
                    backgroundedAtMs = 0L
                    if (lockMode != AppLockType.NONE &&
                        !AppLockManager.suppressNextRelock &&
                        bgAt > 0L &&
                        (SystemClock.elapsedRealtime() - bgAt) > 1500L
                    ) {
                        val validPin = lockMode != AppLockType.CUSTOM_PIN || latestPinHash.value.isNotBlank()
                        if (validPin) {
                            isAppLocked = true
                        }
                    }
                }
                else -> Unit
            }
        }
        activity.lifecycle.addObserver(observer)
        onDispose { activity.lifecycle.removeObserver(observer) }
    }

    val legacyPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissionGranted = hasFullStoragePermission(activity) }

    var bgScanJob by remember { mutableStateOf<Job?>(null) }
    var resumeFollowUpJob by remember { mutableStateOf<Job?>(null) }
    var reloadGeneration by remember { mutableIntStateOf(0) }

    suspend fun reloadAll(includeDeepScan: Boolean = false) {
        val gen = ++reloadGeneration
        isLoading = mediaItems.isEmpty()
        // Stage 1 (Instant ~50-150ms): MediaStore SQLite only — dismisses skeleton immediately!
        val fastItems = MediaRepository.loadMediaStoreFast(activity)
        if (gen == reloadGeneration) {
            if (mediaItems != fastItems) {
                mediaItems = fastItems
            }
            isLoading = false
        }
        // Stage 2 (Staggered non-blocking background): keeps first frames 120fps silky smooth
        bgScanJob?.cancel()
        bgScanJob = scope.launch {
            launch {
                delay(700L)
                val hotMerged = MediaRepository.scanHotFoldersForUnindexed(activity, fastItems)
                val currentBase = if (hotMerged != null && gen == reloadGeneration) {
                    if (mediaItems != hotMerged) {
                        mediaItems = hotMerged
                    }
                    hotMerged
                } else {
                    fastItems
                }
                if (includeDeepScan) {
                    delay(2100L)
                    val deepMerged = MediaRepository.scanAllUnindexedBackground(activity, currentBase)
                    if (deepMerged != null && gen == reloadGeneration && mediaItems != deepMerged) {
                        mediaItems = deepMerged
                    }
                }
            }
            launch {
                delay(450L)
                val loadedTrash = withContext(Dispatchers.IO) { TrashManager.loadTrashedItems(activity) }
                if (gen == reloadGeneration) trashItems = loadedTrash
            }
            launch {
                delay(450L)
                val loadedVault = withContext(Dispatchers.IO) { VaultManager.loadVaultItems(activity) }
                if (gen == reloadGeneration) vaultItems = loadedVault
            }
            launch {
                delay(1200L)
                SocialShareDiscovery.prewarm(activity)
            }
        }
    }

    var launchedFromExternal by remember { mutableStateOf(false) }

    LaunchedEffect(externalViewRequest) {
        val req = externalViewRequest ?: return@LaunchedEffect
        val (extUri, intentMime) = req
        val item = resolveExternalMediaItem(activity, extUri, intentMime)
        val matchedIndex = mediaItems.indexOfFirst {
            it.uri == extUri || (item.sizeBytes > 0L && it.displayName == item.displayName && it.sizeBytes == item.sizeBytes)
        }
        if (matchedIndex >= 0) {
            viewerItems = mediaItems
            viewerInitialIndex = matchedIndex
        } else {
            viewerItems = listOf(item)
            viewerInitialIndex = 0
        }
        launchedFromExternal = true
        onConsumeExternalView()
    }

    // Automatically re-check storage permission & silently refresh media ONLY when returning from another app
    val lifecycleOwner = LocalLifecycleOwner.current
    var hadPausedOnce by remember { mutableStateOf(false) }
    DisposableEffect(lifecycleOwner, permissionGranted) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                hadPausedOnce = true
                PopupMenuController.dismissAll()
            } else if (event == Lifecycle.Event.ON_RESUME) {
                val nowGranted = hasFullStoragePermission(activity)
                if (nowGranted != permissionGranted) {
                    permissionGranted = nowGranted
                } else if (nowGranted && hadPausedOnce) {
                    // Refresh on returning from external apps (skip duplicate cold-start storm!)
                    scope.launch { reloadAll(includeDeepScan = false) }
                    resumeFollowUpJob?.cancel()
                    resumeFollowUpJob = scope.launch {
                        delay(1200L)
                        reloadAll(includeDeepScan = false)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Real-time MediaStore watcher: auto-loads newly added, moved, or deleted photos/videos with debounce
    DisposableEffect(permissionGranted) {
        if (!permissionGranted) {
            return@DisposableEffect onDispose {}
        }
        var debounceJob: Job? = null
        val contentObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                super.onChange(selfChange)
                debounceJob?.cancel()
                debounceJob = scope.launch {
                    delay(350L)
                    reloadAll()
                }
            }
        }
        val resolver = activity.contentResolver
        val imageUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val videoUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }
        val filesUri = MediaStore.Files.getContentUri("external")
        resolver.registerContentObserver(imageUri, true, contentObserver)
        resolver.registerContentObserver(videoUri, true, contentObserver)
        resolver.registerContentObserver(filesUri, true, contentObserver)
        onDispose {
            debounceJob?.cancel()
            resolver.unregisterContentObserver(contentObserver)
        }
    }

    LaunchedEffect(permissionGranted) {
        if (permissionGranted) reloadAll(includeDeepScan = true)
    }

    var albums by remember { mutableStateOf<List<AlbumFolder>>(emptyList()) }
    var smartCategories by remember { mutableStateOf<List<com.app.framr.data.SmartCategory>>(emptyList()) }
    LaunchedEffect(mediaItems, settings.favorites, settings.language) {
        if (mediaItems.isEmpty()) {
            albums = emptyList()
            smartCategories = emptyList()
        } else {
            val (computedAlbums, computedSmart) = withContext(Dispatchers.Default) {
                val grouped = MediaRepository.groupByFolder(mediaItems)
                val cats = MediaRepository.buildSmartCategories(mediaItems, settings.favorites).map { cat ->
                    val localizedName = when (cat.id) {
                        "photos" -> strings.catPhotos
                        "screenshots" -> strings.catScreenshots
                        "videos" -> strings.catVideos
                        "movies" -> strings.catMovies
                        "selfies" -> strings.catSelfies
                        "camera" -> strings.catCamera
                        "favorites" -> strings.catFavorites
                        "downloads" -> strings.catDownloads
                        else -> cat.name
                    }
                    cat.copy(name = localizedName)
                }
                grouped to cats
            }
            albums = computedAlbums
            smartCategories = computedSmart
        }
    }
    val pinnedAlbums = remember(albums, settings.pinnedAlbums) {
        albums.filter { it.name in settings.pinnedAlbums }
    }
    val activeSmartCategory = remember(smartCategories, activeSmartCategoryId, mediaItems, settings.favorites, settings.language) {
        activeSmartCategoryId?.let { id ->
            smartCategories.find { it.id == id } ?: if (id == "favorites") {
                com.app.framr.data.SmartCategory("favorites", strings.catFavorites, mediaItems.filter { it.path in settings.favorites })
            } else null
        }
    }
    val activeAlbum = remember(albums, activeAlbumName) {
        activeAlbumName?.let { name -> albums.find { it.name == name } }
    }
    val currentVisibleItems = activeSmartCategory?.items ?: activeAlbum?.items ?: mediaItems
    val selectedMediaItems = remember(currentVisibleItems, selectedPaths) {
        currentVisibleItems.filter { it.path in selectedPaths }
    }

    // Intercept system back gesture so nested screens & selection NEVER accidentally exit the app!
    BackHandler(
        enabled = pendingPeekTrashItem != null ||
            showResetSettingsConfirm ||
            showBatchTrashConfirm ||
            showBatchMoveDialog ||
            selectedPaths.isNotEmpty() ||
            forceSelectionMode ||
            activeSmartCategory != null ||
            activeAlbum != null ||
            showAppearance ||
            showHdManager ||
            showLanguage ||
            selectedTab != MainTab.LIBRARY
    ) {
        when {
            pendingPeekTrashItem != null -> pendingPeekTrashItem = null
            showSearch -> showSearch = false
            showSwipeCleaner -> showSwipeCleaner = false
            showResetSettingsConfirm -> showResetSettingsConfirm = false
            showBatchTrashConfirm -> showBatchTrashConfirm = false
            showBatchMoveDialog -> showBatchMoveDialog = false
            selectedPaths.isNotEmpty() || forceSelectionMode -> { selectedPaths = emptySet(); forceSelectionMode = false }
            activeSmartCategory != null -> activeSmartCategoryId = null
            activeAlbum != null -> activeAlbumName = null
            selectedTab != MainTab.LIBRARY -> {
                showAppearance = false
                showHdManager = false
                showLanguage = false
                selectedTab = MainTab.LIBRARY
            }
        }
    }

    fun shareMultiple(list: List<MediaItem>) {
        val existing = list.filter { File(it.path).exists() }
        if (existing.isEmpty()) return
        val uris = ArrayList<Uri>(
            existing.map { FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", File(it.path)) }
        )
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = existing.first().mimeType
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        AppLockManager.suppressNextRelock = true
        activity.startActivity(Intent.createChooser(intent, "${strings.share} ${strings.itemsCount(uris.size)}"))
    }

    var showShareSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var shareSheetInitialItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var shareSheetPool by remember { mutableStateOf<List<MediaItem>>(emptyList()) }

    val batchShareAction: () -> Unit = {
        if (selectedMediaItems.isNotEmpty()) {
            shareSheetInitialItems = selectedMediaItems
            shareSheetPool = mediaItems
            showShareSheet = true
        }
    }
    val batchToggleFavoriteAction: () -> Unit = {
        val batchPaths = selectedMediaItems.map { it.path }
        if (batchPaths.isNotEmpty()) {
            scope.launch {
                val added = prefs.toggleFavoritesBatch(batchPaths)
                Toast.makeText(
                    activity,
                    if (added) {
                        if (isId) "${batchPaths.size} item ditambahkan ke Favorit" else "${batchPaths.size} items added to Favorites"
                    } else {
                        if (isId) "${batchPaths.size} item dihapus dari Favorit" else "${batchPaths.size} items removed from Favorites"
                    },
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    val batchMoveFolderAction: () -> Unit = {
        if (selectedMediaItems.isNotEmpty()) showBatchMoveDialog = true
    }
    val batchHideToVaultAction: () -> Unit = {
        val batch = selectedMediaItems.toList()
        if (batch.isNotEmpty()) {
            scope.launch {
                var okCount = 0
                batch.forEach { if (VaultManager.hideItem(activity, it)) okCount++ }
                selectedPaths = emptySet()
                forceSelectionMode = false
                Toast.makeText(
                    activity,
                    if (isId) "$okCount item dipindah ke Brankas Privat" else "$okCount items hidden in Private Vault",
                    Toast.LENGTH_SHORT
                ).show()
                reloadAll()
            }
        }
    }
    val batchMoveToTrashAction: () -> Unit = {
        if (selectedMediaItems.isNotEmpty()) showBatchTrashConfirm = true
    }

    CompositionLocalProvider(
        LocalStrings provides strings,
        LocalLiquidBackdrop provides rootBackdrop
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(rootBackdrop)
                .then(
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                        Modifier.hazeSource(hazeState)
                    } else {
                        Modifier
                    }
                )
        ) {
            val activeSubRoute = when {
                showTrash -> "sub:trash"
                showVault -> "sub:vault"
                activeSmartCategory != null -> "sub:smart:${activeSmartCategory.id}"
                activeAlbum != null -> "sub:album:${activeAlbum.name}"
                selectedTab == MainTab.SETTINGS && showAppearance -> "sub:appearance"
                selectedTab == MainTab.SETTINGS && showHdManager -> "sub:hd_manager"
                selectedTab == MainTab.SETTINGS && showLanguage -> "sub:language"
                else -> null
            }

            // Snapshot last sub-page data so slide-out pop animation NEVER glitches or falls back to main tabs
            var lastSubRoute by remember { mutableStateOf<String?>(null) }
            var lastSmartCategory by remember { mutableStateOf<com.app.framr.data.SmartCategory?>(null) }
            var lastAlbum by remember { mutableStateOf<com.app.framr.data.AlbumFolder?>(null) }
            if (activeSubRoute != null) lastSubRoute = activeSubRoute
            if (activeSmartCategory != null) lastSmartCategory = activeSmartCategory
            if (activeAlbum != null) lastAlbum = activeAlbum

            // Auto-close any open pop-up menu whenever user switches tabs, sub-pages, viewer, or overlays
            LaunchedEffect(selectedTab, activeSubRoute, showSearch, viewerItems != null, showSwipeCleaner) {
                PopupMenuController.dismissAll()
            }

            var albumsTabMounted by remember { mutableStateOf(false) }
            var settingsTabMounted by remember { mutableStateOf(false) }
            LaunchedEffect(selectedTab) {
                if (selectedTab == MainTab.ALBUMS) albumsTabMounted = true
                if (selectedTab == MainTab.SETTINGS) settingsTabMounted = true
            }

            // iOS UINavigationController parallax push on the always-alive Warm 4-Tab Host
            val subParallaxProgress by animateFloatAsState(
                targetValue = if (activeSubRoute != null && !settings.reduceAnimation) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 320f),
                label = "iosSubParallax"
            )
            // Base Layer: ALWAYS ALIVE Warm 4-Tab Host (ZERO grid remount, ZERO GPU draw when covered by opaque sub-page!)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val fullyCovered = activeSubRoute != null && (settings.reduceAnimation || subParallaxProgress >= 0.995f)
                        if (!fullyCovered) drawContent()
                    }
                    .graphicsLayer {
                        if (subParallaxProgress > 0.001f) {
                            translationX = -size.width * 0.06f * subParallaxProgress
                            alpha = 1f - 0.14f * subParallaxProgress
                        }
                    }
            ) {
                        // Warm 4-Tab Host: LibraryGrid stays alive in memory — ZERO GPU draw on alpha=0 inactive tabs!
                        val libAlpha by animateFloatAsState(
                            targetValue = if (selectedTab == MainTab.LIBRARY) 1f else 0f,
                            animationSpec = spring(dampingRatio = 0.86f, stiffness = 300f),
                            label = "tabLibAlpha"
                        )
                        val albAlpha by animateFloatAsState(
                            targetValue = if (selectedTab == MainTab.ALBUMS) 1f else 0f,
                            animationSpec = spring(dampingRatio = 0.86f, stiffness = 300f),
                            label = "tabAlbAlpha"
                        )
                        val setAlpha by animateFloatAsState(
                            targetValue = if (selectedTab == MainTab.SETTINGS) 1f else 0f,
                            animationSpec = spring(dampingRatio = 0.86f, stiffness = 300f),
                            label = "tabSetAlpha"
                        )
                        Box(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(if (selectedTab == MainTab.LIBRARY) 1f else 0f)
                                    .drawWithContent {
                                        if (libAlpha > 0.005f) drawContent()
                                    }
                                    .graphicsLayer {
                                        alpha = libAlpha
                                        scaleX = 0.985f + 0.015f * libAlpha
                                        scaleY = 0.985f + 0.015f * libAlpha
                                    }
                            ) {
                                val pickerFilteredItems = remember(mediaItems, pickerRequest) {
                                    when {
                                        pickerRequest == null -> mediaItems
                                        pickerRequest.mimeType.startsWith("image/") || pickerRequest.mimeType.contains("dir/image") ->
                                            mediaItems.filter { !it.isVideo }
                                        pickerRequest.mimeType.startsWith("video/") || pickerRequest.mimeType.contains("dir/video") ->
                                            mediaItems.filter { it.isVideo }
                                        else -> mediaItems
                                    }
                                }
                                LibraryGrid(
                            title = "Framr",
                            subtitle = strings.photosAndVideosCount(pickerFilteredItems.size),
                            items = pickerFilteredItems,
                            columns = settings.gridColumns,
                            onColumnsChange = { newCols -> scope.launch { prefs.setGridColumns(newCols) } },
                            isMainLibrary = true,
                            profileName = settings.profileName,
                            profileAvatarPath = settings.profileAvatarPath,
                            profileAvatarVersion = settings.profileAvatarVersion,
                            onOpenProfile = { showProfileSheet = true },
                            isLoading = isLoading || !permissionGranted,
                            smartCategories = smartCategories,
                            onSmartCategoryClick = { cat ->
                                selectedPaths = emptySet()
                                forceSelectionMode = false
                                activeSmartCategoryId = cat.id
                            },
                            selectedPaths = selectedPaths,
                            favorites = settings.favorites,
                            forceSelectionMode = forceSelectionMode,
                            onStartSelectMode = { forceSelectionMode = true },
                            onOpenSettings = { showAppearance = false; showLanguage = false; showHdManager = false; selectedTab = MainTab.SETTINGS },
                            onOpenTrash = { showTrash = true },
                            pinnedAlbums = pinnedAlbums,
                            onPinnedAlbumClick = { album ->
                                selectedPaths = emptySet()
                                forceSelectionMode = false
                                activeAlbumName = album.name
                            },
                            onOpenFavorites = { selectedPaths = emptySet(); forceSelectionMode = false; activeSmartCategoryId = "favorites" },
                            onOpenSwipeCleaner = {
                                swipeInitialFilter = SwipeFilter.ALL
                                showSwipeCleaner = true
                            },
                            onToggleFavorite = { item -> scope.launch { prefs.toggleFavorite(item.path) } },
                            onMoveToTrash = { item -> pendingPeekTrashItem = item },
                            onMoveToFolder = { item ->
                                selectedPaths = setOf(item.path)
                                showBatchMoveDialog = true
                            },
                            onDragSelectPath = { path -> selectedPaths = selectedPaths + path },
                            onSelectionChange = { next -> selectedPaths = next },
                            onItemClick = { item ->
                                if (pickerRequest != null) {
                                    if (pickerRequest.allowMultiple) {
                                        selectedPaths = if (item.path in selectedPaths) selectedPaths - item.path else selectedPaths + item.path
                                    } else {
                                        onPickComplete(listOf(item))
                                    }
                                } else if (selectedPaths.isNotEmpty() || forceSelectionMode) {
                                    selectedPaths = if (item.path in selectedPaths) {
                                        selectedPaths - item.path
                                    } else {
                                        selectedPaths + item.path
                                    }
                                } else {
                                    viewerItems = mediaItems
                                    viewerInitialIndex = mediaItems.indexOfFirst { it.path == item.path }.coerceAtLeast(0)
                                }
                            },
                            onItemLongClick = { item ->
                                selectedPaths = selectedPaths + item.path
                            },
                            onToggleSelectAll = {
                                selectedPaths = if (mediaItems.isNotEmpty() && mediaItems.all { it.path in selectedPaths }) {
                                    emptySet()
                                } else {
                                    mediaItems.map { it.path }.toSet()
                                }
                            },
                            onClearSelection = { selectedPaths = emptySet(); forceSelectionMode = false },
                            onBatchShare = batchShareAction,
                            onBatchToggleFavorite = batchToggleFavoriteAction,
                            onBatchMoveFolder = batchMoveFolderAction,
                            onBatchHideToVault = batchHideToVaultAction,
                            onBatchMoveToTrash = batchMoveToTrashAction,
                            onDockCollapseChange = { collapsed -> isDockCollapsed = collapsed },
                            onPullToUnlockVault = {
                                if (settings.appLockType == AppLockType.CUSTOM_PIN && settings.appLockPinHash.isNotBlank()) {
                                    showVaultPinOverlay = true
                                } else {
                                    activity.authenticateVault { showVault = true }
                                }
                            },
                            hazeState = hazeState,
                            scrollDateMode = settings.scrollDateMode,
                            liquidGlassEnabled = settings.liquidGlassEnabled,
                            reduceDynamicBlur = settings.reduceDynamicBlur
                        )

                            }
                            if (albumsTabMounted || selectedTab == MainTab.ALBUMS) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .zIndex(if (selectedTab == MainTab.ALBUMS) 1f else 0f)
                                        .drawWithContent {
                                            if (albAlpha > 0.005f) drawContent()
                                        }
                                        .graphicsLayer {
                                            alpha = albAlpha
                                            scaleX = 0.985f + 0.015f * albAlpha
                                            scaleY = 0.985f + 0.015f * albAlpha
                                        }
                                ) {
                                    AlbumsScreen(
                            albums = albums,
                            smartCategories = smartCategories,
                            pinnedAlbums = settings.pinnedAlbums,
                            profileName = settings.profileName,
                            profileAvatarPath = settings.profileAvatarPath,
                            profileAvatarVersion = settings.profileAvatarVersion,
                            onOpenProfile = { showProfileSheet = true },
                            onAlbumClick = { album ->
                                selectedPaths = emptySet()
                                forceSelectionMode = false
                                activeAlbumName = album.name
                            },
                            onSmartCategoryClick = { cat ->
                                selectedPaths = emptySet()
                                forceSelectionMode = false
                                activeSmartCategoryId = cat.id
                            },
                            onTogglePinAlbum = { album ->
                                scope.launch {
                                    val pinned = prefs.togglePinnedAlbum(album.name)
                                    Toast.makeText(
                                        activity,
                                        if (pinned) "${album.name} disematkan ke Galeri" else "${album.name} dilepas dari pin",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )

                                }
                            }
                            if (settingsTabMounted || selectedTab == MainTab.SETTINGS) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .zIndex(if (selectedTab == MainTab.SETTINGS) 1f else 0f)
                                        .drawWithContent {
                                            if (setAlpha > 0.005f) drawContent()
                                        }
                                        .graphicsLayer {
                                            alpha = setAlpha
                                            scaleX = 0.985f + 0.015f * setAlpha
                                            scaleY = 0.985f + 0.015f * setAlpha
                                        }
                                ) {
                                    SettingsScreen(
                            settings = settings,
                            trashCount = trashItems.size,
                            onLanguageChange = { lang ->
                                scope.launch { prefs.setLanguage(lang) }
                            },
                            onGridColumnsChange = { cols ->
                                scope.launch { prefs.setGridColumns(cols) }
                            },
                            onScrollDateModeChange = { mode ->
                                scope.launch { prefs.setScrollDateMode(mode) }
                            },
                            onVideoSeekSecondsChange = { sec ->
                                scope.launch { prefs.setVideoSeekSeconds(sec) }
                            },
                            onOpenAppearance = { showAppearance = true },
                            onOpenLanguage = { showLanguage = true },
                            onOpenHdManager = { showHdManager = true },
                            onHighRefreshRateChange = { enabled -> scope.launch { prefs.setHighRefreshRate(enabled) } },
                            onOpenTrash = { showTrash = true },
                            onOpenAppLock = { showAppLockSheet = true },
                            onResetDefaults = { showResetSettingsConfirm = true }
                        )
                                }
                            }
                        }
            }

            // Overlay Layer: Sub-Pages (Favorit, Album, Sampah, Brankas, Tampilan, Bahasa) slide cleanly over live 3-Tab Host
            AnimatedVisibility(
                visible = activeSubRoute != null,
                enter = if (settings.reduceAnimation) {
                    fadeIn(tween(120, easing = FastOutSlowInEasing))
                } else {
                    slideInHorizontally(
                        animationSpec = spring(dampingRatio = 0.86f, stiffness = 320f),
                        initialOffsetX = { it }
                    ) + fadeIn(tween(190, easing = FastOutSlowInEasing))
                },
                exit = if (settings.reduceAnimation) {
                    fadeOut(tween(140, easing = FastOutSlowInEasing))
                } else {
                    slideOutHorizontally(
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 340f),
                        targetOffsetX = { it }
                    ) + fadeOut(tween(180, easing = FastOutSlowInEasing))
                },
                modifier = Modifier.fillMaxSize()
            ) {
                val route = activeSubRoute ?: lastSubRoute.orEmpty()
                val renderedSmart = activeSmartCategory ?: lastSmartCategory
                val renderedAlbum = activeAlbum ?: lastAlbum
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    when {
                        route == "sub:trash" -> TrashScreen(
                            items = trashItems,
                            liquidGlassEnabled = settings.liquidGlassEnabled,
                            reduceDynamicBlur = settings.reduceDynamicBlur,
                            onBack = { showTrash = false },
                            onItemClick = { tapped ->
                                val previewList = trashItems.mapIndexed { idx, t ->
                                    val f = java.io.File(t.trashPath)
                                    MediaItem(
                                        id = -100000L - idx,
                                        uri = android.net.Uri.fromFile(f),
                                        path = t.trashPath,
                                        displayName = t.displayName,
                                        bucketName = strings.trash,
                                        mimeType = if (t.isVideo) "video/*" else "image/*",
                                        isVideo = t.isVideo,
                                        durationMs = 0L,
                                        sizeBytes = f.length(),
                                        width = 0,
                                        height = 0,
                                        dateModifiedSec = t.deletedAtMillis / 1000L
                                    )
                                }
                                viewerItems = previewList
                                viewerInitialIndex = trashItems.indexOfFirst { it.trashPath == tapped.trashPath }.coerceAtLeast(0)
                            },
                            onRestoreSelected = { list ->
                                scope.launch {
                                    list.forEach { TrashManager.restore(activity, it) }
                                    Toast.makeText(activity, "${list.size} item dipulihkan", Toast.LENGTH_SHORT).show()
                                    reloadAll()
                                }
                            },
                            onDeleteSelected = { list ->
                                scope.launch {
                                    list.forEach { TrashManager.deletePermanently(activity, it) }
                                    Toast.makeText(activity, "${list.size} item dihapus permanen", Toast.LENGTH_SHORT).show()
                                    reloadAll()
                                }
                            },
                            onEmptyAll = {
                                scope.launch {
                                    TrashManager.emptyTrash(activity)
                                    Toast.makeText(activity, "Trash dikosongkan", Toast.LENGTH_SHORT).show()
                                    reloadAll()
                                }
                            }
                        )

                        route == "sub:vault" -> VaultScreen(
                            items = vaultItems,
                            liquidGlassEnabled = settings.liquidGlassEnabled,
                            reduceDynamicBlur = settings.reduceDynamicBlur,
                            onBack = { showVault = false },
                            onOpenItem = { idx ->
                                if (vaultItems.isNotEmpty()) {
                                    viewerIsVault = true
                                    viewerItems = vaultItems.map { VaultManager.toMediaItem(it) }
                                    viewerInitialIndex = idx.coerceIn(0, vaultItems.lastIndex)
                                }
                            },
                            onUnhideSelected = { list ->
                                scope.launch {
                                    list.forEach { VaultManager.unhideItem(activity, it) }
                                    Toast.makeText(activity, "${list.size} item ditampilkan kembali", Toast.LENGTH_SHORT).show()
                                    reloadAll()
                                }
                            }
                        )

                        route.startsWith("sub:smart:") && renderedSmart != null -> {
                            LibraryGrid(
                                title = renderedSmart.name,
                                subtitle = strings.itemsCount(renderedSmart.count),
                                items = renderedSmart.items,
                                columns = settings.gridColumns,
                                onColumnsChange = { newCols -> scope.launch { prefs.setGridColumns(newCols) } },
                                isMainLibrary = false,
                                selectedPaths = selectedPaths,
                                favorites = settings.favorites,
                                forceSelectionMode = forceSelectionMode,
                                onSelectionChange = { next -> selectedPaths = next },
                                onItemClick = { item ->
                                    if (pickerRequest != null) {
                                        if (pickerRequest.allowMultiple) {
                                            selectedPaths = if (item.path in selectedPaths) selectedPaths - item.path else selectedPaths + item.path
                                        } else {
                                            onPickComplete(listOf(item))
                                        }
                                    } else if (selectedPaths.isNotEmpty() || forceSelectionMode) {
                                        selectedPaths = if (item.path in selectedPaths) selectedPaths - item.path else selectedPaths + item.path
                                    } else {
                                        viewerItems = renderedSmart.items
                                        viewerInitialIndex = renderedSmart.items.indexOfFirst { it.path == item.path }.coerceAtLeast(0)
                                    }
                                },
                                onItemLongClick = { item -> selectedPaths = selectedPaths + item.path },
                                onToggleSelectAll = {
                                    selectedPaths = if (renderedSmart.items.isNotEmpty() && renderedSmart.items.all { it.path in selectedPaths }) emptySet() else renderedSmart.items.map { it.path }.toSet()
                                },
                                onClearSelection = { selectedPaths = emptySet(); forceSelectionMode = false },
                                onBatchShare = batchShareAction,
                                onBatchToggleFavorite = batchToggleFavoriteAction,
                                onBatchMoveFolder = batchMoveFolderAction,
                                onBatchHideToVault = batchHideToVaultAction,
                                onBatchMoveToTrash = batchMoveToTrashAction,
                                onBack = {
                                    selectedPaths = emptySet()
                                    forceSelectionMode = false
                                    activeSmartCategoryId = null
                                },
                                hazeState = hazeState,
                                scrollDateMode = settings.scrollDateMode,
                                liquidGlassEnabled = settings.liquidGlassEnabled,
                                reduceDynamicBlur = settings.reduceDynamicBlur
                            )
                        }

                        route.startsWith("sub:album:") && renderedAlbum != null -> {
                            LibraryGrid(
                                title = renderedAlbum.name,
                                subtitle = strings.itemsCount(renderedAlbum.count),
                                items = renderedAlbum.items,
                                columns = settings.gridColumns,
                                onColumnsChange = { newCols -> scope.launch { prefs.setGridColumns(newCols) } },
                                isMainLibrary = false,
                                isLoading = false,
                                selectedPaths = selectedPaths,
                                favorites = settings.favorites,
                                forceSelectionMode = forceSelectionMode,
                                onSelectionChange = { next -> selectedPaths = next },
                                onItemClick = { item ->
                                    if (pickerRequest != null) {
                                        if (pickerRequest.allowMultiple) {
                                            selectedPaths = if (item.path in selectedPaths) selectedPaths - item.path else selectedPaths + item.path
                                        } else {
                                            onPickComplete(listOf(item))
                                        }
                                    } else if (selectedPaths.isNotEmpty() || forceSelectionMode) {
                                        selectedPaths = if (item.path in selectedPaths) {
                                            selectedPaths - item.path
                                        } else {
                                            selectedPaths + item.path
                                        }
                                    } else {
                                        viewerItems = renderedAlbum.items
                                        viewerInitialIndex = renderedAlbum.items.indexOfFirst { it.path == item.path }.coerceAtLeast(0)
                                    }
                                },
                                onItemLongClick = { item ->
                                    selectedPaths = selectedPaths + item.path
                                },
                                onToggleSelectAll = {
                                    selectedPaths = if (renderedAlbum.items.isNotEmpty() && renderedAlbum.items.all { it.path in selectedPaths }) {
                                        emptySet()
                                    } else {
                                        renderedAlbum.items.map { it.path }.toSet()
                                    }
                                },
                                onClearSelection = { selectedPaths = emptySet(); forceSelectionMode = false },
                                onBatchShare = batchShareAction,
                                onBatchToggleFavorite = batchToggleFavoriteAction,
                                onBatchMoveFolder = batchMoveFolderAction,
                                onBatchHideToVault = batchHideToVaultAction,
                                onBatchMoveToTrash = batchMoveToTrashAction,
                                onBack = {
                                    selectedPaths = emptySet()
                                    forceSelectionMode = false
                                    activeAlbumName = null
                                    activeSmartCategoryId = null
                                },
                                hazeState = hazeState,
                                scrollDateMode = settings.scrollDateMode,
                                liquidGlassEnabled = settings.liquidGlassEnabled,
                                reduceDynamicBlur = settings.reduceDynamicBlur
                            )
                        }

                        route == "sub:hd_manager" -> HdManagerScreen(
                            hazeState = hazeState,
                            liquidGlassEnabled = settings.liquidGlassEnabled,
                            reduceDynamicBlur = settings.reduceDynamicBlur,
                            allMediaItems = mediaItems,
                            onOpenItem = { item ->
                                viewerItems = listOf(item)
                                viewerInitialIndex = 0
                            },
                            onMediaChanged = { scope.launch { reloadAll(includeDeepScan = false) } },
                            onBack = { showHdManager = false }
                        )

                        route == "sub:appearance" -> AppearanceScreen(
                            settings = settings,
                            hazeState = hazeState,
                            onBack = { showAppearance = false },
                            onThemeChange = { scope.launch { prefs.setThemeMode(it) } },
                            onDarknessPreview = onDarknessPreview,
                            onDarknessCommit = { lvl ->
                                onDarknessPreview(lvl)
                                scope.launch { prefs.setDarknessLevel(lvl) }
                            },
                            onLiquidGlassChange = { scope.launch { prefs.setLiquidGlassEnabled(it) } },
                            onReduceBlurChange = { scope.launch { prefs.setReduceDynamicBlur(it) } },
                            onReduceAnimationChange = { scope.launch { prefs.setReduceAnimation(it) } },
                            onIconChange = { variant ->
                                scope.launch {
                                    prefs.setIconVariant(variant)
                                    AppIconSwitcher.apply(activity, variant)
                                    Toast.makeText(
                                        activity,
                                        "Ikon diganti ke ${variant.label}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )

                        route == "sub:language" -> LanguageScreen(
                            settings = settings,
                            hazeState = hazeState,
                            onBack = { showLanguage = false },
                            onLanguageChange = { lang ->
                                scope.launch { prefs.setLanguage(lang) }
                            }
                        )
                    }
                }
            }
        }

        // Bottom Floating Bar: Hidden in selection mode (all selection actions live in top-right '...' menu)
        val showBottomDock = !showTrash && !showVault && !showHdManager && !showSwipeCleaner && !showSearch && !showShareSheet && !showProfileSheet && viewerItems == null && editingItem == null && selectedPaths.isEmpty() && !forceSelectionMode

        AnimatedVisibility(
            visible = showBottomDock,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 280f)
            ) + scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 280f)
            ) + fadeIn(tween(200, easing = FastOutSlowInEasing)),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = spring(dampingRatio = 0.84f, stiffness = 320f)
            ) + scaleOut(
                targetScale = 0.94f,
                animationSpec = tween(160, easing = FastOutSlowInEasing)
            ) + fadeOut(tween(160, easing = FastOutSlowInEasing)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            FloatingGlassDock(
                selectedTab = selectedTab,
                backdrop = rootBackdrop,
                hazeState = hazeState,
                liquidGlassEnabled = settings.liquidGlassEnabled,
                reduceDynamicBlur = settings.reduceDynamicBlur,
                reduceAnimation = settings.reduceAnimation,
                isCollapsed = isDockCollapsed && selectedTab == MainTab.LIBRARY,
                onExpandDock = { isDockCollapsed = false },
                onSearchClick = {
                    isDockCollapsed = false
                    showSearch = true
                },
                onSelect = { tab ->
                    isDockCollapsed = false
                    activeAlbumName = null
                    activeSmartCategoryId = null
                    showAppearance = false
                    showLanguage = false
                    showHdManager = false
                    selectedPaths = emptySet()
                    forceSelectionMode = false
                    selectedTab = tab
                }
            )
        }

        // Fullscreen iOS 26 Liquid Glass Smart Search Overlay
        SearchOverlay(
            visible = showSearch,
            allItems = mediaItems,
            favorites = settings.favorites,
            hazeState = hazeState,
            liquidGlassEnabled = settings.liquidGlassEnabled,
            reduceDynamicBlur = settings.reduceDynamicBlur,
            onSelectItem = { item, list ->
                if (pickerRequest != null) {
                    showSearch = false
                    onPickComplete(listOf(item))
                } else {
                    viewerItems = list
                    viewerInitialIndex = list.indexOfFirst { it.path == item.path }.coerceAtLeast(0)
                }
            },
            onClose = { showSearch = false }
        )

        // Fullscreen iOS 26 Liquid Glass Swipe Cleaner (with Smart Screenshot & Large Video filters)
        AnimatedVisibility(
            visible = showSwipeCleaner,
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.94f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f)
            ),
            exit = fadeOut(tween(140)) + scaleOut(
                targetScale = 0.96f,
                animationSpec = tween(140)
            )
        ) {
            SwipeCleanerScreen(
                allItems = mediaItems,
                initialFilter = swipeInitialFilter,
                hazeState = hazeState,
                liquidGlassEnabled = settings.liquidGlassEnabled,
                reduceDynamicBlur = settings.reduceDynamicBlur,
                onClose = { showSwipeCleaner = false },
                onMoveToTrash = { item ->
                    scope.launch {
                        TrashManager.moveToTrash(activity, item)
                        reloadAll()
                    }
                },
                onAddFavorite = { item ->
                    scope.launch {
                        if (item.path !in settings.favorites) {
                            prefs.toggleFavorite(item.path)
                        }
                    }
                }
            )
        }

        // Peek Overlay Trash Confirmation (Liquid Glass)
        val peekTrash = pendingPeekTrashItem
        LiquidGlassConfirmOverlay(
            visible = peekTrash != null,
            title = strings.trashConfirmTitle,
            message = strings.trashConfirmMessage,
            confirmLabel = strings.moveToTrash,
            cancelLabel = strings.cancel,
            isDestructive = true,
            hazeState = hazeState,
            liquidGlassEnabled = settings.liquidGlassEnabled,
            reduceDynamicBlur = settings.reduceDynamicBlur,
            onDismiss = { pendingPeekTrashItem = null },
            onConfirm = {
                if (peekTrash != null) {
                    scope.launch {
                        val ok = TrashManager.moveToTrash(activity, peekTrash)
                        Toast.makeText(
                            activity,
                            if (ok) "Dipindah ke Trash (15 hari)" else "Gagal memindah ke trash",
                            Toast.LENGTH_SHORT
                        ).show()
                        reloadAll()
                    }
                }
            }
        )

        // Reset Settings Confirmation Liquid Glass Overlay
        LiquidGlassConfirmOverlay(
            visible = showResetSettingsConfirm,
            title = strings.resetConfirmTitle,
            message = strings.resetConfirmMessage,
            confirmLabel = strings.resetAction,
            cancelLabel = strings.cancel,
            isDestructive = true,
            hazeState = hazeState,
            liquidGlassEnabled = settings.liquidGlassEnabled,
            reduceDynamicBlur = settings.reduceDynamicBlur,
            onDismiss = { showResetSettingsConfirm = false },
            onConfirm = {
                scope.launch {
                    prefs.resetToDefaults()
                    AppIconSwitcher.apply(activity, AppIconVariant.LIGHT)
                    Toast.makeText(activity, "Pengaturan dikembalikan ke default", Toast.LENGTH_SHORT).show()
                }
            }
        )

        // Batch Trash Confirmation Liquid Glass Overlay
        LiquidGlassConfirmOverlay(
            visible = showBatchTrashConfirm,
            title = strings.batchTrashConfirmTitle(selectedMediaItems.size),
            message = strings.trashConfirmMessage,
            confirmLabel = strings.moveToTrash,
            cancelLabel = strings.cancel,
            isDestructive = true,
            hazeState = hazeState,
            liquidGlassEnabled = settings.liquidGlassEnabled,
            reduceDynamicBlur = settings.reduceDynamicBlur,
            onDismiss = { showBatchTrashConfirm = false },
            onConfirm = {
                val batch = selectedMediaItems.toList()
                scope.launch {
                    var okCount = 0
                    batch.forEach { if (TrashManager.moveToTrash(activity, it)) okCount++ }
                    selectedPaths = emptySet()
                    forceSelectionMode = false
                    Toast.makeText(activity, "$okCount item dipindah ke Trash (15 hari)", Toast.LENGTH_SHORT).show()
                    reloadAll()
                }
            }
        )

        // Batch Move-to-Folder Liquid Glass Overlay
        val commonMoveParent = remember(selectedMediaItems) {
            val parents = selectedMediaItems.mapNotNull { File(it.path).parentFile?.absolutePath }.distinct()
            if (parents.size == 1) parents.first() else null
        }
        LiquidGlassMoveFolderOverlay(
            visible = showBatchMoveDialog,
            title = "${strings.moveToFolder} (${selectedMediaItems.size})",
            currentParentPath = commonMoveParent,
            albums = albums,
            hazeState = hazeState,
            liquidGlassEnabled = settings.liquidGlassEnabled,
            reduceDynamicBlur = settings.reduceDynamicBlur,
            onDismiss = { showBatchMoveDialog = false },
            onSelectFolder = { targetDir ->
                val batch = selectedMediaItems.toList()
                scope.launch {
                    var okCount = 0
                    batch.forEach { if (MediaRepository.moveMediaToFolder(activity, it, targetDir)) okCount++ }
                    selectedPaths = emptySet()
                    forceSelectionMode = false
                    Toast.makeText(activity, "$okCount item dipindah ke ${targetDir.name}", Toast.LENGTH_SHORT).show()
                    reloadAll()
                }
            }
        )

        // Liquid Glass Storage Permission Popup floating directly over the main Gallery!
        LiquidGlassModalOverlay(
            visible = !permissionGranted,
            hazeState = hazeState,
            liquidGlassEnabled = settings.liquidGlassEnabled,
            reduceDynamicBlur = settings.reduceDynamicBlur,
            onDismiss = { activity.finish() }
        ) {
            val isDarkModal = MaterialTheme.colorScheme.background.luminance() < 0.5f
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isId) "Akses Penyimpanan" else "Storage Access",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isDarkModal) Color.White.copy(alpha = 0.08f)
                            else Color.Black.copy(alpha = 0.05f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = IosIcons.Photos,
                        contentDescription = null,
                        tint = Color(0xFF0A84FF),
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = if (isId) "Izinkan Framr mengakses foto & video di perangkat agar semua album, Sampah (15 hari), dan Brankas Privat dapat berfungsi." else "Allow Framr to access photos and videos on your device so all albums, Trash (15 days), and Private Vault work properly.",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
                )
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(Color(0xFF0A84FF))
                        .bouncyClickable(pressedScale = 0.96f) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                                    data = Uri.parse("package:${activity.packageName}")
                                }
                                activity.startActivity(intent)
                            } else {
                                legacyPermLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_EXTERNAL_STORAGE,
                                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                                    )
                                )
                            }
                        }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isId) "Izinkan Akses" else "Allow Access",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .bouncyClickable(pressedScale = 0.96f) {
                            permissionGranted = hasFullStoragePermission(activity)
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isId) "Saya Sudah Mengizinkan" else "I Already Allowed",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        fun removeFromViewerInPlace(removedPaths: Set<String>) {
            val currentList = viewerItems ?: return
            val remaining = currentList.filterNot { it.path in removedPaths }
            if (remaining.isEmpty()) {
                viewerItems = null
                viewerIsVault = false
                if (launchedFromExternal) {
                    launchedFromExternal = false
                    activity.finish()
                }
            } else {
                viewerItems = remaining
            }
        }

        // Fullscreen Viewer with HorizontalPager swipe left/right!
        viewerItems?.let { list ->
            ViewerScreen(
                items = list,
                initialIndex = viewerInitialIndex,
                favorites = settings.favorites,
                liquidGlassEnabled = settings.liquidGlassEnabled,
                reduceDynamicBlur = settings.reduceDynamicBlur,
                videoSeekSeconds = settings.videoSeekSeconds,
                isPausedByOverlay = editingItem != null || showShareSheet,
                albums = albums,
                onClose = {
                    viewerItems = null
                    viewerIsVault = false
                    if (launchedFromExternal) {
                        launchedFromExternal = false
                        activity.finish()
                    }
                },
                onToggleFavorite = { item -> scope.launch { prefs.toggleFavorite(item.path) } },
                onMoveToFolder = { item, targetDir ->
                    scope.launch {
                        val ok = MediaRepository.moveMediaToFolder(activity, item, targetDir)
                        Toast.makeText(
                            activity,
                            if (ok) "Dipindah ke folder ${targetDir.name}" else "Gagal memindah file",
                            Toast.LENGTH_SHORT
                        ).show()
                        if (ok) {
                            removeFromViewerInPlace(setOf(item.path))
                            reloadAll(includeDeepScan = false)
                        }
                    }
                },
                onMoveToTrash = { item ->
                    scope.launch {
                        if (viewerIsVault) {
                            val vItem = vaultItems.find { it.vaultPath == item.path }
                            val ok = if (vItem != null) VaultManager.deleteItem(activity, vItem) else false
                            Toast.makeText(
                                activity,
                                if (ok) "Dihapus permanen dari Brankas" else "Gagal menghapus file",
                                Toast.LENGTH_SHORT
                            ).show()
                            if (ok) {
                                removeFromViewerInPlace(setOf(item.path))
                                reloadAll(includeDeepScan = false)
                            }
                        } else {
                            val ok = TrashManager.moveToTrash(activity, item)
                            Toast.makeText(
                                activity,
                                if (ok) "Dipindah ke Trash (15 hari)" else "Gagal memindah ke trash",
                                Toast.LENGTH_SHORT
                            ).show()
                            if (ok) {
                                removeFromViewerInPlace(setOf(item.path))
                                reloadAll(includeDeepScan = false)
                            }
                        }
                    }
                },
                onHideToVault = { item ->
                    scope.launch {
                        val ok = VaultManager.hideItem(activity, item)
                        Toast.makeText(
                            activity,
                            if (ok) "Dipindah ke Brankas Privat" else "Gagal menyembunyikan",
                            Toast.LENGTH_SHORT
                        ).show()
                        if (ok) {
                            removeFromViewerInPlace(setOf(item.path))
                            reloadAll(includeDeepScan = false)
                        }
                    }
                },
                isVaultMode = viewerIsVault,
                onUnhideFromVault = { item ->
                    scope.launch {
                        val vItem = vaultItems.find { it.vaultPath == item.path }
                        val ok = if (vItem != null) VaultManager.unhideItem(activity, vItem) else false
                        Toast.makeText(
                            activity,
                            if (ok) "Ditampilkan kembali ke galeri" else "Gagal mengeluarkan dari Brankas",
                            Toast.LENGTH_SHORT
                        ).show()
                        if (ok) {
                            removeFromViewerInPlace(setOf(item.path))
                            reloadAll(includeDeepScan = false)
                        }
                    }
                },
                onEditItem = { item -> editingItem = item },
                onMediaCreated = { scope.launch { reloadAll() } },
                onCustomShare = { media ->
                    shareSheetInitialItems = listOf(media)
                    shareSheetPool = list
                    showShareSheet = true
                }
            )
        }

        // Built-in iPhone-style Photo Editor & Lossless Video Trimmer overlay
        editingItem?.let { target ->
            if (target.isVideo) {
                VideoEditorScreen(
                    item = target,
                    liquidGlassEnabled = settings.liquidGlassEnabled,
                    reduceDynamicBlur = settings.reduceDynamicBlur,
                    onClose = { editingItem = null },
                    onSaved = {
                        editingItem = null
                        viewerItems = null
                        scope.launch { reloadAll() }
                    }
                )
            } else {
                PhotoEditorScreen(
                    item = target,
                    liquidGlassEnabled = settings.liquidGlassEnabled,
                    reduceDynamicBlur = settings.reduceDynamicBlur,
                    onClose = { editingItem = null },
                    onSaved = {
                        editingItem = null
                        viewerItems = null
                        scope.launch { reloadAll() }
                    }
                )
            }
        }

        // Floating Liquid Glass Picker Banner when opened via ACTION_PICK / ACTION_GET_CONTENT
        if (pickerRequest != null) {
            val isDarkPicker = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val pickerLabel = when {
                pickerRequest.allowMultiple && selectedPaths.isNotEmpty() ->
                    if (isId) "${selectedPaths.size} Dipilih" else "${selectedPaths.size} Selected"
                pickerRequest.mimeType.startsWith("image/") || pickerRequest.mimeType.contains("dir/image") ->
                    if (isId) "Pilih Foto" else "Choose Photo"
                pickerRequest.mimeType.startsWith("video/") || pickerRequest.mimeType.contains("dir/video") ->
                    if (isId) "Pilih Video" else "Choose Video"
                else -> if (isId) "Pilih Media" else "Choose Media"
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                    .zIndex(210f)
                    .liquidGlass(
                        hazeState = hazeState,
                        shape = CircleShape,
                        liquidGlassEnabled = settings.liquidGlassEnabled,
                        reduceDynamicBlur = settings.reduceDynamicBlur,
                        elevatedPopover = !isDarkPicker
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = pickerLabel,
                    color = if (isDarkPicker) Color.White else Color(0xFF111113),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (pickerRequest.allowMultiple && selectedPaths.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF0A84FF))
                            .clickable {
                                val picked = mediaItems.filter { it.path in selectedPaths }
                                if (picked.isNotEmpty()) onPickComplete(picked)
                            }
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isId) "Pilih" else "Done",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(
                            if (isDarkPicker) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
                        )
                        .clickable { onPickCancel() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = IosIcons.Close,
                        contentDescription = if (isId) "Batal" else "Cancel",
                        tint = if (isDarkPicker) Color.White else Color(0xFF111113),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        // Authentic Apple Photos iOS 26/27 Floating Liquid Glass Share Sheet
        IosShareSheetOverlay(
            visible = showShareSheet,
            initialItems = shareSheetInitialItems,
            carouselPool = shareSheetPool,
            liquidGlassEnabled = settings.liquidGlassEnabled,
            reduceDynamicBlur = settings.reduceDynamicBlur,
            onSystemShare = { itemsToShare ->
                showShareSheet = false
                if (itemsToShare.isNotEmpty()) {
                    shareMultiple(itemsToShare)
                }
            },
            onQuickFavorite = { itemsToFav ->
                val paths = itemsToFav.map { it.path }
                if (paths.isNotEmpty()) {
                    scope.launch {
                        val added = prefs.toggleFavoritesBatch(paths)
                        Toast.makeText(
                            activity,
                            if (added) {
                                if (isId) "${paths.size} item ditambahkan ke Favorit" else "${paths.size} items added to Favorites"
                            } else {
                                if (isId) "${paths.size} item dihapus dari Favorit" else "${paths.size} items removed from Favorites"
                            },
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            },
            onQuickMoveAlbum = { itemsToMove ->
                if (itemsToMove.isNotEmpty()) {
                    showShareSheet = false
                    selectedPaths = itemsToMove.map { it.path }.toSet()
                    showBatchMoveDialog = true
                }
            },
            onQuickHideVault = { itemsToHide ->
                if (itemsToHide.isNotEmpty()) {
                    showShareSheet = false
                    scope.launch {
                        var okCount = 0
                        itemsToHide.forEach { if (VaultManager.hideItem(activity, it)) okCount++ }
                        selectedPaths = emptySet()
                        forceSelectionMode = false
                        removeFromViewerInPlace(itemsToHide.map { it.path }.toSet())
                        Toast.makeText(
                            activity,
                            if (isId) "$okCount item dipindah ke Brankas Privat" else "$okCount items hidden in Private Vault",
                            Toast.LENGTH_SHORT
                        ).show()
                        reloadAll()
                    }
                }
            },
            onDismiss = { showShareSheet = false }
        )

        IosProfileSheetOverlay(
            visible = showProfileSheet,
            settings = settings,
            mediaItems = mediaItems,
            trashCount = trashItems.size,
            onSaveProfileName = { newName ->
                scope.launch { prefs.setProfileName(newName) }
            },
            onSaveProfileAvatar = { path, version ->
                scope.launch { prefs.setProfileAvatar(path, version) }
            },
            onClearProfileAvatar = {
                scope.launch { prefs.setProfileAvatar("", 0L) }
            },
            onToggleLiquidGlass = { enabled ->
                scope.launch { prefs.setLiquidGlassEnabled(enabled) }
            },
            onToggleReduceAnimation = { enabled ->
                scope.launch { prefs.setReduceAnimation(enabled) }
            },
            onGridColumnsChange = { newCols ->
                scope.launch { prefs.setGridColumns(newCols) }
            },
            onOpenSettings = {
                showAppearance = false
                showLanguage = false
                showHdManager = false
                selectedTab = MainTab.SETTINGS
            },
            onOpenVault = {
                if (settings.appLockType == AppLockType.CUSTOM_PIN && settings.appLockPinHash.isNotBlank()) {
                    showVaultPinOverlay = true
                } else {
                    activity.authenticateVault { showVault = true }
                }
            },
            onOpenTrash = { showTrash = true },
            onDismiss = { showProfileSheet = false }
        )

        // App Lock Settings Liquid Glass Modal
        LiquidGlassModalOverlay(
            visible = showAppLockSheet,
            hazeState = hazeState,
            liquidGlassEnabled = settings.liquidGlassEnabled,
            reduceDynamicBlur = settings.reduceDynamicBlur,
            onDismiss = { showAppLockSheet = false }
        ) {
            val isDarkModal = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val onBgModal = MaterialTheme.colorScheme.onBackground
            val mutedModal = MaterialTheme.colorScheme.onSurfaceVariant
            val accent = Color(0xFF0A84FF)

            Text(
                text = if (isId) "Kunci Aplikasi" else "App Lock",
                color = onBgModal,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (isId) "Lindungi Framr dan Brankas dengan kunci layar HP atau PIN 4 digit" else "Protect Framr & Vault with Device Lock or a 4-digit PIN",
                color = mutedModal,
                fontSize = 12.5.sp
            )
            Spacer(Modifier.height(14.dp))

            AppLockOptionRow(
                isDarkModal = isDarkModal,
                onBgModal = onBgModal,
                mutedModal = mutedModal,
                accent = accent,
                icon = IosIcons.LockOpen,
                title = if (isId) "Nonaktif" else "Off",
                subtitle = if (isId) "Buka Framr langsung tanpa kunci" else "Open Framr without lock",
                selected = settings.appLockType == AppLockType.NONE,
                onClick = {
                    scope.launch { prefs.setAppLockType(AppLockType.NONE) }
                    showAppLockSheet = false
                }
            )
            Spacer(Modifier.height(8.dp))
            AppLockOptionRow(
                isDarkModal = isDarkModal,
                onBgModal = onBgModal,
                mutedModal = mutedModal,
                accent = accent,
                icon = IosIcons.TouchId,
                title = if (isId) "Kunci Layar HP" else "Device Screen Lock",
                subtitle = if (isId) "Face ID / sidik jari + cadangan PIN/pola HP" else "Face ID / fingerprint + device PIN/pattern fallback",
                selected = settings.appLockType == AppLockType.DEVICE_CREDENTIAL,
                onClick = {
                    if (!AppLockManager.canUseDeviceLock(activity)) {
                        Toast.makeText(
                            activity,
                            if (isId) "Aktifkan kunci layar HP di Pengaturan terlebih dulu" else "Enable device screen lock in Android Settings first",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        AppLockManager.authenticateWithDeviceLock(
                            activity = activity,
                            title = if (isId) "Aktifkan Kunci Aplikasi" else "Enable App Lock",
                            subtitle = if (isId) "Verifikasi dengan Face ID, sidik jari, atau sandi HP" else "Verify with biometrics or device passcode",
                            onSuccess = {
                                scope.launch { prefs.setAppLockType(AppLockType.DEVICE_CREDENTIAL) }
                                showAppLockSheet = false
                                Toast.makeText(activity, if (isId) "Kunci layar HP aktif" else "Device lock enabled", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            )
            Spacer(Modifier.height(8.dp))
            AppLockOptionRow(
                isDarkModal = isDarkModal,
                onBgModal = onBgModal,
                mutedModal = mutedModal,
                accent = accent,
                icon = IosIcons.KeyPad,
                title = if (isId) "PIN 4 Digit Framr" else "Framr 4-Digit PIN",
                subtitle = if (isId) "Buat PIN 4 angka khusus untuk Framr & Brankas" else "Set a custom 4-digit PIN for Framr & Vault",
                selected = settings.appLockType == AppLockType.CUSTOM_PIN,
                onClick = {
                    if (settings.appLockPinHash.isBlank()) {
                        showAppLockSheet = false
                        showPinSetup = true
                    } else {
                        scope.launch { prefs.setAppLockType(AppLockType.CUSTOM_PIN) }
                        showAppLockSheet = false
                    }
                }
            )

            if (settings.appLockType == AppLockType.CUSTOM_PIN) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isDarkModal) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isId) "Biometrik cepat bersama PIN" else "Quick biometric with PIN",
                            color = onBgModal,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (isId) "Tetap bisa buka pakai Face ID / sidik jari" else "Also unlock via Face ID / fingerprint",
                            color = mutedModal,
                            fontSize = 11.5.sp
                        )
                    }
                    Switch(
                        checked = settings.appLockBiometricForPin,
                        onCheckedChange = { enabled ->
                            scope.launch { prefs.setAppLockBiometricForPin(enabled) }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = accent)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(if (isDarkModal) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f))
                        .bouncyClickable(pressedScale = 0.96f) {
                            showAppLockSheet = false
                            showPinSetup = true
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isId) "Ubah PIN 4 Digit" else "Change 4-Digit PIN",
                        color = accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 4-Digit PIN Setup Modal
        PinSetupModalOverlay(
            visible = showPinSetup,
            hazeState = hazeState,
            liquidGlassEnabled = settings.liquidGlassEnabled,
            reduceDynamicBlur = settings.reduceDynamicBlur,
            onDismiss = { showPinSetup = false },
            onPinConfirmed = { newPin ->
                showPinSetup = false
                scope.launch {
                    val hashed = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                        AppLockManager.hashPin(newPin)
                    }
                    prefs.setAppLockPinHash(hashed)
                    prefs.setAppLockType(AppLockType.CUSTOM_PIN)
                    Toast.makeText(
                        activity,
                        if (isId) "PIN 4 digit Framr aktif" else "Framr 4-digit PIN enabled",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )

        // Vault Custom PIN Overlay (when user chose 4-digit PIN mode)
        if (showVaultPinOverlay) {
            AppLockOverlay(
                activity = activity,
                lockType = AppLockType.CUSTOM_PIN,
                pinHash = settings.appLockPinHash,
                allowBiometricWithPin = settings.appLockBiometricForPin,
                title = if (isId) "Buka Brankas Privat" else "Unlock Private Vault",
                subtitle = if (isId) "Masukkan PIN 4 digit atau gunakan biometrik" else "Enter your 4-digit PIN or use biometrics",
                allowDismiss = true,
                onDismiss = { showVaultPinOverlay = false },
                onUnlocked = {
                    showVaultPinOverlay = false
                    showVault = true
                }
            )
        }

        // Fullscreen App Lock Overlay (covers entire Framr until unlocked)
        if (isAppLocked && settings.appLockType != AppLockType.NONE) {
            AppLockOverlay(
                activity = activity,
                lockType = settings.appLockType,
                pinHash = settings.appLockPinHash,
                allowBiometricWithPin = settings.appLockBiometricForPin,
                title = if (isId) "Framr Terkunci" else "Framr Locked",
                subtitle = if (settings.appLockType == AppLockType.DEVICE_CREDENTIAL) {
                    if (isId) "Gunakan Face ID, sidik jari, atau PIN/pola layar kunci HP" else "Use Face ID, fingerprint, or device passcode"
                } else {
                    if (isId) "Masukkan PIN 4 digit Framr" else "Enter your 4-digit Framr PIN"
                },
                allowDismiss = false,
                onUnlocked = { isAppLocked = false }
            )
        }
    }
    }
}

private fun resolveExternalMediaItem(
    context: android.content.Context,
    uri: Uri,
    intentMime: String?
): MediaItem {
    var displayName = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "Media"
    var sizeBytes = 0L
    runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) sizeBytes = cursor.getLong(sizeIdx)
            }
        }
    }
    val resolvedMime = intentMime?.takeIf { it.isNotBlank() && it != "*/*" }
        ?: runCatching { context.contentResolver.getType(uri) }.getOrNull()
        ?: run {
            val lower = displayName.lowercase()
            if (lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".webm") ||
                lower.endsWith(".mov") || lower.endsWith(".3gp") || lower.endsWith(".avi")
            ) "video/*" else "image/*"
        }
    val isVideo = resolvedMime.startsWith("video/", ignoreCase = true)
    val pathStr = if (uri.scheme == "file") (uri.path ?: uri.toString()) else uri.toString()
    return MediaItem(
        id = uri.toString().hashCode().toLong(),
        uri = uri,
        path = pathStr,
        displayName = displayName,
        bucketName = "Eksternal",
        mimeType = resolvedMime,
        isVideo = isVideo,
        durationMs = 0L,
        sizeBytes = sizeBytes,
        width = 0,
        height = 0,
        dateModifiedSec = System.currentTimeMillis() / 1000L
    )
}

@Composable
private fun AppLockOptionRow(
    isDarkModal: Boolean,
    onBgModal: Color,
    mutedModal: Color,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) accent.copy(alpha = if (isDarkModal) 0.18f else 0.12f)
                else if (isDarkModal) Color.White.copy(alpha = 0.06f)
                else Color.Black.copy(alpha = 0.04f)
            )
            .bouncyClickable(pressedScale = 0.97f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) accent else onBgModal, modifier = Modifier.size(21.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = onBgModal, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = mutedModal, fontSize = 12.sp)
        }
        if (selected) {
            Icon(IosIcons.Check, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
        }
    }
}
