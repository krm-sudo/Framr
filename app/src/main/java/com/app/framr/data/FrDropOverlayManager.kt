package com.app.framr.data

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.app.framr.MainActivity
import kotlin.math.min

/**
 * Ephemeral Apple iOS 26 Dynamic Island overlay for FrDrop when the user is OUTSIDE Framr:
 * - Zero persistent pill while idle (never stays on screen 24/7).
 * - Expands smoothly from the top camera punch-hole into the exact Apple AirDrop card:
 *   blue concentric AirDrop icon + sender badge, bold "FrDrop", 2-line subtitle, large rounded
 *   84dp photo preview on the right, and side-by-side full-pill Tolak (#3A3A3C) / Terima (#0A3D73).
 * - On Terima, smoothly morphs width, height & corner radius (120fps ValueAnimator with Apple
 *   spring curve) into a compact centered Dynamic Island pill with animated circular progress ring,
 *   then morphs to green checkmark "Tersimpan di Galeri" and collapses cleanly back into the punch-hole.
 */
object FrDropOverlayManager {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var rootWrapper: FrameLayout? = null
    private var islandCard: FrameLayout? = null
    private var islandBg: GradientDrawable? = null
    private var activeContent: View? = null
    private var currentMode: String = ""
    private var morphAnimator: ValueAnimator? = null
    private var autoDismissRunnable: Runnable? = null

    private var progressRingView: CircularProgressRingView? = null
    private var progressPctText: TextView? = null
    private var progressTitleText: TextView? = null

    private val springOut = PathInterpolator(0.22f, 1.10f, 0.36f, 1f)
    private val springMorph = PathInterpolator(0.22f, 1.05f, 0.34f, 1f)
    private val easeOutFast = PathInterpolator(0.25f, 0.1f, 0.25f, 1f)
    private val easeInCollapse = PathInterpolator(0.4f, 0f, 0.2f, 1f)

    fun canShowOverlay(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
    }

    private fun dp(context: Context, value: Float): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            context.resources.displayMetrics
        ).toInt()
    }

    private fun dpF(context: Context, value: Float): Float {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            context.resources.displayMetrics
        )
    }

    private fun screenWidthPx(context: Context): Int {
        return context.resources.displayMetrics.widthPixels
    }

    private fun topPunchHoleMarginPx(context: Context): Int {
        val resId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        val statusBar = if (resId > 0) context.resources.getDimensionPixelSize(resId) else dp(context, 28f)
        // Sit snugly around the top status-bar / punch-hole region
        return (statusBar * 0.24f).toInt().coerceIn(dp(context, 6f), dp(context, 14f))
    }

    private fun ensureWindow(context: Context): Boolean {
        if (!canShowOverlay(context)) return false
        if (rootWrapper != null && islandCard != null) return true

        val appCtx = context.applicationContext
        val wm = appCtx.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return false

        val initW = dp(appCtx, 112f)
        val initH = dp(appCtx, 34f)
        val initR = dpF(appCtx, 17f)

        val bg = GradientDrawable().apply {
            setColor(Color.BLACK)
            cornerRadius = initR
            setStroke(dp(appCtx, 0.75f).coerceAtLeast(1), Color.argb(38, 255, 255, 255))
        }

        val card = FrameLayout(appCtx).apply {
            background = bg
            elevation = dpF(appCtx, 18f)
            clipToOutline = true
            clipChildren = true
            alpha = 0f
            setOnClickListener {
                runCatching {
                    val i = Intent(appCtx, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    appCtx.startActivity(i)
                }
            }
        }

        val wrapper = FrameLayout(appCtx).apply {
            clipChildren = false
            clipToPadding = false
            setPadding(0, topPunchHoleMarginPx(appCtx), 0, dp(appCtx, 22f))
        }

        val cardLp = FrameLayout.LayoutParams(initW, initH, Gravity.TOP or Gravity.CENTER_HORIZONTAL)
        wrapper.addView(card, cardLp)

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        val added = runCatching {
            wm.addView(wrapper, params)
            true
        }.getOrDefault(false)
        if (!added) return false

        rootWrapper = wrapper
        islandCard = card
        islandBg = bg
        activeContent = null
        currentMode = ""
        return true
    }

    private fun morphTo(
        targetWidth: Int,
        targetHeight: Int,
        targetRadius: Float,
        newContent: View,
        durationMs: Long,
        interpolator: PathInterpolator
    ) {
        val card = islandCard ?: return
        val bg = islandBg ?: return

        morphAnimator?.cancel()

        val lp = card.layoutParams as FrameLayout.LayoutParams
        val startW = if (lp.width > 0) lp.width else card.width.coerceAtLeast(1)
        val startH = if (lp.height > 0) lp.height else card.height.coerceAtLeast(1)
        val startR = bg.cornerRadius
        val startAlpha = card.alpha

        val oldContent = activeContent
        if (oldContent != null) {
            oldContent.animate()
                .alpha(0f)
                .scaleX(0.94f)
                .scaleY(0.94f)
                .setDuration(95L)
                .setInterpolator(easeOutFast)
                .withEndAction { card.removeView(oldContent) }
                .start()
        }

        newContent.alpha = 0f
        newContent.scaleX = 0.94f
        newContent.scaleY = 0.94f
        card.addView(
            newContent,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        activeContent = newContent

        val anim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durationMs
            this.interpolator = interpolator
            addUpdateListener { va ->
                val f = va.animatedValue as Float
                val curLp = card.layoutParams as FrameLayout.LayoutParams
                curLp.width = (startW + (targetWidth - startW) * f).toInt().coerceAtLeast(1)
                curLp.height = (startH + (targetHeight - startH) * f).toInt().coerceAtLeast(1)
                card.layoutParams = curLp
                bg.cornerRadius = (startR + (targetRadius - startR) * f).coerceAtLeast(1f)
                if (startAlpha < 1f) {
                    card.alpha = (startAlpha + (1f - startAlpha) * (f * 2.4f).coerceAtMost(1f)).coerceIn(0f, 1f)
                }
            }
        }
        morphAnimator = anim
        anim.start()

        newContent.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setStartDelay((durationMs * 0.24f).toLong())
            .setDuration((durationMs * 0.62f).toLong().coerceAtLeast(140L))
            .setInterpolator(easeOutFast)
            .start()
    }

    fun showIncomingPrompt(context: Context, prompt: IncomingConnectionPrompt) {
        mainHandler.post {
            cancelAutoDismiss()
            val appCtx = context.applicationContext
            if (!ensureWindow(appCtx)) return@post
            val modeKey = "prompt:${prompt.endpointId}"
            if (currentMode == modeKey) return@post
            currentMode = modeKey

            progressRingView = null
            progressPctText = null
            progressTitleText = null

            val expandedW = min(screenWidthPx(appCtx) - dp(appCtx, 20f), dp(appCtx, 384f))
            val expandedH = dp(appCtx, 196f)
            val expandedR = dpF(appCtx, 38f)

            val content = buildAppleIncomingCard(appCtx, prompt)
            morphTo(
                targetWidth = expandedW,
                targetHeight = expandedH,
                targetRadius = expandedR,
                newContent = content,
                durationMs = 380L,
                interpolator = springOut
            )
        }
    }

    fun showProgress(context: Context, state: FramrNearbyState) {
        mainHandler.post {
            cancelAutoDismiss()
            val appCtx = context.applicationContext
            if (!ensureWindow(appCtx)) return@post
            val pct = (state.overallProgress * 100f).toInt().coerceIn(0, 100)

            if (currentMode == "progress" && progressRingView != null && progressPctText != null) {
                progressRingView?.setProgressAnimated(pct / 100f)
                progressPctText?.text = "$pct%"
                return@post
            }

            currentMode = "progress"
            val compactW = min(screenWidthPx(appCtx) - dp(appCtx, 80f), dp(appCtx, 248f))
            val compactH = dp(appCtx, 42f)
            val compactR = dpF(appCtx, 21f)

            val content = buildCompactProgressPill(appCtx, pct)
            morphTo(
                targetWidth = compactW,
                targetHeight = compactH,
                targetRadius = compactR,
                newContent = content,
                durationMs = 360L,
                interpolator = springMorph
            )
        }
    }

    fun showTerminal(context: Context, message: String, isSuccess: Boolean) {
        mainHandler.post {
            cancelAutoDismiss()
            val appCtx = context.applicationContext
            if (!ensureWindow(appCtx)) return@post
            currentMode = "terminal:$message"

            progressRingView = null
            progressPctText = null
            progressTitleText = null

            val compactW = min(screenWidthPx(appCtx) - dp(appCtx, 84f), dp(appCtx, 224f))
            val compactH = dp(appCtx, 42f)
            val compactR = dpF(appCtx, 21f)

            val content = buildCompactTerminalPill(appCtx, message, isSuccess)
            morphTo(
                targetWidth = compactW,
                targetHeight = compactH,
                targetRadius = compactR,
                newContent = content,
                durationMs = 320L,
                interpolator = springMorph
            )

            val runnable = Runnable { dismiss(appCtx) }
            autoDismissRunnable = runnable
            mainHandler.postDelayed(runnable, if (isSuccess) 1950L else 1600L)
        }
    }

    fun dismiss(context: Context) {
        mainHandler.post {
            cancelAutoDismiss()
            val wrapper = rootWrapper ?: return@post
            val card = islandCard
            val bg = islandBg
            val appCtx = context.applicationContext
            val wm = appCtx.getSystemService(Context.WINDOW_SERVICE) as? WindowManager

            val removeNow = {
                if (rootWrapper === wrapper) {
                    morphAnimator?.cancel()
                    morphAnimator = null
                    runCatching { wm?.removeView(wrapper) }
                    rootWrapper = null
                    islandCard = null
                    islandBg = null
                    activeContent = null
                    progressRingView = null
                    progressPctText = null
                    progressTitleText = null
                    currentMode = ""
                }
            }

            if (card == null || bg == null) {
                removeNow()
                return@post
            }

            morphAnimator?.cancel()
            activeContent?.animate()?.alpha(0f)?.setDuration(90L)?.start()

            val lp = card.layoutParams as FrameLayout.LayoutParams
            val startW = if (lp.width > 0) lp.width else card.width.coerceAtLeast(1)
            val startH = if (lp.height > 0) lp.height else card.height.coerceAtLeast(1)
            val startR = bg.cornerRadius
            val endW = dp(appCtx, 100f)
            val endH = dp(appCtx, 30f)
            val endR = dpF(appCtx, 15f)

            val anim = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 240L
                interpolator = easeInCollapse
                addUpdateListener { va ->
                    val f = va.animatedValue as Float
                    val curLp = card.layoutParams as FrameLayout.LayoutParams
                    curLp.width = (startW + (endW - startW) * f).toInt().coerceAtLeast(1)
                    curLp.height = (startH + (endH - startH) * f).toInt().coerceAtLeast(1)
                    card.layoutParams = curLp
                    bg.cornerRadius = (startR + (endR - startR) * f).coerceAtLeast(1f)
                    card.alpha = (1f - f * 1.15f).coerceIn(0f, 1f)
                }
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        removeNow()
                    }
                })
            }
            morphAnimator = anim
            anim.start()
        }
    }

    private fun cancelAutoDismiss() {
        autoDismissRunnable?.let { mainHandler.removeCallbacks(it) }
        autoDismissRunnable = null
    }

    /**
     * Exact Apple iPhone AirDrop Dynamic Island Card layout:
     * - Top-left: Blue AirDrop concentric icon + overlapping circular sender initial badge
     * - Below icon: Bold white "FrDrop" + 2-line Apple secondary gray subtitle
     * - Top-right: Large 84dp rounded-square media preview (18dp radius)
     * - Bottom: Full-pill Tolak (#3A3A3C, white) & Terima (#0A3D73, bright #4CA6FF) buttons
     */
    private fun buildAppleIncomingCard(context: Context, prompt: IncomingConnectionPrompt): View {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 20f), dp(context, 18f), dp(context, 20f), dp(context, 16f))
        }

        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }

        // Left column: icon + title + 2-line subtitle
        val leftCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        val initial = prompt.peerName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "F"
        val badgeView = FrDropAppleBadgeView(context, initial)
        leftCol.addView(badgeView, LinearLayout.LayoutParams(dp(context, 42f), dp(context, 36f)))

        val titleView = TextView(context).apply {
            text = "FrDrop"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            maxLines = 1
        }
        leftCol.addView(
            titleView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(context, 6f) }
        )

        val countLabel = if (prompt.itemCount > 0) "${prompt.itemCount} item" else "media"
        val subtitleView = TextView(context).apply {
            text = "${prompt.peerName} ingin berbagi $countLabel"
            setTextColor(Color.parseColor("#AEAEB2"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.2f)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setLineSpacing(dpF(context, 1.5f), 1f)
        }
        leftCol.addView(
            subtitleView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(context, 2f) }
        )

        topRow.addView(
            leftCol,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(context, 14f)
            }
        )

        // Right preview thumbnail (84dp x 84dp, 18dp corner radius)
        val previewBox = FrameLayout(context).apply {
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1C1C1E"))
                cornerRadius = dpF(context, 18f)
            }
            clipToOutline = true
        }
        val bmp: Bitmap? = if (prompt.previewBytes != null && prompt.previewBytes.isNotEmpty()) {
            runCatching {
                BitmapFactory.decodeByteArray(prompt.previewBytes, 0, prompt.previewBytes.size)
            }.getOrNull()
        } else null

        if (bmp != null) {
            val img = ImageView(context).apply {
                setImageBitmap(bmp)
                scaleType = ImageView.ScaleType.CENTER_CROP
            }
            previewBox.addView(
                img,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
        } else {
            val placeholderIcon = AirDropWavesIconView(context, Color.parseColor("#0A84FF"))
            previewBox.addView(
                placeholderIcon,
                FrameLayout.LayoutParams(dp(context, 34f), dp(context, 34f), Gravity.CENTER)
            )
        }

        topRow.addView(previewBox, LinearLayout.LayoutParams(dp(context, 84f), dp(context, 84f)))
        root.addView(
            topRow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        // Bottom pill buttons row (Tolak / Terima)
        val btnRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val rejectBtn = buildApplePillButton(
            context = context,
            label = "Tolak",
            bgColor = Color.parseColor("#3A3A3C"),
            textColor = Color.WHITE
        ) {
            FramrNearbyEngine.rejectIncomingConnection(context)
            showTerminal(context, "Transfer ditolak", isSuccess = false)
        }

        val acceptBtn = buildApplePillButton(
            context = context,
            label = "Terima",
            bgColor = Color.parseColor("#0A3D73"),
            textColor = Color.parseColor("#4CA6FF")
        ) {
            FramrNearbyEngine.acceptIncomingConnection(context)
            showProgress(context, FramrNearbyEngine.state.value)
        }

        btnRow.addView(
            rejectBtn,
            LinearLayout.LayoutParams(0, dp(context, 46f), 1f).apply {
                marginEnd = dp(context, 10f)
            }
        )
        btnRow.addView(acceptBtn, LinearLayout.LayoutParams(0, dp(context, 46f), 1f))

        root.addView(
            btnRow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(context, 12f) }
        )
        return root
    }

    private fun buildApplePillButton(
        context: Context,
        label: String,
        bgColor: Int,
        textColor: Int,
        onClick: () -> Unit
    ): TextView {
        return TextView(context).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = dpF(context, 23f)
            }
            setOnTouchListener { v, ev ->
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(90L).start()
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(140L).start()
                    }
                }
                false
            }
            setOnClickListener { onClick() }
        }
    }

    /**
     * Compact centered Dynamic Island pill during active transfer:
     * [AirDrop Blue Icon]  Menerima…  [Circular Ring + %]
     */
    private fun buildCompactProgressPill(context: Context, initialPct: Int): View {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(context, 14f), 0, dp(context, 14f), 0)
        }

        val icon = AirDropWavesIconView(context, Color.parseColor("#0A84FF"))
        row.addView(icon, LinearLayout.LayoutParams(dp(context, 20f), dp(context, 20f)).apply {
            marginEnd = dp(context, 10f)
        })

        val title = TextView(context).apply {
            text = "Menerima…"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        progressTitleText = title
        row.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val pctText = TextView(context).apply {
            text = "$initialPct%"
            setTextColor(Color.parseColor("#4CA6FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }
        progressPctText = pctText
        row.addView(
            pctText,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(context, 8f) }
        )

        val ring = CircularProgressRingView(context).apply {
            setProgressImmediate(initialPct / 100f)
        }
        progressRingView = ring
        row.addView(ring, LinearLayout.LayoutParams(dp(context, 20f), dp(context, 20f)))

        return row
    }

    /**
     * Compact centered Dynamic Island pill for completion / rejected / error:
     * [Green Checkmark / Red X Circle]  Tersimpan di Galeri
     */
    private fun buildCompactTerminalPill(context: Context, message: String, isSuccess: Boolean): View {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(context, 16f), 0, dp(context, 16f), 0)
        }

        val badge = TerminalStatusIconView(context, isSuccess).apply {
            scaleX = 0.6f
            scaleY = 0.6f
            animate()
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(110L)
                .setDuration(240L)
                .setInterpolator(springOut)
                .start()
        }
        row.addView(badge, LinearLayout.LayoutParams(dp(context, 20f), dp(context, 20f)).apply {
            marginEnd = dp(context, 9f)
        })

        val label = TextView(context).apply {
            text = message
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        row.addView(
            label,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        return row
    }

    /**
     * Custom Canvas Apple SF AirDrop concentric arcs icon.
     */
    private class AirDropWavesIconView(context: Context, color: Int) : View(context) {
        private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            this.color = color
        }
        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = color
        }
        private val rect = RectF()

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            val s = min(w, h)
            val cx = w * 0.5f
            val cy = h * 0.54f
            arcPaint.strokeWidth = s * 0.088f

            val radii = floatArrayOf(s * 0.42f, s * 0.29f, s * 0.16f)
            for (r in radii) {
                rect.set(cx - r, cy - r, cx + r, cy + r)
                canvas.drawArc(rect, 132f, 276f, false, arcPaint)
            }
            canvas.drawCircle(cx, cy + s * 0.02f, s * 0.065f, dotPaint)
        }
    }

    /**
     * Apple AirDrop icon with overlapping circular sender initial badge on the bottom-right.
     */
    private class FrDropAppleBadgeView(context: Context, private val initial: String) : View(context) {
        private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            color = Color.parseColor("#0A84FF")
        }
        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#0A84FF")
        }
        private val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#2C2C2E")
        }
        private val badgeRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.BLACK
        }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }
        private val rect = RectF()

        override fun onDraw(canvas: Canvas) {
            val s = height.toFloat()
            val cx = s * 0.48f
            val cy = s * 0.50f
            arcPaint.strokeWidth = s * 0.075f

            val radii = floatArrayOf(s * 0.42f, s * 0.29f, s * 0.16f)
            for (r in radii) {
                rect.set(cx - r, cy - r, cx + r, cy + r)
                canvas.drawArc(rect, 132f, 276f, false, arcPaint)
            }
            canvas.drawCircle(cx, cy + s * 0.02f, s * 0.055f, dotPaint)

            // Overlapping sender avatar badge bottom-right
            val br = s * 0.23f
            val bx = s * 0.78f
            val by = s * 0.74f
            badgeRingPaint.strokeWidth = s * 0.055f
            canvas.drawCircle(bx, by, br, badgeBgPaint)
            canvas.drawCircle(bx, by, br, badgeRingPaint)

            textPaint.textSize = br * 1.15f
            val fm = textPaint.fontMetrics
            val ty = by - (fm.ascent + fm.descent) * 0.5f
            canvas.drawText(initial, bx, ty, textPaint)
        }
    }

    /**
     * Smooth animated circular progress ring for the compact Dynamic Island pill.
     */
    private class CircularProgressRingView(context: Context) : View(context) {
        private var currentProgress = 0f
        private var ringAnimator: ValueAnimator? = null
        private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.parseColor("#2C2C2E")
        }
        private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            color = Color.parseColor("#0A84FF")
        }
        private val rect = RectF()

        fun setProgressImmediate(progress: Float) {
            ringAnimator?.cancel()
            currentProgress = progress.coerceIn(0f, 1f)
            invalidate()
        }

        fun setProgressAnimated(target: Float) {
            val clamped = target.coerceIn(0f, 1f)
            ringAnimator?.cancel()
            ringAnimator = ValueAnimator.ofFloat(currentProgress, clamped).apply {
                duration = 140L
                addUpdateListener {
                    currentProgress = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }

        override fun onDraw(canvas: Canvas) {
            val s = min(width, height).toFloat()
            val sw = s * 0.14f
            trackPaint.strokeWidth = sw
            arcPaint.strokeWidth = sw
            val pad = sw * 0.6f
            rect.set(pad, pad, width - pad, height - pad)
            canvas.drawArc(rect, 0f, 360f, false, trackPaint)
            val sweep = (currentProgress * 360f).coerceAtLeast(24f)
            canvas.drawArc(rect, -90f, sweep, false, arcPaint)
        }
    }

    /**
     * Crisp Apple green checkmark or red X circle badge for terminal state.
     */
    private class TerminalStatusIconView(context: Context, private val isSuccess: Boolean) : View(context) {
        private val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (isSuccess) Color.parseColor("#30D158") else Color.parseColor("#FF453A")
        }
        private val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = Color.BLACK
        }
        private val path = Path()

        override fun onDraw(canvas: Canvas) {
            val s = min(width, height).toFloat()
            val cx = width * 0.5f
            val cy = height * 0.5f
            canvas.drawCircle(cx, cy, s * 0.48f, circlePaint)
            glyphPaint.strokeWidth = s * 0.12f

            path.reset()
            if (isSuccess) {
                path.moveTo(cx - s * 0.21f, cy + s * 0.01f)
                path.lineTo(cx - s * 0.05f, cy + s * 0.17f)
                path.lineTo(cx + s * 0.23f, cy - s * 0.15f)
                canvas.drawPath(path, glyphPaint)
            } else {
                val d = s * 0.16f
                canvas.drawLine(cx - d, cy - d, cx + d, cy + d, glyphPaint)
                canvas.drawLine(cx + d, cy - d, cx - d, cy + d, glyphPaint)
            }
        }
    }
}
