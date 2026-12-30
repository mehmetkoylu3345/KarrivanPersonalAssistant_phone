package com.jarvis.app

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Okul modunun günlük 6 haneli kodu (PC'deki okul.py ile aynı hesap). İnternet gerekmez. */
class OkulActivity : Activity() {

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val pad = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(pad, pad, pad, pad)
        root.fitsSystemWindows = true
        val code = TextView(this)
        code.textSize = 44f
        val input = EditText(this)
        input.hint = "Bilgisayarın gösterdiği anahtar"
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        val save = Button(this)
        save.text = "Anahtarı kaydet"
        save.isAllCaps = false

        fun refresh() {
            val key = PinVault.loadText(this, "okul_key") ?: ""
            code.text = if (key.isEmpty()) "Anahtar yok" else try {
                val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                "Bugünün kodu:\n" + Code.daily(key, day)
            } catch (e: Exception) { "Anahtar hatalı" }
        }
        save.setOnClickListener {
            val k = input.text.toString().uppercase(Locale.US).filter { it in 'A'..'Z' || it in '2'..'7' }
            if (k.length != 16) code.text = "Anahtar 16 karakter olmalı."
            else {
                PinVault.saveText(this, "okul_key", k)
                input.setText("")
                refresh()
            }
        }
        root.addView(code)
        root.addView(input)
        root.addView(save)
        setContentView(root)
        refresh()
    }
}
