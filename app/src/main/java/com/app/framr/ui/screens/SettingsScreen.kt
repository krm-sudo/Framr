package com.app.framr.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BlurOff
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.window.Popup
import com.app.framr.R
import androidx.compose.material.icons.outlined.Language
import com.app.framr.data.AppIconVariant
import com.app.framr.data.AppLanguage
import com.app.framr.ui.i18n.LocalStrings
import com.app.framr.data.FramrSettings
import com.app.framr.data.ScrollDateMode
import com.app.framr.data.ThemeMode
import androidx.compose.runtime.CompositionLocalProvider
import com.app.framr.ui.components.GlassCircleButton
import dev.chrisbanes.haze.hazeSource
import com.app.framr.ui.components.liquidGlass
import com.app.framr.ui.components.LocalLiquidBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.app.framr.ui.components.LiquidGlassSlider
import com.app.framr.ui.components.IosIcons
import com.app.framr.ui.components.bouncyClickable
import com.app.framr.ui.theme.AccentGreen
import dev.chrisbanes.haze.HazeState
import kotlin.math.roundToInt

/**
 * Top-level Setelan screen styled directly after BitChord Settings:
 * clean OLED canvas, grouped rounded cards, hairline dividers, and a structured creator card.
 */
@Composable
fun SettingsScreen(
    settings: FramrSettings,
    trashCount: Int,
    onLanguageChange: (AppLanguage) -> Unit = {},
    onGridColumnsChange: (Int) -> Unit,
    onScrollDateModeChange: (ScrollDateMode) -> Unit,
    onVideoSeekSecondsChange: (Int) -> Unit = {},
    onOpenAppearance: () -> Unit,
    onOpenTrash: () -> Unit,
    onResetDefaults: () -> Unit
) {
    val strings = LocalStrings.current
    val isId = strings.language == AppLanguage.INDONESIAN
    val context = LocalContext.current
    val appVersion = remember(context) {
        runCatching {
            val v = context.packageManager.getPackageInfo(context.packageName, 0).versionName
            if (!v.isNullOrBlank()) "v$v" else "v1.0.0"
        }.getOrDefault("v1.0.0")
    }
    val bgColor = MaterialTheme.colorScheme.background
    val isDark = bgColor.luminance() < 0.5f
    val onBg = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val settingsHazeState = remember { HazeState() }
    val settingsBackdrop = rememberLayerBackdrop {
        drawRect(bgColor)
        drawContent()
    }
    var showLangMenu by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .layerBackdrop(settingsBackdrop)
            .hazeSource(settingsHazeState)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.displayLarge,
                color = onBg,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
        }

        // Group 1: Storage & Privacy
        item {
            SettingsSection(title = if (isId) "PENYIMPANAN & PRIVASI" else "STORAGE & PRIVACY") {
                SettingsCard {
                    SettingsNavRow(
                        icon = IosIcons.Trash,
                        title = strings.trash,
                        subtitle = if (isId) "${strings.itemsCount(trashCount)} · hapus otomatis 15 hari" else "${strings.itemsCount(trashCount)} · auto-delete in 15 days",
                        onClick = onOpenTrash
                    )
                }
            }
        }

        // Group 2: Preferences
        item {
            SettingsSection(title = if (isId) "PENGATURAN" else "PREFERENCES") {
                SettingsCard {
                    val iconLabel = when (settings.iconVariant) {
                        AppIconVariant.LIGHT -> if (isId) "Terang" else "Light"
                        AppIconVariant.DARK -> if (isId) "Gelap" else "Dark"
                        AppIconVariant.STONE -> if (isId) "Batu" else "Stone"
                    }
                    SettingsNavRow(
                        icon = Icons.Outlined.Brush,
                        title = strings.sectionAppearance,
                        subtitle = "${strings.themeLabel(settings.themeMode)} · ${if (settings.liquidGlassEnabled) strings.liquidGlassTitle else if (isId) "Padat" else "Solid"} · ${if (isId) "Ikon" else "Icon"} $iconLabel",
                        onClick = onOpenAppearance
                    )
                    SettingsHairline()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        var gridSliderPos by remember {
                            mutableFloatStateOf(((settings.gridColumns.coerceIn(2, 6) - 2) / 4f))
                        }
                        LaunchedEffect(settings.gridColumns) {
                            gridSliderPos = (settings.gridColumns.coerceIn(2, 6) - 2) / 4f
                        }
                        val previewCols = (2 + (gridSliderPos * 4f).roundToInt()).coerceIn(2, 6)
                        val gridHaptic = LocalHapticFeedback.current

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GridView,
                                contentDescription = null,
                                tint = onBg,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = strings.gridSize,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = onBg,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = strings.gridColumnsLabel(previewCols),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = onBg,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        LiquidGlassSlider(
                            value = gridSliderPos,
                            onValueChange = { v ->
                                gridSliderPos = v
                                val snapped = (2 + (v * 4f).roundToInt()).coerceIn(2, 6)
                                if (snapped != settings.gridColumns) {
                                    gridHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onGridColumnsChange(snapped)
                                }
                            },
                            onValueChangeFinished = {
                                val snapped = (2 + (gridSliderPos * 4f).roundToInt()).coerceIn(2, 6)
                                gridSliderPos = (snapped - 2) / 4f
                                onGridColumnsChange(snapped)
                            },
                            liquidGlassEnabled = settings.liquidGlassEnabled,
                            reduceDynamicBlur = settings.reduceDynamicBlur,
                            reduceAnimation = settings.reduceAnimation,
                            activeColor = if (isDark) Color.White else Color(0xFF111113),
                            trackColor = if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.12f),
                            surfaceColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            (2..6).forEach { colCount ->
                                val isCurrent = previewCols == colCount
                                Text(
                                    text = "$colCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCurrent) onBg else muted,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            gridHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            gridSliderPos = (colCount - 2) / 4f
                                            onGridColumnsChange(colCount)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    SettingsHairline()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = onBg,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.scrollDateIndicator,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = onBg
                            )
                            Text(
                                text = when (settings.scrollDateMode) {
                                    ScrollDateMode.MONTH_YEAR -> if (isId) "Tampilkan bulan & tahun saat gulir" else "Show month & year while scrolling"
                                    ScrollDateMode.FULL_DATE -> if (isId) "Tampilkan tanggal lengkap saat gulir" else "Show full date while scrolling"
                                    ScrollDateMode.OFF -> if (isId) "Sembunyikan tombol gulir samping" else "Hide side scroll scrubber"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = muted
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        CompactToggleChip(
                            label = strings.scrollDateLabel(settings.scrollDateMode),
                            isDark = isDark,
                            onClick = {
                                val next = when (settings.scrollDateMode) {
                                    ScrollDateMode.MONTH_YEAR -> ScrollDateMode.FULL_DATE
                                    ScrollDateMode.FULL_DATE -> ScrollDateMode.OFF
                                    ScrollDateMode.OFF -> ScrollDateMode.MONTH_YEAR
                                }
                                onScrollDateModeChange(next)
                            }
                        )
                    }
                    SettingsHairline()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        var seekSliderPos by remember {
                            mutableFloatStateOf(((settings.videoSeekSeconds.coerceIn(3, 30) - 3) / 27f))
                        }
                        LaunchedEffect(settings.videoSeekSeconds) {
                            seekSliderPos = (settings.videoSeekSeconds.coerceIn(3, 30) - 3) / 27f
                        }
                        val previewSec = (3 + (seekSliderPos * 27f).roundToInt()).coerceIn(3, 30)
                        val seekHaptic = LocalHapticFeedback.current

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FastForward,
                                contentDescription = null,
                                tint = onBg,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.videoJumpSeconds,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = onBg
                                )
                                Text(
                                    text = if (isId) "Ketuk 2× sisi kiri/kanan & tombol lompat" else "Double-tap left/right & skip buttons",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = muted
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = strings.secondsShort(previewSec),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = onBg,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        LiquidGlassSlider(
                            value = seekSliderPos,
                            onValueChange = { v ->
                                seekSliderPos = v
                                val snapped = (3 + (v * 27f).roundToInt()).coerceIn(3, 30)
                                if (snapped != settings.videoSeekSeconds) {
                                    seekHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onVideoSeekSecondsChange(snapped)
                                }
                            },
                            onValueChangeFinished = {
                                val snapped = (3 + (seekSliderPos * 27f).roundToInt()).coerceIn(3, 30)
                                seekSliderPos = (snapped - 3) / 27f
                                onVideoSeekSecondsChange(snapped)
                            },
                            liquidGlassEnabled = settings.liquidGlassEnabled,
                            reduceDynamicBlur = settings.reduceDynamicBlur,
                            reduceAnimation = settings.reduceAnimation,
                            activeColor = if (isDark) Color.White else Color(0xFF111113),
                            trackColor = if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.12f),
                            surfaceColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(5, 10, 15, 30).forEach { presetSec ->
                                val isCurrent = previewSec == presetSec
                                Text(
                                    text = strings.secondsShort(presetSec),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCurrent) onBg else muted,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            seekHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            seekSliderPos = (presetSec - 3) / 27f
                                            onVideoSeekSecondsChange(presetSec)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    SettingsHairline()
                    val currentLangName = if (settings.language == AppLanguage.INDONESIAN) "Indonesia" else "English"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClickable(pressedScale = 0.98f) { showLangMenu = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Language,
                            contentDescription = null,
                            tint = onBg,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.languageLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = onBg
                            )
                            Text(
                                text = strings.languageSub,
                                style = MaterialTheme.typography.bodyMedium,
                                color = muted
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.06f))
                                .border(
                                    0.6.dp,
                                    if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.09f),
                                    RoundedCornerShape(50)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = currentLangName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = onBg
                            )
                            Icon(
                                imageVector = Icons.Rounded.UnfoldMore,
                                contentDescription = null,
                                tint = muted,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        // Group 3: Proper Card / Column for App & Creator Info (never loose plain text!)
        item {
            SettingsSection(title = if (isId) "TENTANG FRAMR" else "ABOUT FRAMR") {
                SettingsCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7))
                                .border(
                                    0.75.dp,
                                    if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                                    RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(
                                    if (isDark) R.drawable.ic_framr_fg_light_ink else R.drawable.ic_framr_fg_dark_ink
                                ),
                                contentDescription = "Framr logo",
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Framr",
                                style = MaterialTheme.typography.titleLarge,
                                color = onBg
                            )
                            Text(
                                text = if (isId) "Aplikasi galeri untuk mengatur dan melihat foto serta video di perangkatmu." else "Gallery app to organize and view photos and videos on your device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = muted
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isDark) Color(0xFF2C2C2E) else Color(0xFFEFEFF4))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = appVersion,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = onBg
                            )
                        }
                    }
                    SettingsHairline()
                    SettingsMetaRow(label = if (isId) "Pembuat" else "Creator", value = "mfkm_")
                    SettingsHairline()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClickable { onResetDefaults() }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                tint = Color(0xFFFF453A),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.resetDefaults,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = Color(0xFFFF453A)
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = muted.copy(alpha = 0.6f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }

    // Bouncy iOS Liquid Glass Language Selection Overlay (real blur + spring physics!)
    AnimatedVisibility(
        visible = showLangMenu,
        enter = fadeIn(tween(140)),
        exit = fadeOut(tween(120)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isDark) 0.48f else 0.24f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { showLangMenu = false }
        )
    }
    AnimatedVisibility(
        visible = showLangMenu,
        enter = fadeIn(tween(140)) + scaleIn(
            initialScale = 0.26f,
            transformOrigin = TransformOrigin(0.85f, 0.75f),
            animationSpec = spring(dampingRatio = 0.60f, stiffness = 360f)
        ),
        exit = fadeOut(tween(130)) + scaleOut(
            targetScale = 0.28f,
            transformOrigin = TransformOrigin(0.85f, 0.75f),
            animationSpec = tween(140)
        ),
        modifier = Modifier
            .align(Alignment.Center)
            .padding(horizontal = 32.dp)
    ) {
        CompositionLocalProvider(LocalLiquidBackdrop provides settingsBackdrop) {
            Column(
                modifier = Modifier
                    .width(260.dp)
                    .shadow(28.dp, RoundedCornerShape(24.dp), ambientColor = Color.Black.copy(alpha = 0.55f))
                    .liquidGlass(
                        hazeState = settingsHazeState,
                        liquidGlassEnabled = settings.liquidGlassEnabled,
                        reduceDynamicBlur = settings.reduceDynamicBlur,
                        shape = RoundedCornerShape(24.dp),
                        elevatedPopover = true
                    )
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    text = strings.languageLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = muted,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                HorizontalDivider(
                    color = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f),
                    thickness = 0.5.dp
                )
                listOf(
                    AppLanguage.INDONESIAN to "Indonesia",
                    AppLanguage.ENGLISH to "English"
                ).forEachIndexed { idx, (lang, label) ->
                    val selected = settings.language == lang
                    if (idx > 0) {
                        HorizontalDivider(
                            color = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f),
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClickable(pressedScale = 0.95f) {
                                showLangMenu = false
                                onLanguageChange(lang)
                            }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            fontSize = 16.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) Color(0xFF0A84FF) else onBg
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color(0xFF0A84FF),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

/**
 * Dedicated Tampilan sub-screen mirroring BitChord's Appearance page.
 */
@Composable
fun AppearanceScreen(
    settings: FramrSettings,
    hazeState: HazeState,
    onBack: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onDarknessPreview: (Float) -> Unit = {},
    onDarknessCommit: (Float) -> Unit = {},
    onLiquidGlassChange: (Boolean) -> Unit,
    onReduceBlurChange: (Boolean) -> Unit,
    onReduceAnimationChange: (Boolean) -> Unit,
    onIconChange: (AppIconVariant) -> Unit
) {
    val strings = LocalStrings.current
    val isId = strings.language == AppLanguage.INDONESIAN
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val onBg = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    val appBg = MaterialTheme.colorScheme.background
    val appearanceBackdrop = rememberLayerBackdrop {
        drawRect(appBg)
        drawContent()
    }
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appBg)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(appearanceBackdrop)
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 64.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Text(
                    text = strings.sectionAppearance,
                    style = MaterialTheme.typography.displayLarge,
                    color = onBg,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }

            // Card 1: Theme + Font (matching BitChord Appearance card #1!)
            item {
                SettingsCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Contrast,
                                contentDescription = null,
                                tint = onBg,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = strings.themeModeTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = onBg
                            )
                        }
                        BouncySegmentedRow(
                            options = ThemeMode.entries.map { it to strings.themeLabel(it) },
                            selected = settings.themeMode,
                            onSelect = onThemeChange
                        )
                    }
                    AnimatedVisibility(
                        visible = isDark,
                        enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(180)),
                        exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMedium)) + fadeOut(tween(140))
                    ) {
                        var sliderValue by remember { mutableFloatStateOf(settings.darknessLevel) }
                        LaunchedEffect(settings.darknessLevel) {
                            sliderValue = settings.darknessLevel
                        }
                        val pct = (sliderValue * 100f).roundToInt()
                        val darknessLabel = when {
                            sliderValue <= 0.25f -> if (isId) "Abu-abu" else "Grey"
                            sliderValue <= 0.75f -> if (isId) "Gelap" else "Dark"
                            else -> if (isId) "Hitam Pekat" else "Pure Black"
                        }
                        val haptic = LocalHapticFeedback.current
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsHairline()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DarkMode,
                                        contentDescription = null,
                                        tint = onBg,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = strings.darknessTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = onBg,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "$darknessLabel · $pct%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = onBg,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                LiquidGlassSlider(
                                    value = sliderValue,
                                    onValueChange = { v ->
                                        sliderValue = v
                                        onDarknessPreview(v)
                                    },
                                    onValueChangeFinished = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onDarknessCommit(sliderValue)
                                    },
                                    liquidGlassEnabled = settings.liquidGlassEnabled,
                                    reduceDynamicBlur = settings.reduceDynamicBlur,
                                    reduceAnimation = settings.reduceAnimation,
                                    activeColor = Color.White,
                                    trackColor = Color.White.copy(alpha = 0.18f),
                                    surfaceColor = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf(
                                        0.0f to (if (isId) "Abu-abu" else "Grey"),
                                        0.5f to (if (isId) "Sedang" else "Medium"),
                                        1.0f to (if (isId) "Hitam Pekat" else "Pure Black")
                                    ).forEach { (preset, label) ->
                                        val isNear = kotlin.math.abs(sliderValue - preset) < 0.12f
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isNear) onBg else muted,
                                            fontWeight = if (isNear) FontWeight.SemiBold else FontWeight.Normal,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    sliderValue = preset
                                                    onDarknessPreview(preset)
                                                    onDarknessCommit(preset)
                                                }
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    SettingsHairline()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TextFields,
                            contentDescription = null,
                            tint = onBg,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isId) "Huruf" else "Font",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = onBg
                            )
                            Text(
                                text = if (isId) "Inter · Proporsi & bobot bergaya iOS" else "Inter · iOS-style proportions & weights",
                                style = MaterialTheme.typography.bodyMedium,
                                color = muted
                            )
                        }
                        Text(
                            text = if (isId) "Aktif" else "Active",
                            style = MaterialTheme.typography.bodyMedium,
                            color = muted,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Card 2: Liquid Glass & Smoothness toggles (iOS bouncy green switches!)
            item {
                SettingsSection(title = if (isId) "EFEK & ANIMASI" else "EFFECTS & MOTION") {
                    SettingsCard {
                        SettingsSwitchRow(
                            icon = Icons.Outlined.AutoAwesome,
                            title = strings.liquidGlassTitle,
                            subtitle = if (isId) "Efek kaca cair & bias lensa pada tombol serta bilah mengambang" else "Refractive glass lensing on floating controls and navigation bar",
                            checked = settings.liquidGlassEnabled,
                            onCheckedChange = onLiquidGlassChange
                        )
                        SettingsHairline()
                        SettingsSwitchRow(
                            icon = Icons.Outlined.BlurOff,
                            title = strings.reduceBlurTitle,
                            subtitle = if (isId) "Gunakan latar kaca padat untuk performa ekstra ringan" else "Use solid frosted surfaces for lighter GPU performance",
                            checked = settings.reduceDynamicBlur,
                            onCheckedChange = onReduceBlurChange
                        )
                        SettingsHairline()
                        SettingsSwitchRow(
                            icon = Icons.Outlined.Animation,
                            title = strings.reduceAnimTitle,
                            subtitle = if (isId) "Mengurangi efek pegas dan transisi gerak" else "Reduce spring physics and motion transitions",
                            checked = settings.reduceAnimation,
                            onCheckedChange = onReduceAnimationChange
                        )
                    }
                }
            }

            // Card 3: Fluid F App Icon selector (neutral, flat, NO liquid glass on home icon!)
            item {
                SettingsSection(title = if (isId) "IKON APLIKASI" else "APP ICON") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppIconVariant.entries.forEach { variant ->
                            val selected = settings.iconVariant == variant
                            val cardBg = if (isDark) Color(0xFF1C1C1E) else Color.White
                            val borderColor = if (selected) {
                                onBg
                            } else {
                                if (isDark) Color(0xFF2E2E32) else Color(0xFFDCDCE1)
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(cardBg)
                                    .border(if (selected) 1.5.dp else 0.75.dp, borderColor, RoundedCornerShape(20.dp))
                                    .clickable { onIconChange(variant) }
                                    .padding(vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val tileBg = when (variant) {
                                    AppIconVariant.LIGHT -> Color(0xFFFFFFFF)
                                    AppIconVariant.DARK -> Color(0xFF121213)
                                    AppIconVariant.STONE -> Color(0xFFE6E5E1)
                                }
                                val fgRes = when (variant) {
                                    AppIconVariant.DARK -> R.drawable.ic_framr_fg_light_ink
                                    else -> R.drawable.ic_framr_fg_dark_ink
                                }
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(tileBg)
                                        .border(
                                            0.5.dp,
                                            if (variant == AppIconVariant.DARK) Color.White.copy(alpha = 0.14f)
                                            else Color.Black.copy(alpha = 0.08f),
                                            RoundedCornerShape(14.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(fgRes),
                                        contentDescription = variant.label,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }
                                Text(
                                    text = when (variant) { AppIconVariant.LIGHT -> if (isId) "Terang" else "Light"; AppIconVariant.DARK -> if (isId) "Gelap" else "Dark"; AppIconVariant.STONE -> if (isId) "Batu" else "Stone" },
                                    color = onBg,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating circular Liquid Glass back button (Kyant0 Refractive Liquid Glass!)
        CompositionLocalProvider(LocalLiquidBackdrop provides appearanceBackdrop) {
            GlassCircleButton(
                icon = IosIcons.ChevronLeft,
                contentDescription = strings.back,
                hazeState = hazeState,
                liquidGlassEnabled = settings.liquidGlassEnabled,
                reduceDynamicBlur = settings.reduceDynamicBlur,
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 16.dp, top = 12.dp)
            )
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        content()
    }
}

@Composable
private fun SettingsCard(
    content: @Composable () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(if (isDark) Color(0xFF1C1C1E) else Color.White)
            .border(
                0.5.dp,
                if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f),
                RoundedCornerShape(22.dp)
            )
    ) {
        content()
    }
}

@Composable
private fun SettingsHairline() {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    HorizontalDivider(
        thickness = 0.5.dp,
        color = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f),
        modifier = Modifier.padding(start = 52.dp, end = 16.dp)
    )
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val onBg = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = onBg,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = onBg
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = muted,
                maxLines = 1
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = muted.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val onBg = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = onBg,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = onBg
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = muted
            )
        }
        Spacer(Modifier.width(12.dp))
        BouncyIosToggle(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsMetaRow(label: String, value: String) {
    val onBg = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = muted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = onBg
        )
    }
}

@Composable
private fun CompactToggleChip(
    label: String,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (isDark) Color(0xFF2C2C2E) else Color(0xFFEFEFF4))
            .border(
                0.75.dp,
                if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f),
                CircleShape
            )
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

/**
 * Bouncy iOS-style switch toggle inspired by BitChord (`#34C759` active track).
 */
@Composable
fun BouncyIosToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current

    val trackColor by animateColorAsState(
        targetValue = if (checked) AccentGreen else if (isDark) Color(0xFF39393D) else Color(0xFFE5E5EA),
        animationSpec = tween(180),
        label = "toggleTrack"
    )
    val thumbOffsetX by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 420f),
        label = "toggleThumbX"
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (checked) 1.0f else 0.96f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 500f),
        label = "toggleScale"
    )

    Box(
        modifier = Modifier
            .width(50.dp)
            .height(30.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffsetX)
                .width(24.dp)
                .height(24.dp)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .shadow(3.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.25f))
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/**
 * Crisp high-contrast sliding segmented pill (fixed clipping & dim text issues from v1.1!).
 */
@Composable
private fun <T> BouncySegmentedRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val selectedIndex = options.indexOfFirst { it.first == selected }.coerceAtLeast(0).toFloat()

    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 360f),
        label = "segmentSpring"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(CircleShape)
            .background(if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA))
            .padding(3.dp)
    ) {
        val slotWidthPx = with(density) { maxWidth.toPx() } / options.size
        val slotWidthDp = maxWidth / options.size

        // Sliding raised pill
        Box(
            modifier = Modifier
                .offset { IntOffset((animatedIndex * slotWidthPx).roundToInt(), 0) }
                .width(slotWidthDp)
                .fillMaxHeight()
                .shadow(
                    elevation = if (isDark) 4.dp else 2.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.28f)
                )
                .clip(CircleShape)
                .background(if (isDark) Color(0xFF636366) else Color.White)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(value)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) {
                            if (isDark) Color.White else Color(0xFF111113)
                        } else {
                            if (isDark) Color(0xFFE5E5EA) else Color(0xFF3A3A3C)
                        },
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
