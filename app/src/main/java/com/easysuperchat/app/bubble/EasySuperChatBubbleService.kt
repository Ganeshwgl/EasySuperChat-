package com.easysuperchat.app.bubble

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import com.easysuperchat.app.R
import kotlin.math.abs

enum class BubbleMode {
    AUTO_ALL, ONCE, NEXT_2, MANUAL, OFF
}

class EasySuperChatBubbleService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var params: WindowManager.LayoutParams
    private lateinit var bubbleView: View
    private var isExpanded = false
    private var currentMode = BubbleMode.MANUAL
    private var remainingLimitedCount = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        bubbleView = LayoutInflater.from(this).inflate(R.layout.bubble_layout, null)

        val layoutParamsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutParamsType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 60
            y = 260
        }

        val bubbleBtn = bubbleView.findViewById<Button>(R.id.btnBubbleIcon)
        val menuLayout = bubbleView.findViewById<View>(R.id.layoutBubbleMenu)

        bubbleBtn.background = GradientDrawable().apply {
            setColor(Color.parseColor("#1A73E8"))
            cornerRadius = 60f
        }
        bubbleBtn.setTextColor(Color.WHITE)

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        bubbleBtn.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) {
                        moved = true
                        params.x = initialX + dx
                        params.y = initialY + dy
                        windowManager.updateViewLayout(bubbleView, params)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        isExpanded = !isExpanded
                        menuLayout.visibility = if (isExpanded) View.VISIBLE else View.GONE
                    }
                    true
                }
                else -> false
            }
        }

        bubbleView.findViewById<Button>(R.id.btnAutoMode).setOnClickListener {
            currentMode = BubbleMode.AUTO_ALL
            updateBubbleState("Mode: Auto Translate All")
        }

        bubbleView.findViewById<Button>(R.id.btnOnceMode).setOnClickListener {
            currentMode = BubbleMode.ONCE
            remainingLimitedCount = 1
            updateBubbleState("Mode: Translate Once (1 left)")
        }

        bubbleView.findViewById<Button>(R.id.btnNext2Mode).setOnClickListener {
            currentMode = BubbleMode.NEXT_2
            remainingLimitedCount = 2
            updateBubbleState("Mode: Translate Next 2 (2 left)")
        }

        bubbleView.findViewById<Button>(R.id.btnManualMode).setOnClickListener {
            currentMode = BubbleMode.MANUAL
            updateBubbleState("Mode: Manual Translate")
        }

        bubbleView.findViewById<Button>(R.id.btnStopMode).setOnClickListener {
            currentMode = BubbleMode.OFF
            remainingLimitedCount = 0
            updateBubbleState("Mode: OFF")
            menuLayout.visibility = View.GONE
            isExpanded = false
            stopSelf()
        }

        windowManager.addView(bubbleView, params)
    }

    private fun updateBubbleState(status: String) {
        val statusText = bubbleView.findViewById<TextView>(R.id.tvBubbleStatus)
        statusText.text = status
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::bubbleView.isInitialized && bubbleView.isAttachedToWindow) {
            windowManager.removeView(bubbleView)
        }
    }
}
