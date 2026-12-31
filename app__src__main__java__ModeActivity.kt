package com.jarvis.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast
import java.util.Locale

/** Meslek ve kişi modları. Bütün kayıtlar yalnızca telefonda tutulur. */
class ModeActivity : Activity() {
    private var tts: TextToSpeech? = null
    private val names = arrayOf("👴 Büyük yazı", "👁 Görme desteği", "🏪 Esnaf", "🔧 Saha ustası", "🎓 Öğrenci", "🧾 Ofis", "🏠 Aile")
    private val prefs by lazy { getSharedPreferences("modes", Context.MODE_PRIVATE) }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        tts = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) tts?.language = Locale("tr", "TR") }
        draw()
    }

    override fun onDestroy() { tts?.shutdown(); super.onDestroy() }

    private fun say(s: String) { tts?.speak(s.take(3500), TextToSpeech.QUEUE_FLUSH, null, "m") }

    private fun go(i: Intent) {
        try { startActivity(i) } catch (e: Exception) { Toast.makeText(this, "Bunu açacak uygulama yok.", Toast.LENGTH_LONG).show() }
    }

    private fun draw() {
        val mode = prefs.getInt("mode", -1)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(32, 32, 32, 32)
        root.fitsSystemWindows = true
        fun button(label: String, tap: () -> Unit) {
            val x = Button(this)
            x.text = label
            x.isAllCaps = false
            x.textSize = if (mode <= 1) 26f else 18f
            x.minHeight = if (mode <= 1) 220 else 130
            x.setOnClickListener { tap() }
            root.addView(x)
        }
        fun photo(label: String, q: String, speak: Boolean = false) = button(label) {
            go(Intent(this, DocActivity::class.java).putExtra("q", q).putExtra("speak", speak))
        }
        if (mode < 0) names.forEachIndexed { i, n -> button(n) { prefs.edit().putInt("mode", i).apply(); draw() } }
        else {
            title = names[mode]
            when (mode) {
                0 -> {
                    button("📞 Yakınımı ara") { favourite() }
                    button("💊 İlaç alarmı kur") { go(Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_MESSAGE, "İlaç saati")) }
                    photo("🔊 Yazıyı oku", "Fotoğraftaki yazıyı aynen oku.", true)
                }
                1 -> {
                    photo("📄 Yazıyı sesli oku", "Fotoğraftaki yazıyı aynen oku.", true)
                    photo("🏷 Etiketi söyle", "Etiketteki ürün adını, son kullanma tarihini ve uyarıları söyle. Okunmuyorsa okunmuyor de.", true)
                    photo("👀 Ne görüyorum?", "Fotoğrafta ne olduğunu kısaca anlat.", true)
                }
                2 -> {
                    button("📒 Veresiye (ad tutar)") { list("veresiye", "Ali 250  (ödeme: Ali -100)", true) }
                    button("📦 Stok") { list("stok", "Un 5 çuval", false) }
                    button("💬 Ödeme hatırlatma SMS'i") {
                        go(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).putExtra("sms_body", "Merhaba, hesabınızda ödenmemiş bakiye görünüyor. Uygun olduğunuzda uğrayabilir misiniz?"))
                    }
                }
                3 -> {
                    button("📋 İş listesi") { list("is", "Ahmet Bey, kombi, Cuma", false) }
                    photo("📷 Fotoğraftan iş notu", "Fotoğraftaki arızayı ya da işi kısa bir iş notu olarak yaz.")
                    button("✍️ Teklif metni") { go(Intent(this, SmsActivity::class.java)) }
                    button("🗺 Adresler") { list("adres", "Mahalle, sokak, ilçe", false, map = true) }
                }
                4 -> {
                    button("🗓 Ders programı") { list("program", "Pazartesi 09:00 Matematik", false) }
                    button("⏳ Sınavlar") { list("sinav", "Fizik 15.01", false) }
                    button("🃏 Bilgi kartları (soru = cevap)") { list("kart", "Başkent = Ankara", false, card = true) }
                    button("⏱ 25 dk odak sayacı") { go(Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, 1500).putExtra(AlarmClock.EXTRA_MESSAGE, "Odak")) }
                }
                5 -> {
                    button("💰 Giderler (açıklama tutar)") { list("gider", "Yemek 180", true) }
                    photo("🧾 Fişi oku", "Fişten tarih, satıcı ve toplam tutarı yaz.")
                }
                6 -> {
                    button("🛒 Alışveriş listesi") { list("alisveris", "Ekmek", false) }
                    button("✅ Görev paylaşımı") { list("gorev", "Çöp: Ayşe", false) }
                    button("📅 Aile etkinliği ekle") { go(Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)) }
                }
            }
            button("🔁 Mod değiştir") { prefs.edit().remove("mode").apply(); title = "Mod seç"; draw() }
        }
        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun favourite() {
        val saved = prefs.getString("fav", "") ?: ""
        val input = EditText(this)
        input.inputType = android.text.InputType.TYPE_CLASS_PHONE
        input.setText(saved)
        AlertDialog.Builder(this).setTitle("Yakının numarası").setView(input)
            .setPositiveButton("Ara") { _, _ ->
                val n = input.text.toString().trim()
                prefs.edit().putString("fav", n).apply()
                go(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(n))))
            }.show()
    }

    /** "1.250", "99,5" ve "-100" gibi son sayıyı okur. */
    private fun amount(line: String): Double {
        val m = Regex("-?\\d[\\d.,]*").findAll(line).lastOrNull()?.value ?: return 0.0
        return m.replace(Regex("\\.(?=\\d{3})"), "").replace(',', '.').trimEnd('.').toDoubleOrNull() ?: 0.0
    }

    private fun list(key: String, hint: String, total: Boolean, card: Boolean = false, map: Boolean = false) {
        val items = (prefs.getString(key, "") ?: "").split("\n").filter { it.isNotBlank() }.toMutableList()
        fun save() = prefs.edit().putString(key, items.joinToString("\n")).apply()
        val input = EditText(this)
        input.hint = hint
        val shown = items.map { if (card) it.substringBefore("=").trim() else it }.toTypedArray()
        val sum = if (total) "Toplam: %.2f TL".format(items.sumOf { amount(it) }) else "Liste"
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.addView(input)
        var dialog: AlertDialog? = null
        shown.forEachIndexed { i, text ->
            val t = android.widget.TextView(this)
            t.text = text
            t.textSize = 18f
            t.setPadding(16, 24, 16, 24)
            t.setOnClickListener {
                val d = AlertDialog.Builder(this).setMessage(if (card) items[i].substringAfter("=", "Cevap yok").trim() else items[i])
                    .setPositiveButton("Sil") { _, _ -> items.removeAt(i); save(); dialog?.dismiss(); list(key, hint, total, card, map) }
                    .setNegativeButton("Kapat", null)
                if (map) d.setNeutralButton("Haritada aç") { _, _ -> go(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(items[i])))) }
                else d.setNeutralButton("Sesli oku") { _, _ -> say(items[i]) }
                d.show()
            }
            box.addView(t)
        }
        val scroll = ScrollView(this)
        scroll.addView(box)
        dialog = AlertDialog.Builder(this).setTitle(sum).setView(scroll)
            .setPositiveButton("Ekle") { _, _ ->
                val v = input.text.toString().trim()
                if (v.isNotEmpty()) { items.add(v); save() }
                list(key, hint, total, card, map)
            }
            .setNeutralButton("Paylaş") { _, _ ->
                go(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, items.joinToString("\n")), "Paylaş"))
            }
            .setNegativeButton("Kapat", null).show()
    }
}
