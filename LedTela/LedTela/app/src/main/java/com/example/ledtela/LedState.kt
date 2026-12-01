package com.example.ledtela

import android.os.Handler
import android.os.Looper

object LedState {
    var colors: List<Int> = emptyList()
        private set
    var onChange: (() -> Unit)? = null

    fun set(newColors: List<Int>) {
        colors = newColors
        Handler(Looper.getMainLooper()).post { onChange?.invoke() }
    }
}
