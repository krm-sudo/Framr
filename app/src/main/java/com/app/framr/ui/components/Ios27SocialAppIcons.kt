package com.app.framr.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.framr.R
import com.app.framr.data.CuratedSocialApp

/**
 * Renders authentic Apple iOS 26 Liquid Glass app icons using bundled high-res PNG drawables
 * extracted from the official iOS 26 icon pack, with crisp Apple-styled fallbacks for apps
 * without a dedicated PNG (Quick Share / AirDrop, WA Business, Pinterest, Snapchat).
 */
@Composable
fun Ios27SocialAppIcon(
    app: CuratedSocialApp,
    size: Dp = 66.dp,
    modifier: Modifier = Modifier
) {
    @DrawableRes val resId: Int? = when (app) {
        CuratedSocialApp.WHATSAPP -> R.drawable.ic_ios26_whatsapp
        CuratedSocialApp.TELEGRAM -> R.drawable.ic_ios26_telegram
        CuratedSocialApp.INSTAGRAM -> R.drawable.ic_ios26_instagram
        CuratedSocialApp.TIKTOK -> R.drawable.ic_ios26_tiktok
        CuratedSocialApp.FACEBOOK -> R.drawable.ic_ios26_facebook
        CuratedSocialApp.MESSENGER -> R.drawable.ic_ios26_messenger
        CuratedSocialApp.X -> R.drawable.ic_ios26_x
        CuratedSocialApp.THREADS -> R.drawable.ic_ios26_threads
        CuratedSocialApp.DISCORD -> R.drawable.ic_ios26_discord
        CuratedSocialApp.YOUTUBE -> R.drawable.ic_ios26_youtube
        CuratedSocialApp.LINE -> R.drawable.ic_ios26_line
        CuratedSocialApp.GMAIL -> R.drawable.ic_ios26_gmail
        CuratedSocialApp.MESSAGES -> R.drawable.ic_ios26_messages
        CuratedSocialApp.GOOGLE_DRIVE -> R.drawable.ic_ios26_drive
        CuratedSocialApp.REDDIT -> R.drawable.ic_ios26_reddit
        else -> null
    }

    if (resId != null) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = app.displayName,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size)
        )
        return
    }

    when (app) {
        CuratedSocialApp.QUICK_SHARE -> Ios26QuickShareAirDropIcon(size = size, modifier = modifier)
        CuratedSocialApp.WHATSAPP_BUSINESS -> Ios26WhatsAppBusinessIcon(size = size, modifier = modifier)
        CuratedSocialApp.PINTEREST -> Ios26CleanBadgeIcon(
            size = size,
            topColor = Color(0xFFF02849),
            bottomColor = Color(0xFFB80022),
            glyph = "P",
            glyphColor = Color.White,
            modifier = modifier
        )
        CuratedSocialApp.SNAPCHAT -> Ios26CleanBadgeIcon(
            size = size,
            topColor = Color(0xFFFFFC00),
            bottomColor = Color(0xFFF2D800),
            glyph = "S",
            glyphColor = Color(0xFF111113),
            modifier = modifier
        )
        else -> Ios26QuickShareAirDropIcon(size = size, modifier = modifier)
    }
}

/**
 * Apple iOS 26 AirDrop-inspired blue concentric Liquid Glass squircle for Android Quick Share.
 */
@Composable
private fun Ios26QuickShareAirDropIcon(
    size: Dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(size * 0.23f)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF2FA8FF), Color(0xFF007AFF), Color(0xFF0055E6))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.50f
            val cy = h * 0.54f

            // Subtle top glass sheen
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.24f),
                        0.45f to Color.Transparent
                    )
                ),
                cornerRadius = CornerRadius(w * 0.23f, w * 0.23f)
            )

            // Concentric AirDrop / Quick Share broadcast rings
            val radii = listOf(w * 0.34f, w * 0.24f, w * 0.14f)
            radii.forEachIndexed { idx, r ->
                val strokeW = w * (0.056f - idx * 0.004f)
                drawArc(
                    color = Color.White.copy(alpha = 0.96f - idx * 0.06f),
                    startAngle = 142f,
                    sweepAngle = 256f,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }

            // Center emitter dot
            drawCircle(
                color = Color.White,
                radius = w * 0.055f,
                center = Offset(cx, cy)
            )

            // Crisp specular edge
            drawRoundRect(
                color = Color.White.copy(alpha = 0.24f),
                topLeft = Offset(1f, 1f),
                size = Size(w - 2f, h - 2f),
                cornerRadius = CornerRadius(w * 0.23f, w * 0.23f),
                style = Stroke(width = 1.5f)
            )
        }
    }
}

/**
 * Uses the real iOS 26 WhatsApp squircle with a clean corner 'B' business pill.
 */
@Composable
private fun Ios26WhatsAppBusinessIcon(
    size: Dp,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.size(size)) {
        Image(
            painter = painterResource(id = R.drawable.ic_ios26_whatsapp),
            contentDescription = "WA Business",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(3.dp)
                .size(size * 0.34f)
                .clip(CircleShape)
                .background(Color(0xFF0A8A3C))
                .border(1.4.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "B",
                color = Color.White,
                fontSize = (size.value * 0.17f).sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun Ios26CleanBadgeIcon(
    size: Dp,
    topColor: Color,
    bottomColor: Color,
    glyph: String,
    glyphColor: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(size * 0.23f)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .border(0.8.dp, Color.White.copy(alpha = 0.22f), shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = glyph,
            color = glyphColor,
            fontSize = (size.value * 0.48f).sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

/**
 * Clean frosted neutral gray "Lainnya" (•••) squircle matching Apple iOS 26 Share Sheet
 * with zero background silhouette or color bleed.
 */
@Composable
fun Ios27MoreAppIcon(
    isDark: Boolean,
    size: Dp = 66.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(size * 0.23f)
    val bg = if (isDark) Color(0xFF2E2E32) else Color(0xFFE5E5EA)
    val rim = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f)
    val dotColor = if (isDark) Color.White else Color(0xFF1C1C1E)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bg)
            .border(0.75.dp, rim, shape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val r = w * 0.064f
            val gap = w * 0.19f
            val cy = h * 0.50f
            val cx = w * 0.50f
            drawCircle(color = dotColor, radius = r, center = Offset(cx - gap, cy))
            drawCircle(color = dotColor, radius = r, center = Offset(cx, cy))
            drawCircle(color = dotColor, radius = r, center = Offset(cx + gap, cy))
        }
    }
}
