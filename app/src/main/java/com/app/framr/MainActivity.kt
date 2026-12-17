package com.app.framr

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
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
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.FragmentActivity
import com.app.framr.data.AlbumFolder
import com.app.framr.data.AppIconSwitcher
import com.app.framr.data.AppPreferences
import com.app.framr.data.FramrSettings
import com.app.framr.data.MediaItem
import com.app.framr.data.MediaRepository
import com.app.framr.data.TrashManager
import com.app.framr.data.TrashedItem
import com.app.framr.data.VaultItem
import com.app.framr.data.VaultManager
import com.app.framr.ui.components.FloatingGlassDock
import com.app.framr.ui.components.FloatingSelectionActionBar
import com.app.framr.ui.components.LiquidGlassMoveFolderOverlay
import com.app.framr.ui.components.MainTab
import com.app.framr.ui.screens.AlbumsScreen
import com.app.framr.ui.screens.AppearanceScreen
import com.app.framr.ui.screens.LibraryGrid
import com.app.framr.ui.screens.SettingsScreen
import com.app.framr.ui.screens.TrashScreen
import com.app.framr.ui.screens.VaultScreen
import com.app.framr.ui.screens.ViewerScreen
import com.app.framr.ui.theme.FramrTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : FragmentActivity() {

    private lateinit var prefs: AppPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        prefs = AppPreferences(applicationContext)
        TrashManager.cleanupExpired(applicationContext)

        setContent {
            val settings by prefs.settingsFlow.collectAsState(initial = FramrSettings())
            FramrTheme(themeMode = settings.themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground
                ) {
                    FramrRoot(
                        activity = this,
                        prefs = prefs,
                        settings = settings
                    )
                }
            }
        }
    }

    fun authenticateVault(onSuccess: () -> Unit) {
        val manager = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (manager.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            Toast.makeText(this, "Aktifkan kunci layar HP terlebih dulu", Toast.LENGTH_LONG).show()
            onSuccess()
            return
        }
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    Toast.makeText(this@MainActivity, errString, Toast.LENGTH_SHORT).show()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Buka Brankas Privat")
            .setSubtitle("Gunakan sidik jari atau password layar kunci HP")
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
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
    settings: FramrSettings
) {
    val scope = rememberCoroutineScope()
    val hazeState = remember { HazeState() }

    var permissionGranted by remember { mutableStateOf(hasFullStoragePermission(activity)) }
    var selectedTab by remember { mutableStateOf(MainTab.LIBRARY) }
    var mediaItems by remember { mutableStateOf(MediaRepository.getCachedMedia()) }
    var isLoading by remember { mutableStateOf(mediaItems.isEmpty()) }
    var trashItems by remember { mutableStateOf<List<TrashedItem>>(emptyList()) }
    var vaultItems by remember { mutableStateOf<List<VaultItem>>(emptyList()) }

    var activeAlbumName by remember { mutableStateOf<String?>(null) }
    var viewerItems by remember { mutableStateOf<List<MediaItem>?>(null) }
    var viewerInitialIndex by remember { mutableIntStateOf(0) }
    var selectedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBatchMoveDialog by remember { mutableStateOf(false) }

    var showAppearance by remember { mutableStateOf(false) }
    var showTrash by remember { mutableStateOf(false) }
    var showVault by remember { mutableStateOf(false) }

    val legacyPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissionGranted = hasFullStoragePermission(activity) }

    suspend fun reloadAll() {
        isLoading = mediaItems.isEmpty()
        mediaItems = MediaRepository.loadAllMedia(activity)
        trashItems = TrashManager.loadTrashedItems(activity)
        vaultItems = VaultManager.loadVaultItems(activity)
        isLoading = false
    }

    LaunchedEffect(permissionGranted) {
        if (permissionGranted) reloadAll()
    }

    if (!permissionGranted) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Framr", style = MaterialTheme.typography.displayLarge)
                Text(
                    text = "Izinkan akses penyimpanan agar Framr dapat mendeteksi folder foto/video, membuat framr_trash (15 hari), dan mengelola brankas privat.",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    shape = RoundedCornerShape(16.dp),
                    onClick = {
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
                ) {
                    Text("Berikan Izin Penyimpanan")
                }
                TextButton(onClick = {
                    permissionGranted = hasFullStoragePermission(activity)
                }) {
                    Text("Saya Sudah Mengizinkan")
                }
            }
        }
        return
    }

    val albums = remember(mediaItems) { MediaRepository.groupByFolder(mediaItems) }
    val activeAlbum = remember(albums, activeAlbumName) {
        activeAlbumName?.let { name -> albums.find { it.name == name } }
    }
    val targetFolders = remember(mediaItems) { MediaRepository.listTargetFolders(mediaItems) }
    val currentVisibleItems = activeAlbum?.items ?: mediaItems
    val selectedMediaItems = remember(currentVisibleItems, selectedPaths) {
        currentVisibleItems.filter { it.path in selectedPaths }
    }

    // Intercept system back gesture so nested screens & selection NEVER accidentally exit the app!
    BackHandler(
        enabled = showBatchMoveDialog ||
            selectedPaths.isNotEmpty() ||
            activeAlbum != null ||
            selectedTab != MainTab.LIBRARY
    ) {
        when {
            showBatchMoveDialog -> showBatchMoveDialog = false
            selectedPaths.isNotEmpty() -> selectedPaths = emptySet()
            activeAlbum != null -> activeAlbumName = null
            selectedTab != MainTab.LIBRARY -> {
                showAppearance = false
                selectedTab = MainTab.LIBRARY
            }
        }
    }

    fun shareMultiple(list: List<MediaItem>) {
        val uris = ArrayList<Uri>()
        for (m in list) {
            val f = File(m.path)
            if (f.exists()) {
                uris.add(FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", f))
            }
        }
        if (uris.isEmpty()) return
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = list.first().mimeType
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
        activity.startActivity(Intent.createChooser(intent, "Bagikan ${uris.size} item"))
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
        ) {
            when {
                showTrash -> TrashScreen(
                    items = trashItems,
                    liquidGlassEnabled = settings.liquidGlassEnabled,
                    reduceDynamicBlur = settings.reduceDynamicBlur,
                    onBack = { showTrash = false },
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

                showVault -> VaultScreen(
                    items = vaultItems,
                    liquidGlassEnabled = settings.liquidGlassEnabled,
                    reduceDynamicBlur = settings.reduceDynamicBlur,
                    onBack = { showVault = false },
                    onUnhideSelected = { list ->
                        scope.launch {
                            list.forEach { VaultManager.unhideItem(activity, it) }
                            Toast.makeText(activity, "${list.size} item ditampilkan kembali", Toast.LENGTH_SHORT).show()
                            reloadAll()
                        }
                    }
                )

                activeAlbum != null -> {
                    LibraryGrid(
                        title = activeAlbum.name,
                        subtitle = "${activeAlbum.count} item",
                        items = activeAlbum.items,
                        columns = settings.gridColumns,
                        isMainLibrary = false,
                        isLoading = false,
                        selectedPaths = selectedPaths,
                        onItemClick = { item ->
                            if (selectedPaths.isNotEmpty()) {
                                selectedPaths = if (item.path in selectedPaths) {
                                    selectedPaths - item.path
                                } else {
                                    selectedPaths + item.path
                                }
                            } else {
                                viewerItems = activeAlbum.items
                                viewerInitialIndex = activeAlbum.items.indexOfFirst { it.path == item.path }.coerceAtLeast(0)
                            }
                        },
                        onItemLongClick = { item ->
                            selectedPaths = selectedPaths + item.path
                        },
                        onToggleSelectAll = {
                            selectedPaths = if (selectedPaths.size >= activeAlbum.items.size) {
                                emptySet()
                            } else {
                                activeAlbum.items.map { it.path }.toSet()
                            }
                        },
                        onClearSelection = { selectedPaths = emptySet() },
                        onBack = {
                            selectedPaths = emptySet()
                            activeAlbumName = null
                        },
                        hazeState = hazeState,
                        liquidGlassEnabled = settings.liquidGlassEnabled,
                        reduceDynamicBlur = settings.reduceDynamicBlur
                    )
                }

                else -> AnimatedContent(
                    targetState = Triple(selectedTab, showAppearance, Unit),
                    transitionSpec = {
                        fadeIn(animationSpec = tween(160)) togetherWith fadeOut(animationSpec = tween(120))
                    },
                    label = "tabSwitch"
                ) { (tab, inAppearance, _) ->
                    when {
                        tab == MainTab.SETTINGS && inAppearance -> AppearanceScreen(
                            settings = settings,
                            hazeState = hazeState,
                            onBack = { showAppearance = false },
                            onThemeChange = { scope.launch { prefs.setThemeMode(it) } },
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

                        tab == MainTab.LIBRARY -> LibraryGrid(
                            title = "Framr",
                            subtitle = "${mediaItems.size} foto & video",
                            items = mediaItems,
                            columns = settings.gridColumns,
                            isMainLibrary = true,
                            isLoading = isLoading,
                            selectedPaths = selectedPaths,
                            onItemClick = { item ->
                                if (selectedPaths.isNotEmpty()) {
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
                                selectedPaths = if (selectedPaths.size >= mediaItems.size) {
                                    emptySet()
                                } else {
                                    mediaItems.map { it.path }.toSet()
                                }
                            },
                            onClearSelection = { selectedPaths = emptySet() },
                            onPullToUnlockVault = {
                                activity.authenticateVault { showVault = true }
                            },
                            hazeState = hazeState,
                            liquidGlassEnabled = settings.liquidGlassEnabled,
                            reduceDynamicBlur = settings.reduceDynamicBlur
                        )

                        tab == MainTab.ALBUMS -> AlbumsScreen(
                            albums = albums,
                            onAlbumClick = { album ->
                                selectedPaths = emptySet()
                                activeAlbumName = album.name
                            }
                        )

                        else -> SettingsScreen(
                            settings = settings,
                            trashCount = trashItems.size,
                            onGridColumnsChange = { cols ->
                                scope.launch { prefs.setGridColumns(cols) }
                            },
                            onOpenAppearance = { showAppearance = true },
                            onOpenTrash = { showTrash = true }
                        )
                    }
                }
            }
        }

        // Bottom Floating Bar: Selection Actions when multi-selecting, else Liquid Glass Dock!
        if (!showTrash && !showVault && viewerItems == null) {
            if (selectedPaths.isNotEmpty()) {
                FloatingSelectionActionBar(
                    hazeState = hazeState,
                    liquidGlassEnabled = settings.liquidGlassEnabled,
                    reduceDynamicBlur = settings.reduceDynamicBlur,
                    onShare = {
                        shareMultiple(selectedMediaItems)
                    },
                    onMoveFolder = {
                        showBatchMoveDialog = true
                    },
                    onHideToVault = {
                        val batch = selectedMediaItems.toList()
                        scope.launch {
                            var okCount = 0
                            batch.forEach { if (VaultManager.hideItem(activity, it)) okCount++ }
                            selectedPaths = emptySet()
                            Toast.makeText(activity, "$okCount item dipindah ke Brankas Privat", Toast.LENGTH_SHORT).show()
                            reloadAll()
                        }
                    },
                    onMoveToTrash = {
                        val batch = selectedMediaItems.toList()
                        scope.launch {
                            var okCount = 0
                            batch.forEach { if (TrashManager.moveToTrash(activity, it)) okCount++ }
                            selectedPaths = emptySet()
                            Toast.makeText(activity, "$okCount item dipindah ke framr_trash (15 hari)", Toast.LENGTH_SHORT).show()
                            reloadAll()
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            } else {
                FloatingGlassDock(
                    selectedTab = selectedTab,
                    hazeState = hazeState,
                    liquidGlassEnabled = settings.liquidGlassEnabled,
                    reduceDynamicBlur = settings.reduceDynamicBlur,
                    reduceAnimation = settings.reduceAnimation,
                    onSelect = { tab ->
                        activeAlbumName = null
                        showAppearance = false
                        selectedPaths = emptySet()
                        selectedTab = tab
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        // Batch Move-to-Folder Liquid Glass Overlay
        LiquidGlassMoveFolderOverlay(
            visible = showBatchMoveDialog,
            title = "Pindah ${selectedMediaItems.size} Item ke Folder",
            currentParentPath = null,
            folders = targetFolders,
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
                    Toast.makeText(activity, "$okCount item dipindah ke ${targetDir.name}", Toast.LENGTH_SHORT).show()
                    reloadAll()
                }
            }
        )

        // Fullscreen Viewer with HorizontalPager swipe left/right!
        viewerItems?.let { list ->
            ViewerScreen(
                items = list,
                initialIndex = viewerInitialIndex,
                favorites = settings.favorites,
                liquidGlassEnabled = settings.liquidGlassEnabled,
                reduceDynamicBlur = settings.reduceDynamicBlur,
                folders = targetFolders,
                onClose = { viewerItems = null },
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
                            viewerItems = null
                            reloadAll()
                        }
                    }
                },
                onMoveToTrash = { item ->
                    scope.launch {
                        val ok = TrashManager.moveToTrash(activity, item)
                        Toast.makeText(
                            activity,
                            if (ok) "Dipindah ke framr_trash (15 hari)" else "Gagal memindah ke trash",
                            Toast.LENGTH_SHORT
                        ).show()
                        if (ok) {
                            viewerItems = null
                            reloadAll()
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
                            viewerItems = null
                            reloadAll()
                        }
                    }
                }
            )
        }
    }
}
