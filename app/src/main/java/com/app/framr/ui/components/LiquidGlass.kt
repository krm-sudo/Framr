package com.app.framr.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.os.Environment
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.app.framr.data.AlbumFolder
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.app.framr.ui.i18n.LocalStrings
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.hypot
import kotlin.math.tanh
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.ShaderBrush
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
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
import dev.chrisbanes.haze.hazeSource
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
    pressedScale: Float = 0.88f,
    hapticTick: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val targetX = if (pressed && enabled) (pressedScale + 0.035f).coerceAtMost(0.97f) else 1f
    val targetY = if (pressed && enabled) (pressedScale - 0.025f).coerceAtLeast(0.78f) else 1f
    val scaleXAnim by animateFloatAsState(
        targetValue = targetX,
        animationSpec = spring(dampingRatio = 0.40f, stiffness = 330f),
        label = "liquidBounceX"
    )
    val scaleYAnim by animateFloatAsState(
        targetValue = targetY,
        animationSpec = spring(dampingRatio = 0.38f, stiffness = 310f),
        label = "liquidBounceY"
    )
    val pressAlpha by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.90f else 1f,
        animationSpec = tween(durationMillis = if (pressed) 80 else 200),
        label = "bouncyAlpha"
    )
    this
        .graphicsLayer {
            scaleX = scaleXAnim
            scaleY = scaleYAnim
            alpha = pressAlpha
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
 * iOS 26 / Liquid Glass omnidirectional press-and-drag elastic jelly modifier:
 * Pressing swells the glass droplet; holding and dragging in any direction rubber-bands
 * the button toward your finger with volume-conserving squash & stretch; releasing
 * wobbles it cleanly back into place with spring physics and triggers onClick if not dragged away.
 */
fun Modifier.liquidElasticInteractive(
    enabled: Boolean = true,
    maxDragDp: Dp = 9.5.dp,
    hapticTick: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val maxPx = with(density) { maxDragDp.toPx() }
    val tapSlopPx = with(density) { 46.dp.toPx() }
    val dragConsumeSlopPx = with(density) { 6.dp.toPx() }

    val tx = remember { Animatable(0f) }
    val ty = remember { Animatable(0f) }
    val sx = remember { Animatable(1f) }
    val sy = remember { Animatable(1f) }

    val latestOnClick = rememberUpdatedState(onClick)
    val latestEnabled = rememberUpdatedState(enabled)

    this
        .graphicsLayer {
            translationX = tx.value
            translationY = ty.value
            scaleX = sx.value
            scaleY = sy.value
        }
        .pointerInput(maxPx) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (!latestEnabled.value) return@awaitEachGesture

                val startPos = down.position
                var totalDx = 0f
                var totalDy = 0f

                // Initial juicy liquid swell on finger contact
                scope.launch {
                    launch { sx.animateTo(1.07f, spring(dampingRatio = 0.52f, stiffness = 460f)) }
                    launch { sy.animateTo(1.07f, spring(dampingRatio = 0.52f, stiffness = 460f)) }
                }

                var pointerId = down.id
                var cancelled = false
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                    if (!change.pressed) {
                        if (change.isConsumed) cancelled = true
                        break
                    }
                    totalDx = change.position.x - startPos.x
                    totalDy = change.position.y - startPos.y

                    val dist = hypot(totalDx.toDouble(), totalDy.toDouble()).toFloat()
                    if (dist > dragConsumeSlopPx) {
                        change.consume()
                    }

                    // Rubber-band damping in all directions (soft viscous resistance)
                    val rx = (maxPx * tanh((totalDx / (maxPx * 2.1f)).toDouble())).toFloat()
                    val ry = (maxPx * tanh((totalDy / (maxPx * 2.1f)).toDouble())).toFloat()
                    val nx = (abs(rx) / maxPx).coerceIn(0f, 1f)
                    val ny = (abs(ry) / maxPx).coerceIn(0f, 1f)

                    // Volume-conserving liquid squash & stretch along drag axis
                    val targetSx = (1.06f + 0.14f * nx - 0.065f * ny).coerceIn(0.92f, 1.20f)
                    val targetSy = (1.06f + 0.14f * ny - 0.065f * nx).coerceIn(0.92f, 1.20f)

                    scope.launch {
                        tx.snapTo(rx)
                        ty.snapTo(ry)
                        sx.snapTo(targetSx)
                        sy.snapTo(targetSy)
                    }
                }

                // Elastic jelly spring-back wobble on release
                val springSpec = spring<Float>(dampingRatio = 0.40f, stiffness = 360f)
                scope.launch {
                    launch { tx.animateTo(0f, springSpec) }
                    launch { ty.animateTo(0f, springSpec) }
                    launch { sx.animateTo(1f, springSpec) }
                    launch { sy.animateTo(1f, springSpec) }
                }

                val releaseDist = hypot(totalDx.toDouble(), totalDy.toDouble()).toFloat()
                if (!cancelled && releaseDist <= tapSlopPx) {
                    if (hapticTick) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    latestOnClick.value()
                }
            }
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
/**
 * Shared Kyant0 LayerBackdrop so EVERY floating button & pill across Framr gets the exact same
 * refractive Liquid Glass lensing effect as the Search orb.
 */
val LocalLiquidBackdrop = staticCompositionLocalOf<Backdrop?> { null }

@Composable
fun Modifier.liquidGlass(
    hazeState: HazeState?,
    liquidGlassEnabled: Boolean = true,
    reduceDynamicBlur: Boolean = false,
    shape: Shape = CircleShape,
    darkOverride: Boolean? = null,
    elevatedPopover: Boolean = false
): Modifier {
    val bgColor = MaterialTheme.colorScheme.background
    val isDark = darkOverride ?: (bgColor.luminance() < 0.5f)
    val useRealBlur = liquidGlassEnabled && !reduceDynamicBlur
    val sharedBackdrop = LocalLiquidBackdrop.current

    // Adaptive glass surface tint: follows the user's grey/darkness theme instead of hardcoded pitch black!
    val adaptiveDarkTint = if (darkOverride == true) {
        Color(0xFF1A1A20)
    } else {
        Color(
            red = (bgColor.red * 0.72f + 0.14f).coerceIn(0f, 1f),
            green = (bgColor.green * 0.72f + 0.14f).coerceIn(0f, 1f),
            blue = (bgColor.blue * 0.72f + 0.16f).coerceIn(0f, 1f),
            alpha = 1f
        )
    }
    val baseTint = if (isDark) adaptiveDarkTint else Color(0xFFFFFFFF)

    // 45-degree iOS 26 directional specular rim (shape-accurate for both orbs and rounded popover cards!)
    val kyantRimBrush = if (isDark) {
        Brush.linearGradient(
            0.0f to Color.White.copy(alpha = if (elevatedPopover) 0.44f else 0.52f),
            0.24f to Color.White.copy(alpha = 0.14f),
            0.50f to Color.White.copy(alpha = 0.05f),
            0.78f to Color.White.copy(alpha = 0.16f),
            1.0f to Color.White.copy(alpha = if (elevatedPopover) 0.34f else 0.38f),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    } else {
        Brush.linearGradient(
            0.0f to Color.White.copy(alpha = 0.96f),
            0.30f to Color.White.copy(alpha = 0.50f),
            0.65f to Color.Black.copy(alpha = 0.06f),
            1.0f to Color.White.copy(alpha = 0.84f),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }

    // Authentic Kyant0 Refractive Liquid Glass (both floating orbs AND frosted popover menus!)
    if (useRealBlur && sharedBackdrop != null) {
        val surfaceTintColor = if (elevatedPopover) {
            if (isDark) baseTint.copy(alpha = 0.56f) else Color.White.copy(alpha = 0.68f)
        } else {
            if (isDark) baseTint.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.28f)
        }
        val blurDp = if (elevatedPopover) 22.dp else 8.dp
        val lensDp = if (elevatedPopover) 14.dp else 20.dp
        val baseMod = this
            .clip(shape)
            .drawBackdrop(
                backdrop = sharedBackdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(blurDp.toPx())
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        lens(
                            refractionHeight = lensDp.toPx(),
                            refractionAmount = lensDp.toPx(),
                            depthEffect = true,
                            chromaticAberration = true
                        )
                    }
                },
                onDrawSurface = {
                    drawRect(color = surfaceTintColor, size = size)
                }
            )
        return if (elevatedPopover) {
            baseMod.border(width = 0.85.dp, brush = kyantRimBrush, shape = shape)
        } else {
            baseMod.bitChordDockHighlight(isDark = isDark)
        }
    }

    val tintAlpha = if (useRealBlur) {
        if (elevatedPopover) {
            if (isDark) 0.74f else 0.86f
        } else {
            if (isDark) 0.28f else 0.34f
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

    val outerStroke = if (isDark) Color.Black.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.07f)

    val blurMod = if (useRealBlur && hazeState != null) {
        this
            .clip(shape)
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = baseTint,
                    tint = HazeTint(baseTint.copy(alpha = tintAlpha)),
                    blurRadius = if (elevatedPopover) 28.dp else 8.dp,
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
    size: Dp = 48.dp,
    iconSize: Dp = 25.dp,
    darkOverride: Boolean? = null,
    iconTintOverride: Color? = null
) {
    val isDark = darkOverride ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val iconTint = iconTintOverride ?: if (isDark) Color.White else Color(0xFF111113)

    val glassMod = Modifier.liquidGlass(
        hazeState = hazeState,
        liquidGlassEnabled = liquidGlassEnabled,
        reduceDynamicBlur = reduceDynamicBlur,
        shape = CircleShape,
        darkOverride = darkOverride
    )

    Box(
        modifier = modifier
            .size(size)
            .liquidElasticInteractive(maxDragDp = 9.5.dp, onClick = onClick)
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

    val glassMod = Modifier.liquidGlass(
        hazeState = hazeState,
        liquidGlassEnabled = liquidGlassEnabled,
        reduceDynamicBlur = reduceDynamicBlur,
        shape = CircleShape,
        darkOverride = darkOverride
    )

    Row(
        modifier = modifier
            .height(44.dp)
            .liquidElasticInteractive(maxDragDp = 8.dp, onClick = onClick)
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
        enter = fadeIn(tween(150)) + scaleIn(
            initialScale = 0.90f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f)
        ),
        exit = fadeOut(tween(120)) + scaleOut(
            targetScale = 0.93f,
            animationSpec = tween(120)
        )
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
 * Reusable iOS 26 Liquid Glass confirmation dialog to guard against accidental
 * Trash, Permanent Delete, and Move-to-Folder actions.
 */
@Composable
fun LiquidGlassConfirmOverlay(
    visible: Boolean,
    title: String,
    message: String,
    confirmLabel: String = "Lanjutkan",
    cancelLabel: String = "Batal",
    isDestructive: Boolean = false,
    hazeState: HazeState,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    darkOverride: Boolean? = null,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val isDark = darkOverride ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val fg = if (isDark) Color.White else Color(0xFF111113)
    val muted = if (isDark) Color.White.copy(alpha = 0.68f) else Color(0xFF636366)
    val pillBg = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.07f)
    val pillBorder = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.09f)
    val confirmBg = if (isDestructive) Color(0xFFFF453A) else fg
    val confirmFg = if (isDestructive) Color.White else (if (isDark) Color.Black else Color.White)

    LiquidGlassModalOverlay(
        visible = visible,
        hazeState = hazeState,
        liquidGlassEnabled = liquidGlassEnabled,
        reduceDynamicBlur = reduceDynamicBlur,
        darkOverride = darkOverride,
        cardPadding = 22.dp,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                color = fg,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(7.dp))
            Text(
                text = message,
                color = muted,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(pillBg)
                        .border(0.8.dp, pillBorder, CircleShape)
                        .bouncyClickable(onClick = onDismiss)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = cancelLabel,
                        color = fg,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(
                            if (isDestructive) Color(0xFFFF3B30).copy(alpha = 0.88f) else confirmBg
                        )
                        .border(
                            0.8.dp,
                            if (isDestructive) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.16f),
                            CircleShape
                        )
                        .bouncyClickable {
                            onDismiss()
                            onConfirm()
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = confirmLabel,
                        color = confirmFg,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Reusable iOS 26 Liquid Glass Move-to-Folder overlay synced directly with detected Albums.
 * Styled after a visual 2-column album picker with cover thumbnails, item counts, sort toggle,
 * and an inline "Folder Baru" tile.
 */
@Composable
fun LiquidGlassMoveFolderOverlay(
    visible: Boolean,
    title: String,
    currentParentPath: String?,
    albums: List<AlbumFolder>,
    hazeState: HazeState,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    darkOverride: Boolean? = null,
    onDismiss: () -> Unit,
    onSelectFolder: (File) -> Unit
) {
    val context = LocalContext.current
    val isDark = darkOverride ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val fg = if (isDark) Color.White else Color(0xFF111113)
    val muted = if (isDark) Color.White.copy(alpha = 0.62f) else Color(0xFF636366)
    val divider = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
    val tileSurface = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)
    val tileBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)

    var showNewFolderInput by remember(visible) { mutableStateOf(false) }
    var newFolderName by remember(visible) { mutableStateOf("") }
    var sortByName by remember(visible) { mutableStateOf(false) }
    var pendingMoveTarget by remember(visible) { mutableStateOf<Pair<String, File>?>(null) }

    val validAlbums = remember(albums, sortByName) {
        val base = albums.mapNotNull { album ->
            val dir = File(album.coverItem.path).parentFile ?: return@mapNotNull null
            val lower = dir.absolutePath.lowercase()
            if (lower.contains("/framr_trash") || lower.contains("/.framr_trash") || lower.contains("/framr_vault")) {
                return@mapNotNull null
            }
            album to dir
        }
        if (sortByName) base.sortedBy { it.first.name.lowercase() }
        else base.sortedByDescending { it.first.coverItem.dateModifiedSec }
    }

    LiquidGlassModalOverlay(
        visible = visible,
        hazeState = hazeState,
        liquidGlassEnabled = liquidGlassEnabled,
        reduceDynamicBlur = reduceDynamicBlur,
        darkOverride = darkOverride,
        cardPadding = 18.dp,
        onDismiss = onDismiss
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = fg,
                    fontSize = 18.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!showNewFolderInput) {
                    val currentFolderName = remember(currentParentPath) {
                        currentParentPath?.let { File(it).name }?.takeIf { it.isNotBlank() }
                    }
                    Text(
                        text = if (currentFolderName != null) {
                            "Saat ini di: $currentFolderName · ${validAlbums.size} folder"
                        } else {
                            "${validAlbums.size} folder dari Album"
                        },
                        color = if (currentFolderName != null) fg.copy(alpha = 0.78f) else muted,
                        fontSize = 12.5.sp,
                        fontWeight = if (currentFolderName != null) FontWeight.Medium else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!showNewFolderInput) {
                Spacer(Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(tileSurface)
                        .border(0.7.dp, tileBorder, CircleShape)
                        .bouncyClickable { sortByName = !sortByName }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapVert,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (sortByName) "A–Z" else "Terbaru",
                        color = fg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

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
                                pendingMoveTarget = clean to dir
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
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // First tile: Create New Folder
                item(key = "__create_new__", contentType = "new_folder") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClickable { showNewFolderInput = true }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(tileSurface)
                                .border(0.8.dp, tileBorder, RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Folder Baru",
                                tint = fg,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Text(
                            text = "Folder Baru",
                            color = fg,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        Text(
                            text = "Buat baru",
                            color = muted,
                            fontSize = 11.5.sp,
                            maxLines = 1
                        )
                    }
                }

                // Album tiles synced directly with Albums tab
                gridItems(
                    items = validAlbums,
                    key = { (album, dir) -> "${album.name}::${dir.absolutePath}" },
                    contentType = { "album_pick" }
                ) { (album, dir) ->
                    val isCurrent = currentParentPath != null && dir.absolutePath == currentParentPath
                    val req = remember(album.coverItem.uri) {
                        ImageRequest.Builder(context)
                            .data(album.coverItem.uri)
                            .size(320)
                            .precision(Precision.INEXACT)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .build()
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = if (isCurrent) 0.58f else 1f }
                            .bouncyClickable(enabled = !isCurrent) {
                                pendingMoveTarget = album.name to dir
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(tileSurface)
                                .border(0.6.dp, tileBorder, RoundedCornerShape(18.dp))
                        ) {
                            AsyncImage(
                                model = req,
                                contentDescription = album.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (isCurrent) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(8.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.68f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "Saat ini",
                                        color = Color.White,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        Text(
                            text = album.name,
                            color = fg,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        Text(
                            text = "${album.count} item",
                            color = muted,
                            fontSize = 11.5.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(tileSurface)
                        .border(0.7.dp, tileBorder, CircleShape)
                        .bouncyClickable(onClick = onDismiss)
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Tutup",
                        color = fg,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    val target = pendingMoveTarget
    LiquidGlassConfirmOverlay(
        visible = visible && target != null,
        title = "Pindahkan ke Folder?",
        message = if (target != null) "Yakin ingin memindahkan ke folder \"${target.first}\"?" else "",
        confirmLabel = "Pindahkan",
        cancelLabel = "Batal",
        isDestructive = false,
        hazeState = hazeState,
        liquidGlassEnabled = liquidGlassEnabled,
        reduceDynamicBlur = reduceDynamicBlur,
        darkOverride = darkOverride,
        onDismiss = { pendingMoveTarget = null },
        onConfirm = {
            if (target != null) {
                onDismiss()
                onSelectFolder(target.second)
            }
        }
    )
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
    onToggleFavorite: () -> Unit,
    isAllFavorite: Boolean = false,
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
                .width(338.dp)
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
            SelectionActionItem(
                if (isAllFavorite) IosIcons.HeartFilled else IosIcons.Heart,
                "Favorit",
                if (isAllFavorite) Color(0xFFFF375F) else fg,
                onToggleFavorite
            )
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
    LIBRARY("Library"),
    ALBUMS("Collections"),
    SETTINGS("Setelan");

    val icon: ImageVector
        get() = when (this) {
            LIBRARY -> IosIcons.Photos
            ALBUMS -> IosIcons.Albums
            SETTINGS -> IosIcons.Settings
        }
}

/**
 * BitChord-exact Liquid Glass Dock (ported from BitChord's FloatingBottomBar + GlassNavBar +
 * GlassSelectionPill, powered by io.github.kyant0:backdrop:1.0.6):
 * - Full-width pill with 19dp side gutter, 4dp inner inset, 6.5dp tab padding, 28dp icons (~62dp tall).
 * - Unclipped outer Box so the lifted glass lens physically inflates 9dp past the bar edges.
 * - Authentic semi-implicit Euler physics (GlassPillMotion) with acceleration squash & handover.
 * - Pure black/white adaptive contrast tint on glass (0.65 alpha unselected).
 */
private val DOCK_WIDTH = 266.dp
private val DOCK_PILL_INSET = 4.dp
private val DOCK_NAV_LIFT = 12.dp
private val DOCK_TAB_VERTICAL_PADDING = 5.dp
private val DOCK_ICON_LABEL_GAP = 2.5.dp
private val DOCK_ICON_SIZE = 24.dp

/**
 * Exact directional 45° glass rim highlight shader ported from Kyant0/backdrop (BitChord Highlight.Default).
 * Draws ZERO light on flat top/bottom edges—only soft optical catchlights on opposite curved corners.
 */
private const val BITCHORD_HIGHLIGHT_AGSL = """
    uniform float2 size;
    uniform float radius;
    layout(color) uniform half4 color;
    uniform float angle;
    uniform float falloff;

    float2 gradSdCapsule(float2 coord, float2 halfSize, float r) {
        float2 cornerCoord = abs(coord) - (halfSize - float2(r));
        if (cornerCoord.x >= 0.0 || cornerCoord.y >= 0.0) {
            return sign(coord) * normalize(max(cornerCoord, 0.0));
        } else {
            float gradX = step(cornerCoord.y, cornerCoord.x);
            return sign(coord) * float2(gradX, 1.0 - gradX);
        }
    }

    half4 main(float2 coord) {
        float2 halfSize = size * 0.5;
        float2 centeredCoord = coord - halfSize;
        float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
        float2 grad = gradSdCapsule(centeredCoord, halfSize, gradRadius);
        float2 normal = float2(cos(angle), sin(angle));
        float d = dot(grad, normal);
        float intensity = pow(abs(d), falloff);
        return color * intensity;
    }
"""

private fun Modifier.bitChordDockHighlight(isDark: Boolean): Modifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        drawWithCache {
            val shader = RuntimeShader(BITCHORD_HIGHLIGHT_AGSL)
            val strokePx = 0.5.dp.toPx()
            val radiusPx = size.minDimension / 2f
            val baseColor = Color.White.copy(alpha = if (isDark) 0.50f else 0.72f)
            shader.setFloatUniform("size", size.width, size.height)
            shader.setFloatUniform("radius", radiusPx)
            shader.setColorUniform("color", android.graphics.Color.argb(
                255, 255, 255, 255
            ))
            shader.setFloatUniform("angle", (45.0 * Math.PI / 180.0).toFloat())
            shader.setFloatUniform("falloff", 1.0f)
            val brush = ShaderBrush(shader)
            val inset = strokePx / 2f
            val cr = CornerRadius(radiusPx, radiusPx)
            onDrawWithContent {
                drawContent()
                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - strokePx, size.height - strokePx),
                    cornerRadius = cr,
                    alpha = baseColor.alpha,
                    style = Stroke(width = strokePx),
                    blendMode = BlendMode.Plus
                )
            }
        }
    } else {
        border(
            width = 0.5.dp,
            color = Color.White.copy(alpha = if (isDark) 0.16f else 0.45f),
            shape = RoundedCornerShape(percent = 50)
        )
    }

@Composable
fun FloatingGlassDock(
    selectedTab: MainTab,
    backdrop: Backdrop,
    hazeState: HazeState,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    reduceAnimation: Boolean,
    onSelect: (MainTab) -> Unit,
    isCollapsed: Boolean = false,
    onExpandDock: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()
    val tabs = MainTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

    val pillShape = remember { RoundedCornerShape(percent = 50) }
    val glassContentColor = if (isDark) Color.White else Color.Black
    val indicatorColor = if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.50f)
    val surfaceTintColor = (if (isDark) Color(0xFF121212) else Color(0xFFFAFAFA)).copy(alpha = 0.40f)

    val useRealGlass = liquidGlassEnabled && !reduceDynamicBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val pill = remember { GlassPillMotion(scope, selectedIndex) }
    pill.reduceMotion = reduceAnimation

    val barGlassBackdrop = rememberLayerBackdrop()
    val tabRowBackdrop = rememberLayerBackdrop()
    val combinedBackdrop = rememberCombinedBackdrop(barGlassBackdrop, tabRowBackdrop)

    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    var lastHapticTab by remember { mutableIntStateOf(selectedIndex) }
    var lastSelectedTabIndex by remember { mutableIntStateOf(selectedIndex) }

    val tabCount = tabs.size
    val tabWidthPx = if (rowSize.width > 0 && tabCount > 0) rowSize.width.toFloat() / tabCount else 0f
    val tabStepPx = tabWidthPx
    val rowHeightPx = rowSize.height.toFloat()
    pill.stepDp = tabStepPx / density.density

    val padPx = with(density) { DOCK_PILL_INSET.toPx() }
    val restSize = Size(tabWidthPx, rowHeightPx)
    val liftedHeightPx = rowHeightPx + padPx * 2f + with(density) { PILL_GROW_HEIGHT.toPx() }
    val liftedSize = if (rowHeightPx > 0f) {
        Size(liftedHeightPx * tabWidthPx / rowHeightPx, liftedHeightPx)
    } else {
        restSize
    }
    val pillCenterInRow: (Float) -> Offset = { pos ->
        val x = pos * tabStepPx + tabWidthPx / 2f
        Offset(if (isRtl) rowSize.width - x else x, rowHeightPx / 2f)
    }

    LaunchedEffect(selectedIndex) {
        if (lastSelectedTabIndex < 0) {
            pill.snapTo(selectedIndex)
        } else if (selectedIndex != pill.index) {
            pill.animateTo(selectedIndex)
        }
        lastSelectedTabIndex = selectedIndex
        lastHapticTab = selectedIndex
    }

    val currentSelectedIndexState = androidx.compose.runtime.rememberUpdatedState(selectedIndex)
    val currentTabStepPxState = androidx.compose.runtime.rememberUpdatedState(tabStepPx)
    val currentIsRtlState = androidx.compose.runtime.rememberUpdatedState(isRtl)
    val currentOnSelectState = androidx.compose.runtime.rememberUpdatedState(onSelect)

    val collapseProgress by animateFloatAsState(
        targetValue = if (isCollapsed) 1f else 0f,
        animationSpec = if (reduceAnimation) tween(180) else spring(dampingRatio = 0.76f, stiffness = 130f),
        label = "dockCenterMorph"
    )
    val collapsedOrbSize = 64.dp
    val currentDockWidth = DOCK_WIDTH - (DOCK_WIDTH - collapsedOrbSize) * collapseProgress
    val expandedTabsAlpha = (1f - collapseProgress * 1.55f).coerceIn(0f, 1f)
    val collapsedIconAlpha = ((collapseProgress - 0.38f) / 0.62f).coerceIn(0f, 1f)
    val searchSlotWidth = (collapsedOrbSize + 12.dp) * (1f - collapseProgress)
    val searchOrbAlpha = (1f - collapseProgress * 1.35f).coerceIn(0f, 1f)
    val searchOrbScale = (1f - 0.48f * collapseProgress).coerceIn(0.46f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = DOCK_NAV_LIFT),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
        // Outer Box is UNCLIPPED so the lifted GlassSelectionPill inflates past the bar edges!
        Box(
            modifier = Modifier
                .width(currentDockWidth)
                .then(
                    if (isCollapsed) {
                        Modifier.bouncyClickable(pressedScale = 0.87f) {
                            onExpandDock()
                        }
                    } else Modifier
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 8.dp,
                        shape = pillShape,
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.32f else 0.12f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.32f else 0.12f)
                    )
                    .clip(pillShape)
            ) {
                // Exact BitChord liquid glass dock formula (verified from bitchord-code.zip):
                // vibrancy + blur(2.64dp) + lens(7.92dp, 7.92dp, depthEffect=true, chromaticAberration=true)
                // + flat 40% tint + AGSL 45° Highlight.Default rim (0.5dp BlendMode.Plus, zero white silhouette).
                val glassBgMod = if (useRealGlass) {
                    Modifier
                        .matchParentSize()
                        .layerBackdrop(barGlassBackdrop)
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { pillShape },
                            effects = {
                                vibrancy()
                                blur(8.dp.toPx())
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    lens(
                                        refractionHeight = 24.dp.toPx(),
                                        refractionAmount = 24.dp.toPx(),
                                        depthEffect = true,
                                        chromaticAberration = true
                                    )
                                }
                            },
                            onDrawSurface = {
                                drawRect(color = surfaceTintColor, size = size)
                            }
                        )
                        .bitChordDockHighlight(isDark = isDark)
                } else {
                    Modifier
                        .matchParentSize()
                        .liquidGlass(
                            hazeState = hazeState,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            shape = pillShape
                        )
                }
                Box(modifier = glassBgMod)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(collapsedOrbSize)
                        .padding(DOCK_PILL_INSET),
                    contentAlignment = Alignment.Center
                ) {
                    if (collapsedIconAlpha > 0.01f) {
                        Icon(
                            imageVector = selectedTab.icon,
                            contentDescription = selectedTab.label,
                            tint = glassContentColor,
                            modifier = Modifier
                                .size(26.dp)
                                .graphicsLayer {
                                    alpha = collapsedIconAlpha
                                    val s = 0.72f + 0.28f * collapsedIconAlpha
                                    scaleX = s
                                    scaleY = s
                                }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = expandedTabsAlpha
                                scaleX = 1f - 0.22f * collapseProgress
                                scaleY = 1f - 0.14f * collapseProgress
                            }
                    ) {
                // Flat resting selection pill (visible when settled or when glass is disabled)
                if (tabWidthPx > 0f && (!useRealGlass || pill.isFlat)) {
                    FlatSelectionPill(
                        color = indicatorColor,
                        isDark = isDark,
                        modifier = Modifier
                            .matchParentSize()
                            .pillPlacement(
                                center = { pillCenterInRow(pill.position) },
                                size = { pill.liveSize(restSize, liftedSize) }
                            )
                    )
                }

                // Tab icons & labels row (recorded into tabRowBackdrop so the lifted lens refracts them)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { rowSize = it }
                        .layerBackdrop(tabRowBackdrop)
                        .pointerInput(tabs.size) {
                            var totalDrag = 0f
                            var dragStartIndex = 0
                            var direction = 1f
                            var step = 0f
                            var holding = false
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    step = currentTabStepPxState.value
                                    holding = step > 0f
                                    if (!holding) return@detectHorizontalDragGestures
                                    direction = if (currentIsRtlState.value) -1f else 1f
                                    totalDrag = 0f
                                    dragStartIndex = currentSelectedIndexState.value
                                    pill.startDrag()
                                },
                                onDragCancel = {
                                    if (holding) pill.release(currentSelectedIndexState.value)
                                    holding = false
                                },
                                onDragEnd = {
                                    if (!holding) return@detectHorizontalDragGestures
                                    holding = false
                                    val absoluteIndexFloat = (dragStartIndex + totalDrag / step)
                                        .coerceIn(0f, tabs.lastIndex.toFloat())
                                    val newIndex = absoluteIndexFloat.roundToInt()
                                    pill.release(newIndex)
                                    if (newIndex != currentSelectedIndexState.value) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        currentOnSelectState.value(tabs[newIndex])
                                    }
                                },
                                onHorizontalDrag = { _, delta ->
                                    if (!holding) return@detectHorizontalDragGestures
                                    totalDrag += delta * direction
                                    val absoluteIndexFloat = (dragStartIndex + totalDrag / step)
                                        .coerceIn(0f, tabs.lastIndex.toFloat())
                                    pill.dragTo(absoluteIndexFloat)

                                    val approxTab = absoluteIndexFloat.roundToInt()
                                    if (approxTab != lastHapticTab) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        lastHapticTab = approxTab
                                    }
                                }
                            )
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        val isSelected = idx == selectedIndex
                        val tint = if (isSelected) glassContentColor else glassContentColor.copy(alpha = 0.65f)
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected && !reduceAnimation) 1.08f else 1f,
                            animationSpec = GlassSpring,
                            label = "dockTabScale"
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(percent = 50))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (!isSelected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(tab)
                                    }
                                }
                                .padding(vertical = DOCK_TAB_VERTICAL_PADDING)
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier
                                    .size(DOCK_ICON_SIZE)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            Spacer(Modifier.height(DOCK_ICON_LABEL_GAP))
                            Text(
                                text = when (tab) {
                                                MainTab.LIBRARY -> LocalStrings.current.tabLibrary
                                                MainTab.ALBUMS -> LocalStrings.current.tabCollections
                                                MainTab.SETTINGS -> LocalStrings.current.tabSettings
                                            },
                                color = tint,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.2.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            }

            }

            // Lifted Liquid Glass lens rendered ABOVE the clipped bar capsule!
            if (useRealGlass && tabWidthPx > 0f && !pill.isFlat && collapseProgress < 0.15f) {
                GlassSelectionPill(
                    motion = pill,
                    fillColor = indicatorColor,
                    combinedBackdrop = combinedBackdrop,
                    isDark = isDark,
                    modifier = Modifier
                        .matchParentSize()
                        .pillPlacement(
                            center = { pillCenterInRow(pill.position) + Offset(padPx, padPx) },
                            size = { pill.liveSize(restSize, liftedSize) }
                        )
                )
            }
        }

        // Detached circular Liquid Glass Search orb that morphs/absorbs into the center orb on scroll down!
        if (searchSlotWidth > 1.dp) {
            Box(
                modifier = Modifier
                    .width(searchSlotWidth)
                    .height(collapsedOrbSize),
                contentAlignment = Alignment.CenterEnd
            ) {
                val outerBounceMod = Modifier
                    .size(collapsedOrbSize)
                    .graphicsLayer {
                        alpha = searchOrbAlpha
                        scaleX = searchOrbScale
                        scaleY = searchOrbScale
                        translationX = -20.dp.toPx() * collapseProgress
                    }
                    .bouncyClickable(
                        enabled = !isCollapsed,
                        pressedScale = 0.86f
                    ) {
                        onSearchClick()
                    }
                    .shadow(
                        elevation = 8.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.32f else 0.12f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.32f else 0.12f)
                    )

                val searchGlassMod = if (useRealGlass) {
                    outerBounceMod
                        .clip(CircleShape)
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { CircleShape },
                            effects = {
                                vibrancy()
                                blur(8.dp.toPx())
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    lens(
                                        refractionHeight = 24.dp.toPx(),
                                        refractionAmount = 24.dp.toPx(),
                                        depthEffect = true,
                                        chromaticAberration = true
                                    )
                                }
                            },
                            onDrawSurface = {
                                drawRect(color = surfaceTintColor, size = size)
                            }
                        )
                        .bitChordDockHighlight(isDark = isDark)
                } else {
                    outerBounceMod.liquidGlass(
                        hazeState = hazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        shape = CircleShape
                    )
                }

                Box(
                    modifier = searchGlassMod,
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = IosIcons.Search,
                        contentDescription = LocalStrings.current.search,
                        tint = glassContentColor,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }
        }
        }
    }
}


/**
 * macOS / iOS 26 style Liquid Glass Slider:
 * - At rest: crisp white floating capsule pill over a two-tone rounded track.
 * - On press & drag: blooms 1.5x with spring overshoot + velocity squash-stretch wobble
 *   + rubber-band overdrag past the track ends, dissolving into a real BitChord Liquid Glass
 *   refractive lens (vibrancy + blur + chromatic-aberration lens + 45° AGSL specular rim on API 33+,
 *   with clean Haze liquid blur fallback on Android 12 and below).
 */
@Composable
fun LiquidGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit = {},
    modifier: Modifier = Modifier,
    liquidGlassEnabled: Boolean = true,
    reduceDynamicBlur: Boolean = false,
    reduceAnimation: Boolean = false,
    activeColor: Color = Color.White,
    trackColor: Color = Color.White.copy(alpha = 0.18f),
    surfaceColor: Color = MaterialTheme.colorScheme.surface
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnFinished by rememberUpdatedState(onValueChangeFinished)

    val useRealGlass = liquidGlassEnabled && !reduceDynamicBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val sliderTrackBackdrop = rememberLayerBackdrop()
    val trackHazeState = remember { HazeState() }

    val thumbBaseW = 44.dp
    val thumbBaseH = 22.dp
    val trackHeight = 6.dp
    val containerHeight = 46.dp

    var isDragging by remember { mutableStateOf(false) }
    val thumbXAnim = remember { Animatable(0f) }
    val wobbleAnim = remember { Animatable(0f) }

    val bloomProgress by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = if (reduceAnimation) {
            tween(90)
        } else if (isDragging) {
            spring(dampingRatio = 0.58f, stiffness = 420f)
        } else {
            spring(dampingRatio = 0.80f, stiffness = 240f)
        },
        label = "glassSliderBloom"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(containerHeight),
        contentAlignment = Alignment.CenterStart
    ) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val thumbWPx = with(density) { thumbBaseW.toPx() }
        val travelPx = (widthPx - thumbWPx).coerceAtLeast(1f)
        val rubberLimitPx = widthPx * 0.045f
        val rubberRangePx = rubberLimitPx * 24f

        fun rubberBand(over: Float): Float {
            if (over <= 0f) return 0f
            return (over * rubberLimitPx) / (over + rubberRangePx)
        }

        LaunchedEffect(value, travelPx, isDragging) {
            if (!isDragging) {
                val targetX = value.coerceIn(0f, 1f) * travelPx
                thumbXAnim.snapTo(targetX)
            }
        }

        val currentThumbX = thumbXAnim.value
        val fillPx = (thumbWPx * 0.5f + currentThumbX).coerceIn(0f, widthPx)
        val fillDp = with(density) { fillPx.toDp() }

        // Layer 1: Track backdrop captured for real-time BitChord lens refraction / Haze blur
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (useRealGlass) Modifier.layerBackdrop(sliderTrackBackdrop)
                    else Modifier.hazeSource(trackHazeState)
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            // Unfilled track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
                    .clip(CircleShape)
                    .background(trackColor)
            )
            // Active filled track
            Box(
                modifier = Modifier
                    .width(fillDp)
                    .height(trackHeight)
                    .clip(CircleShape)
                    .background(activeColor)
            )
        }

        // Layer 2: Interactive gesture hit-zone (instant tap-to-bloom + smooth drag + rubber-band)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(travelPx, thumbWPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        isDragging = true
                        val initialX = (down.position.x - thumbWPx * 0.5f).coerceIn(0f, travelPx)
                        scope.launch {
                            thumbXAnim.snapTo(initialX)
                            if (!reduceAnimation) {
                                wobbleAnim.snapTo(0.16f)
                                wobbleAnim.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.52f, stiffness = 360f)
                                )
                            }
                        }
                        latestOnValueChange((initialX / travelPx).coerceIn(0f, 1f))

                        var rawX = initialX
                        var lastPosX = down.position.x
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            val dx = change.position.x - lastPosX
                            lastPosX = change.position.x
                            change.consume()

                            rawX += dx
                            val visualX = when {
                                rawX < 0f -> -rubberBand(-rawX)
                                rawX > travelPx -> travelPx + rubberBand(rawX - travelPx)
                                else -> rawX
                            }
                            val clampedVal = (rawX / travelPx).coerceIn(0f, 1f)
                            latestOnValueChange(clampedVal)

                            scope.launch {
                                thumbXAnim.snapTo(visualX)
                                if (!reduceAnimation && abs(dx) > 0.5f) {
                                    val impulse = (abs(dx) / 26f).coerceIn(0f, 0.42f)
                                    wobbleAnim.snapTo(impulse)
                                    wobbleAnim.animateTo(
                                        0f,
                                        spring(dampingRatio = 0.50f, stiffness = 340f)
                                    )
                                }
                            }
                        }

                        isDragging = false
                        val settledX = rawX.coerceIn(0f, travelPx)
                        scope.launch {
                            thumbXAnim.animateTo(
                                settledX,
                                if (reduceAnimation) tween(80)
                                else spring(dampingRatio = 0.78f, stiffness = 280f)
                            )
                            wobbleAnim.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 300f))
                        }
                        latestOnFinished()
                    }
                }
        )

        // Layer 3: Morphing Liquid Glass Pill Thumb (white pill at rest -> BitChord glass lens on drag)
        val wobble = wobbleAnim.value
        val scaleBase = 1f + 0.50f * bloomProgress
        val currentW = thumbBaseW * scaleBase * (1f + 0.16f * wobble)
        val currentH = thumbBaseH * scaleBase * (1f - 0.14f * wobble)
        val currentWPx = with(density) { currentW.toPx() }
        val thumbCenterX = thumbWPx * 0.5f + currentThumbX
        val thumbLeftPx = (thumbCenterX - currentWPx * 0.5f).roundToInt()

        val pillShape = CircleShape
        val tintAlpha = (1f - bloomProgress * 0.94f).coerceIn(0f, 1f)
        val glassTint = if (isDark) Color(0xFF141416).copy(alpha = 0.14f * bloomProgress)
        else Color(0xFFFAFAFA).copy(alpha = 0.18f * bloomProgress)

        Box(
            modifier = Modifier
                .offset { IntOffset(thumbLeftPx, 0) }
                .size(width = currentW, height = currentH)
                .shadow(
                    elevation = (3.dp + 7.dp * bloomProgress),
                    shape = pillShape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.18f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.18f)
                )
                .clip(pillShape)
                .then(
                    if (bloomProgress > 0.02f) {
                        if (useRealGlass) {
                            Modifier
                                .drawBackdrop(
                                    backdrop = sliderTrackBackdrop,
                                    shape = { pillShape },
                                    effects = {
                                        vibrancy()
                                        blur((5.dp * bloomProgress).toPx())
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            lens(
                                                refractionHeight = (16.dp * bloomProgress).toPx(),
                                                refractionAmount = (20.dp * bloomProgress).toPx(),
                                                depthEffect = true,
                                                chromaticAberration = true
                                            )
                                        }
                                    },
                                    onDrawSurface = {
                                        drawRect(color = glassTint, size = size)
                                    }
                                )
                                .bitChordDockHighlight(isDark = isDark)
                        } else {
                            Modifier.liquidGlass(
                                hazeState = trackHazeState,
                                liquidGlassEnabled = liquidGlassEnabled,
                                reduceDynamicBlur = reduceDynamicBlur,
                                shape = pillShape
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .background(Color.White.copy(alpha = tintAlpha))
                .border(
                    width = 0.6.dp,
                    color = Color.White.copy(alpha = if (bloomProgress > 0.05f) 0.34f * bloomProgress else 0.12f),
                    shape = pillShape
                )
        )
    }
}


/**
 * Crystal-clear iOS 26 / BitChord Liquid Glass circular video control orb (-10s, Play/Pause, +10s).
 * Uses real GPU vibrancy + blur + refractive lens + chromatic aberration + 45° AGSL specular rim
 * over the playing video backdrop on Android 13+, and clean low-tint Haze liquid blur on Android 12-.
 * Outer liquid jelly bounce scales the entire glass orb smoothly at 60 fps.
 */
@Composable
fun VideoLiquidGlassOrb(
    icon: ImageVector,
    contentDescription: String,
    backdrop: Backdrop,
    hazeState: HazeState,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    size: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val useRealGlass = liquidGlassEnabled && !reduceDynamicBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val surfaceTint = Color(0xFF141418).copy(alpha = 0.16f)

    val outerMod = modifier
        .size(size)
        .bouncyClickable(pressedScale = 0.85f, onClick = onClick)
        .shadow(
            elevation = 16.dp,
            shape = CircleShape,
            ambientColor = Color.Black.copy(alpha = 0.42f),
            spotColor = Color.Black.copy(alpha = 0.42f)
        )

    val glassMod = if (useRealGlass) {
        outerMod
            .clip(CircleShape)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { CircleShape },
                effects = {
                    vibrancy()
                    blur(8.dp.toPx())
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        lens(
                            refractionHeight = 20.dp.toPx(),
                            refractionAmount = 24.dp.toPx(),
                            depthEffect = true,
                            chromaticAberration = true
                        )
                    }
                },
                onDrawSurface = {
                    drawRect(color = surfaceTint, size = this.size)
                }
            )
            .bitChordDockHighlight(isDark = true)
            .border(
                width = 0.8.dp,
                brush = Brush.linearGradient(
                    0.0f to Color.White.copy(alpha = 0.58f),
                    0.35f to Color.White.copy(alpha = 0.14f),
                    0.70f to Color.White.copy(alpha = 0.10f),
                    1.0f to Color.White.copy(alpha = 0.42f)
                ),
                shape = CircleShape
            )
    } else {
        outerMod.liquidGlass(
            hazeState = hazeState,
            liquidGlassEnabled = liquidGlassEnabled,
            reduceDynamicBlur = reduceDynamicBlur,
            shape = CircleShape,
            darkOverride = true,
            elevatedPopover = false
        )
    }

    Box(
        modifier = glassMod,
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}


/**
 * Dynamic iOS 26 / BitChord Liquid Glass seek orb (-Ns / +Ns) with custom curved arrow + live digits.
 * Displays any user-selected seek duration (3..30s) cleanly inside the refractive glass circle.
 */
@Composable
fun VideoSeekLiquidGlassOrb(
    seconds: Int,
    forward: Boolean,
    contentDescription: String,
    backdrop: Backdrop,
    hazeState: HazeState,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    size: Dp = 56.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val useRealGlass = liquidGlassEnabled && !reduceDynamicBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val surfaceTint = Color(0xFF141418).copy(alpha = 0.16f)

    val outerMod = modifier
        .size(size)
        .bouncyClickable(pressedScale = 0.85f, onClick = onClick)
        .shadow(
            elevation = 16.dp,
            shape = CircleShape,
            ambientColor = Color.Black.copy(alpha = 0.42f),
            spotColor = Color.Black.copy(alpha = 0.42f)
        )

    val glassMod = if (useRealGlass) {
        outerMod
            .clip(CircleShape)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { CircleShape },
                effects = {
                    vibrancy()
                    blur(8.dp.toPx())
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        lens(
                            refractionHeight = 20.dp.toPx(),
                            refractionAmount = 24.dp.toPx(),
                            depthEffect = true,
                            chromaticAberration = true
                        )
                    }
                },
                onDrawSurface = {
                    drawRect(color = surfaceTint, size = this.size)
                }
            )
            .bitChordDockHighlight(isDark = true)
            .border(
                width = 0.8.dp,
                brush = Brush.linearGradient(
                    0.0f to Color.White.copy(alpha = 0.58f),
                    0.35f to Color.White.copy(alpha = 0.14f),
                    0.70f to Color.White.copy(alpha = 0.10f),
                    1.0f to Color.White.copy(alpha = 0.42f)
                ),
                shape = CircleShape
            )
    } else {
        outerMod.liquidGlass(
            hazeState = hazeState,
            liquidGlassEnabled = liquidGlassEnabled,
            reduceDynamicBlur = reduceDynamicBlur,
            shape = CircleShape,
            darkOverride = true,
            elevatedPopover = false
        )
    }

    Box(
        modifier = glassMod,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(28.dp)) {
            val strokePx = 2.0.dp.toPx()
            val inset = 3.2.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            val topLeft = Offset(inset, inset + 1.0.dp.toPx())
            val startAngle = if (forward) -90f else -90f
            val sweepAngle = if (forward) 275f else -275f

            drawArc(
                color = Color.White,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Crisp arrowhead at the top of the arc pointing in seek direction
            val cx = this.size.width / 2f
            val tipY = topLeft.y
            val dir = if (forward) 1f else -1f
            val arrowLen = 4.2.dp.toPx()
            val arrowPath = Path().apply {
                moveTo(cx - dir * arrowLen * 0.55f, tipY - arrowLen * 0.68f)
                lineTo(cx + dir * arrowLen * 0.58f, tipY)
                lineTo(cx - dir * arrowLen * 0.55f, tipY + arrowLen * 0.68f)
            }
            drawPath(
                path = arrowPath,
                color = Color.White,
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        Text(
            text = seconds.toString(),
            color = Color.White,
            fontSize = if (seconds >= 10) 10.sp else 11.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 11.sp,
            modifier = Modifier.padding(top = 2.5.dp)
        )
    }
}

/**
 * Authentic iOS 26 Liquid Glass Oil-Drop Separation Menu (matches Video 6 top toolbar):
 * The circular `...` button STAYS VISIBLE at the top-right while the menu oozes downward
 * out of it, connected by a glossy concave liquid meniscus bridge that stretches, pinches
 * razor-thin, and SNAPS cleanly apart into two floating Liquid Glass droplets (and melts
 * smoothly back into the button on close).
 */
@Composable
fun MorphingLiquidGlassMenu(
    expanded: Boolean,
    hazeState: HazeState?,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 48.dp,
    menuWidth: Dp = 224.dp,
    darkOverride: Boolean? = null,
    verticalPadding: Dp = 6.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val morph by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.66f, stiffness = 225f),
        label = "liquidOilMenuMorph"
    )
    if (!expanded && morph <= 0.01f) return

    val p = morph.coerceIn(0f, 1.06f)
    val clampedP = morph.coerceIn(0f, 1f)
    val isDark = darkOverride ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val shape = RoundedCornerShape(24.dp)
    val bridgePath = remember { Path() }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End
    ) {
        // Concave Liquid Oil Bridge directly underneath the `...` button:
        // Stretches -> pinches razor-thin -> SNAPS cleanly into two separate floating glass drops!
        val gapDp = (11f * clampedP).dp
        if (gapDp > 0.5.dp) {
            Box(
                modifier = Modifier
                    .padding(end = 2.dp)
                    .width(buttonSize)
                    .height(gapDp),
                contentAlignment = Alignment.Center
            ) {
                if (clampedP in 0.05f..0.82f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val cx = w / 2f
                        // 0 = thick merged oil neck -> 1 = razor-thin pinch right before snap
                        val pinchT = ((clampedP - 0.14f) / 0.66f).coerceIn(0f, 1f)
                        val inv = 1f - pinchT
                        val topHalfW = (w * 0.40f) * (0.38f + 0.62f * inv)
                        val botHalfW = (w * 0.44f) * (0.38f + 0.62f * inv)
                        val waistHalfW = (w * 0.28f) * (inv * inv)
                        val neckAlpha = ((1f - pinchT * 0.90f) * ((clampedP - 0.04f) / 0.12f).coerceIn(0f, 1f)).coerceIn(0f, 1f)

                        if (neckAlpha > 0.02f) {
                            bridgePath.reset()
                            bridgePath.moveTo(cx - topHalfW, -3f)
                            bridgePath.cubicTo(
                                cx - topHalfW * 0.52f, h * 0.36f,
                                cx - waistHalfW, h * 0.44f,
                                cx - waistHalfW, h * 0.50f
                            )
                            bridgePath.cubicTo(
                                cx - waistHalfW, h * 0.56f,
                                cx - botHalfW * 0.52f, h * 0.64f,
                                cx - botHalfW, h + 3f
                            )
                            bridgePath.lineTo(cx + botHalfW, h + 3f)
                            bridgePath.cubicTo(
                                cx + botHalfW * 0.52f, h * 0.64f,
                                cx + waistHalfW, h * 0.56f,
                                cx + waistHalfW, h * 0.50f
                            )
                            bridgePath.cubicTo(
                                cx + waistHalfW, h * 0.44f,
                                cx + topHalfW * 0.52f, h * 0.36f,
                                cx + topHalfW, -3f
                            )
                            bridgePath.close()

                            val fillColor = if (isDark) Color(0xFF23232C).copy(alpha = 0.78f * neckAlpha)
                            else Color.White.copy(alpha = 0.84f * neckAlpha)
                            drawPath(path = bridgePath, color = fillColor)
                            // Bright glossy liquid specular highlight along the stretching meniscus
                            drawPath(
                                path = bridgePath,
                                color = Color.White.copy(alpha = (if (isDark) 0.55f else 0.90f) * neckAlpha),
                                style = Stroke(width = 1.25.dp.toPx())
                            )
                        }
                    }
                }
            }
        }

        // Emerging Liquid Glass menu droplet (pulls out from behind the ... button and settles cleanly)
        Column(
            modifier = Modifier
                .width(menuWidth)
                .graphicsLayer {
                    val sx = (0.34f + 0.66f * p).coerceAtLeast(0.24f)
                    val sy = (0.20f + 0.80f * p).coerceAtLeast(0.16f)
                    scaleX = sx
                    scaleY = sy
                    translationY = -(1f - p) * 32.dp.toPx()
                    alpha = ((clampedP - 0.03f) / 0.22f).coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(0.90f, 0f)
                }
                .shadow(
                    elevation = (10f + 16f * clampedP).dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.52f else 0.24f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.52f else 0.24f)
                )
                .liquidGlass(
                    hazeState = hazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    shape = shape,
                    darkOverride = darkOverride,
                    elevatedPopover = true
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(vertical = verticalPadding),
            content = content
        )
    }
}
