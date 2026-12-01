package com.example.ledtela

import android.animation.ObjectAnimator
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var prefs: SharedPreferences
    private var dot: View? = null
    private var menu: LinearLayout? = null
    private var pulse: ObjectAnimator? = null
    private var idx = 0
    private var testeAte = 0L
    private val toques = ArrayList<Long>()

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

    private fun brilho(v: Float) {
        val a = window.attributes
        a.screenBrightness = v
        window.attributes = a
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("led", Context.MODE_PRIVATE)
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

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val m = menu
        if (m != null && m.visibility == View.VISIBLE) fecharMenu() else super.onBackPressed()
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
        layout.addView(txt, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER).apply {
            setMargins(48, 0, 48, 200)
        })
        layout.addView(btn, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER).apply { topMargin = 200 })
        setContentView(layout)
        brilho(-1f)
    }

    @Suppress("DEPRECATION")
    private fun montarModoLed() {
        val layout = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        dot = View(this).apply { alpha = 0f }
        layout.addView(dot)
        aplicarDot()
        menu = montarMenu()
        layout.addView(menu, FrameLayout.LayoutParams(-1, -1))
        layout.setOnClickListener { registrarToque() }
        setContentView(layout)

        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
        brilho(0.01f)

        LedState.onChange = { mostrar() }
        handler.post(ciclo)
    }

    // Posição e tamanho do ponto, lidos das preferências salvas
    private fun aplicarDot() {
        val d = dot ?: return
        val dens = resources.displayMetrics.density
        val t = (prefs.getInt("tam", 10) * dens).toInt()
        val lp = FrameLayout.LayoutParams(t, t)
        if (prefs.getInt("pos", 0) == 0) {
            val m = (14 * dens).toInt()
            lp.gravity = Gravity.TOP or Gravity.END
            lp.topMargin = m
            lp.rightMargin = m
        } else {
            // ao lado da câmera frontal (centro do topo, deslocado para a direita)
            lp.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            lp.topMargin = (10 * dens).toInt()
            lp.leftMargin = (prefs.getInt("dx", 20) * 2 * dens).toInt()
        }
        d.layoutParams = lp
    }

    private fun montarMenu(): LinearLayout {
        val dens = resources.displayMetrics.density
        val m = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#E6000000"))
            visibility = View.GONE
            isClickable = true
        }
        fun btn(t: String, f: () -> Unit) {
            m.addView(Button(this).apply {
                text = t
                setOnClickListener { f() }
            }, LinearLayout.LayoutParams((260 * dens).toInt(), -2))
        }
        btn("Testar LED (10 s)") {
            testeAte = System.currentTimeMillis() + 10000
            fecharMenu()
            mostrar()
            handler.postDelayed({ mostrar() }, 10100)
        }
        btn("Tamanho +") { prefs.edit().putInt("tam", minOf(prefs.getInt("tam", 10) + 2, 40)).apply(); aplicarDot() }
        btn("Tamanho -") { prefs.edit().putInt("tam", maxOf(prefs.getInt("tam", 10) - 2, 4)).apply(); aplicarDot() }
        btn("Trocar posição (canto / câmera)") {
            prefs.edit().putInt("pos", if (prefs.getInt("pos", 0) == 0) 1 else 0).apply()
            aplicarDot()
        }
        btn("Mover ponto ◀ (modo câmera)") { prefs.edit().putInt("dx", prefs.getInt("dx", 20) - 2).apply(); aplicarDot() }
        btn("Mover ponto ▶ (modo câmera)") { prefs.edit().putInt("dx", prefs.getInt("dx", 20) + 2).apply(); aplicarDot() }
        btn("Fechar menu") { fecharMenu() }
        btn("Sair do app") { finish() }
        return m
    }

    private fun abrirMenu() {
        menu?.visibility = View.VISIBLE
        brilho(0.4f)
    }

    private fun fecharMenu() {
        menu?.visibility = View.GONE
        brilho(0.01f)
    }

    // 3 toques rápidos na tela abrem o menu
    private fun registrarToque() {
        val agora = System.currentTimeMillis()
        toques.add(agora)
        toques.removeAll { agora - it > 900 }
        if (toques.size >= 3) {
            toques.clear()
            abrirMenu()
        }
    }

    private fun mostrar() {
        val d = dot ?: return
        val cores = if (System.currentTimeMillis() < testeAte)
            listOf(Color.rgb(37, 211, 102), Color.rgb(42, 171, 238), Color.rgb(234, 67, 53))
        else LedState.colors
        pulse?.cancel()
        if (cores.isEmpty()) {
            d.alpha = 0f
            return
        }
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
