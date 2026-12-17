package com.app.framr.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.os.Environment
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Android 13+ (API 33+) AGSL RuntimeShader for real iOS 26 Liquid Glass edge refraction
 * and subtle chromatic dispersion on capsule glass surfaces.
 */
private const val LIQUID_GLASS_AGSL = """
    uniform shader inputShader;
    uniform float2 resolution;

    float sdCapsule(float2 p, float2 halfSize) {
        float r = min(halfSize.x, halfSize.y);
        float2 q = abs(p) - (halfSize - float2(r));
        return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
    }

    half4 main(float2 fragCoord) {
        float2 halfSize = resolution * 0.5;
        float2 p = fragCoord - halfSize;
        float d = sdCapsule(p, halfSize);

        // Refract near the glass rim (outer 16px band)
        float rimBand = clamp(1.0 - (-d / 16.0), 0.0, 1.0);
        float refractCurve = rimBand * rimBand;

        float2 dir = length(p) > 0.001 ? normalize(p) : float2(0.0);
        float2 shift = dir * (refractCurve * 7.5);
        float2 chroma = dir * (refractCurve * 1.8);

        float2 cR = clamp(fragCoord - shift - chroma, float2(0.0), resolution - float2(1.0));
        float2 cG = clamp(fragCoord - shift,          float2(0.0), resolution - float2(1.0));
        float2 cB = clamp(fragCoord - shift + chroma, float2(0.0), resolution - float2(1.0));

        half r = inputShader.eval(cR).r;
        half g = inputShader.eval(cG).g;
        half b = inputShader.eval(cB).b;
        half a = inputShader.eval(cG).a;

        // Subtle luminous rim lift
        float lift = refractCurve * 0.08;
        return half4(clamp(r + lift, 0.0, 1.0), clamp(g + lift, 0.0, 1.0), clamp(b + lift, 0.0, 1.0), a);
    }
"""

private val IosAccentBlue = Color(0xFF0A84FF)

/**
 * Tactile iOS 26 / BitChord spring-bouncy press modifier.
 */
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.91f,
    hapticTick: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 520f),
        label = "bouncyPress"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null
        ) {
            if (hapticTick) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onClick()
        }
}

/**
 * Applies real GPU AGSL capsule edge refraction on Android 13+ (API 33+) when Liquid Glass is active.
 */
@Composable
fun Modifier.glassRefraction(enabled: Boolean): Modifier {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return this
    var size by remember { mutableStateOf(IntSize.Zero) }
    val shader = remember { runCatching { RuntimeShader(LIQUID_GLASS_AGSL) }.getOrNull() }
    return this
        .onSizeChanged { size = it }
        .graphicsLayer {
            if (shader != null && size.width > 0 && size.height > 0) {
                runCatching {
                    shader.setFloatUniform("resolution", size.width.toFloat(), size.height.toFloat())
                    renderEffect = RenderEffect
                        .createRuntimeShaderEffect(shader, "inputShader")
                        .asComposeRenderEffect()
                }
            }
        }
}

/**
 * Crystal-clear iOS 26 / BitChord Liquid Glass surface modifier.
 * Low-haze optical clarity so colors & photos underneath shine vividly through the glass!
 */
@Composable
fun Modifier.liquidGlass(
    hazeState: HazeState,
    liquidGlassEnabled: Boolean = true,
    reduceDynamicBlur: Boolean = false,
    shape: Shape = CircleShape,
    darkOverride: Boolean? = null,
    elevatedPopover: Boolean = false
): Modifier {
    val isDark = darkOverride ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val useRealBlur = liquidGlassEnabled && !reduceDynamicBlur

    val baseTint = if (isDark) Color(0xFF0C0C10) else Color(0xFFFFFFFF)
    val tintAlpha = if (useRealBlur) {
        if (elevatedPopover) {
            if (isDark) 0.46f else 0.68f
        } else {
            if (isDark) 0.17f else 0.28f
        }
    } else {
        if (isDark) 0.88f else 0.94f
    }

    val rimBrush = if (isDark) {
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.58f),
            0.20f to Color.White.copy(alpha = 0.18f),
            0.55f to Color.White.copy(alpha = 0.08f),
            0.86f to Color.White.copy(alpha = 0.22f),
            1.0f to Color.White.copy(alpha = 0.42f)
        )
    } else {
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.98f),
            0.25f to Color.White.copy(alpha = 0.60f),
            0.65f to Color.Black.copy(alpha = 0.05f),
            1.0f to Color.White.copy(alpha = 0.85f)
        )
    }

    val outerStroke = if (isDark) Color.Black.copy(alpha = 0.42f) else Color.Black.copy(alpha = 0.08f)

    val blurMod = if (useRealBlur) {
        this
            .clip(shape)
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = baseTint,
                    tint = HazeTint(baseTint.copy(alpha = tintAlpha)),
                    blurRadius = if (elevatedPopover) 20.dp else 11.dp,
                    noiseFactor = 0f
                )
            )
    } else {
        this
            .clip(shape)
            .background(baseTint.copy(alpha = tintAlpha))
    }

    return blurMod
        .border(width = 0.95.dp, brush = rimBrush, shape = shape)
        .border(width = 0.35.dp, color = outerStroke, shape = shape)
}

/**
 * Floating circular Liquid Glass icon button (matches BitChord's top-left back & top-right more buttons).
 */
@Composable
fun GlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    hazeState: HazeState?,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    darkOverride: Boolean? = null,
    iconTintOverride: Color? = null
) {
    val isDark = darkOverride ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val iconTint = iconTintOverride ?: if (isDark) Color.White else Color(0xFF111113)

    val glassMod = if (hazeState != null) {
        Modifier.liquidGlass(
            hazeState = hazeState,
            liquidGlassEnabled = liquidGlassEnabled,
            reduceDynamicBlur = reduceDynamicBlur,
            shape = CircleShape,
            darkOverride = darkOverride
        )
    } else {
        val fill = if (isDark) Color(0xFF1C1C1E).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.90f)
        val rim = if (isDark) Color.White.copy(alpha = 0.30f) else Color.Black.copy(alpha = 0.08f)
        Modifier
            .clip(CircleShape)
            .background(fill)
            .border(0.85.dp, rim, CircleShape)
    }

    Box(
        modifier = modifier
            .size(size)
            .bouncyClickable(pressedScale = 0.88f, onClick = onClick)
            .shadow(
                elevation = if (isDark) 12.dp else 7.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.38f),
                spotColor = Color.Black.copy(alpha = 0.38f)
            )
            .then(glassMod),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Floating pill Liquid Glass button with text and optional icon.
 */
@Composable
fun GlassPillButton(
    text: String,
    hazeState: HazeState?,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    contentColor: Color? = null,
    darkOverride: Boolean? = null
) {
    val isDark = darkOverride ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val fg = contentColor ?: if (isDark) Color.White else Color(0xFF111113)

    val glassMod = if (hazeState != null) {
        Modifier.liquidGlass(
            hazeState = hazeState,
            liquidGlassEnabled = liquidGlassEnabled,
            reduceDynamicBlur = reduceDynamicBlur,
            shape = CircleShape,
            darkOverride = darkOverride
        )
    } else {
        val fill = if (isDark) Color(0xFF1C1C1E).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.92f)
        val rim = if (isDark) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.08f)
        Modifier
            .clip(CircleShape)
            .background(fill)
            .border(0.85.dp, rim, CircleShape)
    }

    Row(
        modifier = modifier
            .height(40.dp)
            .bouncyClickable(pressedScale = 0.93f, onClick = onClick)
            .shadow(
                elevation = if (isDark) 10.dp else 6.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.32f)
            )
            .then(glassMod)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(17.dp))
        }
        Text(
            text = text,
            color = fg,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Full-screen Liquid Glass modal overlay styled after BitChord's Switch Account popover.
 */
@Composable
fun LiquidGlassModalOverlay(
    visible: Boolean,
    hazeState: HazeState,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onDismiss: () -> Unit,
    darkOverride: Boolean? = null,
    contentAlignment: Alignment = Alignment.Center,
    cardPadding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(spring(stiffness = 520f)),
        exit = fadeOut(spring(stiffness = 520f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.42f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 20.dp, vertical = 28.dp),
            contentAlignment = contentAlignment
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 28.dp,
                        shape = RoundedCornerShape(28.dp),
                        ambientColor = Color.Black.copy(alpha = 0.55f),
                        spotColor = Color.Black.copy(alpha = 0.55f)
                    )
                    .liquidGlass(
                        hazeState = hazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        shape = RoundedCornerShape(28.dp),
                        darkOverride = darkOverride,
                        elevatedPopover = true
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(cardPadding),
                content = content
            )
        }
    }
}

/**
 * Reusable Liquid Glass Move-to-Folder overlay for both Viewer and Multi-Select batch moves.
 */
@Composable
fun LiquidGlassMoveFolderOverlay(
    visible: Boolean,
    title: String,
    currentParentPath: String?,
    folders: List<Pair<String, File>>,
    hazeState: HazeState,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    darkOverride: Boolean? = null,
    onDismiss: () -> Unit,
    onSelectFolder: (File) -> Unit
) {
    val isDark = darkOverride ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val fg = if (isDark) Color.White else Color(0xFF111113)
    val muted = if (isDark) Color.White.copy(alpha = 0.62f) else Color(0xFF636366)
    val divider = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)

    var showNewFolderInput by remember(visible) { mutableStateOf(false) }
    var newFolderName by remember(visible) { mutableStateOf("") }

    LiquidGlassModalOverlay(
        visible = visible,
        hazeState = hazeState,
        liquidGlassEnabled = liquidGlassEnabled,
        reduceDynamicBlur = reduceDynamicBlur,
        darkOverride = darkOverride,
        onDismiss = onDismiss
    ) {
        Text(
            text = title,
            color = fg,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))

        if (showNewFolderInput) {
            OutlinedTextField(
                value = newFolderName,
                onValueChange = { newFolderName = it },
                label = { Text("Nama folder baru", color = muted) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = fg,
                    unfocusedTextColor = fg,
                    focusedBorderColor = fg.copy(alpha = 0.7f),
                    unfocusedBorderColor = divider,
                    cursorColor = fg
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Batal",
                    color = muted,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .bouncyClickable { showNewFolderInput = false }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(fg)
                        .bouncyClickable {
                            val clean = newFolderName.trim()
                                .filter { it.isLetterOrDigit() || it == ' ' || it == '_' || it == '-' || it == '.' }
                                .trim()
                            if (clean.isNotEmpty()) {
                                val dir = File(
                                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                                    clean
                                )
                                onDismiss()
                                onSelectFolder(dir)
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = "Buat & Pindah",
                        color = if (isDark) Color.Black else Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .bouncyClickable { showNewFolderInput = true }
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.CreateNewFolder, null, tint = fg, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Buat Folder Baru",
                    color = fg,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            HorizontalDivider(thickness = 0.6.dp, color = divider, modifier = Modifier.padding(vertical = 4.dp))
            LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                items(folders, key = { it.second.absolutePath }) { (name, dir) ->
                    val isCurrent = currentParentPath != null && dir.absolutePath == currentParentPath
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .bouncyClickable(enabled = !isCurrent) {
                                onDismiss()
                                onSelectFolder(dir)
                            }
                            .padding(horizontal = 6.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Folder,
                            null,
                            tint = if (isCurrent) muted else fg,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = name,
                                color = if (isCurrent) muted else fg,
                                fontSize = 15.sp,
                                fontWeight = if (isCurrent) FontWeight.Normal else FontWeight.Medium
                            )
                            if (isCurrent) {
                                Text(
                                    text = "Folder saat ini",
                                    color = muted,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    text = "Tutup",
                    color = muted,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .bouncyClickable(onClick = onDismiss)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * Floating Liquid Glass bottom action bar for Multi-Select mode (SF-style iOS icons!).
 */
@Composable
fun FloatingSelectionActionBar(
    hazeState: HazeState,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onShare: () -> Unit,
    onMoveFolder: () -> Unit,
    onHideToVault: () -> Unit,
    onMoveToTrash: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val fg = if (isDark) Color.White else Color(0xFF111113)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .width(296.dp)
                .height(62.dp)
                .shadow(
                    elevation = if (isDark) 22.dp else 12.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.50f)
                )
                .liquidGlass(
                    hazeState = hazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    shape = CircleShape
                )
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SelectionActionItem(IosIcons.Share, "Bagikan", fg, onShare)
            SelectionActionItem(IosIcons.FolderMove, "Pindah", fg, onMoveFolder)
            SelectionActionItem(IosIcons.Lock, "Brankas", fg, onHideToVault)
            SelectionActionItem(IosIcons.Trash, "Hapus", Color(0xFFFF453A), onMoveToTrash)
        }
    }
}

@Composable
private fun SelectionActionItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(CircleShape)
            .bouncyClickable(pressedScale = 0.88f, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

enum class MainTab(val label: String) {
    LIBRARY("Galeri"),
    ALBUMS("Album"),
    SETTINGS("Setelan");

    val icon: ImageVector
        get() = when (this) {
            LIBRARY -> IosIcons.Photos
            ALBUMS -> IosIcons.Albums
            SETTINGS -> IosIcons.Settings
        }
}

/**
 * Compact iOS 26 / BitChord Floating Liquid Glass Dock.
 * - Compact centered capsule (276dp) instead of stretched full-width bar.
 * - Real GPU AGSL edge refraction on the blurred glass backdrop (Android 13+).
 * - Crystal-clear refracting water-drop lens that lifts above the dock on slide
 *   without clipping, and only switches pages smoothly when the finger releases!
 */
@Composable
fun FloatingGlassDock(
    selectedTab: MainTab,
    hazeState: HazeState,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    reduceAnimation: Boolean,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val tabs = MainTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).toFloat()

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(selectedIndex) }
    var lastHapticIdx by remember { mutableIntStateOf(tabs.indexOf(selectedTab)) }
    var dragVelocityBoost by remember { mutableFloatStateOf(0f) }

    val targetFraction = if (isDragging) dragFraction else selectedIndex
    val indicatorFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = if (reduceAnimation) {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
        } else {
            spring(
                dampingRatio = if (isDragging) Spring.DampingRatioNoBouncy else 0.60f,
                stiffness = if (isDragging) Spring.StiffnessHigh else 380f
            )
        },
        label = "dockSlide"
    )

    // Water-drop lens expands past the dock height when sliding (unclipped!)
    val lensScaleX by animateFloatAsState(
        targetValue = if (isDragging && !reduceAnimation) (1.14f + dragVelocityBoost.coerceIn(0f, 0.10f)) else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 440f),
        label = "lensStretchX"
    )
    val lensScaleY by animateFloatAsState(
        targetValue = if (isDragging && !reduceAnimation) 1.26f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 440f),
        label = "lensLiftY"
    )
    val lensGlowAlpha by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "lensGlow"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        // Outer container is UNCLIPPED so the dragged liquid lens can swell slightly beyond 62dp height!
        Box(
            modifier = Modifier
                .width(276.dp)
                .height(62.dp)
        ) {
            // Layer 1: Refracting crystal-clear Liquid Glass capsule backdrop (separated so icons stay razor-sharp!)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(
                        elevation = if (isDark) 24.dp else 14.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.58f else 0.18f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.58f else 0.18f)
                    )
                    .glassRefraction(enabled = liquidGlassEnabled && !reduceDynamicBlur)
                    .liquidGlass(
                        hazeState = hazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        shape = CircleShape
                    )
            )

            // Layer 2: Unclipped sliding crystal lens + interactive SF-style tab icons
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            ) {
                val innerWidthPx = with(density) { maxWidth.toPx() }
                val slotWidthDp = maxWidth / tabs.size
                val slotWidthPx = innerWidthPx / tabs.size

                // Resting soft glass pill vs. crystal-clear water-drop lens while sliding!
                val pillFill = if (isDragging) {
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = if (isDark) 0.22f else 0.55f),
                        0.38f to Color.White.copy(alpha = if (isDark) 0.04f else 0.12f),
                        0.78f to Color.White.copy(alpha = if (isDark) 0.06f else 0.18f),
                        1.0f to Color.White.copy(alpha = if (isDark) 0.18f else 0.48f)
                    )
                } else {
                    if (isDark) {
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.16f),
                                Color.White.copy(alpha = 0.09f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.78f),
                                Color.White.copy(alpha = 0.52f)
                            )
                        )
                    }
                }

                // Prismatic specular rim (iOS 26 liquid droplet edge)
                val lensRim = if (isDragging) {
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF7AD7FF).copy(alpha = 0.72f * lensGlowAlpha + 0.2f),
                            Color.White.copy(alpha = 0.96f),
                            Color(0xFFFFD6B8).copy(alpha = 0.58f * lensGlowAlpha + 0.18f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            if (isDark) Color.White.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.95f),
                            if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f),
                            if (isDark) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.80f)
                        )
                    )
                }

                // Sliding Liquid Lens Droplet
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset((indicatorFraction * slotWidthPx).roundToInt(), 0)
                        }
                        .width(slotWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = lensScaleX
                            scaleY = lensScaleY
                        }
                        .clip(CircleShape)
                        .background(pillFill)
                        .drawBehind {
                            if (isDragging) {
                                // Top curved specular sheen inside the droplet
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        0.0f to Color.White.copy(alpha = if (isDark) 0.36f else 0.68f),
                                        0.42f to Color.Transparent
                                    ),
                                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                                )
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        0.62f to Color.Transparent,
                                        1.0f to Color.White.copy(alpha = if (isDark) 0.22f else 0.45f)
                                    ),
                                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                    style = Stroke(width = 1.8.dp.toPx())
                                )
                            }
                        }
                        .border(
                            width = if (isDragging) 1.35.dp else 0.8.dp,
                            brush = lensRim,
                            shape = CircleShape
                        )
                )

                // Interactive Tab Row — drag scrubs ONLY the lens, release switches the page!
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(tabs.size, slotWidthPx) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    isDragging = true
                                    val f = ((offset.x / slotWidthPx) - 0.5f)
                                        .coerceIn(0f, (tabs.size - 1).toFloat())
                                    dragFraction = f
                                    dragVelocityBoost = 0.04f
                                    val idx = f.roundToInt().coerceIn(0, tabs.lastIndex)
                                    lastHapticIdx = idx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    val f = ((change.position.x / slotWidthPx) - 0.5f)
                                        .coerceIn(0f, (tabs.size - 1).toFloat())
                                    dragFraction = f
                                    dragVelocityBoost = (abs(dragAmount) / 24f).coerceIn(0f, 0.10f)
                                    val idx = f.roundToInt().coerceIn(0, tabs.lastIndex)
                                    if (idx != lastHapticIdx) {
                                        lastHapticIdx = idx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onDragEnd = {
                                    val finalIdx = dragFraction.roundToInt().coerceIn(0, tabs.lastIndex)
                                    isDragging = false
                                    dragVelocityBoost = 0f
                                    if (tabs[finalIdx] != selectedTab) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onSelect(tabs[finalIdx])
                                    }
                                },
                                onDragCancel = {
                                    isDragging = false
                                    dragVelocityBoost = 0f
                                }
                            )
                        }
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        val proximity = (1f - abs(indicatorFraction - idx)).coerceIn(0f, 1f)
                        val isHighlighted = proximity > 0.52f
                        val inactiveColor = MaterialTheme.colorScheme.onBackground.copy(
                            alpha = if (isDark) 0.78f else 0.65f
                        )
                        val tint = if (isHighlighted) IosAccentBlue else inactiveColor
                        val magnify = if (isDragging) 1f + (0.16f * proximity) else 0.96f + (0.06f * proximity)

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .bouncyClickable(pressedScale = 0.92f) {
                                    onSelect(tab)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = magnify
                                        scaleY = magnify
                                    }
                            )
                            Text(
                                text = tab.label,
                                color = tint,
                                fontSize = 10.sp,
                                fontWeight = if (isHighlighted) FontWeight.SemiBold else FontWeight.Medium,
                                lineHeight = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.graphicsLayer {
                                    val ts = if (isDragging) 1f + (0.06f * proximity) else 1f
                                    scaleX = ts
                                    scaleY = ts
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
