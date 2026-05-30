package com.example.autoclicker

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.time.LocalTime

class MainActivity : Activity() {

    private lateinit var startTimeInput: EditText
    private lateinit var durationInput: EditText
    private lateinit var cpsInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences(ClickerConfig.PREFS, MODE_PRIVATE)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(48, 48, 48, 48)
        }

        val title = TextView(this).apply {
            text = "定时连点器"
            textSize = 25f
            gravity = Gravity.CENTER
        }

        val tip = TextView(this).apply {
            text = "请只在游戏规则允许、个人测试或单机场景中使用。\n\n设置完成后保存参数，进入目标应用，把红色“点”拖到点击位置，再用悬浮面板选择“定时”或“立即”。"
            textSize = 15f
            setPadding(0, 24, 0, 24)
        }

        startTimeInput = EditText(this).apply {
            hint = "开始时间，例如 20:30:00"
            setText(prefs.getString(ClickerConfig.START_TIME, ClickerConfig.DEFAULT_START_TIME))
            inputType = InputType.TYPE_CLASS_DATETIME
        }

        durationInput = EditText(this).apply {
            hint = "持续时间，单位：秒，例如 60"
            setText(prefs.getInt(ClickerConfig.DURATION_SEC, ClickerConfig.DEFAULT_DURATION_SEC).toString())
            inputType = InputType.TYPE_CLASS_NUMBER
        }

        cpsInput = EditText(this).apply {
            hint = "每秒点击次数，例如 5"
            setText(prefs.getFloat(ClickerConfig.CLICKS_PER_SEC, ClickerConfig.DEFAULT_CPS).toString())
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }

        val nowPlusBtn = Button(this).apply {
            text = "开始时间设为当前 + 10 秒"
            setOnClickListener {
                val value = LocalTime.now().plusSeconds(10).format(ClickerConfig.TIME_FORMATTER)
                startTimeInput.setText(value)
            }
        }

        val saveBtn = Button(this).apply {
            text = "保存连点参数"
            setOnClickListener {
                if (saveConfig()) {
                    Toast.makeText(this@MainActivity, "已保存参数", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val overlayBtn = Button(this).apply {
            text = "授权悬浮窗权限"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                } else {
                    Toast.makeText(this@MainActivity, "悬浮窗权限已开启", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val accessBtn = Button(this).apply {
            text = "打开无障碍设置"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        root.addView(title)
        root.addView(tip)
        root.addView(label("开始时间（24小时制，格式 HH:mm:ss）"))
        root.addView(startTimeInput, fullWidth())
        root.addView(label("持续时间（秒）"))
        root.addView(durationInput, fullWidth())
        root.addView(label("每秒点击次数"))
        root.addView(cpsInput, fullWidth())
        root.addView(nowPlusBtn, fullWidth())
        root.addView(saveBtn, fullWidth())
        root.addView(overlayBtn, fullWidth())
        root.addView(accessBtn, fullWidth())

        val scrollView = ScrollView(this).apply {
            addView(root)
        }

        setContentView(scrollView)
    }

    private fun label(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 14f
            setPadding(0, 18, 0, 0)
        }
    }

    private fun fullWidth(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = 8
        }
    }

    private fun saveConfig(): Boolean {
        val timeText = ClickerConfig.normalizeTime(startTimeInput.text.toString())
        if (timeText == null) {
            toast("开始时间格式错误，请使用 HH:mm:ss，例如 20:30:00")
            return false
        }

        val duration = durationInput.text.toString().trim().toIntOrNull()
        if (duration == null || duration !in ClickerConfig.MIN_DURATION_SEC..ClickerConfig.MAX_DURATION_SEC) {
            toast("持续时间需要在 ${ClickerConfig.MIN_DURATION_SEC} 到 ${ClickerConfig.MAX_DURATION_SEC} 秒之间")
            return false
        }

        val cps = cpsInput.text.toString().trim().toFloatOrNull()
        if (cps == null || cps < ClickerConfig.MIN_CPS || cps > ClickerConfig.MAX_CPS) {
            toast("每秒点击次数需要在 ${ClickerConfig.MIN_CPS} 到 ${ClickerConfig.MAX_CPS} 之间")
            return false
        }

        getSharedPreferences(ClickerConfig.PREFS, MODE_PRIVATE)
            .edit()
            .putString(ClickerConfig.START_TIME, timeText)
            .putInt(ClickerConfig.DURATION_SEC, duration)
            .putFloat(ClickerConfig.CLICKS_PER_SEC, cps)
            .apply()

        return true
    }

    private fun toast(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show()
    }
}
