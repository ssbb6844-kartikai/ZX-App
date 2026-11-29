package com.zx.floatingruler

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import kotlin.math.cos
import kotlin.math.sin

class FloatingRulerService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var controlPanel: LinearLayout
    private lateinit var overlayCanvas: AngleRulerView
    private lateinit var canvasParams: WindowManager.LayoutParams
    private lateinit var panelParams: WindowManager.LayoutParams

    private var isMoveMode = false
    private var isMinimized = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

        overlayCanvas = AngleRulerView(this)
        canvasParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        )
        windowManager.addView(overlayCanvas, canvasParams)

        controlPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#DD0F172A"))
            setPadding(16, 12, 16, 16)
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val brandLabel = TextView(this).apply {
            text = " ZX "
            setTextColor(Color.parseColor("#22D3EE"))
            textSize = 14f
        }

        val angleSlider = SeekBar(this).apply {
            max = 360
            progress = 45
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    overlayCanvas.setAngle(progress.toFloat())
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        val btnMoveOrigin = Button(this).apply {
            text = "Lock"
            textSize = 10f
            setOnClickListener {
                isMoveMode = !isMoveMode
                if (isMoveMode) {
                    canvasParams.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    text = "Move"
                } else {
                    canvasParams.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                    text = "Lock"
                }
                windowManager.updateViewLayout(overlayCanvas, canvasParams)
            }
        }

        val btnColor = Button(this).apply {
            text = "Color"
            textSize = 10f
            setOnClickListener { overlayCanvas.nextColor() }
        }

        val btnMin = Button(this).apply {
            text = "—"
            textSize = 10f
            setOnClickListener {
                isMinimized = !isMinimized
                angleSlider.visibility = if (isMinimized) View.GONE else View.VISIBLE
                btnMoveOrigin.visibility = if (isMinimized) View.GONE else View.VISIBLE
                btnColor.visibility = if (isMinimized) View.GONE else View.VISIBLE
                text = if (isMinimized) "+" else "—"
            }
        }

        val btnClose = Button(this).apply {
            text = "X"
            textSize = 10f
            setTextColor(Color.RED)
            setOnClickListener { stopSelf() }
        }

        headerRow.addView(brandLabel)
        headerRow.addView(btnMoveOrigin)
        headerRow.addView(btnColor)
        headerRow.addView(btnMin)
        headerRow.addView(btnClose)

        controlPanel.addView(headerRow)
        controlPanel.addView(angleSlider)

        panelParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 120
        }

        controlPanel.setOnTouchListener(object : View.OnTouchListener {
            private var initX = 0
            private var initY = 0
            private var touchX = 0f
            private var touchY = 0f

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initX = panelParams.x
                        initY = panelParams.y
                        touchX = event.rawX
                        touchY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        panelParams.x = initX + (event.rawX - touchX).toInt()
                        panelParams.y = initY + (event.rawY - touchY).toInt()
                        windowManager.updateViewLayout(controlPanel, panelParams)
                        return true
                    }
                }
                return false
            }
        })

        windowManager.addView(controlPanel, panelParams)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::overlayCanvas.isInitialized) windowManager.removeView(overlayCanvas)
        if (::controlPanel.isInitialized) windowManager.removeView(controlPanel)
    }

    inner class AngleRulerView(context: Context) : View(context) {
        private var originX = 540f
        private var originY = 1100f
        private var angleDeg = 45f
        private val colors = listOf(Color.CYAN, Color.GREEN, Color.YELLOW, Color.MAGENTA)
        private var colorIdx = 0

        private val mainPaint = Paint().apply {
            color = colors[colorIdx]
            strokeWidth = 5f
            style = Paint.Style.STROKE
            isAntiAlias = true
        }

        private val dashPaint = Paint().apply {
            color = colors[colorIdx]
            strokeWidth = 4f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(20f, 15f), 0f)
            isAntiAlias = true
        }

        fun setAngle(deg: Float) {
            angleDeg = deg
            invalidate()
        }

        fun nextColor() {
            colorIdx = (colorIdx + 1) % colors.size
            mainPaint.color = colors[colorIdx]
            dashPaint.color = colors[colorIdx]
            invalidate()
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
                originX = event.x
                originY = event.y
                invalidate()
                return true
            }
            return super.onTouchEvent(event)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val rad = Math.toRadians(angleDeg.toDouble())
            val length = 1500f
            val endX = originX + (length * cos(rad)).toFloat()
            val endY = originY - (length * sin(rad)).toFloat()

            canvas.drawCircle(originX, originY, 28f, mainPaint)
            canvas.drawLine(originX, originY, endX, endY, mainPaint)

            val oppX = originX - (600f * cos(rad)).toFloat()
            val oppY = originY + (600f * sin(rad)).toFloat()
            canvas.drawLine(originX, originY, oppX, oppY, dashPaint)
        }
    }
}
