package com.jarvis.app

import android.app.Activity
import android.content.Context
import android.graphics.Typeface
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Easter egg: adını senin koyduğun çizgi arkadaş. */
class PetActivity : Activity() {
    private val style = mapOf(
        "aslan" to Pair("gururlu ve koruyucu bir lider; tok ve özgüvenli konuşursun, ara sıra 'Grrr' dersin", "Grrr! Kral geldi."),
        "tavşan" to Pair("heyecanlı ve meraklı; kısa, hızlı cümleler kurar, çok soru sorarsın", "Hop hop! Ne yapıyoruz, ne yapıyoruz?"),
        "köpek" to Pair("sadık ve coşkulu; her şeye sevinir, ara sıra 'Hav!' dersin", "Hav! Seni çok bekledim!"),
        "kedi" to Pair("nazlı ve hafif iğneleyici ama sevimli; ara sıra 'Miyav' dersin", "Miyav. Sonunda hatırladın beni."),
        "hamam böceği" to Pair("her şeye dayanan, pratik ve kendisiyle dalga geçen bir esprili", "Terlik yok değil mi? Güzel."),
        "goril" to Pair("sakin ve bilge; ağır ağır, kısa ve düşündürücü konuşursun", "Hmm. Hoş geldin. Otur, muz var."),
    )
    private val art = linkedMapOf(
        "aslan" to """
    ,w8888w,
   8888888888
  888 0  0 888
  888  ^^  888
  888 \__/ 888
   8888888888
    `"8888"'
     _|  |_""",
        "tavşan" to """
    (\_/)
    (\ /)
    ( . .)
    c(")(")0""",
        "köpek" to """
     / \__
    (    @\___
    /         O
   /   (_____/
  /_____/   U""",
        "kedi" to """
    /\_/\
   ( o.o )
    > ^ <
   /|   |\
  (_|   |_)0""",
        "hamam böceği" to """
   \      /
    \_00_/
   _/8888\_
  __|8888|__
   _|8888|_
  /  \88/  \ """,
        "goril" to """
     .-888-.
    /  0 0  \
   |  (o_o)  |
  /8\  ===  /8\
 /888'-----'888\
 (_)  |_|_|  (_)"""
    )
    private val prefs by lazy { getSharedPreferences("pet", Context.MODE_PRIVATE) }
    private lateinit var picture: TextView
    private lateinit var input: EditText
    private var busy = false
    private val history = ArrayList<JSONObject>()

    private val kind get() = prefs.getString("kind", null)?.takeIf { it in art } ?: art.keys.random().also {
        prefs.edit().putString("kind", it).apply()
    }
    private val petName get() = prefs.getString("name", "") ?: ""

    private lateinit var chat: LinearLayout
    private lateinit var header: TextView
    private lateinit var scroll: ScrollView

    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()

    private fun card(color: String, radius: Int = 18) = GradientDrawable().apply {
        setColor(Color.parseColor(color))
        cornerRadius = dp(radius).toFloat()
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Color.parseColor("#0F1117"))
        root.setPadding(dp(16), dp(12), dp(16), dp(12))
        root.fitsSystemWindows = true

        val top = LinearLayout(this)
        top.gravity = Gravity.CENTER_VERTICAL
        header = TextView(this)
        header.textSize = 22f
        header.setTextColor(Color.WHITE)
        header.setTypeface(null, Typeface.BOLD)
        top.addView(header, LinearLayout.LayoutParams(0, -2, 1f))
        fun pill(label: String, color: String, tap: () -> Unit) = TextView(this).also {
            it.text = label
            it.setTextColor(Color.WHITE)
            it.textSize = 15f
            it.background = card(color, 24)
            it.setPadding(dp(16), dp(10), dp(16), dp(10))
            it.setOnClickListener { tap() }
        }
        top.addView(pill("↻ Değiştir", "#2A2F3D") {
            if (!busy) {
                prefs.edit().putString("kind", art.keys.filter { it != kind }.random()).remove("name").apply()
                history.clear()
                draw()
            }
        })
        root.addView(top)

        picture = TextView(this)
        picture.typeface = Typeface.MONOSPACE
        picture.textSize = 16f
        picture.setTextColor(Color.parseColor("#8BE9C1"))
        val frame = LinearLayout(this)
        frame.gravity = Gravity.CENTER
        frame.background = card("#181C26")
        frame.setPadding(dp(12), dp(12), dp(12), dp(12))
        frame.addView(picture)
        root.addView(frame, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(12), 0, dp(8)) })

        chat = LinearLayout(this)
        chat.orientation = LinearLayout.VERTICAL
        scroll = ScrollView(this)
        scroll.addView(chat)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val bar = LinearLayout(this)
        bar.gravity = Gravity.CENTER_VERTICAL
        input = EditText(this)
        input.setTextColor(Color.WHITE)
        input.setHintTextColor(Color.GRAY)
        input.background = card("#181C26", 24)
        input.setPadding(dp(16), dp(12), dp(16), dp(12))
        bar.addView(input, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
        bar.addView(pill("➤", "#4F6BED") { send() })
        root.addView(bar)
        setContentView(root)
        draw()
    }

    private fun draw() {
        picture.text = art.getValue(kind).trim('\n')
        header.text = petName.ifEmpty { "Yeni arkadaş" }
        input.hint = if (petName.isEmpty()) "Bana bir ad ver" else "Mesaj yaz"
        chat.removeAllViews()
        say(if (petName.isEmpty()) "Ben bir $kind! Adım ne olsun?" else "Ben $petName. ${style.getValue(kind).second}")
    }

    private fun say(s: String) {
        val mine = s.startsWith("Sen: ")
        val t = TextView(this)
        t.text = if (mine) s.removePrefix("Sen: ") else s.removePrefix("$petName: ")
        t.textSize = 16f
        t.setTextColor(Color.WHITE)
        t.background = card(if (mine) "#4F6BED" else "#232836")
        t.setPadding(dp(14), dp(10), dp(14), dp(10))
        val lp = LinearLayout.LayoutParams(-2, -2)
        lp.gravity = if (mine) Gravity.END else Gravity.START
        lp.setMargins(if (mine) dp(48) else 0, dp(4), if (mine) 0 else dp(48), dp(4))
        chat.addView(t, lp)
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun send() {
        val text = input.text.toString().trim()
        if (text.isEmpty() || busy) return
        input.setText("")
        if (petName.isEmpty()) {
            prefs.edit().putString("name", text.take(20)).apply()
            draw()
            return
        }
        say("Sen: $text")
        busy = true
        val who = petName
        val type = kind
        Thread {
            val reply = try { ask(who, type, text) }
                catch (e: Exception) { "Şu an cevap veremiyorum (internet, anahtar ya da gizlilik modu)." }
            runOnUiThread { busy = false; say("$who: $reply") }
        }.start()
    }

    private fun ask(who: String, type: String, text: String): String {
        val key = PinVault.loadText(this, "api_key") ?: throw Exception("anahtar yok")
        val p = getSharedPreferences("jarvis", Context.MODE_PRIVATE)
        val base = (p.getString("url", "") ?: "").trim().trimEnd('/').ifEmpty { "https://api.groq.com/openai/v1" }
        val model = (p.getString("model2", "") ?: "").ifEmpty { "openai/gpt-oss-120b" }
        val msgs = JSONArray().put(JSONObject().put("role", "system").put("content",
            "Sen $who adlı sevimli bir $type karakterisin. Kişiliğin: ${style.getValue(type).first}. Türkçe, kısa ve her yaşa uygun konuş. Yapay zekâ olduğunu sorana dürüstçe söyle."))
        history.takeLast(6).forEach { msgs.put(it) }
        val mine = JSONObject().put("role", "user").put("content", text)
        msgs.put(mine)
        val url = "$base/chat/completions"
        val safe = Privacy.guard(this, url, JSONObject().put("model", model).put("messages", msgs).toString())
        val c = URL(url).openConnection() as HttpURLConnection
        c.requestMethod = "POST"
        c.connectTimeout = 15000
        c.readTimeout = 40000
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json")
        c.setRequestProperty("Authorization", "Bearer $key")
        c.setRequestProperty("User-Agent", "MEMAssistant/1.0")
        c.outputStream.use { it.write(safe.toByteArray()) }
        val reply = JSONObject(c.inputStream.bufferedReader().use { it.readText() }).getJSONArray("choices")
            .getJSONObject(0).getJSONObject("message").getString("content").trim()
        history.add(mine)
        history.add(JSONObject().put("role", "assistant").put("content", reply))
        return reply
    }
}
