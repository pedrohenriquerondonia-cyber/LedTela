package com.example.ledtela

import android.animation.ObjectAnimator
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView

class MainActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private var dot: View? = null
    private var pulse: ObjectAnimator? = null
    private var idx = 0

    private val ciclo = object : Runnable {
        override fun run() {
            mostrar()
            handler.postDelayed(this, 2500)
        }
    }

    private fun temPermissao(): Boolean {
        val s = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
        return s?.contains(packageName) == true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    override fun onResume() {
        super.onResume()
        if (temPermissao()) montarModoLed() else montarPedidoPermissao()
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ciclo)
        pulse?.cancel()
        LedState.onChange = null
    }

    private fun montarPedidoPermissao() {
        val layout = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        val txt = TextView(this).apply {
            text = "Para funcionar, o app precisa de acesso às notificações."
            setTextColor(Color.WHITE)
            textSize = 18f
            gravity = Gravity.CENTER
        }
        val btn = Button(this).apply {
            text = "Conceder acesso"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
        }
        layout.addView(txt, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER).apply { setMargins(48, 0, 48, 200) })
        layout.addView(btn, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER).apply { topMargin = 200 })
        setContentView(layout)
        window.attributes = window.attributes.apply { screenBrightness = -1f }
    }

    @Suppress("DEPRECATION")
    private fun montarModoLed() {
        val layout = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        val tamanho = (10 * resources.displayMetrics.density).toInt()
        val margem = (14 * resources.displayMetrics.density).toInt()
        dot = View(this).apply { alpha = 0f }
        layout.addView(dot, FrameLayout.LayoutParams(tamanho, tamanho, Gravity.TOP or Gravity.END).apply {
            topMargin = margem; rightMargin = margem
        })
        setContentView(layout)

        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
        window.attributes = window.attributes.apply { screenBrightness = 0.01f }

        LedState.onChange = { mostrar() }
        handler.post(ciclo)
    }

    private fun mostrar() {
        val d = dot ?: return
        val cores = LedState.colors
        pulse?.cancel()
        if (cores.isEmpty()) { d.alpha = 0f; return }
        idx = (idx + 1) % cores.size
        d.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(cores[idx % cores.size])
        }
        pulse = ObjectAnimator.ofFloat(d, "alpha", 0.15f, 1f).apply {
            duration = 900
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.REVERSE
            start()
        }
    }
}
