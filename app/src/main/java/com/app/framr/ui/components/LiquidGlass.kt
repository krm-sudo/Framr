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
import androidx.compose.ui.draw.blur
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
import kotlin.math.sin
import kotlin.math.exp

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

    // 45-degree iOS 26.1 directional specular rim (calibrated against Apple Photos shape edge map)
    val kyantRimBrush = if (isDark) {
        Brush.linearGradient(
            0.0f to Color.White.copy(alpha = if (elevatedPopover) 0.56f else 0.62f),
            0.22f to Color.White.copy(alpha = 0.18f),
            0.50f to Color.White.copy(alpha = 0.06f),
            0.78f to Color.White.copy(alpha = 0.20f),
            1.0f to Color.White.copy(alpha = if (elevatedPopover) 0.40f else 0.44f),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    } else {
        Brush.linearGradient(
            0.0f to Color.White.copy(alpha = 0.98f),
            0.28f to Color.White.copy(alpha = 0.58f),
            0.65f to Color.Black.copy(alpha = 0.06f),
            1.0f to Color.White.copy(alpha = 0.88f),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }

    // Authentic Kyant0 Refractive Liquid Glass (iOS 26.1 Clear/Regular calibrated lensing & vibrancy!)
    if (useRealBlur && sharedBackdrop != null) {
        val surfaceTintColor = if (elevatedPopover) {
            if (isDark) baseTint.copy(alpha = 0.46f) else Color.White.copy(alpha = 0.62f)
        } else {
            if (isDark) baseTint.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.26f)
        }
        val blurDp = if (elevatedPopover) 20.dp else 8.dp
        val lensDp = if (elevatedPopover) 18.dp else 22.dp
        val topSheenAlpha = if (isDark) (if (elevatedPopover) 0.07f else 0.05f) else 0.14f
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
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = topSheenAlpha),
                            0.35f to Color.Transparent
                        ),
                        size = size
                    )
                }
            )
        return if (elevatedPopover) {
            baseMod.border(width = 1.0.dp, brush = kyantRimBrush, shape = shape)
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
            spring(dampingRatio = 0.42f, stiffness = 360f)
        } else {
            spring(dampingRatio = 0.46f, stiffness = 280f)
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

        // Layer 3: Authentic iOS 26 Slider Thumb — crisp solid WHITE pill at rest -> blooms into
        // dock-style Refractive Liquid Glass lens + elastic jelly squash/stretch ONLY while dragged!
        val wobble = wobbleAnim.value
        val scaleBase = 1f + 0.50f * bloomProgress
        val currentW = thumbBaseW * scaleBase * (1f + 0.22f * wobble)
        val currentH = thumbBaseH * scaleBase * (1f - 0.18f * wobble)
        val currentWPx = with(density) { currentW.toPx() }
        val thumbCenterX = thumbWPx * 0.5f + currentThumbX
        val thumbLeftPx = (thumbCenterX - currentWPx * 0.5f).roundToInt()

        val pillShape = CircleShape
        val whiteFillAlpha = (1f - bloomProgress * 0.96f).coerceIn(0f, 1f)
        val glassTint = if (isDark) {
            Color(0xFF141418).copy(alpha = 0.14f * bloomProgress)
        } else {
            Color(0xFFFFFFFF).copy(alpha = 0.18f * bloomProgress)
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(thumbLeftPx, 0) }
                .size(width = currentW, height = currentH)
                .shadow(
                    elevation = (3.dp + 9.dp * bloomProgress),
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
                                        blur((6.dp * bloomProgress).toPx())
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            lens(
                                                refractionHeight = (18.dp * bloomProgress).toPx(),
                                                refractionAmount = (22.dp * bloomProgress).toPx(),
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
                .background(Color.White.copy(alpha = whiteFillAlpha))
                .border(
                    width = 0.7.dp,
                    color = Color.White.copy(alpha = if (bloomProgress > 0.05f) 0.42f * bloomProgress else 0.10f),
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
    val surfaceTint = Color(0xFF1A1A22).copy(alpha = 0.18f)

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
                width = 0.95.dp,
                brush = Brush.linearGradient(
                    0.0f to Color.White.copy(alpha = 0.64f),
                    0.35f to Color.White.copy(alpha = 0.16f),
                    0.70f to Color.White.copy(alpha = 0.10f),
                    1.0f to Color.White.copy(alpha = 0.46f)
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
    val surfaceTint = Color(0xFF1A1A22).copy(alpha = 0.18f)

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
                width = 0.95.dp,
                brush = Brush.linearGradient(
                    0.0f to Color.White.copy(alpha = 0.64f),
                    0.35f to Color.White.copy(alpha = 0.16f),
                    0.70f to Color.White.copy(alpha = 0.10f),
                    1.0f to Color.White.copy(alpha = 0.46f)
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
 * Real GPU AGSL Smooth-Minimum (smin) Signed Distance Field Liquid Metaball Shader!
 * Computes the exact mathematical union of two rounded shapes (anchor button + emerging menu)
 * with viscous surface tension `k`, automatically producing a seamless merged liquid body,
 * stretching glossy meniscus neck, razor-thin pinch, and clean snap into two separate drops!
 */
private const val LIQUID_METABALL_SDF_AGSL = """
uniform float2 c1;
uniform float2 b1;
uniform float r1;
uniform float2 c2;
uniform float2 b2;
uniform float r2;
uniform float smoothK;
uniform float alphaScale;
uniform float isDark;

float sdRoundBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float smin(float a, float b, float k) {
    float h = clamp(0.5 + 0.5 * (b - a) / max(k, 0.001), 0.0, 1.0);
    return mix(b, a, h) - k * h * (1.0 - h);
}

float evalSdf(float2 p) {
    float d1 = sdRoundBox(p - c1, b1, r1);
    float d2 = sdRoundBox(p - c2, b2, r2);
    return smin(d1, d2, smoothK);
}

half4 main(float2 fragCoord) {
    float d = evalSdf(fragCoord);
    // Crisp anti-aliased edge
    float fillMask = 1.0 - smoothstep(-1.2, 1.2, d);
    if (fillMask <= 0.001) return half4(0.0);

    // Compute 2D surface normal via central differences for 45-deg iOS 26 specular rim lighting
    float2 eps = float2(1.5, 0.0);
    float2 grad = float2(
        evalSdf(fragCoord + eps.xy) - evalSdf(fragCoord - eps.xy),
        evalSdf(fragCoord + eps.yx) - evalSdf(fragCoord - eps.yx)
    );
    float2 n = grad / max(length(grad), 0.0001);
    float light45 = dot(n, normalize(float2(-0.707, -0.707))) * 0.5 + 0.5;
    float back45  = dot(n, normalize(float2( 0.707,  0.707))) * 0.5 + 0.5;

    // Glossy inner rim band that continuously wraps around the merged metaball neck!
    float rimMask = smoothstep(-3.0, -0.35, d) * fillMask;
    float rimSpec = (pow(light45, 2.0) * 0.82 + pow(back45, 2.4) * 0.42 + 0.16) * rimMask;

    // Subtle interior liquid depth sheen (matches Kyant0 popover translucency for seamless handoff)
    float innerGlow = smoothstep(-26.0, 0.0, d) * 0.12 * fillMask;

    half3 baseRgb = (isDark > 0.5) ? half3(0.14, 0.14, 0.18) : half3(0.97, 0.97, 0.99);
    float baseAlpha = (isDark > 0.5) ? 0.54 : 0.66;

    half3 rgb = baseRgb + half3(rimSpec + innerGlow);
    float outAlpha = clamp((baseAlpha + rimSpec * 0.35) * fillMask * alphaScale, 0.0, 1.0);
    // Premultiplied alpha output
    return half4(min(half3(1.0), rgb) * outAlpha, outAlpha);
}
"""

/**
 * Authentic iOS 26 GPU AGSL Liquid Metaball Separation Menu (calibrated smin() pinch & snap):
 * - Near edge of the menu exits the `...` circle early (~morph 0.22) so a real 0dp -> 16dp gap opens
 *   right in front of the user while the GPU `smin(d1, d2, k)` shader is at 100% alpha!
 * - Across morph 0.22 -> 0.78, `smin()` forms an unmistakable glossy liquid neck that stretches,
 *   pinches to a razor-thin hourglass waist, and SNAPS cleanly into two separate glass drops.
 * - Only AFTER the snap (morph 0.84 -> 1.0) does it hand off seamlessly to the Kyant0 glass menu.
 */
/**
 * Computes bidirectional iOS 26/27 two-drop surface-tension physics for Shape 1 (the origin button/pill):
 * - Opening (`expanding = true`):
 *     0.0 -> 0.68: surface tension tugs Shape 1 toward the emerging menu (±maxTugPx) & stretches it.
 *     0.68 -> 1.0: liquid neck snaps cleanly and Shape 1 rebounds past rest with a damped droplet bounce.
 * - Closing (`expanding = false`):
 *     1.0 -> 0.30: Shape 1 stays calm as the menu zips back toward it and the liquid bridge re-fuses.
 *     0.30 -> 0.0: as the menu is absorbed back into Shape 1, the button gives a soft, natural
 *     droplet-absorption cushion swell (zero awkward backwards wobble!).
 */
private fun computeLiquidButtonFeedback(
    morph: Float,
    expanding: Boolean,
    maxTugPx: Float,
    direction: Float
): Triple<Float, Float, Float> {
    val p = morph.coerceIn(0f, 1.15f)
    return if (expanding) {
        val snapPoint = 0.66f
        if (p <= snapPoint) {
            val t = (p / snapPoint).coerceIn(0f, 1f)
            val pull = sin(t * (kotlin.math.PI.toFloat() * 0.5f))
            val offsetY = direction * maxTugPx * pull
            Triple(offsetY, 1f - 0.09f * pull, 1f + 0.15f * pull)
        } else {
            val rt = ((p - snapPoint) / (1f - snapPoint)).coerceIn(0f, 1.4f)
            val decay = exp(-rt * 3.8f)
            val wave = kotlin.math.cos(rt * (kotlin.math.PI.toFloat() * 2.0f))
            val offsetY = direction * maxTugPx * wave * decay
            val stretch = 0.14f * wave * decay
            Triple(offsetY, 1f - stretch * 0.60f, 1f + stretch)
        }
    } else {
        // Smooth liquid suction-in & droplet-absorption cushion (no backwards recoil!)
        val absorb = sin(((p / 0.42f).coerceIn(0f, 1f)) * kotlin.math.PI.toFloat())
        val offsetY = direction * (maxTugPx * 0.38f) * absorb
        val swell = 0.09f * absorb
        Triple(offsetY, 1f + swell * 0.85f, 1f + swell)
    }
}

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
        animationSpec = if (expanded) {
            spring(dampingRatio = 0.66f, stiffness = 250f)
        } else {
            spring(dampingRatio = 0.86f, stiffness = 360f)
        },
        label = "agslLiquidMetaballMenu"
    )
    if (!expanded && morph <= 0.008f) return

    val clampedP = morph.coerceIn(0f, 1f)
    val isDark = darkOverride ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val shape = RoundedCornerShape(26.dp)
    val gapDp = 16.dp
    val density = LocalDensity.current
    val maxTugPx = with(density) { 6.dp.toPx() }
    val (btnOffsetY, btnScaleX, btnScaleY) = computeLiquidButtonFeedback(morph, expanding = expanded, maxTugPx = maxTugPx, direction = 1f)
    // iOS 26 optical materialization blur: content de-blurs on open, blurs out first on close!
    val contentBlurDp = if (expanded) {
        ((1f - ((clampedP - 0.30f) / 0.48f).coerceIn(0f, 1f)) * 9f).dp
    } else {
        ((1f - ((clampedP - 0.56f) / 0.36f).coerceIn(0f, 1f)) * 10f).dp
    }

    val sdfShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LIQUID_METABALL_SDF_AGSL) }.getOrNull()
        } else null
    }

    Layout(
        modifier = modifier,
        content = {
            // Child 0: Real Kyant0 Liquid Glass Menu (hands off seamlessly AFTER the liquid neck snaps!)
            Column(
                modifier = Modifier
                    .width(menuWidth)
                    .graphicsLayer {
                        val snapAlpha = ((clampedP - 0.80f) / 0.16f).coerceIn(0f, 1f)
                        alpha = if (sdfShader != null) snapAlpha else ((clampedP - 0.05f) / 0.25f).coerceIn(0f, 1f)
                        // Subtle liquid settle wobble on the menu itself
                        val overshoot = (morph - 1f)
                        scaleX = 1f - overshoot * 0.18f
                        scaleY = 1f + overshoot * 0.22f
                        transformOrigin = TransformOrigin(0.88f, 0f)
                    }
                    .shadow(
                        elevation = (12f + 14f * clampedP).dp,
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

            // Child 1: Menu text/rows with authentic iOS 26 optical blur-materialize (de-blurs on open, blurs out first on close)
            Column(
                modifier = Modifier
                    .width(menuWidth)
                    .padding(vertical = verticalPadding)
                    .then(if (contentBlurDp > 0.4.dp) Modifier.blur(contentBlurDp) else Modifier)
                    .graphicsLayer {
                        val reveal = if (expanded) {
                            ((clampedP - 0.30f) / 0.36f).coerceIn(0f, 1f)
                        } else {
                            ((clampedP - 0.58f) / 0.30f).coerceIn(0f, 1f)
                        }
                        val handoff = 1f - ((clampedP - 0.80f) / 0.14f).coerceIn(0f, 1f)
                        alpha = if (sdfShader != null) (reveal * handoff) else 0f
                        val s = 0.78f + 0.22f * clampedP
                        scaleX = s
                        scaleY = s
                        transformOrigin = TransformOrigin(0.90f, 0f)
                    },
                content = content
            )

            // Child 2: GPU AGSL smin() SDF Metaball Liquid Separation Canvas (active button tug + neck pinch + snap!)
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (sdfShader != null && clampedP in 0.008f..0.985f) {
                    val w = size.width
                    val h = size.height
                    val btnPx = buttonSize.toPx()
                    val gapPx = gapDp.toPx()
                    val menuH = (h - btnPx - gapPx).coerceAtLeast(btnPx)
                    val cornerPx = 24.dp.toPx()

                    // Shape 1: Live `...` droplet — physically tugged downward & stretched, then recoils & bounces!
                    val c1x = w - btnPx * 0.5f
                    val c1y = btnPx * 0.5f + btnOffsetY
                    val b1x = (btnPx * 0.5f) * btnScaleX
                    val b1y = (btnPx * 0.5f) * btnScaleY
                    val r1 = minOf(b1x, b1y)

                    // Shape 2: Emerges past bottom of Shape 1 early (~morph 0.22) so the liquid neck stretches across the open gap!
                    val edgeT = (morph / 0.84f).coerceIn(0f, 1.05f)
                    val top2 = (btnPx + gapPx) * edgeT
                    val curW2 = (btnPx + (w - btnPx) * clampedP).coerceAtLeast(btnPx)
                    val curH2 = (btnPx + (menuH - btnPx) * clampedP).coerceAtLeast(btnPx)
                    val c2x = w - curW2 * 0.5f
                    val c2y = top2 + curH2 * 0.5f
                    val b2x = curW2 * 0.5f
                    val b2y = curH2 * 0.5f
                    val r2 = (btnPx * 0.5f + (cornerPx - btnPx * 0.5f) * clampedP).coerceAtMost(minOf(b2x, b2y))

                    // Calibrated smin `k`: fat viscous bridge while tugging, then pinches razor-thin & SNAPS at morph ~0.70!
                    val kDp = when {
                        clampedP < 0.60f -> 42f - 8f * (clampedP / 0.60f)
                        else -> 34f - 28f * ((clampedP - 0.60f) / 0.40f)
                    }
                    val kPx = with(density) { kDp.coerceAtLeast(3f).dp.toPx() }
                    val fadeIn = (clampedP / 0.07f).coerceIn(0f, 1f)
                    val fadeOut = 1f - ((clampedP - 0.84f) / 0.14f).coerceIn(0f, 1f)
                    val shaderAlpha = fadeIn * fadeOut

                    if (shaderAlpha > 0.01f) {
                        sdfShader.setFloatUniform("c1", c1x, c1y)
                        sdfShader.setFloatUniform("b1", b1x, b1y)
                        sdfShader.setFloatUniform("r1", r1)
                        sdfShader.setFloatUniform("c2", c2x, c2y)
                        sdfShader.setFloatUniform("b2", b2x, b2y)
                        sdfShader.setFloatUniform("r2", r2)
                        sdfShader.setFloatUniform("smoothK", kPx)
                        sdfShader.setFloatUniform("alphaScale", shaderAlpha)
                        sdfShader.setFloatUniform("isDark", if (isDark) 1f else 0f)
                        drawRect(brush = ShaderBrush(sdfShader), size = size)
                    }
                }
            }

            // Child 3: Crisp `...` icon riding in 1:1 lockstep with Shape 1's liquid tug, stretch, and recoil bounce!
            Box(
                modifier = Modifier
                    .size(buttonSize)
                    .graphicsLayer {
                        val vis = if (sdfShader != null) {
                            (clampedP / 0.07f).coerceIn(0f, 1f) * (1f - ((clampedP - 0.84f) / 0.14f).coerceIn(0f, 1f))
                        } else 0f
                        alpha = vis
                        translationY = btnOffsetY
                        scaleX = btnScaleX
                        scaleY = btnScaleY
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = IosIcons.Ellipsis,
                    contentDescription = null,
                    tint = if (isDark) Color.White else Color(0xFF111113),
                    modifier = Modifier.size(25.dp)
                )
            }
        }
    ) { measurables, constraints ->
        val btnPx = buttonSize.roundToPx()
        val gapPx = gapDp.roundToPx()
        val menuPlaceable = measurables[0].measure(constraints.copy(minWidth = 0, minHeight = 0))
        val previewPlaceable = measurables[1].measure(Constraints.fixed(menuPlaceable.width, menuPlaceable.height))
        val totalW = menuPlaceable.width.coerceAtLeast(btnPx)
        val totalH = btnPx + gapPx + menuPlaceable.height
        val canvasPlaceable = measurables[2].measure(Constraints.fixed(totalW, totalH))
        val iconPlaceable = measurables[3].measure(Constraints.fixed(btnPx, btnPx))

        val edgeT = (morph / 0.84f).coerceIn(0f, 1.05f)
        val menuY = ((btnPx + gapPx) * edgeT).roundToInt()

        layout(totalW, totalH) {
            canvasPlaceable.placeRelative(0, 0)
            iconPlaceable.placeRelative(totalW - btnPx, 0)
            previewPlaceable.placeRelative(0, menuY)
            menuPlaceable.placeRelative(0, menuY)
        }
    }
}

/**
 * GPU AGSL smin() SDF Liquid Metaball Upward Separation (used for OCR `Teks Langsung ⌃` menu!):
 * Shape 1 (the `Teks Langsung` pill) gets physically tugged UPWARD and stretched by surface tension
 * as the OCR menu pulls out, then snaps back down with an elastic liquid recoil bounce right as the
 * glossy liquid neck pinches thin and separates cleanly!
 */
@Composable
fun LiquidMetaballUpwardMenu(
    expanded: Boolean,
    hazeState: HazeState?,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    modifier: Modifier = Modifier,
    menuWidth: Dp = 226.dp,
    pillHeight: Dp = 44.dp,
    darkOverride: Boolean = true,
    menuContent: @Composable ColumnScope.() -> Unit,
    triggerPill: @Composable () -> Unit
) {
    val morph by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = if (expanded) {
            spring(dampingRatio = 0.66f, stiffness = 250f)
        } else {
            spring(dampingRatio = 0.88f, stiffness = 340f)
        },
        label = "agslOcrMetaball"
    )
    val clampedP = morph.coerceIn(0f, 1f)
    val gapDp = 16.dp
    val shape = RoundedCornerShape(22.dp)
    val density = LocalDensity.current
    val maxTugPx = with(density) { 7.dp.toPx() }
    val (pillOffsetY, pillScaleX, pillScaleY) = computeLiquidButtonFeedback(morph, expanding = expanded, maxTugPx = maxTugPx, direction = -1f)
    var measuredPillWidthPx by remember { mutableFloatStateOf(0f) }

    val sdfShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LIQUID_METABALL_SDF_AGSL) }.getOrNull()
        } else null
    }

    Layout(
        modifier = modifier,
        content = {
            // Child 0: Trigger pill at bottom — rides in 1:1 lockstep with Shape 1's upward liquid tug & recoil bounce!
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.graphicsLayer {
                    translationY = pillOffsetY
                    scaleX = pillScaleX
                    scaleY = pillScaleY
                }
            ) {
                triggerPill()
            }
            // Child 1: Real Kyant0 Liquid Glass OCR Menu (hands off seamlessly AFTER snap)
            Column(
                modifier = Modifier
                    .width(menuWidth)
                    .graphicsLayer {
                        val snapAlpha = ((clampedP - 0.80f) / 0.16f).coerceIn(0f, 1f)
                        alpha = if (!expanded && clampedP <= 0.008f) 0f else if (sdfShader != null) snapAlpha else clampedP
                        val overshoot = (morph - 1f)
                        scaleX = 1f - overshoot * 0.16f
                        scaleY = 1f + overshoot * 0.20f
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    .shadow(22.dp, shape, ambientColor = Color.Black.copy(alpha = 0.60f))
                    .liquidGlass(
                        hazeState = hazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        shape = shape,
                        darkOverride = darkOverride,
                        elevatedPopover = true
                    )
                    .padding(vertical = 6.dp),
                content = menuContent
            )
            // Child 2: Preview menu text with authentic iOS 26 optical blur-materialize
            val ocrBlurDp = if (expanded) {
                ((1f - ((clampedP - 0.30f) / 0.48f).coerceIn(0f, 1f)) * 9f).dp
            } else {
                ((1f - ((clampedP - 0.56f) / 0.36f).coerceIn(0f, 1f)) * 10f).dp
            }
            Column(
                modifier = Modifier
                    .width(menuWidth)
                    .padding(vertical = 6.dp)
                    .then(if (ocrBlurDp > 0.4.dp) Modifier.blur(ocrBlurDp) else Modifier)
                    .graphicsLayer {
                        val reveal = if (expanded) {
                            ((clampedP - 0.30f) / 0.36f).coerceIn(0f, 1f)
                        } else {
                            ((clampedP - 0.58f) / 0.30f).coerceIn(0f, 1f)
                        }
                        val handoff = 1f - ((clampedP - 0.80f) / 0.14f).coerceIn(0f, 1f)
                        alpha = if (sdfShader != null && (expanded || clampedP > 0.008f)) (reveal * handoff) else 0f
                        val s = 0.78f + 0.22f * clampedP
                        scaleX = s
                        scaleY = s
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    },
                content = menuContent
            )
            // Child 3: GPU AGSL smin() Liquid Metaball Canvas bridging live pill (bottom) <-> menu (top)
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (sdfShader != null && clampedP in 0.008f..0.985f) {
                    val w = size.width
                    val h = size.height
                    val pillH = pillHeight.toPx()
                    val gapPx = gapDp.toPx()
                    val menuH = (h - pillH - gapPx).coerceAtLeast(pillH)
                    val cornerPx = 22.dp.toPx()
                    val actualPillW = if (measuredPillWidthPx > pillH) measuredPillWidthPx else (w * 0.76f)

                    // Shape 1: Live `Teks Langsung` pill — matches exact pill width, tugs UP & stretches, then recoils!
                    val c1x = w * 0.5f
                    val c1y = h - pillH * 0.5f + pillOffsetY
                    val b1x = (actualPillW * 0.5f) * pillScaleX
                    val b1y = (pillH * 0.5f) * pillScaleY
                    val r1 = minOf(b1x, b1y)

                    // Shape 2: Bottom edge exits pill early (~morph 0.22) and pulls UP across the 16dp gap!
                    val edgeT = (morph / 0.84f).coerceIn(0f, 1.05f)
                    val bot2 = h - (pillH + gapPx) * edgeT
                    val curW2 = (actualPillW + (w - actualPillW) * clampedP).coerceAtLeast(actualPillW)
                    val curH2 = (pillH + (menuH - pillH) * clampedP).coerceAtLeast(pillH)
                    val c2x = w * 0.5f
                    val c2y = bot2 - curH2 * 0.5f
                    val b2x = curW2 * 0.5f
                    val b2y = curH2 * 0.5f
                    val r2 = (pillH * 0.5f + (cornerPx - pillH * 0.5f) * clampedP).coerceAtMost(minOf(b2x, b2y))

                    val kDp = when {
                        clampedP < 0.60f -> 44f - 8f * (clampedP / 0.60f)
                        else -> 36f - 30f * ((clampedP - 0.60f) / 0.40f)
                    }
                    val kPx = with(density) { kDp.coerceAtLeast(3f).dp.toPx() }
                    val fadeIn = (clampedP / 0.07f).coerceIn(0f, 1f)
                    val fadeOut = 1f - ((clampedP - 0.84f) / 0.14f).coerceIn(0f, 1f)
                    val shaderAlpha = fadeIn * fadeOut

                    if (shaderAlpha > 0.01f) {
                        sdfShader.setFloatUniform("c1", c1x, c1y)
                        sdfShader.setFloatUniform("b1", b1x, b1y)
                        sdfShader.setFloatUniform("r1", r1)
                        sdfShader.setFloatUniform("c2", c2x, c2y)
                        sdfShader.setFloatUniform("b2", b2x, b2y)
                        sdfShader.setFloatUniform("r2", r2)
                        sdfShader.setFloatUniform("smoothK", kPx)
                        sdfShader.setFloatUniform("alphaScale", shaderAlpha)
                        sdfShader.setFloatUniform("isDark", 1f)
                        drawRect(brush = ShaderBrush(sdfShader), size = size)
                    }
                }
            }
        }
    ) { measurables, constraints ->
        val gapPx = gapDp.roundToPx()
        val pillPlaceable = measurables[0].measure(constraints.copy(minWidth = 0, minHeight = 0))
        measuredPillWidthPx = pillPlaceable.width.toFloat()
        val menuPlaceable = measurables[1].measure(constraints.copy(minWidth = 0, minHeight = 0))
        val previewPlaceable = measurables[2].measure(Constraints.fixed(menuPlaceable.width, menuPlaceable.height))

        val totalW = maxOf(pillPlaceable.width, menuPlaceable.width)
        val totalH = menuPlaceable.height + gapPx + pillPlaceable.height
        val canvasPlaceable = measurables[3].measure(Constraints.fixed(totalW, totalH))

        val pillX = (totalW - pillPlaceable.width) / 2
        val pillY = totalH - pillPlaceable.height
        val menuX = (totalW - menuPlaceable.width) / 2
        val edgeT = (morph / 0.84f).coerceIn(0f, 1.05f)
        val menuY = ((pillPlaceable.height + gapPx) * (1f - edgeT)).roundToInt()

        layout(totalW, totalH) {
            if (expanded || clampedP > 0.008f) {
                canvasPlaceable.placeRelative(0, 0)
                previewPlaceable.placeRelative(menuX, menuY)
                menuPlaceable.placeRelative(menuX, menuY)
            }
            pillPlaceable.placeRelative(pillX, pillY)
        }
    }
}
