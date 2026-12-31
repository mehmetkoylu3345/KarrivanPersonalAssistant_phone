package com.jarvis.app

import android.app.Activity
import android.content.Context
import android.graphics.Typeface
import android.os.Bundle
import android.widget.Button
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
    private lateinit var log: TextView
    private lateinit var input: EditText
    private var busy = false
    private val history = ArrayList<JSONObject>()

    private val kind get() = prefs.getString("kind", null)?.takeIf { it in art } ?: art.keys.random().also {
        prefs.edit().putString("kind", it).apply()
    }
    private val petName get() = prefs.getString("name", "") ?: ""

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(32, 32, 32, 32)
        root.fitsSystemWindows = true
        picture = TextView(this)
        picture.typeface = Typeface.MONOSPACE
        picture.textSize = 18f
        input = EditText(this)
        log = TextView(this)
        log.textSize = 17f
        fun button(label: String, tap: () -> Unit) = Button(this).also {
            it.text = label
            it.isAllCaps = false
            it.setOnClickListener { tap() }
        }
        root.addView(picture)
        root.addView(input)
        root.addView(button("Gönder") { send() })
        root.addView(button("Başka arkadaş") {
            if (!busy) {
                prefs.edit().putString("kind", art.keys.filter { it != kind }.random()).remove("name").apply()
                history.clear()
                draw()
            }
        })
        root.addView(log)
        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
        draw()
    }

    private fun draw() {
        picture.text = art.getValue(kind).trim('\n')
        title = petName.ifEmpty { "Yeni arkadaş" }
        input.hint = if (petName.isEmpty()) "Bana bir ad ver" else "$petName ile konuş"
        log.text = if (petName.isEmpty()) "Ben bir $kind! Adım ne olsun?" else "Ben $petName, seni gördüğüme sevindim!"
    }

    private fun say(s: String) { log.text = "${log.text}\n\n$s" }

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
            "Sen $who adlı sevimli bir $type karakterisin. Türkçe, kısa, neşeli ve her yaşa uygun konuş. Yapay zekâ olduğunu sorana dürüstçe söyle."))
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
