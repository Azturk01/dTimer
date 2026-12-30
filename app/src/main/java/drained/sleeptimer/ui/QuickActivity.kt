package drained.sleeptimer.ui

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import drained.sleeptimer.R
import drained.sleeptimer.core.Loc
import drained.sleeptimer.core.S
import drained.sleeptimer.core.Status
import drained.sleeptimer.core.TimeText
import drained.sleeptimer.data.Store
import drained.sleeptimer.timer.TimerController

/** Small square control panel for tiles and the notification; works without the main screen. */
class QuickActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private val pixel by lazy { resources.getFont(R.font.minecraftia) }
    private fun fontFace(): Typeface = if (Loc.systemFont) Typeface.DEFAULT else pixel
    private lateinit var time: TextView
    private val changed: () -> Unit = { build() }
    private val tick = object : Runnable {
        override fun run() {
            time.text = TimeText.format(TimerController.remaining())
            handler.postDelayed(this, 250)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        TimerController.init(this)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    override fun onStart() {
        super.onStart()
        TimerController.observe(changed)
        build()
        handler.post(tick)
        // A visible activity (re)starts the service with while-in-use capability.
        TimerController.sync()
    }

    override fun onStop() {
        TimerController.remove(changed)
        handler.removeCallbacks(tick)
        super.onStop()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun box() = GradientDrawable().apply {
        setColor(Color.BLACK)
        setStroke(dp(1), Color.rgb(0x30, 0x30, 0x30))
    }

    private fun LinearLayout.button(label: String, weight: Float = 0f, onClick: () -> Unit) {
        addView(
            Button(context).apply {
                text = label
                isAllCaps = false
                typeface = fontFace()
                setTextColor(Color.WHITE)
                background = box()
                stateListAnimator = null
                setOnClickListener { onClick() }
            },
            LinearLayout.LayoutParams(
                if (weight > 0) 0 else ViewGroup.LayoutParams.MATCH_PARENT, dp(52), weight,
            ),
        )
    }

    private fun row(parent: LinearLayout) = LinearLayout(this).also { parent.addView(it) }

    private fun build() {
        val c = TimerController
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = box()
        }
        time = TextView(this).apply {
            textSize = 44f
            typeface = fontFace()
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            text = TimeText.format(c.remaining())
        }
        root.addView(time)
        val input = EditText(this).apply {
            hint = S.TIME_HINT.text
            typeface = fontFace()
            setTextColor(Color.WHITE)
            setHintTextColor(Color.rgb(0xA0, 0xA0, 0xA0))
            inputType = InputType.TYPE_CLASS_DATETIME or InputType.TYPE_DATETIME_VARIATION_TIME
            background = box()
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        root.addView(input)
        root.button(if (c.state.active) S.SET_TIME_BTN.text else S.START.text) {
            val v = TimeText.parse(input.text.toString())
            if (v != null) {
                when {
                    c.state.active && v.sign != 0 -> c.adjust(v.sign * v.ms) // "+10" adds, "-5" subtracts
                    c.state.active -> c.setDuration(v.ms)
                    else -> c.start(v.ms) // a sign is meaningless when idle, so it is ignored
                }
            }
        }
        if (c.state.active) {
            row(root).apply {
                button("${S.MINUS5.text}", 1f) { c.adjust(-300_000) }
                button("${S.PLUS5.text}", 1f) { c.adjust(300_000) }
            }
            row(root).apply {
                if (c.state.status == Status.PAUSED) button(S.RESUME.text, 1f) { c.resume() }
                else button(S.PAUSE.text, 1f) { c.pause() }
                button(S.CANCEL_BTN.text, 1f) { c.cancel(); finish() }
            }
        } else {
            Store(this).templates.forEach { t ->
                root.button("${t.name}  ${TimeText.format(t.seconds * 1000)}") {
                    c.start(t.seconds * 1000)
                    finish()
                }
            }
        }
        root.button(S.CLOSE.text) { finish() }
        setContentView(ScrollView(this).apply { addView(root) })
    }
}
