package com.app.framr.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.app.framr.ui.components.PopupMenuController
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.app.framr.data.VaultItem
import androidx.compose.runtime.CompositionLocalProvider
import com.app.framr.ui.components.GlassCircleButton
import com.app.framr.ui.components.LocalLiquidBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import com.app.framr.ui.components.IosIcons
import com.app.framr.ui.i18n.LocalStrings
import com.app.framr.ui.components.GlassPillButton
import com.app.framr.ui.components.bouncyClickable
import com.app.framr.ui.components.liquidGlass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VaultScreen(
    items: List<VaultItem>,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onBack: () -> Unit,
    onOpenItem: (Int) -> Unit,
    onUnhideSelected: (List<VaultItem>) -> Unit
) {
    val context = LocalContext.current
    val hazeState = remember { HazeState() }
    val bgColor = MaterialTheme.colorScheme.background
    val screenBackdrop = rememberLayerBackdrop {
        drawRect(bgColor)
        drawContent()
    }
    val haptic = LocalHapticFeedback.current
    val strings = LocalStrings.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var selectionMode by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    val menuDismissNonce by PopupMenuController.dismissNonce.collectAsState()
    LaunchedEffect(menuDismissNonce) {
        if (menuDismissNonce > 0) showMenu = false
    }
    var selectedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(items) {
        val valid = items.map { it.vaultPath }.toSet()
        selectedPaths = selectedPaths.intersect(valid)
        if (items.isEmpty()) selectionMode = false
    }

    val selectedItems = remember(items, selectedPaths) {
        items.filter { it.vaultPath in selectedPaths }
    }

    BackHandler {
        when {
            showMenu -> showMenu = false
            selectionMode -> {
                selectionMode = false
                selectedPaths = emptySet()
            }
            else -> onBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val uniqueVaultItems = remember(items) { items.distinctBy { it.vaultPath } }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(screenBackdrop)
                .hazeSource(hazeState),
            contentPadding = PaddingValues(start = 2.dp, end = 2.dp, top = 66.dp, bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            item(span = { GridItemSpan(3) }) {
                Column(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 14.dp)
                ) {
                    Text(
                        text = strings.vaultTitle,
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Tersembunyi dari galeri & aplikasi lain · ketuk untuk lihat/putar",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (items.isEmpty()) {
                item(span = { GridItemSpan(3) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Belum ada foto atau video tersembunyi.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                itemsIndexed(uniqueVaultItems, key = { _, it -> it.vaultPath }, contentType = { _, _ -> "vault_tile" }) { index, item ->
                    val isSelected = item.vaultPath in selectedPaths
                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 0.90f else 1f,
                        animationSpec = spring(dampingRatio = 0.6f, stiffness = 420f),
                        label = "vaultTileScale"
                    )
                    val thumbReq = remember(item.vaultPath) {
                        ImageRequest.Builder(context)
                            .data(File(item.vaultPath))
                            .size(360)
                            .crossfade(140)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.DISABLED)
                            .build()
                    }
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(if (isSelected) 10.dp else 3.dp))
                            .combinedClickable(
                                onClick = {
                                    if (!selectionMode) {
                                        showMenu = false
                                        onOpenItem(index)
                                    } else {
                                        val next = if (isSelected) selectedPaths - item.vaultPath else selectedPaths + item.vaultPath
                                        selectedPaths = next
                                        if (next.isEmpty()) selectionMode = false
                                    }
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    showMenu = false
                                    selectionMode = true
                                    selectedPaths = selectedPaths + item.vaultPath
                                }
                            )
                    ) {
                        AsyncImage(
                            model = thumbReq,
                            contentDescription = item.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .clip(RoundedCornerShape(if (isSelected) 10.dp else 0.dp))
                        )
                        if (item.isVideo) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(5.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.62f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Video",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Video",
                                    color = Color.White,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (isSelected) {
                            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
                        }
                        if (selectionMode) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
                                    .size(22.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        null,
                                        tint = Color(0xFF0A84FF),
                                        modifier = Modifier
                                            .size(22.dp)
                                            .background(Color.White, CircleShape)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.3f))
                                            .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top Floating Liquid Glass Bar (Back / Close + Selected Count + ... Menu — zero bottom dock!)
        CompositionLocalProvider(LocalLiquidBackdrop provides screenBackdrop) {
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassCircleButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = strings.cancel,
                        hazeState = hazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        onClick = {
                            showMenu = false
                            selectionMode = false
                            selectedPaths = emptySet()
                        },
                        size = 46.dp,
                        iconSize = 22.dp
                    )
                    GlassPillButton(
                        text = strings.selectedCount(selectedPaths.size),
                        hazeState = hazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        onClick = {}
                    )
                }
            } else {
                GlassCircleButton(
                    icon = IosIcons.ChevronLeft,
                    contentDescription = strings.back,
                    hazeState = hazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    onClick = onBack
                )
            }
            if (items.isNotEmpty()) {
                GlassCircleButton(
                    icon = IosIcons.Ellipsis,
                    contentDescription = strings.more,
                    hazeState = hazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    onClick = { showMenu = !showMenu },
                    size = 48.dp,
                    iconSize = 25.dp
                )
            }
        }

        if (showMenu) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showMenu = false }
            )
        }

        AnimatedVisibility(
            visible = showMenu && items.isNotEmpty(),
            enter = fadeIn(tween(150)) + scaleIn(
                initialScale = 0.86f,
                transformOrigin = TransformOrigin(1f, 0f),
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f)
            ),
            exit = fadeOut(tween(120)) + scaleOut(
                targetScale = 0.90f,
                transformOrigin = TransformOrigin(1f, 0f),
                animationSpec = tween(120)
            ),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 66.dp, end = 16.dp)
        ) {
            val menuShape = RoundedCornerShape(22.dp)
            val menuFg = if (isDark) Color.White else Color(0xFF111113)
            val dividerColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
            val allSelected = items.isNotEmpty() && items.all { it.vaultPath in selectedPaths }
            Column(
                modifier = Modifier
                    .width(222.dp)
                    .shadow(if (isDark) 24.dp else 14.dp, menuShape, ambientColor = Color.Black.copy(alpha = 0.45f))
                    .liquidGlass(
                        hazeState = hazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        shape = menuShape,
                        elevatedPopover = true
                    )
                    .padding(vertical = 6.dp)
            ) {
                if (!selectionMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClickable(pressedScale = 0.96f) {
                                showMenu = false
                                selectionMode = true
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = menuFg, modifier = Modifier.size(20.dp))
                        Text(strings.select, color = menuFg, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClickable(pressedScale = 0.96f) {
                                showMenu = false
                                selectedPaths = if (allSelected) emptySet() else items.map { it.vaultPath }.toSet()
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = menuFg, modifier = Modifier.size(20.dp))
                        Text(if (allSelected) strings.deselectAll else strings.selectAll, color = menuFg, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (selectedItems.isNotEmpty()) {
                        HorizontalDivider(thickness = 0.6.dp, color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyClickable(pressedScale = 0.96f) {
                                    showMenu = false
                                    val batch = selectedItems.toList()
                                    selectionMode = false
                                    selectedPaths = emptySet()
                                    onUnhideSelected(batch)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(IosIcons.LockOpen, null, tint = menuFg, modifier = Modifier.size(20.dp))
                            Text(strings.unhideItems, color = menuFg, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        }
    }
}
