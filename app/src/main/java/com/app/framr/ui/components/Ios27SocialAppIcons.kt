package com.app.framr.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.app.framr.data.CuratedSocialApp

/**
 * Authentic 4-layer Apple iOS 26 / iOS 27 Liquid Glass app icon renderer:
 * 1. Full-color brand gradient background inside the iOS 26/27 rounder continuous squircle (~25% radius)
 * 2. Soft depth drop-shadow behind foreground artwork
 * 3. Crisp vector brand glyph within the ~80% optical safe zone
 * 4. iOS 27 static top & bottom specular highlight + hairline darkened outer edge (zero slanted shimmer)
 */
@Composable
fun Ios27SocialAppIcon(
    app: CuratedSocialApp,
    size: Dp = 60.dp,
    modifier: Modifier = Modifier
) {
    val cornerRadius = size * 0.25f
    val shape = RoundedCornerShape(cornerRadius)
    val isLightBg = app == CuratedSocialApp.YOUTUBE || app == CuratedSocialApp.GMAIL

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 5.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.28f),
                spotColor = Color.Black.copy(alpha = 0.30f)
            )
            .clip(shape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cr = w * 0.25f

            // Layer 1: Vibrant full-color iOS 26/27 brand background
            drawBrandBackground(app, w, h)

            // Layer 2 & 3: Depth shadow + crisp vector glyph in ~80% optical safe zone
            drawBrandGlyph(app, w, h)

            // Layer 4: iOS 27 Liquid Glass static top/bottom specular highlight + hairline darkened edge
            drawIos27LiquidGlassRim(w, h, cr, isLightBg)
        }
    }
}

/**
 * Official iOS 26/27 "More" ("Lainnya") squircle icon with three horizontal dots (•••)
 * inside a neutral Liquid Glass tile.
 */
@Composable
fun Ios27MoreAppIcon(
    isDark: Boolean,
    size: Dp = 60.dp,
    modifier: Modifier = Modifier
) {
    val cornerRadius = size * 0.25f
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = if (isDark) 5.dp else 3.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (isDark) 0.26f else 0.10f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.28f else 0.12f)
            )
            .clip(shape)
            .background(
                if (isDark) Color(0xFF2C2C30) else Color(0xFFF2F2F7)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cr = w * 0.25f

            drawRect(
                brush = Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(Color(0xFF3A3A40), Color(0xFF252529))
                    } else {
                        listOf(Color(0xFFFFFFFF), Color(0xFFEBEBF0))
                    }
                )
            )

            val dotColor = if (isDark) Color.White else Color(0xFF1C1C1E)
            val dotR = w * 0.068f
            val cy = h * 0.50f
            val spacing = w * 0.21f
            drawCircle(dotColor, radius = dotR, center = Offset(w * 0.5f - spacing, cy))
            drawCircle(dotColor, radius = dotR, center = Offset(w * 0.5f, cy))
            drawCircle(dotColor, radius = dotR, center = Offset(w * 0.5f + spacing, cy))

            drawIos27LiquidGlassRim(w, h, cr, isLightBg = !isDark)
        }
    }
}

private fun DrawScope.drawIos27LiquidGlassRim(
    w: Float,
    h: Float,
    cr: Float,
    isLightBg: Boolean
) {
    // Subtle top vertical light sheen (Apple Icon Composer vertical light angle from above)
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to Color.White.copy(alpha = if (isLightBg) 0.14f else 0.20f),
                0.28f to Color.White.copy(alpha = 0.03f),
                0.76f to Color.Transparent,
                1.00f to Color.Black.copy(alpha = if (isLightBg) 0.05f else 0.14f)
            )
        )
    )

    // Static top & bottom specular inner highlight (iOS 27 refined rim, zero diagonal slant illusion)
    val rimStroke = (w * 0.022f).coerceAtLeast(1.2f)
    val inset = rimStroke * 0.5f
    drawRoundRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to Color.White.copy(alpha = if (isLightBg) 0.72f else 0.52f),
                0.18f to Color.White.copy(alpha = if (isLightBg) 0.18f else 0.14f),
                0.50f to Color.White.copy(alpha = 0.04f),
                0.82f to Color.White.copy(alpha = if (isLightBg) 0.14f else 0.12f),
                1.00f to Color.White.copy(alpha = if (isLightBg) 0.34f else 0.28f)
            )
        ),
        topLeft = Offset(inset, inset),
        size = Size(w - inset * 2f, h - inset * 2f),
        cornerRadius = CornerRadius(cr - inset, cr - inset),
        style = Stroke(width = rimStroke)
    )

    // Hairline darkened outer edge (iOS 27 visual separation & sharpness)
    drawRoundRect(
        color = Color.Black.copy(alpha = if (isLightBg) 0.10f else 0.22f),
        topLeft = Offset(0.5f, 0.5f),
        size = Size(w - 1f, h - 1f),
        cornerRadius = CornerRadius(cr, cr),
        style = Stroke(width = 1f)
    )
}

private fun DrawScope.drawBrandBackground(app: CuratedSocialApp, w: Float, h: Float) {
    when (app) {
        CuratedSocialApp.QUICK_SHARE -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF4BA3FF), Color(0xFF1A73E8))
                )
            )
        }
        CuratedSocialApp.WHATSAPP -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF5AE874), Color(0xFF1EC443))
                )
            )
        }
        CuratedSocialApp.WHATSAPP_BUSINESS -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF42D66A), Color(0xFF129C3B))
                )
            )
        }
        CuratedSocialApp.TELEGRAM -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF3CB4EE), Color(0xFF1E88CE))
                )
            )
        }
        CuratedSocialApp.INSTAGRAM -> {
            // Iconic iOS 26 Instagram multi-stop vibrant gradient (matches 308365.jpg)
            drawRect(
                brush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF6B38FB),
                        0.32f to Color(0xFFD62976),
                        0.68f to Color(0xFFFA5D32),
                        1.00f to Color(0xFFFEDA75)
                    ),
                    start = Offset(w * 0.10f, 0f),
                    end = Offset(w * 0.90f, h)
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFD85A).copy(alpha = 0.78f), Color.Transparent),
                    center = Offset(w * 0.26f, h * 0.92f),
                    radius = w * 0.65f
                )
            )
        }
        CuratedSocialApp.TIKTOK -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF1D1D22), Color(0xFF0A0A0D))
                )
            )
        }
        CuratedSocialApp.FACEBOOK -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF2882FF), Color(0xFF0B5CE5))
                )
            )
        }
        CuratedSocialApp.MESSENGER -> {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFF5F8D), Color(0xFFA033FF), Color(0xFF0084FF)),
                    start = Offset(w, 0f),
                    end = Offset(0f, h)
                )
            )
        }
        CuratedSocialApp.X -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF222226), Color(0xFF09090B))
                )
            )
        }
        CuratedSocialApp.THREADS -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF232327), Color(0xFF0A0A0C))
                )
            )
        }
        CuratedSocialApp.DISCORD -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF6E7BFF), Color(0xFF505CE8))
                )
            )
        }
        CuratedSocialApp.YOUTUBE, CuratedSocialApp.GMAIL -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFFFFFFF), Color(0xFFF2F2F7))
                )
            )
        }
        CuratedSocialApp.SNAPCHAT -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFFFFC1A), Color(0xFFF7E800))
                )
            )
        }
        CuratedSocialApp.LINE -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF23DF62), Color(0xFF00B900))
                )
            )
        }
        CuratedSocialApp.PINTEREST -> {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFF0283E), Color(0xFFBD081C))
                )
            )
        }
    }
}

private fun DrawScope.drawBrandGlyph(app: CuratedSocialApp, w: Float, h: Float) {
    when (app) {
        CuratedSocialApp.QUICK_SHARE -> {
            // Iconic Quick Share twin opposing curved arrows inside crisp ring
            val cx = w * 0.5f
            val cy = h * 0.5f
            val r = w * 0.30f
            val stroke = w * 0.072f
            // Subtle glass disc behind arrows
            drawCircle(
                color = Color.White.copy(alpha = 0.16f),
                radius = w * 0.36f,
                center = Offset(cx, cy)
            )
            // Top right-pointing arrow
            val topPath = Path().apply {
                moveTo(cx - r * 0.62f, cy - r * 0.28f)
                lineTo(cx + r * 0.55f, cy - r * 0.28f)
                moveTo(cx + r * 0.22f, cy - r * 0.62f)
                lineTo(cx + r * 0.58f, cy - r * 0.28f)
                lineTo(cx + r * 0.22f, cy + r * 0.06f)
            }
            // Bottom left-pointing arrow
            val botPath = Path().apply {
                moveTo(cx + r * 0.62f, cy + r * 0.28f)
                lineTo(cx - r * 0.55f, cy + r * 0.28f)
                moveTo(cx - r * 0.22f, cy - r * 0.06f)
                lineTo(cx - r * 0.58f, cy + r * 0.28f)
                lineTo(cx - r * 0.22f, cy + r * 0.62f)
            }
            drawPath(topPath, Color.White, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(botPath, Color.White, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        CuratedSocialApp.WHATSAPP -> {
            val cx = w * 0.50f
            val cy = h * 0.49f
            val r = w * 0.31f
            val ringStroke = w * 0.072f

            // Speech bubble ring + tail
            val bubble = Path().apply {
                addArc(
                    oval = Rect(cx - r, cy - r, cx + r, cy + r),
                    startAngleDegrees = 148f,
                    sweepAngleDegrees = 326f
                )
                lineTo(cx - r * 1.02f, cy + r * 0.98f)
                close()
            }
            drawPath(bubble, Color.White, style = Stroke(ringStroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

            // Classic curved phone handset inside
            val phone = Path().apply {
                moveTo(cx - r * 0.34f, cy - r * 0.38f)
                cubicTo(
                    cx - r * 0.46f, cy - r * 0.08f,
                    cx - r * 0.06f, cy + r * 0.38f,
                    cx + r * 0.36f, cy + r * 0.34f
                )
                lineTo(cx + r * 0.42f, cy + r * 0.16f)
                lineTo(cx + r * 0.18f, cy + r * 0.08f)
                lineTo(cx + r * 0.06f, cy + r * 0.18f)
                cubicTo(
                    cx - r * 0.08f, cy + r * 0.12f,
                    cx - r * 0.18f, cy - r * 0.02f,
                    cx - r * 0.14f, cy - r * 0.14f
                )
                lineTo(cx - r * 0.06f, cy - r * 0.26f)
                lineTo(cx - r * 0.18f, cy - r * 0.44f)
                close()
            }
            drawPath(phone, Color.White)
        }

        CuratedSocialApp.WHATSAPP_BUSINESS -> {
            val cx = w * 0.50f
            val cy = h * 0.49f
            val r = w * 0.31f
            val ringStroke = w * 0.072f
            val bubble = Path().apply {
                addArc(
                    oval = Rect(cx - r, cy - r, cx + r, cy + r),
                    startAngleDegrees = 148f,
                    sweepAngleDegrees = 326f
                )
                lineTo(cx - r * 1.02f, cy + r * 0.98f)
                close()
            }
            drawPath(bubble, Color.White, style = Stroke(ringStroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            // Bold "B" inside
            val bStroke = w * 0.068f
            val bPath = Path().apply {
                moveTo(cx - r * 0.24f, cy - r * 0.40f)
                lineTo(cx - r * 0.24f, cy + r * 0.40f)
                lineTo(cx + r * 0.14f, cy + r * 0.40f)
                cubicTo(cx + r * 0.38f, cy + r * 0.40f, cx + r * 0.38f, cy + r * 0.02f, cx + r * 0.12f, cy)
                lineTo(cx - r * 0.24f, cy)
                moveTo(cx - r * 0.24f, cy - r * 0.40f)
                lineTo(cx + r * 0.10f, cy - r * 0.40f)
                cubicTo(cx + r * 0.32f, cy - r * 0.40f, cx + r * 0.32f, cy - r * 0.02f, cx + r * 0.10f, cy)
            }
            drawPath(bPath, Color.White, style = Stroke(bStroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        CuratedSocialApp.TELEGRAM -> {
            // Iconic paper plane
            val plane = Path().apply {
                moveTo(w * 0.77f, h * 0.24f)
                lineTo(w * 0.18f, h * 0.47f)
                lineTo(w * 0.38f, h * 0.55f)
                lineTo(w * 0.67f, h * 0.35f)
                lineTo(w * 0.44f, h * 0.59f)
                lineTo(w * 0.66f, h * 0.75f)
                close()
            }
            val fold = Path().apply {
                moveTo(w * 0.38f, h * 0.55f)
                lineTo(w * 0.43f, h * 0.73f)
                lineTo(w * 0.51f, h * 0.64f)
                close()
            }
            drawPath(plane, Color.White)
            drawPath(fold, Color(0xFFD0ECFA))
        }

        CuratedSocialApp.INSTAGRAM -> {
            val stroke = w * 0.068f
            val pad = w * 0.21f
            val boxSize = w - pad * 2f
            // Outer rounded camera frame
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(pad, pad),
                size = Size(boxSize, boxSize),
                cornerRadius = CornerRadius(boxSize * 0.28f, boxSize * 0.28f),
                style = Stroke(width = stroke)
            )
            // Center lens ring
            drawCircle(
                color = Color.White,
                radius = boxSize * 0.24f,
                center = Offset(w * 0.5f, h * 0.5f),
                style = Stroke(width = stroke)
            )
            // Flash dot top-right
            drawCircle(
                color = Color.White,
                radius = stroke * 0.62f,
                center = Offset(pad + boxSize * 0.76f, pad + boxSize * 0.24f)
            )
        }

        CuratedSocialApp.TIKTOK -> {
            // Iconic 3-layer cyan + pink + white music note (matches 308365.jpg)
            fun drawNote(dx: Float, dy: Float, color: Color) {
                val stroke = w * 0.105f
                val path = Path().apply {
                    // Vertical stem
                    moveTo(w * 0.55f + dx, h * 0.22f + dy)
                    lineTo(w * 0.55f + dx, h * 0.62f + dy)
                    // Bottom J loop
                    addArc(
                        oval = Rect(
                            w * 0.29f + dx,
                            h * 0.49f + dy,
                            w * 0.55f + dx,
                            h * 0.75f + dy
                        ),
                        startAngleDegrees = 0f,
                        sweepAngleDegrees = 255f
                    )
                }
                val flag = Path().apply {
                    moveTo(w * 0.55f + dx, h * 0.23f + dy)
                    cubicTo(
                        w * 0.56f + dx, h * 0.35f + dy,
                        w * 0.65f + dx, h * 0.40f + dy,
                        w * 0.75f + dx, h * 0.41f + dy
                    )
                }
                drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(flag, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            drawNote(-w * 0.032f, -h * 0.025f, Color(0xFF25F4EE))
            drawNote(w * 0.032f, h * 0.025f, Color(0xFFFE2C55))
            drawNote(0f, 0f, Color.White)
        }

        CuratedSocialApp.FACEBOOK -> {
            // Bold iOS Facebook 'f' reaching cleanly to bottom edge (matches 308365.jpg)
            val fPath = Path().apply {
                moveTo(w * 0.44f, h * 1.00f)
                lineTo(w * 0.44f, h * 0.62f)
                lineTo(w * 0.30f, h * 0.62f)
                lineTo(w * 0.30f, h * 0.48f)
                lineTo(w * 0.44f, h * 0.48f)
                lineTo(w * 0.44f, h * 0.37f)
                cubicTo(w * 0.44f, h * 0.22f, w * 0.53f, h * 0.15f, w * 0.67f, h * 0.15f)
                lineTo(w * 0.76f, h * 0.15f)
                lineTo(w * 0.76f, h * 0.29f)
                lineTo(w * 0.69f, h * 0.29f)
                cubicTo(w * 0.62f, h * 0.29f, w * 0.60f, h * 0.33f, w * 0.60f, h * 0.39f)
                lineTo(w * 0.60f, h * 0.48f)
                lineTo(w * 0.75f, h * 0.48f)
                lineTo(w * 0.72f, h * 0.62f)
                lineTo(w * 0.60f, h * 0.62f)
                lineTo(w * 0.60f, h * 1.00f)
                close()
            }
            drawPath(fPath, Color.White)
        }

        CuratedSocialApp.MESSENGER -> {
            val cx = w * 0.5f
            val cy = h * 0.48f
            val r = w * 0.32f
            drawCircle(Color.White, radius = r, center = Offset(cx, cy))
            val tail = Path().apply {
                moveTo(cx - r * 0.58f, cy + r * 0.62f)
                lineTo(cx - r * 0.62f, cy + r * 1.04f)
                lineTo(cx - r * 0.14f, cy + r * 0.84f)
                close()
            }
            drawPath(tail, Color.White)
            // Lightning bolt cutout
            val bolt = Path().apply {
                moveTo(cx - r * 0.52f, cy + r * 0.22f)
                lineTo(cx - r * 0.06f, cy - r * 0.30f)
                lineTo(cx + r * 0.14f, cy - r * 0.04f)
                lineTo(cx + r * 0.52f, cy - r * 0.24f)
                lineTo(cx + r * 0.06f, cy + r * 0.30f)
                lineTo(cx - r * 0.14f, cy + r * 0.04f)
                close()
            }
            drawPath(bolt, Color(0xFF7B4DFF))
        }

        CuratedSocialApp.X -> {
            // Crisp X mark
            val stroke = w * 0.088f
            drawLine(
                color = Color.White,
                start = Offset(w * 0.26f, h * 0.24f),
                end = Offset(w * 0.74f, h * 0.76f),
                strokeWidth = stroke,
                cap = StrokeCap.Square
            )
            drawLine(
                color = Color.White,
                start = Offset(w * 0.73f, h * 0.24f),
                end = Offset(w * 0.27f, h * 0.76f),
                strokeWidth = stroke * 0.65f,
                cap = StrokeCap.Square
            )
        }

        CuratedSocialApp.THREADS -> {
            val cx = w * 0.50f
            val cy = h * 0.50f
            val r = w * 0.27f
            val stroke = w * 0.068f
            drawArc(
                color = Color.White,
                startAngle = 35f,
                sweepAngle = 295f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            drawCircle(
                color = Color.White,
                radius = r * 0.44f,
                center = Offset(cx, cy + r * 0.04f),
                style = Stroke(stroke)
            )
            drawLine(
                color = Color.White,
                start = Offset(cx + r * 0.44f, cy - r * 0.18f),
                end = Offset(cx + r * 0.44f, cy + r * 0.42f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }

        CuratedSocialApp.DISCORD -> {
            val cx = w * 0.50f
            val cy = h * 0.51f
            val clyde = Path().apply {
                moveTo(cx - w * 0.24f, cy - h * 0.20f)
                quadraticTo(cx, cy - h * 0.24f, cx + w * 0.24f, cy - h * 0.20f)
                cubicTo(cx + w * 0.34f, cy - h * 0.04f, cx + w * 0.34f, cy + h * 0.16f, cx + w * 0.23f, cy + h * 0.23f)
                lineTo(cx + w * 0.14f, cy + h * 0.17f)
                quadraticTo(cx, cy + h * 0.21f, cx - w * 0.14f, cy + h * 0.17f)
                lineTo(cx - w * 0.23f, cy + h * 0.23f)
                cubicTo(cx - w * 0.34f, cy + h * 0.16f, cx - w * 0.34f, cy - h * 0.04f, cx - w * 0.24f, cy - h * 0.20f)
                close()
            }
            drawPath(clyde, Color.White)
            drawCircle(Color(0xFF5865F2), radius = w * 0.058f, center = Offset(cx - w * 0.11f, cy + h * 0.01f))
            drawCircle(Color(0xFF5865F2), radius = w * 0.058f, center = Offset(cx + w * 0.11f, cy + h * 0.01f))
        }

        CuratedSocialApp.YOUTUBE -> {
            val rw = w * 0.68f
            val rh = h * 0.48f
            val left = (w - rw) * 0.5f
            val top = (h - rh) * 0.5f
            drawRoundRect(
                color = Color(0xFFFF0033),
                topLeft = Offset(left, top),
                size = Size(rw, rh),
                cornerRadius = CornerRadius(rh * 0.30f, rh * 0.30f)
            )
            val play = Path().apply {
                moveTo(w * 0.43f, h * 0.38f)
                lineTo(w * 0.63f, h * 0.50f)
                lineTo(w * 0.43f, h * 0.62f)
                close()
            }
            drawPath(play, Color.White)
        }

        CuratedSocialApp.SNAPCHAT -> {
            val cx = w * 0.50f
            val cy = h * 0.50f
            val ghost = Path().apply {
                moveTo(cx, cy - h * 0.29f)
                cubicTo(cx + w * 0.17f, cy - h * 0.29f, cx + w * 0.20f, cy - h * 0.12f, cx + w * 0.19f, cy + h * 0.01f)
                cubicTo(cx + w * 0.27f, cy + h * 0.04f, cx + w * 0.28f, cy + h * 0.12f, cx + w * 0.20f, cy + h * 0.15f)
                cubicTo(cx + w * 0.27f, cy + h * 0.24f, cx + w * 0.14f, cy + h * 0.27f, cx, cy + h * 0.28f)
                cubicTo(cx - w * 0.14f, cy + h * 0.27f, cx - w * 0.27f, cy + h * 0.24f, cx - w * 0.20f, cy + h * 0.15f)
                cubicTo(cx - w * 0.28f, cy + h * 0.12f, cx - w * 0.27f, cy + h * 0.04f, cx - w * 0.19f, cy + h * 0.01f)
                cubicTo(cx - w * 0.20f, cy - h * 0.12f, cx - w * 0.17f, cy - h * 0.29f, cx, cy - h * 0.29f)
                close()
            }
            drawPath(ghost, Color.White)
            drawPath(ghost, Color(0xFF141414), style = Stroke(w * 0.036f, join = StrokeJoin.Round))
        }

        CuratedSocialApp.LINE -> {
            val cx = w * 0.50f
            val cy = h * 0.46f
            drawOval(
                color = Color.White,
                topLeft = Offset(cx - w * 0.34f, cy - h * 0.26f),
                size = Size(w * 0.68f, h * 0.52f)
            )
            val tail = Path().apply {
                moveTo(cx - w * 0.04f, cy + h * 0.24f)
                lineTo(cx - w * 0.06f, cy + h * 0.36f)
                lineTo(cx + w * 0.12f, cy + h * 0.22f)
                close()
            }
            drawPath(tail, Color.White)
            // Subtle green chat dots inside
            val dotR = w * 0.038f
            drawCircle(Color(0xFF00B900), dotR, Offset(cx - w * 0.14f, cy))
            drawCircle(Color(0xFF00B900), dotR, Offset(cx, cy))
            drawCircle(Color(0xFF00B900), dotR, Offset(cx + w * 0.14f, cy))
        }

        CuratedSocialApp.PINTEREST -> {
            val cx = w * 0.50f
            val cy = h * 0.48f
            val stroke = w * 0.082f
            val pPath = Path().apply {
                moveTo(cx - w * 0.08f, cy + h * 0.28f)
                lineTo(cx + w * 0.01f, cy - h * 0.12f)
                moveTo(cx - w * 0.14f, cy + h * 0.05f)
                cubicTo(cx - w * 0.24f, cy - h * 0.14f, cx - w * 0.04f, cy - h * 0.28f, cx + w * 0.12f, cy - h * 0.22f)
                cubicTo(cx + w * 0.25f, cy - h * 0.16f, cx + w * 0.22f, cy + h * 0.10f, cx + w * 0.04f, cy + h * 0.12f)
                cubicTo(cx - w * 0.02f, cy + h * 0.12f, cx - w * 0.05f, cy + h * 0.08f, cx - w * 0.04f, cy + h * 0.03f)
            }
            drawPath(pPath, Color.White, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        CuratedSocialApp.GMAIL -> {
            val stroke = w * 0.095f
            val leftX = w * 0.24f
            val rightX = w * 0.76f
            val topY = h * 0.30f
            val botY = h * 0.72f
            val midY = h * 0.53f
            // Left vertical (Blue)
            drawLine(Color(0xFF4285F4), Offset(leftX, topY), Offset(leftX, botY), stroke, cap = StrokeCap.Round)
            // Right vertical (Green)
            drawLine(Color(0xFF34A853), Offset(rightX, topY), Offset(rightX, botY), stroke, cap = StrokeCap.Round)
            // Left diagonal (Red)
            drawLine(Color(0xFFEA4335), Offset(leftX, topY), Offset(w * 0.50f, midY), stroke, cap = StrokeCap.Round)
            // Right diagonal (Yellow/Red)
            drawLine(Color(0xFFFBBC05), Offset(rightX, topY), Offset(w * 0.50f, midY), stroke, cap = StrokeCap.Round)
            drawLine(Color(0xFFC5221F), Offset(leftX, topY), Offset(leftX + w * 0.07f, topY + h * 0.06f), stroke, cap = StrokeCap.Round)
        }
    }
}
