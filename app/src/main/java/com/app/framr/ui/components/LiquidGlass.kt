package com.app.framr.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * BitChord / iOS 26 inspired Liquid Glass surface modifier.
 * Uses real-time Haze blur with symmetric specular rim, subtle inner sheen,
 * and crisp outer contour so content shines cleanly through without muddy grey veils.
 */
@Composable
fun Modifier.liquidGlass(
    hazeState: HazeState,
    liquidGlassEnabled: Boolean = true,
    reduceDynamicBlur: Boolean = false,
    shape: Shape = CircleShape,
    darkOverride: Boolean? = null
): Modifier {
    val isDark = darkOverride ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val useRealBlur = liquidGlassEnabled && !reduceDynamicBlur

    val baseTint = if (isDark) Color(0xFF0E0E11) else Color(0xFFFFFFFF)
    val tintAlpha = if (useRealBlur) {
        if (isDark) 0.34f else 0.46f
    } else {
        if (isDark) 0.88f else 0.94f
    }

    // Symmetric iOS 26 specular glass rim
    val rimBrush = if (isDark) {
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.48f),
            0.22f to Color.White.copy(alpha = 0.14f),
            0.55f to Color.White.copy(alpha = 0.08f),
            0.85f to Color.White.copy(alpha = 0.18f),
            1.0f to Color.White.copy(alpha = 0.34f)
        )
    } else {
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.96f),
            0.25f to Color.White.copy(alpha = 0.52f),
            0.65f to Color.Black.copy(alpha = 0.06f),
            1.0f to Color.White.copy(alpha = 0.78f)
        )
    }

    val outerStrokeColor = if (isDark) Color.Black.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.08f)

    val blurModifier = if (useRealBlur) {
        this
            .clip(shape)
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = baseTint,
                    tint = HazeTint(baseTint.copy(alpha = tintAlpha)),
                    blurRadius = 20.dp,
                    noiseFactor = 0f
                )
            )
    } else {
        this
            .clip(shape)
            .background(baseTint.copy(alpha = tintAlpha))
    }

    return blurModifier
        .border(width = 0.9.dp, brush = rimBrush, shape = shape)
        .border(width = 0.35.dp, color = outerStrokeColor, shape = shape)
}

/**
 * Floating circular Liquid Glass icon button (matches BitChord's top-left back button).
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
    size: Dp = 42.dp,
    darkOverride: Boolean? = null
) {
    val isDark = darkOverride ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val iconTint = if (isDark) Color.White else Color(0xFF111113)
    val haptic = LocalHapticFeedback.current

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

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = if (isDark) 10.dp else 6.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.35f)
            )
            .then(glassMod)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(21.dp)
        )
    }
}

enum class MainTab(val label: String, val icon: ImageVector) {
    LIBRARY("Galeri", Icons.Rounded.PhotoLibrary),
    ALBUMS("Album", Icons.Rounded.FolderCopy),
    SETTINGS("Setelan", Icons.Rounded.Settings)
}

/**
 * Floating iOS 26 / BitChord-style Liquid Glass dock.
 * Sliding horizontally scrubs ONLY the magnified liquid lens bubble across tabs
 * without switching pages prematurely — the page switches smoothly on finger release!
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
                dampingRatio = if (isDragging) Spring.DampingRatioNoBouncy else 0.62f,
                stiffness = if (isDragging) Spring.StiffnessHigh else 360f
            )
        },
        label = "dockSlide"
    )

    val stretchX by animateFloatAsState(
        targetValue = if (isDragging && !reduceAnimation) (1.10f + dragVelocityBoost.coerceIn(0f, 0.08f)) else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
        label = "lensStretchX"
    )
    val liftScaleY by animateFloatAsState(
        targetValue = if (isDragging && !reduceAnimation) 1.20f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
        label = "lensLiftY"
    )
    val lensGlowAlpha by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 360f),
        label = "lensGlow"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = if (isDark) 24.dp else 14.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.62f else 0.22f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.62f else 0.22f)
                )
                .liquidGlass(
                    hazeState = hazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    shape = CircleShape
                )
                .padding(5.dp)
        ) {
            val innerWidthPx = with(density) { maxWidth.toPx() }
            val slotWidthDp = maxWidth / tabs.size
            val slotWidthPx = innerWidthPx / tabs.size

            // Resting translucent capsule vs. lifted refracting liquid lens while dragging
            val pillBrush = if (isDark) {
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDragging) 0.26f else 0.22f),
                        Color.White.copy(alpha = if (isDragging) 0.08f else 0.12f),
                        Color.White.copy(alpha = if (isDragging) 0.18f else 0.14f)
                    )
                )
            } else {
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDragging) 0.78f else 0.88f),
                        Color.White.copy(alpha = if (isDragging) 0.36f else 0.56f),
                        Color.White.copy(alpha = if (isDragging) 0.68f else 0.72f)
                    )
                )
            }

            // Subtle chromatic cool-white / warm-white edge shimmer when sliding (iOS 26 lens)
            val lensRimBrush = if (isDragging) {
                Brush.linearGradient(
                    listOf(
                        Color(0xFF9BE7FF).copy(alpha = 0.58f * lensGlowAlpha + 0.25f),
                        Color.White.copy(alpha = 0.86f),
                        Color(0xFFFFDFC4).copy(alpha = 0.45f * lensGlowAlpha + 0.18f)
                    )
                )
            } else {
                Brush.verticalGradient(
                    listOf(
                        if (isDark) Color.White.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.95f),
                        if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f),
                        if (isDark) Color.White.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.85f)
                    )
                )
            }

            // Sliding Liquid Glass Lens Bubble
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset((indicatorFraction * slotWidthPx).roundToInt(), 0)
                    }
                    .width(slotWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = stretchX
                        scaleY = liftScaleY
                    }
                    .clip(CircleShape)
                    .background(pillBrush)
                    .drawBehind {
                        // Subtle inner specular highlight arc at top of the lens
                        if (isDragging) {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    0.0f to Color.White.copy(alpha = if (isDark) 0.32f else 0.65f),
                                    0.45f to Color.Transparent
                                ),
                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                            )
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    0.6f to Color.Transparent,
                                    1.0f to Color.White.copy(alpha = if (isDark) 0.16f else 0.40f)
                                ),
                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                    }
                    .border(
                        width = if (isDragging) 1.25.dp else 0.85.dp,
                        brush = lensRimBrush,
                        shape = CircleShape
                    )
            )

            // Interactive Tab Row — drag scrubs ONLY the lens bubble, release switches the page!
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
                                dragVelocityBoost = (abs(dragAmount) / 28f).coerceIn(0f, 0.08f)
                                val idx = f.roundToInt().coerceIn(0, tabs.lastIndex)
                                if (idx != lastHapticIdx) {
                                    lastHapticIdx = idx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    // Intentionally NOT calling onSelect here — wait until finger release!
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
                    val activeTint = MaterialTheme.colorScheme.onBackground
                    val tint = activeTint.copy(
                        alpha = if (isDark) {
                            0.55f + (0.45f * proximity)
                        } else {
                            0.48f + (0.52f * proximity)
                        }
                    )
                    val magnify = if (isDragging) 1f + (0.14f * proximity) else 0.96f + (0.06f * proximity)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                            fontWeight = if (proximity > 0.5f) FontWeight.SemiBold else FontWeight.Medium,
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
