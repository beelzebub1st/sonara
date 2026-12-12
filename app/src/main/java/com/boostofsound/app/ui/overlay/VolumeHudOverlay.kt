package com.boostofsound.app.ui.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat

/**
 * Lightweight system overlay HUD (not Compose — Accessibility service context).
 * Shows media volume + boost bars.
 */
class VolumeHudOverlay(private val context: Context) {
    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var root: FrameLayout? = null
    private var mediaBar: ProgressBar? = null
    private var boostBar: ProgressBar? = null
    private var label: TextView? = null
    private val handler = Handler(Looper.getMainLooper())
    private val hideRunnable = Runnable { hide() }

    fun show(mediaPercent: Int, boostPercent: Int) {
        handler.post {
            ensureView()
            mediaBar?.progress = mediaPercent.coerceIn(0, 100)
            boostBar?.progress = ((boostPercent - 100).coerceAtLeast(0))
            boostBar?.max = 100
            val boostText = if (boostPercent > 100) " · Boost $boostPercent%" else ""
            label?.text = "Media $mediaPercent%$boostText"
            handler.removeCallbacks(hideRunnable)
            handler.postDelayed(hideRunnable, 1500)
        }
    }

    fun hide() {
        handler.post {
            root?.let {
                try {
                    wm.removeView(it)
                } catch (_: Exception) {
                }
            }
            root = null
            mediaBar = null
            boostBar = null
            label = null
        }
    }

    private fun ensureView() {
        if (root != null) return
        val density = context.resources.displayMetrics.density
        val pad = (16 * density).toInt()

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            setBackgroundColor(0xE6121212.toInt())
            elevation = 8 * density
        }

        label = TextView(context).apply {
            setTextColor(0xFFF5A623.toInt())
            textSize = 14f
            setPadding(0, 0, 0, (8 * density).toInt())
        }
        mediaBar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressTintList = ContextCompat.getColorStateList(context, android.R.color.holo_orange_light)
        }
        boostBar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressTintList = ContextCompat.getColorStateList(context, android.R.color.holo_orange_dark)
        }

        container.addView(label)
        container.addView(mediaBar, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            (8 * density).toInt()
        ).apply { bottomMargin = (6 * density).toInt() })
        container.addView(boostBar, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            (8 * density).toInt()
        ))

        val frame = FrameLayout(context).apply {
            addView(container, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ))
        }

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP
            y = (48 * density).toInt()
        }

        try {
            wm.addView(frame, params)
            root = frame
        } catch (_: Exception) {
            root = null
        }
    }
}
