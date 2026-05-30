package com.example.autoclicker

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.roundToLong

class ClickService : AccessibilityService() {

    private lateinit var wm: WindowManager
    private var panel: LinearLayout? = null
    private var target: TextView? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var targetParams: WindowManager.LayoutParams? = null

    private val handler = Handler(Looper.getMainLooper())

    private var running = false
    private var scheduled = false
    private var intervalMs = 200L
    private var stopAtMillis = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "请先在主界面授权悬浮窗权限", Toast.LENGTH_LONG).show()
            return
        }

        showTarget()
        showPanel()
    }

    private fun showTarget() {
        val dot = TextView(this).apply {
            text = "点"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#E53935"))
        }

        val params = WindowManager.LayoutParams(
            72,
            72,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.START or Gravity.TOP
            x = 400
            y = 800
        }

        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0

        dot.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = params.x
                    startY = params.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - downX).toInt()
                    params.y = startY + (event.rawY - downY).toInt()
                    wm.updateViewLayout(dot, params)
                    true
                }
                else -> true
            }
        }

        target = dot
        targetParams = params
        wm.addView(dot, params)
    }

    private fun showPanel() {
        val startBtn = Button(this).apply { text = "立即" }
        val scheduleBtn = Button(this).apply { text = "定时" }
        val stopBtn = Button(this).apply { text = "停止" }
        val closeBtn = Button(this).apply { text = "关闭" }

        startBtn.setOnClickListener {
            if (running) {
                stopAll()
                toast("已停止")
            } else {
                startTimedRun()
            }
        }

        scheduleBtn.setOnClickListener {
            if (scheduled) {
                cancelSchedule()
                scheduleBtn.text = "定时"
                toast("已取消定时任务")
            } else {
                if (scheduleTimedRun()) {
                    scheduleBtn.text = "取消定时"
                }
            }
        }

        stopBtn.setOnClickListener {
            stopAll()
            scheduleBtn.text = "定时"
            toast("已停止")
        }

        closeBtn.setOnClickListener {
            stopAll()
            removeFloatingViews()
        }

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.argb(220, 30, 30, 30))
            setPadding(8, 8, 8, 8)
            addView(startBtn)
            addView(scheduleBtn)
            addView(stopBtn)
            addView(closeBtn)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.START or Gravity.TOP
            x = 80
            y = 180
        }

        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0

        box.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = params.x
                    startY = params.y
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - downX).toInt()
                    params.y = startY + (event.rawY - downY).toInt()
                    wm.updateViewLayout(box, params)
                    true
                }
                else -> false
            }
        }

        panel = box
        panelParams = params
        wm.addView(box, params)
    }

    private fun scheduleTimedRun(): Boolean {
        if (running) {
            stopAll()
        }

        val config = readConfig() ?: return false

        var targetTime = LocalDateTime.of(LocalDate.now(), config.startTime)
        val now = LocalDateTime.now()

        if (!targetTime.isAfter(now)) {
            targetTime = targetTime.plusDays(1)
        }

        val delayMs = Duration.between(now, targetTime).toMillis()
        scheduled = true

        handler.postDelayed({
            scheduled = false
            startTimedRun()
        }, delayMs)

        toast("已定时：${config.startTime.format(ClickerConfig.TIME_FORMATTER)} 开始，持续 ${config.durationSec} 秒，${config.cps} 次/秒")
        return true
    }

    private fun startTimedRun() {
        val config = readConfig() ?: return

        cancelSchedule()
        intervalMs = (1000.0 / config.cps).roundToLong().coerceAtLeast(30L)
        stopAtMillis = SystemClock.uptimeMillis() + config.durationSec * 1000L
        running = true
        setTargetTouchable(false)

        toast("开始连点：持续 ${config.durationSec} 秒，${config.cps} 次/秒")
        clickOnce()
    }

    private fun clickOnce() {
        if (!running) return

        if (SystemClock.uptimeMillis() >= stopAtMillis) {
            stopAll()
            toast("已到达设定时长，自动停止")
            return
        }

        val dot = target ?: return
        val params = targetParams ?: return

        val x = params.x + dot.width / 2
        val y = params.y + dot.height / 2

        val path = Path().apply {
            moveTo(x.toFloat(), y.toFloat())
        }

        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 20))
            .build()

        dispatchGesture(
            gesture,
            object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    super.onCompleted(gestureDescription)
                    if (running) handler.postDelayed({ clickOnce() }, intervalMs)
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    super.onCancelled(gestureDescription)
                    if (running) handler.postDelayed({ clickOnce() }, intervalMs)
                }
            },
            null
        )
    }

    private fun readConfig(): RunConfig? {
        val prefs = getSharedPreferences(ClickerConfig.PREFS, MODE_PRIVATE)

        val timeText = prefs.getString(ClickerConfig.START_TIME, ClickerConfig.DEFAULT_START_TIME)
            ?: ClickerConfig.DEFAULT_START_TIME
        val startTime = ClickerConfig.parseTimeOrNull(timeText)
        if (startTime == null) {
            toast("开始时间配置无效，请回到主界面重新保存")
            return null
        }

        val durationSec = prefs.getInt(ClickerConfig.DURATION_SEC, ClickerConfig.DEFAULT_DURATION_SEC)
            .coerceIn(ClickerConfig.MIN_DURATION_SEC, ClickerConfig.MAX_DURATION_SEC)

        val cps = prefs.getFloat(ClickerConfig.CLICKS_PER_SEC, ClickerConfig.DEFAULT_CPS)
            .coerceIn(ClickerConfig.MIN_CPS, ClickerConfig.MAX_CPS)

        return RunConfig(startTime, durationSec, cps)
    }

    private fun cancelSchedule() {
        scheduled = false
        handler.removeCallbacksAndMessages(null)
    }

    private fun stopAll() {
        running = false
        scheduled = false
        handler.removeCallbacksAndMessages(null)
        setTargetTouchable(true)
    }

    private fun setTargetTouchable(touchable: Boolean) {
        val dot = target ?: return
        val params = targetParams ?: return

        params.flags = if (touchable) {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }

        runCatching {
            wm.updateViewLayout(dot, params)
        }
    }

    private fun removeFloatingViews() {
        panel?.let { runCatching { wm.removeView(it) } }
        target?.let { runCatching { wm.removeView(it) } }
        panel = null
        target = null
    }

    private fun toast(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() {
        stopAll()
    }

    override fun onDestroy() {
        stopAll()
        removeFloatingViews()
        super.onDestroy()
    }

    private data class RunConfig(
        val startTime: java.time.LocalTime,
        val durationSec: Int,
        val cps: Float
    )
}
