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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.framr.data.GlassStyle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlin.math.roundToInt

@Composable
fun Modifier.liquidGlass(
    hazeState: HazeState,
    glassStyle: GlassStyle,
    shape: Shape = RoundedCornerShape(32.dp),
    darkOverride: Boolean? = null
): Modifier {
    val isDark = darkOverride ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val blurRadius = when (glassStyle) {
        GlassStyle.CLEAR -> 8.dp
        GlassStyle.BALANCED -> 14.dp
        GlassStyle.FROSTED -> 22.dp
    }
    val tintAlpha = when (glassStyle) {
        GlassStyle.CLEAR -> if (isDark) 0.22f else 0.30f
        GlassStyle.BALANCED -> if (isDark) 0.42f else 0.55f
        GlassStyle.FROSTED -> if (isDark) 0.65f else 0.78f
    }
    val baseTint = if (isDark) Color(0xFF141416) else Color(0xFFFFFFFF)
    val rimTop = if (isDark) Color.White.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.85f)
    val rimMid = if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.30f)
    val rimBottom = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.10f)

    return this
        .clip(shape)
        .hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = baseTint,
                tint = HazeTint(baseTint.copy(alpha = tintAlpha)),
                blurRadius = blurRadius,
                noiseFactor = 0f
            )
        )
        .border(
            width = 0.85.dp,
            brush = Brush.verticalGradient(listOf(rimTop, rimMid, rimBottom)),
            shape = shape
        )
}

enum class MainTab(val label: String, val icon: ImageVector) {
    LIBRARY("Galeri", Icons.Rounded.PhotoLibrary),
    ALBUMS("Album", Icons.Rounded.FolderCopy),
    SETTINGS("Setelan", Icons.Rounded.Settings)
}

@Composable
fun FloatingGlassDock(
    selectedTab: MainTab,
    hazeState: HazeState,
    glassStyle: GlassStyle,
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

    val targetFraction = if (isDragging) dragFraction else selectedIndex
    val indicatorFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(
            dampingRatio = if (isDragging) Spring.DampingRatioNoBouncy else 0.72f,
            stiffness = if (isDragging) Spring.StiffnessHigh else Spring.StiffnessMediumLow
        ),
        label = "dockSlide"
    )
    val bubbleScale by animateFloatAsState(
        targetValue = if (isDragging) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "bubbleScale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 34.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = if (isDark) 18.dp else 12.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.45f),
                    spotColor = Color.Black.copy(alpha = 0.45f)
                )
                .liquidGlass(hazeState, glassStyle, shape = CircleShape)
                .padding(5.dp)
        ) {
            val innerWidthPx = with(density) { maxWidth.toPx() }
            val slotWidthDp = maxWidth / tabs.size
            val slotWidthPx = innerWidthPx / tabs.size

            val pillBrush = if (isDark) {
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDragging) 0.28f else 0.20f),
                        Color.White.copy(alpha = if (isDragging) 0.14f else 0.09f)
                    )
                )
            } else {
                Brush.verticalGradient(
                    listOf(
                        Color.Black.copy(alpha = if (isDragging) 0.14f else 0.09f),
                        Color.Black.copy(alpha = if (isDragging) 0.08f else 0.05f)
                    )
                )
            }
            val pillRim = if (isDark) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.90f)

            // Sliding Liquid Glass Lens Bubble
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset((indicatorFraction * slotWidthPx).roundToInt(), 0)
                    }
                    .width(slotWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = bubbleScale
                        scaleY = bubbleScale
                    }
                    .clip(CircleShape)
                    .background(pillBrush)
                    .border(0.75.dp, pillRim, CircleShape)
            )

            // Interactive Tab Row (Supports BOTH Tap and Smooth Horizontal Slide!)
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
                                val idx = f.roundToInt().coerceIn(0, tabs.lastIndex)
                                lastHapticIdx = idx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val f = ((change.position.x / slotWidthPx) - 0.5f)
                                    .coerceIn(0f, (tabs.size - 1).toFloat())
                                dragFraction = f
                                val idx = f.roundToInt().coerceIn(0, tabs.lastIndex)
                                if (idx != lastHapticIdx) {
                                    lastHapticIdx = idx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(tabs[idx])
                                }
                            },
                            onDragEnd = {
                                val finalIdx = dragFraction.roundToInt().coerceIn(0, tabs.lastIndex)
                                onSelect(tabs[finalIdx])
                                isDragging = false
                            },
                            onDragCancel = {
                                isDragging = false
                            }
                        )
                    }
            ) {
                tabs.forEachIndexed { idx, tab ->
                    val proximity = (1f - kotlin.math.abs(indicatorFraction - idx)).coerceIn(0f, 1f)
                    val tint = MaterialTheme.colorScheme.onBackground.copy(
                        alpha = 0.48f + (0.52f * proximity)
                    )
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
                                .size(21.dp)
                                .graphicsLayer {
                                    val s = 0.94f + (0.10f * proximity)
                                    scaleX = s
                                    scaleY = s
                                }
                        )
                        Text(
                            text = tab.label,
                            color = tint,
                            fontSize = 10.sp,
                            fontWeight = if (proximity > 0.5f) FontWeight.SemiBold else FontWeight.Medium,
                            lineHeight = 12.sp
                        )
                    }
                }
            }
        }
    }
}
