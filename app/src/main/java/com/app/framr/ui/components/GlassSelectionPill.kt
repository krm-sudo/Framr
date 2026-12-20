package com.app.framr.ui.components

import android.os.Build
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sign

/** Subtle iOS 26 overhang (~5.dp) when the clear refractive lens lifts above the dock bar. */
internal val PILL_GROW_HEIGHT = 5.dp

/** Shared spring for the active icon pop. */
internal val GlassSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 320f)

/**
 * Physics engine for the iOS 26 Liquid Glass selection capsule:
 * - Semi-implicit Euler in 1/240s substeps so frame drops never destabilize springs.
 * - Critically-damped horizontal travel spring (snappy, zero overshoot).
 * - Dual-axis subtly under-damped lift/settle springs (X: ~0.68 ratio, Y: ~0.76 ratio)
 *   for a single organic elastic rebound ("kenyal tapi ga over") on both tap & drag.
 * - Area-preserving velocity stretch & squash (capped at +9.5% X / -5.2% Y so labels never clip).
 * - Smooth edge rubber-band overdrag (capped at +-4.dp) for outer dock micro-feedback.
 */
@Stable
internal class GlassPillMotion(
    private val scope: CoroutineScope,
    initialIndex: Int,
) {
    var position by mutableFloatStateOf(initialIndex.toFloat())
        private set
    var liftX by mutableFloatStateOf(0f)
        private set
    var liftY by mutableFloatStateOf(0f)
        private set
    var material by mutableFloatStateOf(0f)
        private set
    var stretchX by mutableFloatStateOf(0f)
        private set
    var squashY by mutableFloatStateOf(0f)
        private set
    var glassPresence by mutableFloatStateOf(0f)
        private set
    var overdragDp by mutableFloatStateOf(0f)
        private set
    var isFlat by mutableStateOf(true)
        private set
    var isGlassActive by mutableStateOf(false)
        private set
    var index: Int = initialIndex
        private set

    var stepDp: Float = 0f
    var reduceMotion: Boolean = false

    private var travelPos = initialIndex.toDouble()
    private var travelVel = 0.0
    private var travelTarget = travelPos
    private var travelFrom = travelPos
    private var travelActive = false
    private var tapTransit = false

    private var lifted = false
    private var liftXPos = 0.0
    private var liftXVel = 0.0
    private var liftYPos = 0.0
    private var liftYVel = 0.0
    private var liftPos = 0.0
    private var liftVel = 0.0

    var isPressing: Boolean = false
        private set
    private var dragging = false
    private var dragTarget = 0.0
    private var dragFollow = 0.0
    private var prevPos = initialIndex.toDouble()
    private var smoothVel = 0.0

    private var overdragTarget = 0.0
    private var overdragPos = 0.0
    private var overdragVel = 0.0

    private var handover = 1.0
    private var running = false

    private fun resetAllPhysics() {
        lifted = false
        tapTransit = false
        isGlassActive = false
        liftXPos = 0.0; liftXVel = 0.0
        liftYPos = 0.0; liftYVel = 0.0
        liftPos = 0.0; liftVel = 0.0
        smoothVel = 0.0
        overdragTarget = 0.0; overdragPos = 0.0; overdragVel = 0.0
        handover = 1.0
    }

    fun startPress() {
        isPressing = true
        if (reduceMotion) return
        lifted = true
        isGlassActive = true
        isFlat = false
        start()
    }

    fun endPress() {
        isPressing = false
        if (!dragging && !tapTransit) {
            lifted = false
            start()
        }
    }

    fun animateTo(next: Int) {
        if (next == index) return
        if (reduceMotion) {
            snapTo(next)
            return
        }
        index = next
        travelActive = true
        tapTransit = true
        travelFrom = travelPos
        travelTarget = next.toDouble()
        lifted = true
        isGlassActive = true
        // Subtle elastic launch impulse (noticeably tactile, never cartoonish)
        liftXVel += 1.6
        liftYVel += 1.2
        isFlat = false
        start()
    }

    fun snapTo(target: Int) {
        index = target
        travelPos = target.toDouble()
        travelTarget = travelPos
        travelFrom = travelPos
        prevPos = travelPos
        travelVel = 0.0
        travelActive = false
        dragging = false
        isPressing = false
        resetAllPhysics()
        publish()
        isFlat = true
    }

    fun startDrag() {
        dragging = true
        isPressing = true
        travelActive = false
        tapTransit = false
        lifted = !reduceMotion
        isGlassActive = !reduceMotion
        dragFollow = travelPos
        dragTarget = travelPos
        prevPos = travelPos
        travelVel = 0.0
        overdragTarget = 0.0
        isFlat = false
        start()
    }

    fun dragTo(position: Float) {
        if (dragging) dragTarget = position.toDouble()
    }

    fun setOverdrag(excessTabs: Float) {
        if (reduceMotion || !dragging) {
            overdragTarget = 0.0
            return
        }
        val clamped = excessTabs.toDouble()
        overdragTarget = if (abs(clamped) < 1e-4) {
            0.0
        } else {
            MAX_OVERDRAG_DP * sign(clamped) * (1.0 - exp(-abs(clamped) * 2.2))
        }
    }

    fun release(next: Int) {
        if (!dragging) return
        val from = dragFollow
        dragging = false
        isPressing = false
        overdragTarget = 0.0
        index = next
        if (reduceMotion) {
            snapTo(next)
            return
        }
        travelActive = true
        travelPos = from
        travelVel = smoothVel.coerceIn(-8.0, 8.0) * 0.35
        travelFrom = from
        travelTarget = next.toDouble()
        // Keep lens briefly alive only if snapping across a noticeable gap; otherwise land cleanly
        tapTransit = abs(travelTarget - from) > 0.18
        lifted = tapTransit
        start()
    }

    private fun start() {
        if (running) return
        running = true
        scope.launch {
            var last = -1L
            try {
                while (true) {
                    val now = withFrameNanos { it }
                    val dt = if (last < 0) 0.0 else ((now - last) / 1e9).coerceAtMost(0.05)
                    last = now
                    if (!tick(dt)) break
                }
            } finally {
                running = false
            }
        }
    }

    private fun tick(dt: Double): Boolean {
        var travelSettled = true
        if (travelActive) {
            val r = springStep(travelPos, travelVel, travelTarget, dt, TRAVEL_STIFFNESS, TRAVEL_DAMPING)
            travelPos = r.first
            travelVel = r.second
            travelSettled = abs(travelPos - travelTarget) < 0.0025 && abs(travelVel) < 0.04
            if (travelSettled) {
                travelPos = travelTarget
                travelVel = 0.0
            }
            if (tapTransit && travelProgress() >= TAP_HANDOVER_PROGRESS) {
                tapTransit = false
            }
        } else {
            tapTransit = false
        }

        if (dragging) {
            dragFollow += if (reduceMotion) {
                dragTarget - dragFollow
            } else {
                (dragTarget - dragFollow) * (1.0 - exp(-dt / FOLLOW_TAU))
            }
        }

        val currentPos = if (dragging) dragFollow else travelPos
        if (dt > 1e-5) {
            val instVel = (currentPos - prevPos) / dt
            val alpha = 1.0 - exp(-dt / VEL_SMOOTH_TAU)
            smoothVel += (instVel - smoothVel) * alpha
            if (!dragging && !travelActive && abs(smoothVel) < 0.02) {
                smoothVel = 0.0
            }
        }
        prevPos = currentPos

        val activelyHeld = (dragging || isPressing || tapTransit) && !reduceMotion
        lifted = activelyHeld
        val liftTarget = if (lifted) 1.0 else 0.0

        // Dual-axis subtly under-damped springs (1 controlled organic rebound on landing)
        stepLift(liftXPos, liftXVel, liftTarget, dt, LIFT_STIFFNESS, LIFT_DAMPING_X).let {
            liftXPos = it.first; liftXVel = it.second
        }
        stepLift(liftYPos, liftYVel, liftTarget, dt, LIFT_STIFFNESS, LIFT_DAMPING_Y).let {
            liftYPos = it.first; liftYVel = it.second
        }
        // Critically-damped optical material melt
        stepLift(liftPos, liftVel, liftTarget, dt, MATERIAL_STIFFNESS, MATERIAL_DAMPING).let {
            liftPos = it.first; liftVel = it.second
        }

        // Smooth edge rubber-band return for outer dock
        if (dragging) {
            overdragPos += (overdragTarget - overdragPos) * (1.0 - exp(-dt / 0.025))
            overdragVel = 0.0
        } else {
            val od = springStep(overdragPos, overdragVel, 0.0, dt, 340.0, 32.0)
            overdragPos = od.first
            overdragVel = od.second
            if (abs(overdragPos) < 0.02 && abs(overdragVel) < 0.05) {
                overdragPos = 0.0
                overdragVel = 0.0
            }
        }

        val liftSettled = !lifted &&
            abs(liftXPos) < 0.006 && abs(liftXVel) < 0.03 &&
            abs(liftYPos) < 0.006 && abs(liftYVel) < 0.03 &&
            liftPos < 0.015

        if (travelActive && travelSettled && !dragging) {
            travelActive = false
            tapTransit = false
        }

        val handoverTarget = if (lifted) 0.0 else 1.0
        val tau = if (handoverTarget > handover) HANDOVER_TAU else GLASS_RETURN_TAU
        handover += (handoverTarget - handover) * (1.0 - exp(-dt / tau))
        if (abs(handoverTarget - handover) < 0.015) handover = handoverTarget

        val settled = !travelActive && !dragging && !isPressing && !lifted && !tapTransit &&
            liftSettled && abs(smoothVel) < 0.03 && abs(overdragPos) < 0.02 && handover >= 0.985
        if (settled) {
            liftXPos = 0.0; liftXVel = 0.0
            liftYPos = 0.0; liftYVel = 0.0
            liftPos = 0.0; liftVel = 0.0
            smoothVel = 0.0
            overdragPos = 0.0; overdragVel = 0.0; overdragTarget = 0.0
            handover = 1.0
        }
        publish()
        isFlat = settled
        return !settled
    }

    private fun publish() {
        position = (if (dragging) dragFollow else travelPos).toFloat()
        liftX = liftXPos.toFloat()
        liftY = liftYPos.toFloat()
        material = liftPos.coerceIn(0.0, 1.0).toFloat()
        glassPresence = (1.0 - handover).coerceIn(0.0, 1.0).toFloat()
        overdragDp = if (reduceMotion) 0f else overdragPos.toFloat()

        if (reduceMotion) {
            stretchX = 0f
            squashY = 0f
        } else {
            val sx = (abs(smoothVel) * VEL_STRETCH_GAIN).coerceIn(0.0, MAX_STRETCH_X)
            stretchX = sx.toFloat()
            squashY = (sx * SQUASH_Y_RATIO).coerceIn(0.0, MAX_SQUASH_Y).toFloat()
        }

        isGlassActive = (dragging || isPressing || tapTransit || (glassPresence > 0.04f && material > 0.04f)) && !reduceMotion
    }

    private fun travelProgress(): Double {
        val span = abs(travelTarget - travelFrom)
        if (span < 1e-6) return 1.0
        return (1.0 - abs(travelTarget - travelPos) / span).coerceIn(0.0, 1.0)
    }

    fun liveSize(rest: Size, lifted: Size): Size {
        val w = rest.width + (lifted.width - rest.width) * liftX
        val h = rest.height + (lifted.height - rest.height) * liftY
        return Size(
            (w * (1f + stretchX)).coerceAtLeast(1f),
            (h * (1f - squashY)).coerceAtLeast(1f),
        )
    }

    private companion object {
        // Critically-damped horizontal slide (dampingRatio = 1.0 -> snappy, zero overshoot)
        const val TRAVEL_STIFFNESS = 680.0
        const val TRAVEL_DAMPING = 52.15

        // Subtly under-damped dual-axis lift/settle (X ~0.68, Y ~0.76 -> 1 soft elastic rebound)
        const val LIFT_STIFFNESS = 380.0
        const val LIFT_DAMPING_X = 26.5
        const val LIFT_DAMPING_Y = 29.6

        // Fast critically-damped optical glass material fade
        const val MATERIAL_STIFFNESS = 1200.0
        const val MATERIAL_DAMPING = 69.3

        // Velocity-driven area-preserving deformation ("kenyal tapi ga over")
        const val VEL_SMOOTH_TAU = 0.035
        const val VEL_STRETCH_GAIN = 0.016
        const val MAX_STRETCH_X = 0.095
        const val SQUASH_Y_RATIO = 0.55
        const val MAX_SQUASH_Y = 0.052

        const val TAP_HANDOVER_PROGRESS = 0.72
        const val HANDOVER_TAU = 0.018
        const val GLASS_RETURN_TAU = 0.045
        const val FOLLOW_TAU = 0.032
        const val MAX_OVERDRAG_DP = 4.0

        fun springStep(
            x: Double,
            vel: Double,
            target: Double,
            dt: Double,
            stiffness: Double,
            damping: Double,
        ): Pair<Double, Double> {
            var t = dt
            var px = x
            var pv = vel
            while (t > 0.0) {
                val step = if (t > 1.0 / 240.0) 1.0 / 240.0 else t
                val accel = -stiffness * (px - target) - damping * pv
                pv += accel * step
                px += pv * step
                t -= step
            }
            return px to pv
        }

        fun stepLift(
            x: Double,
            vel: Double,
            target: Double,
            dt: Double,
            stiffness: Double,
            damping: Double,
        ): Pair<Double, Double> {
            val r = springStep(x, vel, target, dt, stiffness, damping)
            return if (abs(r.first - target) < 0.01 && abs(r.second) < 0.06) target to 0.0 else r
        }
    }
}

/**
 * Places the selection pill centered on [center] at exact [size] via layout phase
 * (never graphicsLayer translationX), so Backdrop refracts the exact pixels beneath it.
 */
internal fun Modifier.pillPlacement(center: () -> Offset, size: () -> Size): Modifier =
    layout { measurable, constraints ->
        val s = size()
        val w = s.width.roundToInt().coerceAtLeast(1)
        val h = s.height.roundToInt().coerceAtLeast(1)
        val placeable = measurable.measure(Constraints.fixed(w, h))
        layout(constraints.minWidth, constraints.minHeight) {
            val c = center()
            placeable.place((c.x - w / 2f).roundToInt(), (c.y - h / 2f).roundToInt())
        }
    }

@Composable
internal fun FlatSelectionPill(
    color: Color,
    modifier: Modifier,
    isDark: Boolean = true,
) {
    val shape = remember { RoundedCornerShape(percent = 50) }
    Box(modifier.background(color, shape))
}

/**
 * Draws bottom-to-top: page -> barGlass -> fading resting fill -> tabRow.
 * Keeping the fading resting fill UNDER tabRow guarantees icons & blue accent stay crisp
 * and makes the lens-to-flat handover seamless with zero color pop.
 */
private class SelectionPillBackdrop(
    private val page: Backdrop,
    private val bar: Backdrop,
    private val tabs: Backdrop,
    private val fill: () -> Color,
) : Backdrop {

    override val isCoordinatesDependent: Boolean = true

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    ) {
        with(page) { drawBackdrop(density, coordinates, layerBlock) }
        with(bar) { drawBackdrop(density, coordinates, layerBlock) }
        val color = fill()
        if (color.alpha > 0.002f) {
            drawRect(
                color = color,
                topLeft = Offset(-size.width, -size.height),
                size = Size(size.width * 3f, size.height * 3f),
            )
        }
        with(tabs) { drawBackdrop(density, coordinates, layerBlock) }
    }
}

/**
 * Pure Clear iOS 26 Liquid Glass active capsule:
 * - Zero manual Modifier.border or stacked .shadow (eliminates dark cutout silhouette!).
 * - Uses single native Kyant0 ios26GlassHighlight + soft Shadow + subtle InnerShadow,
 *   all fading to null when resting so there is never a ghost ring.
 * - Whisper-clear luminous glass surface lift (matches iOS 26 clear lens interior)
 *   and minDimension-clamped AGSL lens() with chromatic aberration.
 */
@Composable
internal fun GlassSelectionPill(
    motion: GlassPillMotion,
    fillColor: Color,
    pageBackdrop: Backdrop,
    barGlassBackdrop: LayerBackdrop,
    tabRowBackdrop: LayerBackdrop,
    isDark: Boolean,
    modifier: Modifier,
) {
    val shape = remember { RoundedCornerShape(percent = 50) }
    val pillBackdrop = remember(pageBackdrop, barGlassBackdrop, tabRowBackdrop, fillColor) {
        SelectionPillBackdrop(pageBackdrop, barGlassBackdrop, tabRowBackdrop) {
            fillColor.copy(alpha = fillColor.alpha * (1f - motion.material))
        }
    }

    Box(
        modifier.drawBackdrop(
            backdrop = pillBackdrop,
            shape = { shape },
            highlight = {
                val p = (motion.material * motion.glassPresence).coerceIn(0f, 1f)
                if (p > 0.02f) {
                    val base = ios26GlassHighlight(isDark)
                    base.copy(alpha = (base.alpha * 1.35f * p).coerceIn(0f, 1f))
                } else {
                    null
                }
            },
            shadow = {
                val p = (motion.material * motion.glassPresence).coerceIn(0f, 1f)
                if (p > 0.02f) {
                    Shadow(
                        radius = 14.dp,
                        color = Color.Black.copy(alpha = if (isDark) 0.16f else 0.08f),
                        alpha = p,
                    )
                } else {
                    null
                }
            },
            innerShadow = {
                val p = (motion.material * motion.glassPresence).coerceIn(0f, 1f)
                if (p > 0.02f) {
                    InnerShadow(
                        radius = (6f * p).coerceAtLeast(0.5f).dp,
                        color = Color.Black.copy(alpha = if (isDark) 0.10f else 0.06f),
                        alpha = p * 0.65f,
                    )
                } else {
                    null
                }
            },
            effects = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    motion.glassPresence > 0.03f &&
                    motion.material > 0.03f
                ) {
                    val minDim = size.minDimension
                    if (minDim > 4f) {
                        val h = (10.dp.toPx() * motion.glassPresence).coerceAtMost(minDim * 0.42f)
                        val a = (16.dp.toPx() * motion.material).coerceAtMost(minDim * 0.45f)
                        if (h > 0.5f && a > 0.5f) {
                            lens(
                                refractionHeight = h,
                                refractionAmount = a,
                                depthEffect = true,
                                chromaticAberration = true,
                            )
                        }
                    }
                }
            },
            onDrawSurface = {
                val p = (motion.material * motion.glassPresence).coerceIn(0f, 1f)
                if (p > 0.02f) {
                    // Subtle clear luminous lift (never dark silhouette)
                    drawRect(
                        color = Color.White.copy(alpha = (if (isDark) 0.06f else 0.10f) * p),
                        size = size,
                    )
                }
            }
        )
    )
}
