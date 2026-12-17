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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.app.framr.data.TrashedItem
import com.app.framr.ui.components.GlassCircleButton
import com.app.framr.ui.components.GlassPillButton
import com.app.framr.ui.components.LiquidGlassModalOverlay
import com.app.framr.ui.components.bouncyClickable
import com.app.framr.ui.components.liquidGlass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrashScreen(
    items: List<TrashedItem>,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onBack: () -> Unit,
    onRestoreSelected: (List<TrashedItem>) -> Unit,
    onDeleteSelected: (List<TrashedItem>) -> Unit,
    onEmptyAll: () -> Unit
) {
    val hazeState = remember { HazeState() }
    val haptic = LocalHapticFeedback.current
    var selectionMode by remember { mutableStateOf(false) }
    var selectedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showEmptyConfirm by remember { mutableStateOf(false) }

    val selectedItems = remember(items, selectedPaths) {
        items.filter { it.trashPath in selectedPaths }
    }

    BackHandler {
        when {
            showEmptyConfirm -> showEmptyConfirm = false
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
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxSize()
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
                        text = "Trash",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Folder framr_trash · dihapus permanen otomatis setelah 15 hari",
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
                            text = "Trash kosong.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(items, key = { it.trashPath }) { item ->
                    val isSelected = item.trashPath in selectedPaths
                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 0.90f else 1f,
                        animationSpec = spring(dampingRatio = 0.6f, stiffness = 420f),
                        label = "trashTileScale"
                    )
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(if (isSelected) 10.dp else 3.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .combinedClickable(
                                onClick = {
                                    if (!selectionMode) {
                                        selectionMode = true
                                        selectedPaths = setOf(item.trashPath)
                                    } else {
                                        val next = if (isSelected) selectedPaths - item.trashPath else selectedPaths + item.trashPath
                                        selectedPaths = next
                                        if (next.isEmpty()) selectionMode = false
                                    }
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    selectionMode = true
                                    selectedPaths = selectedPaths + item.trashPath
                                }
                            )
                    ) {
                        AsyncImage(
                            model = File(item.trashPath),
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
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(5.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.65f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${item.daysLeft()}h",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Top Floating Liquid Glass Bar (Back + Select / Select All / Kosongkan)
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
                        contentDescription = "Batal",
                        hazeState = hazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        onClick = {
                            selectionMode = false
                            selectedPaths = emptySet()
                        },
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    GlassPillButton(
                        text = "${selectedPaths.size} dipilih",
                        hazeState = hazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        onClick = {}
                    )
                }
                val allSelected = items.isNotEmpty() && selectedPaths.size >= items.size
                GlassPillButton(
                    text = if (allSelected) "Batal Semua" else "Pilih Semua",
                    hazeState = hazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    onClick = {
                        selectedPaths = if (allSelected) emptySet() else items.map { it.trashPath }.toSet()
                        if (selectedPaths.isEmpty()) selectionMode = false
                    }
                )
            } else {
                GlassCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBackIosNew,
                    contentDescription = "Kembali",
                    hazeState = hazeState,
                    liquidGlassEnabled = liquidGlassEnabled,
                    reduceDynamicBlur = reduceDynamicBlur,
                    onClick = onBack
                )
                if (items.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassPillButton(
                            text = "Pilih",
                            hazeState = hazeState,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            onClick = { selectionMode = true }
                        )
                        GlassPillButton(
                            text = "Kosongkan",
                            hazeState = hazeState,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            contentColor = Color(0xFFFF453A),
                            onClick = { showEmptyConfirm = true }
                        )
                    }
                }
            }
        }

        // Bottom Floating Liquid Glass Action Bar when items are selected
        AnimatedVisibility(
            visible = selectedItems.isNotEmpty(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .shadow(20.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.5f))
                    .liquidGlass(
                        hazeState = hazeState,
                        liquidGlassEnabled = liquidGlassEnabled,
                        reduceDynamicBlur = reduceDynamicBlur,
                        shape = CircleShape
                    )
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .bouncyClickable {
                            val batch = selectedItems.toList()
                            selectionMode = false
                            selectedPaths = emptySet()
                            onRestoreSelected(batch)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.RestoreFromTrash,
                        null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        "Pulihkan",
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }

                Row(
                    modifier = Modifier
                        .bouncyClickable {
                            val batch = selectedItems.toList()
                            selectionMode = false
                            selectedPaths = emptySet()
                            onDeleteSelected(batch)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.DeleteForever,
                        null,
                        tint = Color(0xFFFF453A),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        "Hapus Permanen",
                        color = Color(0xFFFF453A),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // Liquid Glass Empty Trash confirmation modal
        LiquidGlassModalOverlay(
            visible = showEmptyConfirm,
            hazeState = hazeState,
            liquidGlassEnabled = liquidGlassEnabled,
            reduceDynamicBlur = reduceDynamicBlur,
            onDismiss = { showEmptyConfirm = false }
        ) {
            Text(
                text = "Kosongkan Trash?",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${items.size} item di framr_trash akan dihapus permanen dan tidak bisa dikembalikan.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Batal",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .bouncyClickable { showEmptyConfirm = false }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFFFF453A))
                        .bouncyClickable {
                            showEmptyConfirm = false
                            onEmptyAll()
                        }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text("Hapus Semua", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                }
            }
        }
    }
}
