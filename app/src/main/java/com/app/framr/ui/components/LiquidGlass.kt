package com.app.framr.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.os.Environment
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.geometry.Offset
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
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Android 13+ (API 33+) AGSL RuntimeShader for the iOS 26 / BitChord dock capsule:
 * - Rec.709 color vibrancy boost (1.28x) so photos & colors behind the glass glow vividly
 * - Smooth capsule-SDF edge refraction along the outer 15px glass rim
 * - Subtle 45-degree top-left / bottom-right directional specular catchlight
 */
private const val LIQUID_DOCK_AGSL = """
    uniform shader inputShader;
    uniform float2 resolution;

    float sdCapsule(float2 p, float2 halfSize) {
        float r = min(halfSize.x, halfSize.y);
        float2 q = abs(p) - (halfSize - float2(r));
        return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
    }

    half3 boostVibrancy(half3 c, float sat) {
        half luma = dot(c, half3(0.2126, 0.7152, 0.0722));
        return clamp(mix(half3(luma), c, half(sat)), half3(0.0), half3(1.0));
    }

    half4 main(float2 fragCoord) {
        float2 halfSize = resolution * 0.5;
        float2 p = fragCoord - halfSize;
        float d = sdCapsule(p, halfSize);

        float rimBand = clamp(1.0 - (-d / 15.0), 0.0, 1.0);
        float refractCurve = rimBand * rimBand;

        float2 dir = length(p) > 0.001 ? normalize(p) : float2(0.0);
        float2 shift = dir * (refractCurve * 8.0);
        float2 chroma = dir * (refractCurve * 1.4);

        float2 cR = clamp(fragCoord - shift - chroma, float2(0.0), resolution - float2(1.0));
        float2 cG = clamp(fragCoord - shift,          float2(0.0), resolution - float2(1.0));
        float2 cB = clamp(fragCoord - shift + chroma, float2(0.0), resolution - float2(1.0));

        half r = inputShader.eval(cR).r;
        half g = inputShader.eval(cG).g;
        half b = inputShader.eval(cB).b;
        half a = inputShader.eval(cG).a;

        half3 rgb = boostVibrancy(half3(r, g, b), 1.28);

        // 45-degree directional light catchlight on curved glass rim
        float2 lightDir = normalize(float2(-0.7, -0.7));
        float spec = pow(max(dot(dir, lightDir), 0.0), 2.0) * 0.14 +
                     pow(max(dot(dir, -lightDir), 0.0), 2.5) * 0.09;
        float lift = refractCurve * (0.05 + spec);
        return half4(clamp(rgb + half3(lift), half3(0.0), half3(1.0)), a);
    }
"""

/**
 * Android 13+ (API 33+) AGSL RuntimeShader for the active iOS 26 Liquid Glass water-drop lens:
 * - Convex magnification (1.09x) in the crystal-clear center
 * - Strong Snell-like meniscus refraction along the outer 22px curved edge
 * - Real RGB chromatic dispersion (cyan/amber prismatic fringe at the droplet rim)
 * - 45-degree specular rim highlight
 */
private const val LIQUID_LENS_DROPLET_AGSL = """
    uniform shader inputShader;
    uniform float2 resolution;

    float sdCapsule(float2 p, float2 halfSize) {
        float r = min(halfSize.x, halfSize.y);
        float2 q = abs(p) - (halfSize - float2(r));
        return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
    }

    half3 boostVibrancy(half3 c, float sat) {
        half luma = dot(c, half3(0.2126, 0.7152, 0.0722));
        return clamp(mix(half3(luma), c, half(sat)), half3(0.0), half3(1.0));
    }

    half4 main(float2 fragCoord) {
        float2 halfSize = resolution * 0.5;
        float2 p = fragCoord - halfSize;
        float d = sdCapsule(p, halfSize);

        // Gentle convex magnification at the center + strong curved meniscus at the outer 22px rim
        float rimBand = clamp(1.0 - (-d / 22.0), 0.0, 1.0);
        float refractCurve = rimBand * rimBand * rimBand;

        float2 dir = length(p) > 0.001 ? normalize(p) : float2(0.0);
        // Magnify inward toward center (1.09x) + refract strongly at curved meniscus
        float2 magCoord = halfSize + p * 0.915;
        float2 shift = dir * (refractCurve * 15.5);
        float2 chroma = dir * (refractCurve * 3.8);

        float2 cR = clamp(magCoord - shift - chroma, float2(0.0), resolution - float2(1.0));
        float2 cG = clamp(magCoord - shift,          float2(0.0), resolution - float2(1.0));
        float2 cB = clamp(magCoord - shift + chroma, float2(0.0), resolution - float2(1.0));

        half r = inputShader.eval(cR).r;
        half g = inputShader.eval(cG).g;
        half b = inputShader.eval(cB).b;
        half a = inputShader.eval(cG).a;

        half3 rgb = boostVibrancy(half3(r, g, b), 1.34);

        // Crisp 45-degree specular rim on the water-drop lens
        float2 lightDir = normalize(float2(-0.72, -0.69));
        float specTopLeft = pow(max(dot(dir, lightDir), 0.0), 2.2) * 0.34;
        float specBotRight = pow(max(dot(dir, -lightDir), 0.0), 2.6) * 0.22;
        float lift = refractCurve * (0.10 + specTopLeft + specBotRight) + 0.03;

        return half4(clamp(rgb + half3(lift), half3(0.0), half3(1.0)), a);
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
 * Applies real GPU AGSL refraction shader on Android 13+ (API 33+) when Liquid Glass is active.
 */
@Composable
fun Modifier.glassRefraction(
    enabled: Boolean,
    shaderSource: String = LIQUID_DOCK_AGSL
): Modifier {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return this
    var size by remember { mutableStateOf(IntSize.Zero) }
    val shader = remember(shaderSource) { runCatching { RuntimeShader(shaderSource) }.getOrNull() }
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
 * Low-haze optical clarity (6dp on floating glass controls, 20dp on elevated modals)
 * with 45-degree directional specular rim lighting.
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

    val baseTint = if (isDark) Color(0xFF0A0A0E) else Color(0xFFFFFFFF)
    val tintAlpha = if (useRealBlur) {
        if (elevatedPopover) {
            if (isDark) 0.48f else 0.72f
        } else {
            if (isDark) 0.12f else 0.22f
        }
    } else {
        if (isDark) 0.88f else 0.94f
    }

    // 45-degree iOS 26 directional specular rim (bright top-left & bottom-right catchlights)
    val rimBrush = if (isDark) {
        Brush.linearGradient(
            0.0f to Color.White.copy(alpha = 0.52f),
            0.22f to Color.White.copy(alpha = 0.16f),
            0.50f to Color.White.copy(alpha = 0.06f),
            0.78f to Color.White.copy(alpha = 0.18f),
            1.0f to Color.White.copy(alpha = 0.38f),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    } else {
        Brush.linearGradient(
            0.0f to Color.White.copy(alpha = 0.98f),
            0.30f to Color.White.copy(alpha = 0.55f),
            0.65f to Color.Black.copy(alpha = 0.06f),
            1.0f to Color.White.copy(alpha = 0.85f),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }

    val outerStroke = if (isDark) Color.Black.copy(alpha = 0.36f) else Color.Black.copy(alpha = 0.07f)

    val blurMod = if (useRealBlur) {
        this
            .clip(shape)
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = baseTint,
                    tint = HazeTint(baseTint.copy(alpha = tintAlpha)),
                    blurRadius = if (elevatedPopover) 20.dp else 6.dp,
                    noiseFactor = 0f
                )
            )
    } else {
        this
            .clip(shape)
            .background(baseTint.copy(alpha = tintAlpha))
    }

    return blurMod
        .border(width = 0.85.dp, brush = rimBrush, shape = shape)
        .border(width = 0.35.dp, color = outerStroke, shape = shape)
}

/**
 * Floating circular Liquid Glass icon button (matches BitChord's top-left back & top-right more buttons).
 * Generous 44dp circle with bold, optically dead-center 23dp SF-style icon.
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
    iconSize: Dp = 23.dp,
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
 * Authentic BitChord-calibrated Liquid Glass Dock powered by io.github.kyant0:backdrop!
 * - CRITICAL: Uses layout Modifier.offset { IntOffset(...) } (NOT graphicsLayer translationX) so
 *   Backdrop's sampling matrix tracks the lens accurately across every tab pixel!
 * - Compact capsule (292dp x 64dp) with rounded juicy water-drop lens proportions.
 * - True fluid liquid bounce & velocity-driven jelly stretch on slide and release.
 */
@Composable
fun FloatingGlassDock(
    selectedTab: MainTab,
    backdrop: Backdrop,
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
    val scope = rememberCoroutineScope()
    val tabs = MainTab.entries
    val selectedIndex = tabs.indexOf(selectedTab)

    val indicatorAnim = remember { Animatable(selectedIndex.toFloat()) }
    val dropletAnim = remember { Animatable(0f) }
    val scaleXAnim = remember { Animatable(1f) }
    val scaleYAnim = remember { Animatable(1f) }

    var isTouching by remember { mutableStateOf(false) }
    var highlightedIdx by remember { mutableIntStateOf(selectedIndex) }
    var liveDragFraction by remember { mutableFloatStateOf(selectedIndex.toFloat()) }

    LaunchedEffect(selectedIndex, isTouching) {
        if (!isTouching) {
            highlightedIdx = selectedIndex
            indicatorAnim.animateTo(
                targetValue = selectedIndex.toFloat(),
                animationSpec = if (reduceAnimation) {
                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
                } else {
                    spring(dampingRatio = 0.56f, stiffness = 360f)
                }
            )
            liveDragFraction = indicatorAnim.value
        }
    }

    val useRealGlass = liquidGlassEnabled && !reduceDynamicBlur
    val tabsBackdrop = rememberLayerBackdrop()
    val combinedBackdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        // Compact centered capsule matching BitChord's balanced floating dock proportions
        Box(
            modifier = Modifier
                .width(292.dp)
                .height(64.dp)
        ) {
            // Layer 1: Crystal-clear Liquid Glass Dock Capsule
            val capsuleMod = if (useRealGlass) {
                Modifier
                    .fillMaxSize()
                    .shadow(
                        elevation = if (isDark) 22.dp else 12.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.50f else 0.14f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.50f else 0.14f)
                    )
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { CircleShape },
                        effects = {
                            vibrancy()
                            blur(5.dp.toPx())
                            lens(
                                refractionHeight = 14.dp.toPx(),
                                refractionAmount = 20.dp.toPx(),
                                chromaticAberration = false
                            )
                        },
                        onDrawSurface = {
                            drawRect(
                                if (isDark) Color(0xFF141418).copy(alpha = 0.18f)
                                else Color.White.copy(alpha = 0.30f)
                            )
                        }
                    )
                    .border(
                        width = 0.85.dp,
                        brush = Brush.verticalGradient(
                            if (isDark) listOf(
                                Color.White.copy(alpha = 0.44f),
                                Color.White.copy(alpha = 0.10f),
                                Color.White.copy(alpha = 0.28f)
                            ) else listOf(
                                Color.White.copy(alpha = 0.92f),
                                Color.Black.copy(alpha = 0.06f),
                                Color.White.copy(alpha = 0.74f)
                            )
                        ),
                        shape = CircleShape
                    )
            } else {
                Modifier
                    .fillMaxSize()
                    .shadow(
                        elevation = if (isDark) 18.dp else 10.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.48f else 0.14f)
                    )
                    .liquidGlass(
                        hazeState = hazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        shape = CircleShape
                    )
            }
            Box(modifier = capsuleMod)

            // Layer 2 & 3: Tab Slots (captured into tabsBackdrop) + Accurate Offset Water-Drop Lens
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            ) {
                val innerWidthPx = with(density) { maxWidth.toPx() }
                val innerHeightPx = with(density) { maxHeight.toPx() }
                val slotWidthDp = maxWidth / tabs.size
                val slotWidthPx = innerWidthPx / tabs.size

                // Sibling A: Idle pill + crisp SF-style tab icons/labels captured into tabsBackdrop
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(tabsBackdrop)
                ) {
                    // Clean, airy, borderless active pill while idle
                    Box(
                        modifier = Modifier
                            .offset {
                                val f = if (isTouching) liveDragFraction else indicatorAnim.value
                                IntOffset((f * slotWidthPx).roundToInt(), 0)
                            }
                            .width(slotWidthDp)
                            .fillMaxHeight()
                            .graphicsLayer {
                                alpha = (1f - dropletAnim.value).coerceIn(0f, 1f)
                            }
                            .clip(CircleShape)
                            .background(
                                if (isDark) Color.White.copy(alpha = 0.16f)
                                else Color.Black.copy(alpha = 0.08f)
                            )
                    )

                    Row(modifier = Modifier.fillMaxSize()) {
                        tabs.forEachIndexed { idx, tab ->
                            val isHighlighted = idx == highlightedIdx
                            val inactiveColor = MaterialTheme.colorScheme.onBackground.copy(
                                alpha = if (isDark) 0.86f else 0.68f
                            )
                            val tint = if (isHighlighted) IosAccentBlue else inactiveColor

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = tint,
                                    modifier = Modifier.size(23.dp)
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = tab.label,
                                    color = tint,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isHighlighted) FontWeight.SemiBold else FontWeight.Medium,
                                    lineHeight = 12.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Sibling B: REAL Kyant0 Backdrop Water-Drop Lens using LAYOUT offset so sampling
                // matches the exact icon & photo directly underneath the lens!
                val lensWidthDp = (slotWidthDp - 8.dp).coerceAtLeast(68.dp)
                val lensBaseInsetPx = with(density) { ((slotWidthDp - lensWidthDp) / 2f).toPx() }
                val lensWidthPx = with(density) { lensWidthDp.toPx() }

                val dropletMod = if (useRealGlass) {
                    Modifier
                        .offset {
                            val f = if (isTouching) liveDragFraction else indicatorAnim.value
                            val sx = scaleXAnim.value
                            val sy = scaleYAnim.value
                            val centerX = f * slotWidthPx + lensBaseInsetPx
                            // Center-pivot compensation for scale so droplet swells evenly in all directions
                            val compX = (1f - sx) * lensWidthPx * 0.5f
                            val compY = (1f - sy) * innerHeightPx * 0.5f
                            IntOffset(
                                (centerX + compX).roundToInt(),
                                compY.roundToInt()
                            )
                        }
                        .width(lensWidthDp)
                        .fillMaxHeight()
                        .drawBackdrop(
                            backdrop = combinedBackdrop,
                            shape = { CircleShape },
                            effects = {
                                vibrancy()
                                blur(0.dp.toPx())
                                lens(
                                    refractionHeight = 10.dp.toPx(),
                                    refractionAmount = 16.dp.toPx(),
                                    depthEffect = true,
                                    chromaticAberration = true
                                )
                            },
                            layerBlock = {
                                scaleX = scaleXAnim.value
                                scaleY = scaleYAnim.value
                                alpha = dropletAnim.value.coerceIn(0f, 1f)
                            },
                            onDrawSurface = {
                                drawRect(
                                    Color.White.copy(
                                        alpha = (if (isDark) 0.10f else 0.20f)
                                    )
                                )
                            }
                        )
                        .graphicsLayer {
                            // Sync specular rim outline with droplet scale & visibility
                            scaleX = scaleXAnim.value
                            scaleY = scaleYAnim.value
                            alpha = dropletAnim.value.coerceIn(0f, 1f)
                        }
                        .border(
                            width = 1.1.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.88f),
                                    Color.White.copy(alpha = 0.22f),
                                    Color.White.copy(alpha = 0.62f)
                                )
                            ),
                            shape = CircleShape
                        )
                } else {
                    Modifier
                        .offset {
                            val f = if (isTouching) liveDragFraction else indicatorAnim.value
                            IntOffset((f * slotWidthPx + lensBaseInsetPx).roundToInt(), 0)
                        }
                        .width(lensWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = scaleXAnim.value
                            scaleY = scaleYAnim.value
                            alpha = dropletAnim.value.coerceIn(0f, 1f)
                        }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                        .border(1.dp, Color.White.copy(alpha = 0.58f), CircleShape)
                }
                Box(modifier = dropletMod)

                // Sibling C: Fluid instant-touch & bounce gesture overlay (switches ONLY on release!)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(tabs.size, slotWidthPx, selectedTab, reduceAnimation) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                isTouching = true
                                var currentF = ((down.position.x / slotWidthPx) - 0.5f)
                                    .coerceIn(0f, (tabs.size - 1).toFloat())
                                liveDragFraction = currentF
                                highlightedIdx = currentF.roundToInt().coerceIn(0, tabs.lastIndex)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                                scope.launch {
                                    dropletAnim.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 500f))
                                }
                                if (!reduceAnimation) {
                                    scope.launch {
                                        scaleXAnim.animateTo(1.12f, spring(dampingRatio = 0.48f, stiffness = 420f))
                                    }
                                    scope.launch {
                                        scaleYAnim.animateTo(1.26f, spring(dampingRatio = 0.48f, stiffness = 420f))
                                    }
                                }

                                var lastX = down.position.x
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        val finalIdx = currentF.roundToInt().coerceIn(0, tabs.lastIndex)
                                        scope.launch { indicatorAnim.snapTo(currentF) }
                                        isTouching = false
                                        scope.launch {
                                            dropletAnim.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 460f))
                                        }
                                        scope.launch {
                                            scaleXAnim.animateTo(1f, spring(dampingRatio = 0.50f, stiffness = 380f))
                                        }
                                        scope.launch {
                                            scaleYAnim.animateTo(1f, spring(dampingRatio = 0.50f, stiffness = 380f))
                                        }
                                        scope.launch {
                                            indicatorAnim.animateTo(
                                                finalIdx.toFloat(),
                                                spring(dampingRatio = 0.56f, stiffness = 360f)
                                            )
                                        }
                                        if (tabs[finalIdx] != selectedTab) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onSelect(tabs[finalIdx])
                                        }
                                        break
                                    }
                                    val dx = change.position.x - lastX
                                    lastX = change.position.x
                                    currentF = ((change.position.x / slotWidthPx) - 0.5f)
                                        .coerceIn(0f, (tabs.size - 1).toFloat())
                                    liveDragFraction = currentF

                                    if (!reduceAnimation) {
                                        val stretch = (abs(dx) / 14f).coerceIn(0f, 0.16f)
                                        scope.launch {
                                            scaleXAnim.animateTo(1.12f + stretch, spring(dampingRatio = 0.52f, stiffness = 540f))
                                        }
                                        scope.launch {
                                            scaleYAnim.animateTo(1.26f - (stretch * 0.35f), spring(dampingRatio = 0.52f, stiffness = 540f))
                                        }
                                    }

                                    val idx = currentF.roundToInt().coerceIn(0, tabs.lastIndex)
                                    if (idx != highlightedIdx) {
                                        highlightedIdx = idx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    change.consume()
                                }
                                isTouching = false
                            }
                        }
                )
            }
        }
    }
}
