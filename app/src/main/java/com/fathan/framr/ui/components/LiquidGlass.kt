package com.fathan.framr.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fathan.framr.data.GlassStyle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

@Composable
fun Modifier.liquidGlass(
    hazeState: HazeState,
    glassStyle: GlassStyle,
    shape: Shape = RoundedCornerShape(28.dp),
    darkOverride: Boolean? = null
): Modifier {
    val isDark = darkOverride ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val blurRadius = when (glassStyle) {
        GlassStyle.CLEAR -> 10.dp
        GlassStyle.BALANCED -> 20.dp
        GlassStyle.FROSTED -> 34.dp
    }
    val tintAlpha = when (glassStyle) {
        GlassStyle.CLEAR -> if (isDark) 0.16f else 0.24f
        GlassStyle.BALANCED -> if (isDark) 0.34f else 0.46f
        GlassStyle.FROSTED -> if (isDark) 0.58f else 0.70f
    }
    val baseTint = if (isDark) Color(0xFF1A1A1D) else Color(0xFFFFFFFF)
    val rimTop = if (isDark) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.75f)
    val rimBottom = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.08f)

    return this
        .clip(shape)
        .hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = baseTint,
                tint = HazeTint(baseTint.copy(alpha = tintAlpha)),
                blurRadius = blurRadius,
                noiseFactor = 0.06f
            )
        )
        .border(
            width = 0.75.dp,
            brush = Brush.verticalGradient(listOf(rimTop, rimBottom)),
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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .height(62.dp)
                .liquidGlass(hazeState, glassStyle, shape = CircleShape)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val active = tab == selectedTab
                val pillBg by animateColorAsState(
                    targetValue = when {
                        active && isDark -> Color.White.copy(alpha = 0.18f)
                        active && !isDark -> Color.Black.copy(alpha = 0.09f)
                        else -> Color.Transparent
                    },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "pillBg"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (active) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f)
                    },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "contentColor"
                )
                val horizontalPad by animateDpAsState(
                    targetValue = if (active) 20.dp else 16.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "pad"
                )

                Row(
                    modifier = Modifier
                        .height(50.dp)
                        .clip(CircleShape)
                        .background(pillBg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(tab) }
                        .padding(horizontal = horizontalPad),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = contentColor,
                        modifier = Modifier.size(21.dp)
                    )
                    if (active) {
                        Text(
                            text = tab.label,
                            color = contentColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
