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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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

    var activeAlbum by remember { mutableStateOf<AlbumFolder?>(null) }
    var activeItem by remember { mutableStateOf<MediaItem?>(null) }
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
    val targetFolders = remember(mediaItems) { MediaRepository.listTargetFolders(mediaItems) }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
        ) {
            when {
                showTrash -> TrashScreen(
                    items = trashItems,
                    onBack = { showTrash = false },
                    onRestore = { t ->
                        scope.launch {
                            TrashManager.restore(activity, t)
                            reloadAll()
                        }
                    },
                    onDeleteForever = { t ->
                        scope.launch {
                            TrashManager.deletePermanently(activity, t)
                            reloadAll()
                        }
                    },
                    onEmptyAll = {
                        scope.launch {
                            TrashManager.emptyTrash(activity)
                            reloadAll()
                        }
                    }
                )

                showVault -> VaultScreen(
                    items = vaultItems,
                    onBack = { showVault = false },
                    onUnhide = { v ->
                        scope.launch {
                            VaultManager.unhideItem(activity, v)
                            reloadAll()
                        }
                    }
                )

                activeAlbum != null -> {
                    val album = activeAlbum!!
                    LibraryGrid(
                        title = album.name,
                        subtitle = "${album.count} item",
                        items = album.items,
                        columns = settings.gridColumns,
                        isLoading = false,
                        onItemClick = { activeItem = it },
                        onBack = { activeAlbum = null },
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
                            isLoading = isLoading,
                            onItemClick = { activeItem = it }
                        )

                        tab == MainTab.ALBUMS -> AlbumsScreen(
                            albums = albums,
                            onAlbumClick = { activeAlbum = it }
                        )

                        else -> SettingsScreen(
                            settings = settings,
                            trashCount = trashItems.size,
                            vaultCount = vaultItems.size,
                            onGridColumnsChange = { cols ->
                                scope.launch { prefs.setGridColumns(cols) }
                            },
                            onOpenAppearance = { showAppearance = true },
                            onOpenTrash = { showTrash = true },
                            onOpenVault = {
                                activity.authenticateVault { showVault = true }
                            }
                        )
                    }
                }
            }
        }

        if (!showTrash && !showVault && activeItem == null) {
            FloatingGlassDock(
                selectedTab = selectedTab,
                hazeState = hazeState,
                liquidGlassEnabled = settings.liquidGlassEnabled,
                reduceDynamicBlur = settings.reduceDynamicBlur,
                reduceAnimation = settings.reduceAnimation,
                onSelect = { tab ->
                    activeAlbum = null
                    showAppearance = false
                    selectedTab = tab
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        activeItem?.let { item ->
            ViewerScreen(
                item = item,
                isFavorite = item.path in settings.favorites,
                liquidGlassEnabled = settings.liquidGlassEnabled,
                reduceDynamicBlur = settings.reduceDynamicBlur,
                onClose = { activeItem = null },
                onToggleFavorite = { scope.launch { prefs.toggleFavorite(item.path) } },
                onMoveToTrash = {
                    scope.launch {
                        val ok = TrashManager.moveToTrash(activity, item)
                        Toast.makeText(
                            activity,
                            if (ok) "Dipindah ke framr_trash (15 hari)" else "Gagal memindah ke trash",
                            Toast.LENGTH_SHORT
                        ).show()
                        activeItem = null
                        reloadAll()
                    }
                },
                folders = targetFolders,
                onMoveToFolder = { targetDir ->
                    scope.launch {
                        val ok = MediaRepository.moveMediaToFolder(activity, item, targetDir)
                        Toast.makeText(
                            activity,
                            if (ok) "Dipindah ke folder ${targetDir.name}" else "Gagal memindah file",
                            Toast.LENGTH_SHORT
                        ).show()
                        if (ok) {
                            activeItem = null
                            reloadAll()
                        }
                    }
                },
                onHideToVault = {
                    scope.launch {
                        val ok = VaultManager.hideItem(activity, item)
                        Toast.makeText(
                            activity,
                            if (ok) "Dipindah ke Brankas Privat" else "Gagal menyembunyikan",
                            Toast.LENGTH_SHORT
                        ).show()
                        activeItem = null
                        reloadAll()
                    }
                }
            )
        }
    }
}
