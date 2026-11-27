package com.easysuperchat.app.bubble

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import com.easysuperchat.app.R

enum class BubbleMode {
    AUTO_ALL, ONCE, NEXT_2, MANUAL, OFF
}

class EasySuperChatBubbleService : Service() {

    private lateinit var windowManager: WindowManager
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
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutParamsType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 100
            y = 200
        }

        val bubbleBtn = bubbleView.findViewById<Button>(R.id.btnBubbleIcon)
        val menuLayout = bubbleView.findViewById<View>(R.id.layoutBubbleMenu)

        bubbleBtn.setOnClickListener {
            isExpanded = !isExpanded
            menuLayout.visibility = if (isExpanded) View.VISIBLE else View.GONE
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
        }

        windowManager.addView(bubbleView, params)
    }

    private fun updateBubbleState(status: String) {
        val statusText = bubbleView.findViewById<TextView>(R.id.tvBubbleStatus)
        statusText.text = status
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::bubbleView.isInitialized) {
            windowManager.removeView(bubbleView)
        }
    }
}
