package com.jarvis.app

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Typeface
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
        val line = listOf(
            "Babacan patron: Evladım, yoruldun mu? Bir çay iç.",
            "Ciddi patron: Toplantı beş dakikaya. Geç kalma.",
            "Havalı patron: Ben kod yazmam, efsane yazarım.",
            "Esprili patron: Zam mı? O komutu henüz öğrenmedim.",
        ).random()
        val view = Rain(this, line.substringAfter(": "), line.substringBefore(":"))
        view.setOnClickListener {
            Toast.makeText(this, "Patron konuştu, ben sustum.", Toast.LENGTH_SHORT).show()
            finish()
        }
        setContentView(view)
        tts = TextToSpeech(this) {
            if (it == TextToSpeech.SUCCESS) {
                tts?.language = Locale("tr", "TR")
                tts?.speak("Patrooon! " + line.substringAfter(": "), TextToSpeech.QUEUE_FLUSH, null, "p")
            }
        }
        handler.postDelayed({ finish() }, 60000)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        tts?.shutdown()
        super.onDestroy()
    }

    private class Rain(c: Context, private val words: String, private val mood: String) : View(c) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        private var shift = 0f
        private val anim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 14000
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { shift = it.animatedValue as Float; invalidate() }
        }

        override fun onAttachedToWindow() { super.onAttachedToWindow(); anim.start() }
        override fun onDetachedFromWindow() { anim.cancel(); super.onDetachedFromWindow() }

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            paint.shader = LinearGradient(0f, 0f, 0f, h, Color.parseColor("#14110A"), Color.BLACK, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.shader = null
            // arkada yavaşça yükselen altın parçacıklar
            paint.color = Color.parseColor("#D4AF37")
            for (i in 0 until 40) {
                val y = h - ((shift + i * 0.137f) % 1f) * h
                paint.alpha = 40 + i * 37 % 120
                canvas.drawCircle((i * 61 % 100) / 100f * w, y, 3f + i % 5, paint)
            }
            paint.alpha = 255
            paint.textSize = w / 6f
            canvas.drawText("👑", w / 2, h * 0.36f, paint)
            paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            paint.letterSpacing = 0.12f
            paint.textSize = w / 7f
            paint.shader = LinearGradient(0f, h * 0.42f, 0f, h * 0.5f, Color.parseColor("#FFF1B8"), Color.parseColor("#B8860B"), Shader.TileMode.CLAMP)
            canvas.drawText("PATRON", w / 2, h * 0.49f, paint)
            paint.shader = null
            paint.color = Color.parseColor("#D4AF37")
            canvas.drawRect(w * 0.3f, h * 0.52f, w * 0.7f, h * 0.52f + 3, paint)
            paint.typeface = Typeface.DEFAULT
            paint.letterSpacing = 0.3f
            paint.textSize = w / 26f
            canvas.drawText("KARRIVAN’IN GELİŞTİRİCİSİ", w / 2, h * 0.57f, paint)
            paint.letterSpacing = 0f
            paint.color = Color.WHITE
            paint.textSize = minOf(w / 24f, w / 24f * (w * 0.9f) / maxOf(paint.apply { textSize = w / 24f }.measureText(words), 1f))
            canvas.drawText(words, w / 2, h * 0.68f, paint)
            paint.color = Color.parseColor("#D4AF37")
            paint.textSize = w / 30f
            canvas.drawText("— $mood", w / 2, h * 0.73f, paint)
            paint.color = Color.GRAY
            canvas.drawText("Kapatmak için dokun", w / 2, h * 0.92f, paint)
        }
    }
}
