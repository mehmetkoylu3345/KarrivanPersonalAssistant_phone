package com.jarvis.app

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

class PrivacyActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val pad = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(pad, pad, pad, pad)
        root.fitsSystemWindows = true
        fun toggle(label: String, value: Boolean, key: String) {
            val s = Switch(this)
            s.text = label
            s.isChecked = value
            s.setPadding(0, pad, 0, pad)
            s.setOnCheckedChangeListener { _, on -> Privacy.set(this, key, on) }
            root.addView(s)
        }
        toggle("Gizlilik modu (yapay zekâ servisine hiçbir şey gitmez)", Privacy.isOn(this), "on")
        toggle("Hassas bilgileri maskele (e-posta, IBAN, kart, telefon, kimlik no)", Privacy.maskOn(this), "mask")
        val info = TextView(this)
        info.text = "Sesli tanıma telefonun kendi servisini kullanabilir; bu düğmeler onu kapsamaz. Resimler maskelenemez."
        root.addView(info)
        val log = TextView(this)
        log.setTextIsSelectable(true)
        fun refresh() {
            log.text = "Gönderim günlüğü (içerik kaydedilmez):\n" +
                Privacy.log(this).asReversed().joinToString("\n").ifEmpty { "Henüz kayıt yok." }
        }
        val clear = Button(this)
        clear.text = "Günlüğü temizle"
        clear.isAllCaps = false
        clear.setOnClickListener { Privacy.clear(this); refresh() }
        root.addView(clear)
        root.addView(log)
        refresh()
        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }
}
