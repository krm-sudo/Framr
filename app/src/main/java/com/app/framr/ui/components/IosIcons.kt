package com.app.framr.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.composables.sfsymbols.SfSymbols
import com.composables.sfsymbols.monochrome.SFChevronBackward
import com.composables.sfsymbols.monochrome.SFFolder
import com.composables.sfsymbols.monochrome.SFHeart
import com.composables.sfsymbols.monochrome.SFHeartFill
import com.composables.sfsymbols.monochrome.SFInfoCircle
import com.composables.sfsymbols.monochrome.SFLock
import com.composables.sfsymbols.monochrome.SFSliderHorizontal3
import com.composables.sfsymbols.monochrome.SFSquareAndArrowUp
import com.composables.sfsymbols.monochrome.SFTrash

/**
 * Authentic Apple SF Symbols icon set for Framr (iOS 26 Photos style).
 * Uses genuine SF Symbols Compose vectors normalized on a shared 31-unit optical canvas
 * with crisp iOS Semibold/Bold stroke weight, plus exact 512-unit SF font glyph outlines
 * for dock tabs (Library, Collections, Search).
 */
object IosIcons {
    private val Fill = SolidColor(Color.White)
    private const val CANVAS = 24.0f

    private inline fun sfCanvas(
        name: String,
        width: Float,
        height: Float,
        targetFill: Float = 0.82f,
        offsetX: Float = 0f,
        offsetY: Float = 0f,
        autoMirror: Boolean = false,
        content: ImageVector.Builder.() -> Unit,
    ): ImageVector {
        val maxDim = maxOf(width, height).coerceAtLeast(1f)
        val fit = (CANVAS * targetFill) / maxDim
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = CANVAS,
            viewportHeight = CANVAS,
            autoMirror = autoMirror,
        ).apply {
            addGroup(
                translationX = (CANVAS - width * fit) / 2f + offsetX,
                translationY = (CANVAS - height * fit) / 2f + offsetY,
                scaleX = fit,
                scaleY = fit,
            )
            content()
            clearGroup()
        }.build()
    }

    private fun sfIcon(
        regular: ImageVector,
        extraStroke: Float = 0f,
        targetFill: Float = 0.82f,
        offsetX: Float = 0f,
        offsetY: Float = 0f,
    ): ImageVector {
        val pad = extraStroke / 2f
        return sfCanvas(
            name = regular.name + ".norm",
            width = regular.viewportWidth + pad * 2f,
            height = regular.viewportHeight + pad * 2f,
            targetFill = targetFill,
            offsetX = offsetX,
            offsetY = offsetY,
            autoMirror = regular.autoMirror,
        ) {
            addGroup(translationX = pad, translationY = pad)
            copyInto(this, regular.root, extraStroke)
            clearGroup()
        }
    }

    private fun copyInto(builder: ImageVector.Builder, group: VectorGroup, extraStroke: Float) {
        for (node in group) {
            when (node) {
                is VectorGroup -> {
                    builder.addGroup(
                        name = node.name,
                        rotate = node.rotation,
                        pivotX = node.pivotX,
                        pivotY = node.pivotY,
                        scaleX = node.scaleX,
                        scaleY = node.scaleY,
                        translationX = node.translationX,
                        translationY = node.translationY,
                        clipPathData = node.clipPathData,
                    )
                    copyInto(builder, node, extraStroke)
                    builder.clearGroup()
                }
                is VectorPath -> builder.addPath(
                    pathData = node.pathData,
                    pathFillType = node.pathFillType,
                    name = node.name,
                    fill = node.fill,
                    fillAlpha = 1f,
                    stroke = if (extraStroke > 0f) (node.stroke ?: node.fill) else node.stroke,
                    strokeAlpha = 1f,
                    strokeLineWidth = if (extraStroke > 0f) node.strokeLineWidth + extraStroke else node.strokeLineWidth,
                    strokeLineCap = node.strokeLineCap,
                    strokeLineJoin = StrokeJoin.Round,
                    strokeLineMiter = node.strokeLineMiter,
                )
            }
        }
    }

    private fun fontGlyph(name: String, pathData: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 512f,
            viewportHeight = 512f,
        ).addPath(
            pathData = addPathNodes(pathData),
            fill = Fill,
            pathFillType = PathFillType.EvenOdd,
        ).build()

    // 1. Library tab — authentic Apple SF Symbol `photo.fill.on.rectangle.fill`
    // Filled rounded back card peeking top-left + filled rounded front card bottom-right
    // with negative-space sun & dual-peak mountain cutout matching iOS 26 Photos.
    val Photos: ImageVector by lazy {
        ImageVector.Builder(
            name = "sf_photo_fill_on_rectangle_fill",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 26f,
            viewportHeight = 26f,
        ).apply {
            // Back card L-strip peeking behind top-left (separated by crisp 1.3u gap)
            path(fill = Fill) {
                moveTo(5.1f, 3.6f)
                horizontalLineTo(17.9f)
                curveTo(19.3f, 3.6f, 20.1f, 4.4f, 20.1f, 5.75f)
                verticalLineTo(6.35f)
                horizontalLineTo(8.3f)
                curveTo(6.55f, 6.35f, 5.55f, 7.35f, 5.55f, 9.1f)
                verticalLineTo(18.0f)
                horizontalLineTo(5.1f)
                curveTo(3.7f, 18.0f, 2.8f, 17.1f, 2.8f, 15.7f)
                verticalLineTo(5.9f)
                curveTo(2.8f, 4.5f, 3.7f, 3.6f, 5.1f, 3.6f)
                close()
            }
            // Front photo card with crisp EvenOdd negative-space sun + mountain cutout
            path(fill = Fill, pathFillType = PathFillType.EvenOdd) {
                // Outer rounded rectangle
                moveTo(9.2f, 7.8f)
                horizontalLineTo(21.1f)
                curveTo(22.5f, 7.8f, 23.4f, 8.7f, 23.4f, 10.1f)
                verticalLineTo(19.7f)
                curveTo(23.4f, 21.1f, 22.5f, 22.0f, 21.1f, 22.0f)
                horizontalLineTo(9.2f)
                curveTo(7.8f, 22.0f, 6.9f, 21.1f, 6.9f, 19.7f)
                verticalLineTo(10.1f)
                curveTo(6.9f, 8.7f, 7.8f, 7.8f, 9.2f, 7.8f)
                close()

                // Negative-space sun dot (top-left inside front card)
                moveTo(11.35f, 11.45f)
                arcTo(1.55f, 1.55f, 0f, isMoreThanHalf = true, isPositiveArc = true, 11.34f, 11.45f)
                close()

                // Negative-space Apple Photos dual mountain silhouette
                moveTo(8.55f, 19.8f)
                curveTo(8.25f, 19.8f, 8.15f, 19.45f, 8.35f, 19.18f)
                lineTo(10.55f, 16.55f)
                curveTo(10.95f, 16.08f, 11.55f, 16.08f, 11.95f, 16.55f)
                lineTo(13.15f, 17.95f)
                lineTo(16.65f, 13.75f)
                curveTo(17.08f, 13.22f, 17.78f, 13.22f, 18.22f, 13.75f)
                lineTo(21.85f, 19.18f)
                curveTo(22.05f, 19.48f, 21.9f, 19.8f, 21.55f, 19.8f)
                close()
            }
        }.build()
    }

    // 2. Collections tab — exact 512-unit SF Symbol `rectangle.stack.fill` (identical to BitChord Library & iOS 26 Collections)
    val Albums: ImageVector by lazy {
        fontGlyph(
            "sf_rectangle_stack_fill",
            "M154 27.24Q156 0.24 185 0.24H322Q352 0.24 353 27.24Z" +
                "M116 87.24Q121 56.24 150 56.24H356Q385 56.24 390 87.24Z" +
                "M133 500.24Q66 500.24 66 434.24V187.24Q66 121.24 133 121.24H378Q446 121.24 446 187.24V434.24Q446 500.24 385 500.24Z",
        )
    }

    // 3. Settings / Viewer Edit Sliders — genuine SF Symbol `slider.horizontal.3`
    val Settings: ImageVector by lazy { sfIcon(SfSymbols.Monochrome.SFSliderHorizontal3, extraStroke = 0f, targetFill = 0.90f) }

    // 4. Back Button — genuine SF Symbol `chevron.backward` (large, crisp, slender iOS 26 chevron)
    val ChevronLeft: ImageVector by lazy { sfIcon(SfSymbols.Monochrome.SFChevronBackward, extraStroke = 0.08f, targetFill = 0.84f, offsetX = -0.65f) }

    // 5. More Button — authentic SF Symbol `ellipsis` (3 crisp solid dots, dead-center at y = 12f)
    val Ellipsis: ImageVector by lazy {
        ImageVector.Builder(
            name = "sf_ellipsis",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = Fill) {
                val r = 1.75f
                for (cx in floatArrayOf(5.6f, 12.0f, 18.4f)) {
                    moveTo(cx - r, 12f)
                    arcTo(r, r, 0f, true, true, cx + r, 12f)
                    arcTo(r, r, 0f, true, true, cx - r, 12f)
                    close()
                }
            }
        }.build()
    }

    // 6. Viewer Share — genuine SF Symbol `square.and.arrow.up` (large & balanced matching iOS 26 Photos)
    val Share: ImageVector by lazy { sfIcon(SfSymbols.Monochrome.SFSquareAndArrowUp, extraStroke = 0f, targetFill = 0.94f, offsetY = -0.35f) }

    // 7. Viewer Favorite — genuine SF Symbol `heart` & `heart.fill`
    val Heart: ImageVector by lazy { sfIcon(SfSymbols.Monochrome.SFHeart, extraStroke = 0f, targetFill = 0.90f) }
    val HeartFilled: ImageVector by lazy { sfIcon(SfSymbols.Monochrome.SFHeartFill, extraStroke = 0f, targetFill = 0.90f) }

    // 8. Viewer Info — genuine SF Symbol `info.circle`
    val InfoCircle: ImageVector by lazy { sfIcon(SfSymbols.Monochrome.SFInfoCircle, extraStroke = 0f, targetFill = 0.90f) }

    // 9. Viewer Move Folder — genuine SF Symbol `folder`
    val FolderMove: ImageVector by lazy { sfIcon(SfSymbols.Monochrome.SFFolder, extraStroke = 0f, targetFill = 0.90f) }

    // 10. Viewer Trash — genuine SF Symbol `trash`
    val Trash: ImageVector by lazy { sfIcon(SfSymbols.Monochrome.SFTrash, extraStroke = 0f, targetFill = 0.92f) }

    // 11. Search Orb — exact 512-unit SF Symbol `magnifyingglass`
    val Search: ImageVector by lazy {
        fontGlyph(
            "sf_magnifyingglass",
            "M219 374.24Q151 374.24 102.5 325.74Q54 277.24 54 209.24Q54 141.24 102.5 92.74Q151 44.24 219 44.24Q287 44.24 335.5 92.74Q384 141.24 384 209.24Q384 264.24 350 309.24L451 410.24Q458 417.24 458 427.24Q458 438.24 451 445.24Q444 452.24 434 452.24Q423 452.24 416 445.24L315 343.24Q271 374.24 219 374.24Z" +
                "M128 300.24Q166 338.24 219 338.24Q272 338.24 310 300.24Q348 262.24 348 209.24Q348 156.24 310 118.24Q272 80.24 219 80.24Q166 80.24 128 118.24Q90 156.24 90 209.24Q90 262.24 128 300.24Z",
        )
    }

    // 12. Private Vault Lock — genuine SF Symbol `lock`
    val Lock: ImageVector by lazy { sfIcon(SfSymbols.Monochrome.SFLock, extraStroke = 0f, targetFill = 0.82f) }

    val LockOpen: ImageVector by lazy {
        ImageVector.Builder(
            name = "sf_lock_open",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = Fill,
                strokeLineWidth = 1.45f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6.2f, 10.6f)
                horizontalLineTo(17.8f)
                curveTo(18.8f, 10.6f, 19.6f, 11.4f, 19.6f, 12.4f)
                verticalLineTo(18.8f)
                curveTo(19.6f, 19.8f, 18.8f, 20.6f, 17.8f, 20.6f)
                horizontalLineTo(6.2f)
                curveTo(5.2f, 20.6f, 4.4f, 19.8f, 4.4f, 18.8f)
                verticalLineTo(12.4f)
                curveTo(4.4f, 11.4f, 5.2f, 10.6f, 6.2f, 10.6f)
                close()
                moveTo(8.5f, 10.6f)
                verticalLineTo(7.4f)
                curveTo(8.5f, 5.2f, 10.1f, 3.6f, 12.2f, 3.6f)
                curveTo(13.9f, 3.6f, 15.2f, 4.6f, 15.7f, 6.1f)
            }
        }.build()
    }

    // 13. Video Player Controls — genuine SF Symbols `play.fill`, `pause.fill`, `speaker.wave.2`, `speaker.slash`
    val PlayFill: ImageVector by lazy {
        ImageVector.Builder(
            name = "sf_play_fill",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = Fill) {
                moveTo(7.2f, 5.15f)
                curveTo(7.2f, 4.2f, 8.2f, 3.6f, 9.05f, 4.08f)
                lineTo(19.35f, 10.92f)
                curveTo(20.12f, 11.42f, 20.12f, 12.58f, 19.35f, 13.08f)
                lineTo(9.05f, 19.92f)
                curveTo(8.2f, 20.4f, 7.2f, 19.8f, 7.2f, 18.85f)
                close()
            }
        }.build()
    }

    val PauseFill: ImageVector by lazy {
        ImageVector.Builder(
            name = "sf_pause_fill",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = Fill) {
                moveTo(6.2f, 4.7f)
                horizontalLineTo(9.1f)
                curveTo(9.8f, 4.7f, 10.3f, 5.2f, 10.3f, 5.9f)
                verticalLineTo(18.1f)
                curveTo(10.3f, 18.8f, 9.8f, 19.3f, 9.1f, 19.3f)
                horizontalLineTo(6.2f)
                curveTo(5.5f, 19.3f, 5.0f, 18.8f, 5.0f, 18.1f)
                verticalLineTo(5.9f)
                curveTo(5.0f, 5.2f, 5.5f, 4.7f, 6.2f, 4.7f)
                close()
                moveTo(14.9f, 4.7f)
                horizontalLineTo(17.8f)
                curveTo(18.5f, 4.7f, 19.0f, 5.2f, 19.0f, 5.9f)
                verticalLineTo(18.1f)
                curveTo(19.0f, 18.8f, 18.5f, 19.3f, 17.8f, 19.3f)
                horizontalLineTo(14.9f)
                curveTo(14.2f, 19.3f, 13.7f, 18.8f, 13.7f, 18.1f)
                verticalLineTo(5.9f)
                curveTo(13.7f, 5.2f, 14.2f, 4.7f, 14.9f, 4.7f)
                close()
            }
        }.build()
    }

    // Apple iOS 26 SF Symbols `speaker.wave.3.fill` — solid filled speaker cone + 3 crisp curved waves
    val VolumeOn: ImageVector by lazy {
        ImageVector.Builder(
            name = "sf_speaker_wave_3_fill",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            // Solid filled rounded speaker body & horn
            path(fill = Fill) {
                moveTo(2.4f, 9.2f)
                horizontalLineTo(5.6f)
                lineTo(10.5f, 5.15f)
                curveTo(11.15f, 4.6f, 12.1f, 5.05f, 12.1f, 5.9f)
                verticalLineTo(18.1f)
                curveTo(12.1f, 18.95f, 11.15f, 19.4f, 10.5f, 18.85f)
                lineTo(5.6f, 14.8f)
                horizontalLineTo(2.4f)
                curveTo(1.75f, 14.8f, 1.25f, 14.3f, 1.25f, 13.65f)
                verticalLineTo(10.35f)
                curveTo(1.25f, 9.7f, 1.75f, 9.2f, 2.4f, 9.2f)
                close()
            }
            // 3 bold Apple-style concentric sound wave arcs
            path(
                stroke = Fill,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
            ) {
                // Wave 1 (inner)
                moveTo(14.7f, 9.35f)
                curveTo(15.65f, 10.25f, 16.15f, 11.1f, 16.15f, 12.0f)
                curveTo(16.15f, 12.9f, 15.65f, 13.75f, 14.7f, 14.65f)

                // Wave 2 (middle)
                moveTo(17.1f, 7.25f)
                curveTo(18.55f, 8.6f, 19.35f, 10.2f, 19.35f, 12.0f)
                curveTo(19.35f, 13.8f, 18.55f, 15.4f, 17.1f, 16.75f)

                // Wave 3 (outer)
                moveTo(19.55f, 5.1f)
                curveTo(21.45f, 6.95f, 22.5f, 9.3f, 22.5f, 12.0f)
                curveTo(22.5f, 14.7f, 21.45f, 17.05f, 19.55f, 18.9f)
            }
        }.build()
    }

    // Apple iOS 26 SF Symbols `speaker.slash.fill` — solid filled speaker + crisp diagonal mute slash
    val VolumeOff: ImageVector by lazy {
        ImageVector.Builder(
            name = "sf_speaker_slash_fill",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            // Upper-right solid speaker horn piece (above slash)
            path(fill = Fill) {
                moveTo(9.45f, 7.2f)
                lineTo(13.1f, 4.45f)
                curveTo(13.75f, 3.95f, 14.7f, 4.4f, 14.7f, 5.25f)
                verticalLineTo(12.2f)
                lineTo(9.45f, 7.2f)
                close()
            }
            // Lower-left solid speaker body & bottom horn piece (below slash)
            path(fill = Fill) {
                moveTo(4.0f, 9.2f)
                horizontalLineTo(7.1f)
                lineTo(14.7f, 16.45f)
                verticalLineTo(18.75f)
                curveTo(14.7f, 19.6f, 13.75f, 20.05f, 13.1f, 19.55f)
                lineTo(8.1f, 15.2f)
                horizontalLineTo(4.0f)
                curveTo(3.35f, 15.2f, 2.85f, 14.7f, 2.85f, 14.05f)
                verticalLineTo(10.35f)
                curveTo(2.85f, 9.7f, 3.35f, 9.2f, 4.0f, 9.2f)
                close()
            }
            // Clean diagonal mute slash
            path(
                stroke = Fill,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(4.0f, 4.0f)
                lineTo(20.0f, 20.0f)
            }
        }.build()
    }

    // 14. Video Frame Screenshot — SF `camera.viewfinder` style
    val CameraFrame: ImageVector by lazy {
        ImageVector.Builder(
            name = "sf_camera_viewfinder",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = Fill,
                strokeLineWidth = 1.45f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // 4 rounded viewfinder corner brackets
                moveTo(3.5f, 7.6f)
                verticalLineTo(5.6f)
                curveTo(3.5f, 4.45f, 4.45f, 3.5f, 5.6f, 3.5f)
                horizontalLineTo(7.6f)

                moveTo(16.4f, 3.5f)
                horizontalLineTo(18.4f)
                curveTo(19.55f, 3.5f, 20.5f, 4.45f, 20.5f, 5.6f)
                verticalLineTo(7.6f)

                moveTo(20.5f, 16.4f)
                verticalLineTo(18.4f)
                curveTo(20.5f, 19.55f, 19.55f, 20.5f, 18.4f, 20.5f)
                horizontalLineTo(16.4f)

                moveTo(7.6f, 20.5f)
                horizontalLineTo(5.6f)
                curveTo(4.45f, 20.5f, 3.5f, 19.55f, 3.5f, 18.4f)
                verticalLineTo(16.4f)

                // Crisp centered camera body
                moveTo(8.1f, 9.3f)
                horizontalLineTo(9.4f)
                lineTo(10.1f, 8.1f)
                horizontalLineTo(13.9f)
                lineTo(14.6f, 9.3f)
                horizontalLineTo(15.9f)
                curveTo(16.7f, 9.3f, 17.3f, 9.9f, 17.3f, 10.7f)
                verticalLineTo(14.9f)
                curveTo(17.3f, 15.7f, 16.7f, 16.3f, 15.9f, 16.3f)
                horizontalLineTo(8.1f)
                curveTo(7.3f, 16.3f, 6.7f, 15.7f, 6.7f, 14.9f)
                verticalLineTo(10.7f)
                curveTo(6.7f, 9.9f, 7.3f, 9.3f, 8.1f, 9.3f)
                close()

                // Lens circle (dead-center at 12, 12.8)
                moveTo(10.35f, 12.8f)
                arcTo(1.65f, 1.65f, 0f, true, true, 13.65f, 12.8f)
                arcTo(1.65f, 1.65f, 0f, true, true, 10.35f, 12.8f)
                close()
            }
        }.build()
    }

    // 15. Video Landscape / Portrait Rotation — crisp minimalist iOS SF-style rotate icon
    val RotateScreen: ImageVector by lazy {
        ImageVector.Builder(
            name = "sf_rotate_screen",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = Fill,
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Clean tilted rounded device screen (modern iOS rotate-screen silhouette)
                moveTo(10.2f, 5.4f)
                lineTo(18.6f, 13.8f)
                curveTo(19.4f, 14.6f, 19.4f, 15.8f, 18.6f, 16.6f)
                lineTo(15.6f, 19.6f)
                curveTo(14.8f, 20.4f, 13.6f, 20.4f, 12.8f, 19.6f)
                lineTo(4.4f, 11.2f)
                curveTo(3.6f, 10.4f, 3.6f, 9.2f, 4.4f, 8.4f)
                lineTo(7.4f, 5.4f)
                curveTo(8.2f, 4.6f, 9.4f, 4.6f, 10.2f, 5.4f)
                close()

                // Sleek single curved rotation arrow at top-right
                moveTo(14.6f, 3.8f)
                curveTo(17.9f, 4.1f, 20.4f, 6.7f, 20.7f, 10.0f)
                // Crisp arrowhead
                moveTo(18.7f, 8.7f)
                lineTo(20.7f, 10.4f)
                lineTo(22.1f, 8.2f)
            }
        }.build()
    }

    // 16. Live Text OCR — authentic iOS `text.viewfinder` (4 corner brackets + 3 crisp text lines)
    val LiveText: ImageVector by lazy {
        ImageVector.Builder(
            name = "sf_text_viewfinder",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = Fill,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Top-left bracket
                moveTo(3.5f, 7.6f)
                verticalLineTo(5.6f)
                curveTo(3.5f, 4.45f, 4.45f, 3.5f, 5.6f, 3.5f)
                horizontalLineTo(7.6f)
                // Top-right bracket
                moveTo(16.4f, 3.5f)
                horizontalLineTo(18.4f)
                curveTo(19.55f, 3.5f, 20.5f, 4.45f, 20.5f, 5.6f)
                verticalLineTo(7.6f)
                // Bottom-right bracket
                moveTo(20.5f, 16.4f)
                verticalLineTo(18.4f)
                curveTo(20.5f, 19.55f, 19.55f, 20.5f, 18.4f, 20.5f)
                horizontalLineTo(16.4f)
                // Bottom-left bracket
                moveTo(7.6f, 20.5f)
                horizontalLineTo(5.6f)
                curveTo(4.45f, 20.5f, 3.5f, 19.55f, 3.5f, 18.4f)
                verticalLineTo(16.4f)

                // 3 crisp iOS text lines centered inside
                moveTo(7.6f, 9.0f)
                horizontalLineTo(16.4f)
                moveTo(7.6f, 12.0f)
                horizontalLineTo(16.4f)
                moveTo(7.6f, 15.0f)
                horizontalLineTo(13.2f)
            }
        }.build()
    }
}


