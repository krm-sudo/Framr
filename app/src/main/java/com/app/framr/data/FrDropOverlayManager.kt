package com.app.framr.data

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.app.framr.MainActivity

/**
 * Ephemeral iOS-style Dynamic Island overlay for FrDrop when the user is OUTSIDE Framr.
 * - Zero persistent pill while idle (never stays on screen 24/7).
 * - Only calls WindowManager.addView() on incoming Tolak/Terima, morphs to progress,
 *   shows brief completion/rejected/error status, then calls removeView() completely.
 */
object FrDropOverlayManager {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var rootView: FrameLayout? = null
    private var pillContainer: LinearLayout? = null
    private var currentMode: String = ""
    private var autoDismissRunnable: Runnable? = null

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

    private fun ensureContainer(context: Context): LinearLayout? {
        if (!canShowOverlay(context)) return null
        val appCtx = context.applicationContext
        val wm = appCtx.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return null

        rootView?.let { return pillContainer }

        val wrapper = FrameLayout(appCtx).apply {
            setPadding(dp(appCtx, 16f), dp(appCtx, 10f), dp(appCtx, 16f), dp(appCtx, 8f))
            clipChildren = false
            clipToPadding = false
        }

        val pillBg = GradientDrawable().apply {
            setColor(Color.BLACK)
            cornerRadius = dp(appCtx, 28f).toFloat()
            setStroke(dp(appCtx, 0.8f).coerceAtLeast(1), Color.argb(42, 255, 255, 255))
        }

        val pill = LinearLayout(appCtx).apply {
            orientation = LinearLayout.VERTICAL
            background = pillBg
            elevation = dp(appCtx, 12f).toFloat()
            setPadding(dp(appCtx, 16f), dp(appCtx, 12f), dp(appCtx, 16f), dp(appCtx, 12f))
            alpha = 0f
            scaleX = 0.78f
            scaleY = 0.62f
            translationY = -dp(appCtx, 24f).toFloat()
            setOnClickListener {
                runCatching {
                    val i = Intent(appCtx, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    appCtx.startActivity(i)
                }
            }
        }

        val lp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        )
        wrapper.addView(pill, lp)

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
        }

        val added = runCatching {
            wm.addView(wrapper, params)
            true
        }.getOrDefault(false)

        if (!added) return null

        rootView = wrapper
        pillContainer = pill
        pill.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .translationY(0f)
            .setDuration(260L)
            .setInterpolator(OvershootInterpolator(0.95f))
            .start()
        return pill
    }

    fun showIncomingPrompt(context: Context, prompt: IncomingConnectionPrompt) {
        mainHandler.post {
            cancelAutoDismiss()
            val appCtx = context.applicationContext
            val pill = ensureContainer(appCtx) ?: return@post
            currentMode = "prompt:${prompt.endpointId}"
            pill.removeAllViews()

            val topRow = LinearLayout(appCtx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            if (prompt.previewBytes != null && prompt.previewBytes.isNotEmpty()) {
                val bmp = runCatching {
                    BitmapFactory.decodeByteArray(prompt.previewBytes, 0, prompt.previewBytes.size)
                }.getOrNull()
                if (bmp != null) {
                    val img = ImageView(appCtx).apply {
                        setImageBitmap(bmp)
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        background = GradientDrawable().apply {
                            cornerRadius = dp(appCtx, 10f).toFloat()
                            setColor(Color.DKGRAY)
                        }
                        clipToOutline = true
                    }
                    topRow.addView(img, LinearLayout.LayoutParams(dp(appCtx, 42f), dp(appCtx, 42f)).apply {
                        marginEnd = dp(appCtx, 12f)
                    })
                }
            }

            val textCol = LinearLayout(appCtx).apply {
                orientation = LinearLayout.VERTICAL
            }
            val title = TextView(appCtx).apply {
                text = "FrDrop · ${prompt.peerName}"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            val countLabel = if (prompt.itemCount > 0) "${prompt.itemCount} item masuk" else "Ingin mengirim media"
            val subtitle = TextView(appCtx).apply {
                text = "$countLabel · Kode ${prompt.authDigits}"
                setTextColor(Color.argb(190, 255, 255, 255))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            textCol.addView(title)
            textCol.addView(subtitle)
            topRow.addView(textCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            pill.addView(topRow)

            val btnRow = LinearLayout(appCtx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val rejectBtn = TextView(appCtx).apply {
                text = "Tolak"
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#2C2C2E"))
                    cornerRadius = dp(appCtx, 18f).toFloat()
                }
                setPadding(dp(appCtx, 14f), dp(appCtx, 9f), dp(appCtx, 14f), dp(appCtx, 9f))
                setOnClickListener {
                    FramrNearbyEngine.rejectIncomingConnection(appCtx)
                    showTerminal(appCtx, "Transfer ditolak", isSuccess = false)
                }
            }
            val acceptBtn = TextView(appCtx).apply {
                text = "Terima"
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#0A84FF"))
                    cornerRadius = dp(appCtx, 18f).toFloat()
                }
                setPadding(dp(appCtx, 14f), dp(appCtx, 9f), dp(appCtx, 14f), dp(appCtx, 9f))
                setOnClickListener {
                    FramrNearbyEngine.acceptIncomingConnection(appCtx)
                    showProgress(appCtx, FramrNearbyEngine.state.value)
                }
            }
            btnRow.addView(rejectBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(appCtx, 8f)
            })
            btnRow.addView(acceptBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            pill.addView(btnRow, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(appCtx, 10f)
            })
        }
    }

    fun showProgress(context: Context, state: FramrNearbyState) {
        mainHandler.post {
            cancelAutoDismiss()
            val appCtx = context.applicationContext
            val pill = ensureContainer(appCtx) ?: return@post
            val pct = (state.overallProgress * 100f).toInt().coerceIn(0, 100)

            val existingBar = pill.findViewWithTag<ProgressBar>("frdrop_progress_bar")
            val existingTitle = pill.findViewWithTag<TextView>("frdrop_progress_title")
            val existingPct = pill.findViewWithTag<TextView>("frdrop_progress_pct")

            if (currentMode == "progress" && existingBar != null && existingTitle != null && existingPct != null) {
                existingBar.progress = pct
                existingPct.text = "$pct%"
                existingTitle.text = "Menerima dari ${state.connectedPeerName ?: "FrDrop"}"
                return@post
            }

            currentMode = "progress"
            pill.removeAllViews()

            val header = LinearLayout(appCtx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val title = TextView(appCtx).apply {
                tag = "frdrop_progress_title"
                text = "Menerima dari ${state.connectedPeerName ?: "FrDrop"}"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            val pctView = TextView(appCtx).apply {
                tag = "frdrop_progress_pct"
                text = "$pct%"
                setTextColor(Color.parseColor("#0A84FF"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            }
            header.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(appCtx, 8f)
            })
            header.addView(pctView)
            pill.addView(header)

            val bar = ProgressBar(appCtx, null, android.R.attr.progressBarStyleHorizontal).apply {
                tag = "frdrop_progress_bar"
                max = 100
                progress = pct
            }
            pill.addView(bar, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(appCtx, 6f)
            ).apply {
                topMargin = dp(appCtx, 8f)
            })
        }
    }

    fun showTerminal(context: Context, message: String, isSuccess: Boolean) {
        mainHandler.post {
            cancelAutoDismiss()
            val appCtx = context.applicationContext
            val pill = ensureContainer(appCtx) ?: return@post
            currentMode = "terminal"
            pill.removeAllViews()

            val row = LinearLayout(appCtx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val dot = View(appCtx).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(if (isSuccess) Color.parseColor("#34C759") else Color.parseColor("#FF453A"))
                }
            }
            val label = TextView(appCtx).apply {
                text = message
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            row.addView(dot, LinearLayout.LayoutParams(dp(appCtx, 10f), dp(appCtx, 10f)).apply {
                marginEnd = dp(appCtx, 10f)
            })
            row.addView(label, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            pill.addView(row)

            val runnable = Runnable { dismiss(appCtx) }
            autoDismissRunnable = runnable
            mainHandler.postDelayed(runnable, 2400L)
        }
    }

    fun dismiss(context: Context) {
        mainHandler.post {
            cancelAutoDismiss()
            val wrapper = rootView ?: return@post
            val pill = pillContainer
            val wm = context.applicationContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            val removeNow = {
                if (rootView === wrapper) {
                    runCatching { wm?.removeView(wrapper) }
                    rootView = null
                    pillContainer = null
                    currentMode = ""
                }
            }
            if (pill != null) {
                pill.animate()
                    .alpha(0f)
                    .scaleX(0.82f)
                    .scaleY(0.68f)
                    .translationY(-dp(context.applicationContext, 18f).toFloat())
                    .setDuration(180L)
                    .withEndAction { removeNow() }
                    .start()
            } else {
                removeNow()
            }
        }
    }

    private fun cancelAutoDismiss() {
        autoDismissRunnable?.let { mainHandler.removeCallbacks(it) }
        autoDismissRunnable = null
    }
}
