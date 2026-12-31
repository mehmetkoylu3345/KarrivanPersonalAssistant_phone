package com.jarvis.app

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.view.View
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import android.widget.Toast
import java.util.Locale

/** Easter egg: ekrana dokunana kadar akan PATRON yazıları (en fazla 1 dakika). */
class PatronActivity : Activity() {
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val view = Rain(this)
        view.setOnClickListener {
            Toast.makeText(this, "Patron konuştu, ben sustum.", Toast.LENGTH_SHORT).show()
            finish()
        }
        setContentView(view)
        tts = TextToSpeech(this) {
            if (it == TextToSpeech.SUCCESS) {
                tts?.language = Locale("tr", "TR")
                tts?.speak("Patrooon!", TextToSpeech.QUEUE_FLUSH, null, "p")
            }
        }
        handler.postDelayed({ finish() }, 60000)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        tts?.shutdown()
        super.onDestroy()
    }

    private class Rain(c: Context) : View(c) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val colors = intArrayOf(Color.YELLOW, Color.CYAN, Color.MAGENTA, Color.GREEN, Color.WHITE)
        private val words = arrayOf("PATRON 👑", "🎉 PATRON", "PATRON", "👑 PATRON 👑")
        private var shift = 0f
        private val anim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 12000
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { shift = it.animatedValue as Float; invalidate() }
        }

        override fun onAttachedToWindow() { super.onAttachedToWindow(); anim.start() }
        override fun onDetachedFromWindow() { anim.cancel(); super.onDetachedFromWindow() }

        override fun onDraw(canvas: Canvas) {
            canvas.drawColor(Color.BLACK)
            val step = height / 9f
            paint.textSize = width / 9f
            paint.isFakeBoldText = true
            for (i in 0 until 20) {
                // 20 satır yukarı akar; sayılar 20'nin katı olduğu için döngü atlamasız
                val row = (i - shift * 20 + 20) % 20
                paint.color = colors[i % colors.size]
                canvas.drawText(words[i % words.size], (i * 7 % 5) * width / 12f, row * step, paint)
            }
        }
    }
}
