package com.app.framr.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import com.app.framr.ui.components.LocalLiquidBackdrop
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.lazy.itemsIndexed as lazyRowItemsIndexed
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import coil.size.Precision
import com.app.framr.data.MediaItem
import com.app.framr.ui.components.bouncyClickable
import com.app.framr.ui.components.liquidGlass
import dev.chrisbanes.haze.HazeState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class QuickSearchChip(val label: String, val query: String)

private val QUICK_CHIPS = listOf(
    QuickSearchChip("Hari ini", "hari ini"),
    QuickSearchChip("Kemarin", "kemarin"),
    QuickSearchChip("Minggu ini", "minggu ini"),
    QuickSearchChip("Video", "video"),
    QuickSearchChip("Movies", "movies"),
    QuickSearchChip("Screenshots", "screenshot"),
    QuickSearchChip("Favorit", "favorit"),
)

/**
 * Full-screen iOS 26 Liquid Glass Smart Search overlay.
 * Searches offline across filenames, album/folder names, Indonesian & English dates/days/months/years,
 * relative time ("hari ini", "kemarin", "minggu ini"), and media categories.
 */
@Composable
fun SearchOverlay(
    visible: Boolean,
    allItems: List<MediaItem>,
    favorites: Set<String>,
    hazeState: HazeState,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onSelectItem: (MediaItem, List<MediaItem>) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(enabled = visible) {
        onClose()
    }

    CompositionLocalProvider(LocalLiquidBackdrop provides null) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(150)) + scaleOut(
            targetScale = 0.97f,
            animationSpec = tween(150)
        )
    ) {
        val bg = MaterialTheme.colorScheme.background
        val onBg = MaterialTheme.colorScheme.onBackground
        val isDark = bg.luminance() < 0.5f
        val muted = onBg.copy(alpha = 0.56f)

        var query by remember { mutableStateOf("") }
        val focusRequester = remember { FocusRequester() }

        // Choreographed iOS 26 Search entrance animations (GPU-only via graphicsLayer)
        val searchBarAnim = remember { Animatable(0f) }
        val cancelBtnAnim = remember { Animatable(0f) }

        LaunchedEffect(visible) {
            if (visible) {
                searchBarAnim.snapTo(0f)
                cancelBtnAnim.snapTo(0f)
                launch {
                    searchBarAnim.animateTo(
                        1f,
                        spring(dampingRatio = 0.74f, stiffness = 250f)
                    )
                }
                launch {
                    delay(35L)
                    cancelBtnAnim.animateTo(
                        1f,
                        spring(dampingRatio = 0.72f, stiffness = 260f)
                    )
                }
                runCatching { focusRequester.requestFocus() }
            }
        }

        val results = remember(query, allItems, favorites) {
            filterMediaSmart(query = query, items = allItems, favorites = favorites)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bg.copy(alpha = if (isDark) 0.97f else 0.98f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top frosted neutral gray search bar + Batal pill with smooth iOS spring entrance
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .graphicsLayer {
                            val t = searchBarAnim.value
                            alpha = t.coerceIn(0f, 1f)
                            translationY = -18.dp.toPx() * (1f - t)
                            val sc = 0.94f + 0.06f * t
                            scaleX = sc
                            scaleY = sc
                        }
                        .liquidGlass(
                            hazeState = null,
                            liquidGlassEnabled = liquidGlassEnabled,
                            reduceDynamicBlur = reduceDynamicBlur,
                            shape = CircleShape,
                            elevatedPopover = false
                        )
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Cari",
                        tint = muted,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Cari nama, tanggal, hari, folder...",
                                color = muted,
                                fontSize = 14.5.sp,
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = onBg,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = MaterialTheme.typography.bodyLarge.fontFamily
                            ),
                            cursorBrush = SolidColor(onBg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                    }
                    if (query.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(onBg.copy(alpha = 0.14f))
                                .bouncyClickable { query = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Hapus",
                                tint = onBg,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .height(44.dp)
                        .graphicsLayer {
                            val t = cancelBtnAnim.value
                            alpha = t.coerceIn(0f, 1f)
                            translationX = 22.dp.toPx() * (1f - t)
                            val sc = 0.90f + 0.10f * t
                            scaleX = sc
                            scaleY = sc
                        }
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF2E2E32) else Color(0xFFE5E5EA))
                        .bouncyClickable(pressedScale = 0.92f) { onClose() }
                        .padding(horizontal = 15.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Batal",
                        color = onBg,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Quick filter chips with staggered cascading iOS spring entrance
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                lazyRowItemsIndexed(QUICK_CHIPS, key = { _, chip -> chip.label }) { index, chip ->
                    val active = query.trim().equals(chip.query, ignoreCase = true)
                    val chipAnim = remember(visible) { Animatable(0f) }
                    LaunchedEffect(visible) {
                        if (visible) {
                            chipAnim.snapTo(0f)
                            delay(40L + (index.coerceAtMost(6) * 30L))
                            chipAnim.animateTo(
                                1f,
                                spring(dampingRatio = 0.72f, stiffness = 270f)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                val t = chipAnim.value
                                alpha = t.coerceIn(0f, 1f)
                                translationY = 14.dp.toPx() * (1f - t)
                                val sc = 0.90f + 0.10f * t
                                scaleX = sc
                                scaleY = sc
                            }
                            .clip(CircleShape)
                            .background(
                                if (active) onBg
                                else if (isDark) Color(0xFF2E2E32) else Color(0xFFE5E5EA)
                            )
                            .bouncyClickable(pressedScale = 0.92f) {
                                query = if (active) "" else chip.query
                            }
                            .padding(horizontal = 13.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = chip.label,
                            color = if (active) bg else onBg,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Result count header
            Text(
                text = if (query.isBlank()) {
                    "Terbaru · ${results.size} item"
                } else {
                    "${results.size} hasil untuk \"${query.trim()}\""
                },
                color = muted,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
            )

            if (results.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = muted.copy(alpha = 0.5f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Tidak ada foto atau video yang cocok",
                            color = muted,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Coba kata kunci seperti \"Desember\", \"Jumat\", atau \"Video\"",
                            color = muted.copy(alpha = 0.72f),
                            fontSize = 12.5.sp
                        )
                    }
                }
            } else {
                val context = LocalContext.current
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 2.dp, end = 2.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(
                        items = results,
                        key = { it.id * 2 + if (it.isVideo) 1 else 0 },
                        contentType = { if (it.isVideo) "video" else "image" }
                    ) { item ->
                        val req = remember(item.uri, item.isVideo) {
                            ImageRequest.Builder(context)
                                .data(item.uri)
                                .size(200)
                                .precision(Precision.INEXACT)
                                .allowRgb565(true)
                                .crossfade(false)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .apply { if (item.isVideo) videoFrameMillis(0L) }
                                .build()
                        }
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clickable { onSelectItem(item, results) }
                        ) {
                            AsyncImage(
                                model = req,
                                contentDescription = item.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (item.isVideo) {
            val totalSec = (item.durationMs / 1000L).coerceAtLeast(0L)
            val durLabel = "%d:%02d".format(totalSec / 60L, totalSec % 60L)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(26.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.48f))
                        )
                    )
            )
            Text(
                text = durLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.60f),
                        offset = Offset(0f, 1f),
                        blurRadius = 4f
                    )
                ),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 4.dp)
            )
        }
                        }
                    }
                }
            }
        }
    }
    }
}

private fun filterMediaSmart(
    query: String,
    items: List<MediaItem>,
    favorites: Set<String>
): List<MediaItem> {
    val clean = query.trim().lowercase(Locale("id", "ID"))
    if (clean.isEmpty()) return items.take(60)

    val tokens = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
    val calNow = Calendar.getInstance()
    val startTodaySec = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis / 1000L
    val startYesterdaySec = startTodaySec - 86_400L
    val startWeekSec = startTodaySec - 7L * 86_400L

    val idLocale = Locale("id", "ID")
    val enLocale = Locale.ENGLISH
    val fmtId = SimpleDateFormat("EEEE d MMMM MMM yyyy dd/MM/yyyy", idLocale)
    val fmtEn = SimpleDateFormat("EEEE MMMM MMM", enLocale)

    return items.filter { item ->
        // Relative time shortcuts
        if (clean == "hari ini" || clean == "today") {
            return@filter item.dateModifiedSec >= startTodaySec
        }
        if (clean == "kemarin" || clean == "yesterday") {
            return@filter item.dateModifiedSec in startYesterdaySec until startTodaySec
        }
        if (clean == "minggu ini" || clean == "this week") {
            return@filter item.dateModifiedSec >= startWeekSec
        }

        val dateObj = Date(item.dateModifiedSec * 1000L)
        val dateText = "${fmtId.format(dateObj)} ${fmtEn.format(dateObj)}".lowercase(idLocale)
        val isFav = item.path in favorites
        val isMovie = item.isVideo && item.durationMs >= 30L * 60_000L
        val isScreenshot = item.bucketName.contains("screenshot", ignoreCase = true) ||
            item.displayName.contains("screenshot", ignoreCase = true)
        val typeTags = buildString {
            append(if (item.isVideo) " video vid mp4 mov " else " foto photo gambar image jpg png ")
            if (isMovie) append(" movie movies film ")
            if (isFav) append(" favorit favorite fav suka ")
            if (isScreenshot) append(" screenshot screenshots ss tangkapan layar ")
        }
        val haystack = "${item.displayName.lowercase(idLocale)} ${item.bucketName.lowercase(idLocale)} $dateText $typeTags"
        tokens.all { tok -> haystack.contains(tok) }
    }
}

private fun formatSearchDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%d:%02d", m, s)
}
