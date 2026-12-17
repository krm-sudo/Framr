package com.app.framr.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom SF-Symbols-inspired vector icon set for Framr (iOS 26 aesthetic).
 * Uniform optical stroke weight, generous rounded corners, clean proportions.
 */
object IosIcons {

    private val Ink = SolidColor(Color.Black)

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }

    /** SF `photo.on.rectangle.angled` — Galeri */
    val Photos: ImageVector by lazy {
        icon("IosPhotos") {
            // Back tilted frame edge
            path(
                stroke = Ink,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.5f, 7.2f)
                lineTo(6.2f, 4.9f)
                curveTo(6.5f, 3.9f, 7.5f, 3.3f, 8.5f, 3.6f)
                lineTo(18.8f, 6.2f)
                curveTo(19.8f, 6.5f, 20.4f, 7.5f, 20.1f, 8.5f)
                lineTo(19.7f, 10.2f)
            }
            // Front rounded photo rectangle
            path(
                stroke = Ink,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.5f, 7.5f)
                lineTo(16.5f, 7.5f)
                curveTo(17.9f, 7.5f, 19f, 8.6f, 19f, 10f)
                lineTo(19f, 17.5f)
                curveTo(19f, 18.9f, 17.9f, 20f, 16.5f, 20f)
                lineTo(5.5f, 20f)
                curveTo(4.1f, 20f, 3f, 18.9f, 3f, 17.5f)
                lineTo(3f, 10f)
                curveTo(3f, 8.6f, 4.1f, 7.5f, 5.5f, 7.5f)
                close()
            }
            // Soft mountain ridge inside frame
            path(
                stroke = Ink,
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.4f, 18.2f)
                lineTo(8.8f, 13.6f)
                curveTo(9.3f, 13.1f, 10.1f, 13.1f, 10.6f, 13.6f)
                lineTo(12.6f, 15.6f)
                lineTo(14.6f, 13.8f)
                curveTo(15.1f, 13.3f, 15.9f, 13.4f, 16.3f, 13.9f)
                lineTo(18.2f, 16.4f)
            }
            // Sun dot
            path(fill = Ink) {
                moveTo(14.5f, 10.8f)
                arcTo(1.15f, 1.15f, 0f, true, true, 14.5f, 10.79f)
                close()
            }
        }
    }

    /** SF `rectangle.stack` — Album */
    val Albums: ImageVector by lazy {
        icon("IosAlbums") {
            // Top bar 1
            path(
                stroke = Ink,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(7.2f, 4.2f)
                lineTo(16.8f, 4.2f)
            }
            // Middle bar 2
            path(
                stroke = Ink,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(5.2f, 7.4f)
                lineTo(18.8f, 7.4f)
            }
            // Main front rounded card
            path(
                stroke = Ink,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.8f, 10.6f)
                lineTo(18.2f, 10.6f)
                curveTo(19.6f, 10.6f, 20.8f, 11.8f, 20.8f, 13.2f)
                lineTo(20.8f, 17.4f)
                curveTo(20.8f, 18.8f, 19.6f, 20f, 18.2f, 20f)
                lineTo(5.8f, 20f)
                curveTo(4.4f, 20f, 3.2f, 18.8f, 3.2f, 17.4f)
                lineTo(3.2f, 13.2f)
                curveTo(3.2f, 11.8f, 4.4f, 10.6f, 5.8f, 10.6f)
                close()
            }
        }
    }

    /** SF `slider.horizontal.3` — Setelan (sleek iOS sliders icon, zero clunky Android gear!) */
    val Settings: ImageVector by lazy {
        icon("IosSettings") {
            // Row 1
            path(stroke = Ink, strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round) {
                moveTo(3.5f, 6.5f); lineTo(7.5f, 6.5f)
                moveTo(12.5f, 6.5f); lineTo(20.5f, 6.5f)
            }
            path(stroke = Ink, strokeLineWidth = 1.85f) {
                moveTo(10f, 4.3f)
                arcTo(2.2f, 2.2f, 0f, true, true, 9.99f, 4.3f)
                close()
            }
            // Row 2
            path(stroke = Ink, strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round) {
                moveTo(3.5f, 12f); lineTo(12.5f, 12f)
                moveTo(17.5f, 12f); lineTo(20.5f, 12f)
            }
            path(stroke = Ink, strokeLineWidth = 1.85f) {
                moveTo(15f, 9.8f)
                arcTo(2.2f, 2.2f, 0f, true, true, 14.99f, 9.8f)
                close()
            }
            // Row 3
            path(stroke = Ink, strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round) {
                moveTo(3.5f, 17.5f); lineTo(6.5f, 17.5f)
                moveTo(11.5f, 17.5f); lineTo(20.5f, 17.5f)
            }
            path(stroke = Ink, strokeLineWidth = 1.85f) {
                moveTo(9f, 15.3f)
                arcTo(2.2f, 2.2f, 0f, true, true, 8.99f, 15.3f)
                close()
            }
        }
    }

    /** SF `chevron.left` — Back */
    val ChevronLeft: ImageVector by lazy {
        icon("IosChevronLeft") {
            path(
                stroke = Ink,
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.8f, 5.2f)
                lineTo(8.2f, 12f)
                lineTo(14.8f, 18.8f)
            }
        }
    }

    /** SF `ellipsis` — More (...) */
    val Ellipsis: ImageVector by lazy {
        icon("IosEllipsis") {
            path(fill = Ink) {
                moveTo(6.2f, 12f); arcTo(1.55f, 1.55f, 0f, true, true, 6.2f, 11.99f); close()
                moveTo(12f, 12f); arcTo(1.55f, 1.55f, 0f, true, true, 12f, 11.99f); close()
                moveTo(17.8f, 12f); arcTo(1.55f, 1.55f, 0f, true, true, 17.8f, 11.99f); close()
            }
        }
    }

    /** SF `square.and.arrow.up` — Share */
    val Share: ImageVector by lazy {
        icon("IosShare") {
            path(
                stroke = Ink,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.2f)
                lineTo(12f, 14.2f)
                moveTo(8.4f, 6.8f)
                lineTo(12f, 3.2f)
                lineTo(15.6f, 6.8f)
            }
            path(
                stroke = Ink,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.2f, 10.2f)
                lineTo(6.5f, 10.2f)
                curveTo(5.3f, 10.2f, 4.4f, 11.1f, 4.4f, 12.3f)
                lineTo(4.4f, 18.5f)
                curveTo(4.4f, 19.7f, 5.3f, 20.6f, 6.5f, 20.6f)
                lineTo(17.5f, 20.6f)
                curveTo(18.7f, 20.6f, 19.6f, 19.7f, 19.6f, 18.5f)
                lineTo(19.6f, 12.3f)
                curveTo(19.6f, 11.1f, 18.7f, 10.2f, 17.5f, 10.2f)
                lineTo(15.8f, 10.2f)
            }
        }
    }

    /** SF `heart` (outline) */
    val Heart: ImageVector by lazy {
        icon("IosHeart") {
            path(
                stroke = Ink,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 20f)
                curveTo(12f, 20f, 3.8f, 14.9f, 3.8f, 9.2f)
                curveTo(3.8f, 6.4f, 5.9f, 4.4f, 8.4f, 4.4f)
                curveTo(10.1f, 4.4f, 11.3f, 5.3f, 12f, 6.5f)
                curveTo(12.7f, 5.3f, 13.9f, 4.4f, 15.6f, 4.4f)
                curveTo(18.1f, 4.4f, 20.2f, 6.4f, 20.2f, 9.2f)
                curveTo(20.2f, 14.9f, 12f, 20f, 12f, 20f)
                close()
            }
        }
    }

    /** SF `heart.fill` */
    val HeartFilled: ImageVector by lazy {
        icon("IosHeartFilled") {
            path(fill = Ink) {
                moveTo(12f, 20.3f)
                curveTo(11.6f, 20.3f, 3.5f, 15.1f, 3.5f, 9.2f)
                curveTo(3.5f, 6.2f, 5.8f, 4.1f, 8.4f, 4.1f)
                curveTo(10.2f, 4.1f, 11.4f, 5.1f, 12f, 6.2f)
                curveTo(12.6f, 5.1f, 13.8f, 4.1f, 15.6f, 4.1f)
                curveTo(18.2f, 4.1f, 20.5f, 6.2f, 20.5f, 9.2f)
                curveTo(20.5f, 15.1f, 12.4f, 20.3f, 12f, 20.3f)
                close()
            }
        }
    }

    /** SF `folder` (Move to folder) */
    val FolderMove: ImageVector by lazy {
        icon("IosFolderMove") {
            path(
                stroke = Ink,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.4f, 7.6f)
                curveTo(3.4f, 6.4f, 4.3f, 5.5f, 5.5f, 5.5f)
                lineTo(9.4f, 5.5f)
                lineTo(11.2f, 7.6f)
                lineTo(18.5f, 7.6f)
                curveTo(19.7f, 7.6f, 20.6f, 8.5f, 20.6f, 9.7f)
                lineTo(20.6f, 17.4f)
                curveTo(20.6f, 18.6f, 19.7f, 19.5f, 18.5f, 19.5f)
                lineTo(5.5f, 19.5f)
                curveTo(4.3f, 19.5f, 3.4f, 18.6f, 3.4f, 17.4f)
                close()
            }
            // Subtle right arrow inside folder
            path(
                stroke = Ink,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.2f, 13.6f)
                lineTo(14.8f, 13.6f)
                moveTo(12.6f, 11.4f)
                lineTo(14.8f, 13.6f)
                lineTo(12.6f, 15.8f)
            }
        }
    }

    /** SF `lock` (Hide / Vault) */
    val Lock: ImageVector by lazy {
        icon("IosLock") {
            path(
                stroke = Ink,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.2f, 10.2f)
                lineTo(8.2f, 7.6f)
                curveTo(8.2f, 5.4f, 9.9f, 3.8f, 12f, 3.8f)
                curveTo(14.1f, 3.8f, 15.8f, 5.4f, 15.8f, 7.6f)
                lineTo(15.8f, 10.2f)
            }
            path(
                stroke = Ink,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.6f, 10.2f)
                lineTo(17.4f, 10.2f)
                curveTo(18.6f, 10.2f, 19.5f, 11.1f, 19.5f, 12.3f)
                lineTo(19.5f, 18.1f)
                curveTo(19.5f, 19.3f, 18.6f, 20.2f, 17.4f, 20.2f)
                lineTo(6.6f, 20.2f)
                curveTo(5.4f, 20.2f, 4.5f, 19.3f, 4.5f, 18.1f)
                lineTo(4.5f, 12.3f)
                curveTo(4.5f, 11.1f, 5.4f, 10.2f, 6.6f, 10.2f)
                close()
            }
        }
    }

    /** SF `lock.open` */
    val LockOpen: ImageVector by lazy {
        icon("IosLockOpen") {
            path(
                stroke = Ink,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.2f, 10.2f)
                lineTo(8.2f, 7.4f)
                curveTo(8.2f, 5.2f, 9.9f, 3.6f, 12f, 3.6f)
                curveTo(13.8f, 3.6f, 15.3f, 4.8f, 15.7f, 6.4f)
            }
            path(
                stroke = Ink,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.6f, 10.2f)
                lineTo(17.4f, 10.2f)
                curveTo(18.6f, 10.2f, 19.5f, 11.1f, 19.5f, 12.3f)
                lineTo(19.5f, 18.1f)
                curveTo(19.5f, 19.3f, 18.6f, 20.2f, 17.4f, 20.2f)
                lineTo(6.6f, 20.2f)
                curveTo(5.4f, 20.2f, 4.5f, 19.3f, 4.5f, 18.1f)
                lineTo(4.5f, 12.3f)
                curveTo(4.5f, 11.1f, 5.4f, 10.2f, 6.6f, 10.2f)
                close()
            }
        }
    }

    /** SF `trash` */
    val Trash: ImageVector by lazy {
        icon("IosTrash") {
            path(
                stroke = Ink,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.2f, 6.6f); lineTo(19.8f, 6.6f)
                moveTo(9.2f, 6.6f); lineTo(9.6f, 4.5f)
                curveTo(9.8f, 3.9f, 10.3f, 3.6f, 10.9f, 3.6f)
                lineTo(13.1f, 3.6f)
                curveTo(13.7f, 3.6f, 14.2f, 3.9f, 14.4f, 4.5f)
                lineTo(14.8f, 6.6f)
            }
            path(
                stroke = Ink,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.2f, 6.6f)
                lineTo(7.1f, 18.3f)
                curveTo(7.2f, 19.5f, 8.1f, 20.4f, 9.3f, 20.4f)
                lineTo(14.7f, 20.4f)
                curveTo(15.9f, 20.4f, 16.8f, 19.5f, 16.9f, 18.3f)
                lineTo(17.8f, 6.6f)
            }
            path(stroke = Ink, strokeLineWidth = 1.65f, strokeLineCap = StrokeCap.Round) {
                moveTo(10.2f, 10.5f); lineTo(10.5f, 16.5f)
                moveTo(13.8f, 10.5f); lineTo(13.5f, 16.5f)
            }
        }
    }

    /** SF `play.fill` — soft rounded Apple play triangle */
    val PlayFill: ImageVector by lazy {
        icon("IosPlayFill") {
            path(fill = Ink) {
                moveTo(8.2f, 5.4f)
                curveTo(8.2f, 4.4f, 9.3f, 3.8f, 10.2f, 4.3f)
                lineTo(18.8f, 10.6f)
                curveTo(19.6f, 11.2f, 19.6f, 12.4f, 18.8f, 13.0f)
                lineTo(10.2f, 19.3f)
                curveTo(9.3f, 19.9f, 8.2f, 19.3f, 8.2f, 18.2f)
                close()
            }
        }
    }

    /** SF `pause.fill` — soft rounded Apple pause pills */
    val PauseFill: ImageVector by lazy {
        icon("IosPauseFill") {
            path(fill = Ink) {
                // Left pill
                moveTo(6.8f, 5.8f)
                curveTo(6.8f, 4.9f, 7.5f, 4.2f, 8.4f, 4.2f)
                lineTo(9.4f, 4.2f)
                curveTo(10.3f, 4.2f, 11.0f, 4.9f, 11.0f, 5.8f)
                lineTo(11.0f, 18.2f)
                curveTo(11.0f, 19.1f, 10.3f, 19.8f, 9.4f, 19.8f)
                lineTo(8.4f, 19.8f)
                curveTo(7.5f, 19.8f, 6.8f, 19.1f, 6.8f, 18.2f)
                close()
                // Right pill
                moveTo(13.0f, 5.8f)
                curveTo(13.0f, 4.9f, 13.7f, 4.2f, 14.6f, 4.2f)
                lineTo(15.6f, 4.2f)
                curveTo(16.5f, 4.2f, 17.2f, 4.9f, 17.2f, 5.8f)
                lineTo(17.2f, 18.2f)
                curveTo(17.2f, 19.1f, 16.5f, 19.8f, 15.6f, 19.8f)
                lineTo(14.6f, 19.8f)
                curveTo(13.7f, 19.8f, 13.0f, 19.1f, 13.0f, 18.2f)
                close()
            }
        }
    }

    /** SF `speaker.wave.2.fill` */
    val VolumeOn: ImageVector by lazy {
        icon("IosVolumeOn") {
            path(fill = Ink) {
                moveTo(4.2f, 9.4f)
                lineTo(7.6f, 9.4f)
                lineTo(12.2f, 5.6f)
                curveTo(12.8f, 5.1f, 13.6f, 5.5f, 13.6f, 6.3f)
                lineTo(13.6f, 17.7f)
                curveTo(13.6f, 18.5f, 12.8f, 18.9f, 12.2f, 18.4f)
                lineTo(7.6f, 14.6f)
                lineTo(4.2f, 14.6f)
                curveTo(3.5f, 14.6f, 3f, 14.1f, 3f, 13.4f)
                lineTo(3f, 10.6f)
                curveTo(3f, 9.9f, 3.5f, 9.4f, 4.2f, 9.4f)
                close()
            }
            path(stroke = Ink, strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round) {
                moveTo(16.4f, 9.2f)
                curveTo(17.4f, 10.7f, 17.4f, 13.3f, 16.4f, 14.8f)
                moveTo(19.0f, 7.2f)
                curveTo(20.9f, 9.9f, 20.9f, 14.1f, 19.0f, 16.8f)
            }
        }
    }

    /** SF `speaker.slash.fill` */
    val VolumeOff: ImageVector by lazy {
        icon("IosVolumeOff") {
            path(fill = Ink) {
                moveTo(4.2f, 9.4f)
                lineTo(7.6f, 9.4f)
                lineTo(12.2f, 5.6f)
                curveTo(12.8f, 5.1f, 13.6f, 5.5f, 13.6f, 6.3f)
                lineTo(13.6f, 17.7f)
                curveTo(13.6f, 18.5f, 12.8f, 18.9f, 12.2f, 18.4f)
                lineTo(7.6f, 14.6f)
                lineTo(4.2f, 14.6f)
                curveTo(3.5f, 14.6f, 3f, 14.1f, 3f, 13.4f)
                lineTo(3f, 10.6f)
                curveTo(3f, 9.9f, 3.5f, 9.4f, 4.2f, 9.4f)
                close()
            }
            path(stroke = Ink, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                moveTo(16.2f, 9.4f); lineTo(20.6f, 13.8f)
                moveTo(20.6f, 9.4f); lineTo(16.2f, 13.8f)
            }
        }
    }
}
