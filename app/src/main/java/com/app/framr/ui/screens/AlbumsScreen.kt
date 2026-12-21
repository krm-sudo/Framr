package com.app.framr.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.PushPin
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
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
import coil.size.Precision
import com.app.framr.data.AlbumFolder
import com.app.framr.data.AppLanguage
import com.app.framr.data.SmartCategory
import com.app.framr.ui.i18n.LocalStrings
import com.app.framr.ui.components.bouncyClickable

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AlbumsScreen(
    albums: List<AlbumFolder>,
    smartCategories: List<SmartCategory> = emptyList(),
    pinnedAlbums: Set<String> = emptySet(),
    profileName: String = "",
    profileAvatarPath: String = "",
    profileAvatarVersion: Long = 0L,
    onOpenProfile: () -> Unit = {},
    onAlbumClick: (AlbumFolder) -> Unit,
    onSmartCategoryClick: (SmartCategory) -> Unit = {},
    onTogglePinAlbum: (AlbumFolder) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uniqueAlbums = remember(albums) { albums.distinctBy { it.name } }
    val haptic = LocalHapticFeedback.current
    val strings = LocalStrings.current
    val isId = strings.language == AppLanguage.INDONESIAN
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var memoriesExpanded by remember { mutableStateOf(true) }
    var pinnedExpanded by remember { mutableStateOf(true) }
    var albumsExpanded by remember { mutableStateOf(true) }

    val pinnedList = remember(albums, pinnedAlbums) {
        albums.filter { it.name in pinnedAlbums }
    }
    val heroHighlights = remember(smartCategories, albums) {
        smartCategories.filter { it.cover != null }.take(5)
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 128.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // iOS 26 Collections Large Title Header + Top-Right Profile Avatar
        item(span = { GridItemSpan(2) }, contentType = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 14.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.collectionsTitle,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.7).sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                FramrProfileAvatar(
                    name = profileName,
                    avatarPath = profileAvatarPath,
                    avatarVersion = profileAvatarVersion,
                    size = 44.dp,
                    borderColor = if (isDark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.10f),
                    modifier = Modifier.bouncyClickable(pressedScale = 0.88f) {
                        onOpenProfile()
                    }
                )
            }
        }

        // Section 1: Sorotan (iOS 26 Memories-style Large Hero Cards)
        if (heroHighlights.isNotEmpty()) {
            item(span = { GridItemSpan(2) }, contentType = "memories_section") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CollectionSectionHeader(
                        title = strings.memoriesTitle,
                        expanded = memoriesExpanded,
                        isDark = isDark,
                        onToggle = { memoriesExpanded = !memoriesExpanded }
                    )
                    AnimatedVisibility(
                        visible = memoriesExpanded,
                        enter = expandVertically(spring(dampingRatio = 0.78f, stiffness = 360f)) + fadeIn(),
                        exit = shrinkVertically(spring(dampingRatio = 0.85f, stiffness = 420f)) + fadeOut()
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(heroHighlights, key = { "hero_${it.id}" }, contentType = { "hero" }) { cat ->
                                val req = remember(cat.cover?.uri) {
                                    ImageRequest.Builder(context)
                                        .data(cat.cover?.uri)
                                        .size(520)
                                        .precision(Precision.INEXACT)
                                        .allowRgb565(true)
                                        .memoryCachePolicy(CachePolicy.ENABLED)
                                        .diskCachePolicy(CachePolicy.ENABLED)
                                        .build()
                                }
                                Box(
                                    modifier = Modifier
                                        .width(214.dp)
                                        .height(206.dp)
                                        .bouncyClickable(pressedScale = 0.95f) {
                                            onSmartCategoryClick(cat)
                                        }
                                        .clip(RoundedCornerShape(24.dp))
                                ) {
                                    AsyncImage(
                                        model = req,
                                        contentDescription = cat.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(92.dp)
                                            .align(Alignment.BottomCenter)
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                                                )
                                            )
                                    )
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(horizontal = 16.dp, vertical = 14.dp)
                                    ) {
                                        Text(
                                            text = cat.name,
                                            color = Color.White,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = (-0.3).sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = strings.itemsCount(cat.count),
                                            color = Color.White.copy(alpha = 0.82f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Pinned & Smart Sortir (iOS 26 Pinned Compact Rounded-Square Carousel)
        if (pinnedList.isNotEmpty() || smartCategories.isNotEmpty()) {
            item(span = { GridItemSpan(2) }, contentType = "pinned_section") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CollectionSectionHeader(
                        title = if (pinnedList.isNotEmpty()) strings.pinnedAndSmartTitle else (if (isId) "Kategori Pintar" else "Smart Categories"),
                        expanded = pinnedExpanded,
                        isDark = isDark,
                        onToggle = { pinnedExpanded = !pinnedExpanded }
                    )
                    AnimatedVisibility(
                        visible = pinnedExpanded,
                        enter = expandVertically(spring(dampingRatio = 0.78f, stiffness = 360f)) + fadeIn(),
                        exit = shrinkVertically(spring(dampingRatio = 0.85f, stiffness = 420f)) + fadeOut()
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(pinnedList, key = { "pin_${it.name}" }, contentType = { "pinned" }) { album ->
                                val req = remember(album.coverItem.uri) {
                                    ImageRequest.Builder(context)
                                        .data(album.coverItem.uri)
                                        .size(280)
                                        .precision(Precision.INEXACT)
                                        .allowRgb565(true)
                                        .memoryCachePolicy(CachePolicy.ENABLED)
                                        .diskCachePolicy(CachePolicy.ENABLED)
                                        .build()
                                }
                                Box(
                                    modifier = Modifier
                                        .size(110.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .combinedClickable(
                                            onClick = { onAlbumClick(album) },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onTogglePinAlbum(album)
                                            }
                                        )
                                ) {
                                    AsyncImage(
                                        model = req,
                                        contentDescription = album.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .align(Alignment.BottomCenter)
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.76f))
                                                )
                                            )
                                    )
                                    Text(
                                        text = album.name,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            items(smartCategories, key = { "smart_${it.id}" }, contentType = { "smart" }) { cat ->
                                val req = remember(cat.cover?.uri) {
                                    ImageRequest.Builder(context)
                                        .data(cat.cover?.uri)
                                        .size(280)
                                        .precision(Precision.INEXACT)
                                        .allowRgb565(true)
                                        .memoryCachePolicy(CachePolicy.ENABLED)
                                        .diskCachePolicy(CachePolicy.ENABLED)
                                        .build()
                                }
                                Box(
                                    modifier = Modifier
                                        .size(110.dp)
                                        .bouncyClickable(pressedScale = 0.94f) { onSmartCategoryClick(cat) }
                                        .clip(RoundedCornerShape(18.dp))
                                ) {
                                    AsyncImage(
                                        model = req,
                                        contentDescription = cat.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .align(Alignment.BottomCenter)
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.76f))
                                                )
                                            )
                                    )
                                    Text(
                                        text = cat.name,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Albums > (Collapsible 2-Column iOS 26 Cards)
        item(span = { GridItemSpan(2) }, contentType = "albums_title") {
            Box(modifier = Modifier.padding(top = 6.dp)) {
                CollectionSectionHeader(
                    title = strings.albumsTitle,
                    subtitle = "${albums.size}",
                    expanded = albumsExpanded,
                    isDark = isDark,
                    onToggle = { albumsExpanded = !albumsExpanded }
                )
            }
        }

        if (albumsExpanded) {
            items(uniqueAlbums, key = { it.name }, contentType = { "album" }) { album ->
                val req = remember(album.coverItem.uri) {
                    ImageRequest.Builder(context)
                        .data(album.coverItem.uri)
                        .size(400)
                        .precision(Precision.INEXACT)
                        .allowRgb565(true)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .build()
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .combinedClickable(
                            onClick = { onAlbumClick(album) },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onTogglePinAlbum(album)
                            }
                        )
                ) {
                    AsyncImage(
                        model = req,
                        contentDescription = album.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.74f))
                                )
                            )
                    )

                    if (album.name in pinnedAlbums) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(9.dp)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.52f))
                                .border(0.7.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = if (isId) "Album disematkan" else "Pinned album",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = album.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = Color.White
                        )
                        Text(
                            text = "${album.count}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionSectionHeader(
    title: String,
    subtitle: String? = null,
    expanded: Boolean,
    isDark: Boolean,
    onToggle: () -> Unit
) {
    val chevronRot by animateFloatAsState(
        targetValue = if (expanded) 0f else -90f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
        label = "sectionChevron"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 2.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                    if (isDark) Color.White.copy(alpha = 0.12f)
                    else Color(0xFF007AFF).copy(alpha = 0.11f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (expanded) (if (LocalStrings.current.language == AppLanguage.INDONESIAN) "Tutup bagian" else "Collapse section") else (if (LocalStrings.current.language == AppLanguage.INDONESIAN) "Buka bagian" else "Expand section"),
                tint = if (isDark) Color.White.copy(alpha = 0.85f) else Color(0xFF007AFF),
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = chevronRot }
            )
        }
    }
}
