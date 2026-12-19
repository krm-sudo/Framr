package com.app.framr.ui.components

import android.os.Build
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sign

/** How much taller than the dock bar the selection lens inflates while lifted (BitChord exact). */
internal val PILL_GROW_HEIGHT = 7.dp

/** Shared spring for the active icon pop (BitChord exact). */
internal val GlassSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 320f)

/**
 * BitChord's authentic frame-by-frame fluid physics engine for the Liquid Glass selection pill:
 * - Semi-implicit Euler in 1/240s substeps so frame drops never destabilize the bounce.
 * - Independent travel spring, dual-axis under-damped lift springs (X: 0.6 ratio, Y: 0.7 ratio),
 *   and critically damped fast material spring.
 * - Double-derivative acceleration squash model (stretches wide on launch, tall on brake).
 * - Smooth exponential drag tracking and glass-to-flat handover at 92% travel progress.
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
    var deviation by mutableFloatStateOf(0f)
        private set
    var glassPresence by mutableFloatStateOf(0f)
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

    private var travelSign = 0.0
    private var travelSignEased = 0.0
    private var handover = 1.0
    private var squash = 0.0
    private val squashModel = PillSquashModel()

    private var running = false

    private fun resetAllPhysics() {
        lifted = false
        isGlassActive = false
        liftXPos = 0.0; liftXVel = 0.0
        liftYPos = 0.0; liftYVel = 0.0
        liftPos = 0.0; liftVel = 0.0
        handover = 1.0
        squash = 0.0
        squashModel.stop()
        travelSign = 0.0
        travelSignEased = 0.0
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
        if (!dragging) {
            // Drop lifted state so glass melts fast, while keeping liftX/liftY momentum for BitChord jelly landing!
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
        travelFrom = travelPos
        travelTarget = next.toDouble()
        travelSign = signOfTravel(travelTarget - travelFrom)
        // Subtle elastic jelly cushion impulse on tab switch (without lingering glass)
        if (!isPressing && !dragging) {
            lifted = false
            liftXVel += 2.6
            liftYVel += 3.2
        }
        isFlat = false
        start()
    }

    fun snapTo(target: Int) {
        index = target
        travelPos = target.toDouble()
        travelTarget = travelPos
        travelFrom = travelPos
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
        lifted = !reduceMotion
        isGlassActive = !reduceMotion
        travelSign = 0.0
        dragFollow = travelPos
        dragTarget = travelPos
        travelVel = 0.0
        isFlat = false
        start()
    }

    fun dragTo(position: Float) {
        if (dragging) dragTarget = position.toDouble()
    }

    fun release(next: Int) {
        if (!dragging) return
        val from = dragFollow
        dragging = false
        isPressing = false
        index = next
        if (reduceMotion) {
            snapTo(next)
            return
        }
        travelActive = true
        travelPos = from
        travelVel = 0.0
        travelFrom = from
        travelTarget = next.toDouble()
        travelSign = signOfTravel(travelTarget - travelFrom)
        // Release glass immediately while preserving under-damped BitChord jelly bounce on landing!
        lifted = false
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
                    if (!tick(dt, now / 1e9)) break
                }
            } finally {
                running = false
            }
        }
    }

    private fun tick(dt: Double, now: Double): Boolean {
        var travelSettled = true
        if (travelActive) {
            val r = springStep(travelPos, travelVel, travelTarget, dt, TRAVEL_STIFFNESS, TRAVEL_DAMPING)
            travelPos = r.first
            travelVel = r.second
            travelSettled = abs(travelPos - travelTarget) < 0.003 && abs(travelVel) < 0.05
            if (travelSettled) {
                travelPos = travelTarget
                travelVel = 0.0
            }
        }

        if (dragging) {
            dragFollow += if (reduceMotion) {
                dragTarget - dragFollow
            } else {
                (dragTarget - dragFollow) * (1 - exp(-dt / FOLLOW_TAU))
            }
        }

        val activelyHeld = (dragging || isPressing) && !reduceMotion
        lifted = activelyHeld
        val liftTarget = if (lifted) 1.0 else 0.0
        // Authentic BitChord under-damped elastic jelly spring for BOTH inflate and landing!
        // Overshoots slightly below 0 and rebounds like a soft jelly drop landing on the dock.
        stepLift(liftXPos, liftXVel, liftTarget, dt, LIFT_STIFFNESS, LIFT_DAMPING_X).let {
            liftXPos = it.first; liftXVel = it.second
        }
        stepLift(liftYPos, liftYVel, liftTarget, dt, LIFT_STIFFNESS, LIFT_DAMPING_Y).let {
            liftYPos = it.first; liftYVel = it.second
        }
        // Glossy glass material melts fast on release while physical jelly bounce continues smoothly
        stepLift(liftPos, liftVel, liftTarget, dt, MATERIAL_STIFFNESS, MATERIAL_DAMPING).let {
            liftPos = it.first; liftVel = it.second
        }
        val liftSettled = !lifted && abs(liftXPos) < 0.008 && abs(liftXVel) < 0.04 &&
            abs(liftYPos) < 0.008 && abs(liftYVel) < 0.04 && liftPos < 0.015

        if (travelActive && travelSettled && !dragging) {
            travelActive = false
        }

        val frac = if (dragging) dragFollow else travelPos
        if (stepDp > 0f) {
            if (!dragging && !lifted) {
                squash *= exp(-dt / 0.03)
                if (abs(squash) < 0.002) squash = 0.0
            } else {
                if (!squashModel.isTracking) squashModel.start()
                squash = squashModel.track(frac * stepDp, now, dt)
                if (travelSignEased == 0.0) {
                    travelSignEased = travelSign
                } else if (travelSignEased != travelSign) {
                    travelSignEased += (travelSign - travelSignEased) * (1 - exp(-dt / SIGN_TAU))
                    if (abs(travelSign - travelSignEased) < 0.01) travelSignEased = travelSign
                }
                val key = travelSignEased
                if (key != 0.0) squash = squash * (1 - abs(key)) - key * abs(squash)
            }
        }

        val handoverTarget = if (lifted) 0.0 else 1.0
        val tau = if (handoverTarget > handover) HANDOVER_TAU else GLASS_RETURN_TAU
        handover += (handoverTarget - handover) * (1 - exp(-dt / tau))
        if (abs(handoverTarget - handover) < 0.015) handover = handoverTarget

        val settled = !travelActive && !dragging && !isPressing && !lifted &&
            (liftSettled || (liftPos < 0.02 && abs(liftXPos) < 0.02 && abs(liftYPos) < 0.02)) &&
            abs(squash) < 0.003 && handover >= 0.985
        if (settled) {
            liftXPos = 0.0; liftXVel = 0.0
            liftYPos = 0.0; liftYVel = 0.0
            liftPos = 0.0; liftVel = 0.0
            handover = 1.0
            squashModel.stop()
            squash = 0.0
            travelSign = 0.0
            travelSignEased = 0.0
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
        deviation = squash.toFloat()
        glassPresence = (1 - handover).coerceIn(0.0, 1.0).toFloat()
        isGlassActive = (dragging || isPressing || (glassPresence > 0.04f && material > 0.04f)) && !reduceMotion
    }

    private fun travelProgress(): Double {
        val span = abs(travelTarget - travelFrom)
        if (span < 1e-6) return 1.0
        return (1 - abs(travelTarget - travelPos) / span).coerceIn(0.0, 1.0)
    }

    private fun signOfTravel(span: Double): Double = if (abs(span) < 1e-6) 0.0 else sign(span)

    fun liveSize(rest: Size, lifted: Size): Size {
        val w = rest.width + (lifted.width - rest.width) * liftX
        val h = rest.height + (lifted.height - rest.height) * liftY
        return Size(
            (w * (1 + deviation)).coerceAtLeast(1f),
            (h * (1 - deviation)).coerceAtLeast(1f),
        )
    }

    private companion object {
        const val TRAVEL_STIFFNESS = 280.0
        const val TRAVEL_DAMPING = 31.4

        const val LIFT_STIFFNESS = 260.0
        const val LIFT_DAMPING_X = 19.5
        const val LIFT_DAMPING_Y = 22.5
        const val LIFT_DEFLATE_STIFFNESS = 520.0
        const val LIFT_DEFLATE_DAMPING = 45.6

        const val MATERIAL_STIFFNESS = 1800.0
        const val MATERIAL_DAMPING = 84.8

        const val HANDOVER_START = 0.52
        const val HANDOVER_TAU = 0.008
        const val GLASS_RETURN_TAU = 0.05
        const val FOLLOW_TAU = 0.05
        const val SIGN_TAU = 0.25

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
            while (t > 0) {
                val step = if (t > 1 / 240.0) 1 / 240.0 else t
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
            return if (abs(r.first - target) < 0.015 && abs(r.second) < 0.08) target to 0.0 else r
        }
    }
}

private class PillSquashModel {
    private val history = ArrayList<Pair<Double, Double>>()
    var isTracking = false
        private set
    private var value = 0.0

    fun start() {
        history.clear()
        value = 0.0
        isTracking = true
    }

    fun stop() {
        isTracking = false
        history.clear()
        value = 0.0
    }

    fun track(x: Double, now: Double, dt: Double): Double {
        if (!isTracking) return value
        history.add(x to now)
        val cutoff = now - SAMPLE_WINDOW
        history.removeAll { it.second < cutoff }
        val raw = (averageAcceleration() * SENSITIVITY).coerceIn(-MAX_DEFORMATION, MAX_DEFORMATION)
        val ease = (dt / RESPONSE_TIME).coerceIn(0.0, 1.0)
        value += (raw - value) * ease
        return value
    }

    private fun averageAcceleration(): Double {
        if (history.size < 3) return 0.0
        val velocities = ArrayList<Pair<Double, Double>>(history.size)
        for (i in 1 until history.size) {
            val dt = history[i].second - history[i - 1].second
            if (dt <= 0) continue
            velocities.add(
                (history[i].first - history[i - 1].first) / dt to
                    (history[i].second + history[i - 1].second) / 2,
            )
        }
        if (velocities.size < 2) return 0.0
        var total = 0.0
        var count = 0
        for (i in 1 until velocities.size) {
            val dt = velocities[i].second - velocities[i - 1].second
            if (dt <= 0) continue
            total += (velocities[i].first - velocities[i - 1].first) / dt
            count++
        }
        return if (count == 0) 0.0 else total / count
    }

    private companion object {
        const val SAMPLE_WINDOW = 0.3
        const val SENSITIVITY = 0.00007
        const val MAX_DEFORMATION = 0.12
        const val RESPONSE_TIME = 0.18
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
 * Lifted Liquid Glass lens that refracts the content + tab icons directly beneath it,
 * grows past the bar edges while sliding/dragging, and hands smoothly back to [FlatSelectionPill].
 */
/**
 * Exact BitChord SelectionPillBackdrop:
 * Draws bottom-to-top: page -> barGlass -> selection fill -> tabRow.
 * Putting the selection fill UNDER tabRow guarantees icons & blue tint are NEVER washed out
 * by a milky overlay, and makes the lens-to-flat handover 100% seamless with zero color pop!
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
    val rimAlpha = motion.material * rimOf(motion.glassPresence)
    val pillBackdrop = remember(pageBackdrop, barGlassBackdrop, tabRowBackdrop, fillColor) {
        SelectionPillBackdrop(pageBackdrop, barGlassBackdrop, tabRowBackdrop) {
            fillColor.copy(alpha = fillColor.alpha * (1f - motion.material))
        }
    }
    val rimBrush = remember(isDark, rimAlpha) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = (if (isDark) 0.78f else 0.92f) * rimAlpha),
                Color.White.copy(alpha = (if (isDark) 0.14f else 0.24f) * rimAlpha),
                Color.White.copy(alpha = (if (isDark) 0.50f else 0.72f) * rimAlpha),
            )
        )
    }

    Box(
        modifier
            .shadow(
                elevation = (10f * rimAlpha).dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.26f * rimAlpha),
                spotColor = Color.Black.copy(alpha = 0.26f * rimAlpha),
            )
            .drawBackdrop(
                backdrop = pillBackdrop,
                shape = { shape },
                effects = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        motion.glassPresence > 0.03f &&
                        motion.material > 0.03f
                    ) {
                        val h = 12.dp.toPx() * motion.glassPresence
                        val a = 14.dp.toPx() * motion.material
                        if (h > 0.5f && a > 0.5f) {
                            lens(
                                refractionHeight = h,
                                refractionAmount = a,
                                chromaticAberration = true,
                            )
                        }
                    }
                }
            )
            .then(
                if (rimAlpha > 0.02f) {
                    Modifier.border(width = (0.85f * rimAlpha).dp, brush = rimBrush, shape = shape)
                } else {
                    Modifier
                }
            )
    )
}

private fun rimOf(presence: Float): Float = ((presence - 0.45f) / 0.55f).coerceIn(0f, 1f)
