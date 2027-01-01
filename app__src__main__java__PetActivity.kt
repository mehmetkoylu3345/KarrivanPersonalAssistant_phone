package com.jarvis.app

import android.app.Activity
import android.content.Context
import android.graphics.Typeface
import kotlin.math.sin
import kotlin.math.abs
import android.os.SystemClock
import android.graphics.Path
import android.graphics.Paint
import android.graphics.Canvas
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
    private lateinit var picture: PetView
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

        picture = PetView(this)
        picture.background = card("#181C26")
        picture.setOnClickListener { picture.react("sevgi") }
        root.addView(picture, LinearLayout.LayoutParams(-1, dp(230)).apply { setMargins(0, dp(12), 0, dp(8)) })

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
        picture.kind = kind
        picture.react("mutlu")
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
        picture.react("düşünceli")
        busy = true
        val who = petName
        val type = kind
        Thread {
            val reply = try { ask(who, type, text) }
                catch (e: Exception) { "Şu an cevap veremiyorum (internet, anahtar ya da gizlilik modu)." }
            runOnUiThread { busy = false; picture.react(moodOf(reply)); say("$who: " + reply.replace(Regex("^\\s*\\[[^]]*]\\s*"), "")) }
        }.start()
    }

    private fun ask(who: String, type: String, text: String): String {
        val key = PinVault.loadText(this, "api_key") ?: throw Exception("anahtar yok")
        val p = getSharedPreferences("jarvis", Context.MODE_PRIVATE)
        val base = (p.getString("url", "") ?: "").trim().trimEnd('/').ifEmpty { "https://api.groq.com/openai/v1" }
        val model = (p.getString("model2", "") ?: "").ifEmpty { "openai/gpt-oss-120b" }
        val msgs = JSONArray().put(JSONObject().put("role", "system").put("content",
            "Sen $who adlı sevimli bir $type karakterisin. Kişiliğin: ${style.getValue(type).first}. Türkçe, kısa ve her yaşa uygun konuş. Yapay zekâ olduğunu sorana dürüstçe söyle. Cevabına duygunu gösteren tek bir etiketle başla: [mutlu], [üzgün], [şaşkın], [sevgi] ya da [düşünceli]."))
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

private class S(val t: Char, val p: FloatArray, val c: String, val g: Int)
private fun a0() = listOf(S('p', floatArrayOf(136f,160f,172f,140f,182f,108f,170f,108f,158f,134f,132f,146f), "#D89A3D", 1),S('o', floatArrayOf(164f,92f,188f,118f), "#8A4B14", 1),S('o', floatArrayOf(58f,92f,142f,182f), "#E9AE4E", 0),S('o', floatArrayOf(76f,112f,124f,174f), "#F7D99A", 0),S('o', floatArrayOf(56f,164f,90f,190f), "#E9AE4E", 0),S('o', floatArrayOf(110f,164f,144f,190f), "#E9AE4E", 0),S('o', floatArrayOf(48f,108f,70f,150f), "#E9AE4E", 0),S('o', floatArrayOf(130f,108f,152f,150f), "#E9AE4E", 0),S('o', floatArrayOf(38f,8f,162f,126f), "#9A5518", 0),S('o', floatArrayOf(54f,12f,80f,38f), "#E9AE4E", 0),S('o', floatArrayOf(120f,12f,146f,38f), "#E9AE4E", 0),S('o', floatArrayOf(54f,22f,146f,108f), "#E9AE4E", 0),S('o', floatArrayOf(76f,68f,124f,100f), "#F7D99A", 0),S('o', floatArrayOf(81f,56f,91f,68f), "#1B1B1F", 2),S('o', floatArrayOf(109f,56f,119f,68f), "#1B1B1F", 2),S('o', floatArrayOf(84f,58f,87f,61f), "#FFFFFF", 2),S('o', floatArrayOf(112f,58f,115f,61f), "#FFFFFF", 2),S('p', floatArrayOf(94f,74f,106f,74f,100f,80f), "#1B1B1F", 0),S('l', floatArrayOf(100f,80f,100f,85f), "#1B1B1F", 0),S('l', floatArrayOf(92f,83f,100f,88f), "#1B1B1F", 0),S('l', floatArrayOf(100f,88f,108f,83f), "#1B1B1F", 0))
private fun a1() = listOf(S('o', floatArrayOf(132f,142f,166f,176f), "#FFFFFF", 1),S('o', floatArrayOf(66f,-8f,92f,60f), "#D9D9E0", 0),S('o', floatArrayOf(108f,-8f,134f,60f), "#D9D9E0", 0),S('o', floatArrayOf(73f,2f,85f,48f), "#F4A9B8", 0),S('o', floatArrayOf(115f,2f,127f,48f), "#F4A9B8", 0),S('o', floatArrayOf(58f,92f,142f,182f), "#D9D9E0", 0),S('o', floatArrayOf(76f,112f,124f,174f), "#FFFFFF", 0),S('o', floatArrayOf(56f,164f,90f,190f), "#D9D9E0", 0),S('o', floatArrayOf(110f,164f,144f,190f), "#D9D9E0", 0),S('o', floatArrayOf(48f,108f,70f,150f), "#D9D9E0", 0),S('o', floatArrayOf(130f,108f,152f,150f), "#D9D9E0", 0),S('o', floatArrayOf(54f,22f,146f,108f), "#D9D9E0", 0),S('o', floatArrayOf(76f,68f,124f,100f), "#FFFFFF", 0),S('o', floatArrayOf(81f,56f,91f,68f), "#1B1B1F", 2),S('o', floatArrayOf(109f,56f,119f,68f), "#1B1B1F", 2),S('o', floatArrayOf(84f,58f,87f,61f), "#FFFFFF", 2),S('o', floatArrayOf(112f,58f,115f,61f), "#FFFFFF", 2),S('p', floatArrayOf(94f,74f,106f,74f,100f,80f), "#1B1B1F", 0),S('l', floatArrayOf(100f,80f,100f,85f), "#1B1B1F", 0),S('l', floatArrayOf(92f,83f,100f,88f), "#1B1B1F", 0),S('l', floatArrayOf(100f,88f,108f,83f), "#1B1B1F", 0),S('p', floatArrayOf(96f,88f,104f,88f,104f,95f,96f,95f), "#FFFFFF", 0))
private fun a2() = listOf(S('p', floatArrayOf(136f,160f,172f,140f,182f,108f,170f,108f,158f,134f,132f,146f), "#B9793F", 1),S('o', floatArrayOf(164f,92f,188f,118f), "#F3E1C4", 1),S('o', floatArrayOf(58f,92f,142f,182f), "#C98B4F", 0),S('o', floatArrayOf(76f,112f,124f,174f), "#F3E1C4", 0),S('o', floatArrayOf(56f,164f,90f,190f), "#C98B4F", 0),S('o', floatArrayOf(110f,164f,144f,190f), "#C98B4F", 0),S('o', floatArrayOf(48f,108f,70f,150f), "#C98B4F", 0),S('o', floatArrayOf(130f,108f,152f,150f), "#C98B4F", 0),S('o', floatArrayOf(54f,22f,146f,108f), "#C98B4F", 0),S('o', floatArrayOf(34f,28f,66f,92f), "#7A4A22", 0),S('o', floatArrayOf(134f,28f,166f,92f), "#7A4A22", 0),S('o', floatArrayOf(72f,64f,128f,102f), "#F3E1C4", 0),S('o', floatArrayOf(81f,52f,91f,64f), "#1B1B1F", 2),S('o', floatArrayOf(109f,52f,119f,64f), "#1B1B1F", 2),S('o', floatArrayOf(84f,54f,87f,57f), "#FFFFFF", 2),S('o', floatArrayOf(112f,54f,115f,57f), "#FFFFFF", 2),S('p', floatArrayOf(94f,72f,106f,72f,100f,78f), "#1B1B1F", 0),S('l', floatArrayOf(100f,78f,100f,83f), "#1B1B1F", 0),S('l', floatArrayOf(92f,81f,100f,86f), "#1B1B1F", 0),S('l', floatArrayOf(100f,86f,108f,81f), "#1B1B1F", 0),S('o', floatArrayOf(94f,88f,106f,104f), "#F06C7E", 0))
private fun a3() = listOf(S('p', floatArrayOf(136f,160f,172f,140f,182f,108f,170f,108f,158f,134f,132f,146f), "#6F7482", 1),S('o', floatArrayOf(164f,92f,188f,118f), "#D9DCE5", 1),S('o', floatArrayOf(58f,92f,142f,182f), "#7D8294", 0),S('o', floatArrayOf(76f,112f,124f,174f), "#D9DCE5", 0),S('o', floatArrayOf(56f,164f,90f,190f), "#7D8294", 0),S('o', floatArrayOf(110f,164f,144f,190f), "#7D8294", 0),S('o', floatArrayOf(48f,108f,70f,150f), "#7D8294", 0),S('o', floatArrayOf(130f,108f,152f,150f), "#7D8294", 0),S('p', floatArrayOf(58f,52f,60f,6f,94f,28f), "#7D8294", 0),S('p', floatArrayOf(142f,52f,140f,6f,106f,28f), "#7D8294", 0),S('p', floatArrayOf(66f,38f,68f,18f,84f,29f), "#F4A9B8", 0),S('p', floatArrayOf(134f,38f,132f,18f,116f,29f), "#F4A9B8", 0),S('o', floatArrayOf(54f,22f,146f,108f), "#7D8294", 0),S('o', floatArrayOf(81f,56f,91f,68f), "#1B1B1F", 2),S('o', floatArrayOf(109f,56f,119f,68f), "#1B1B1F", 2),S('o', floatArrayOf(84f,58f,87f,61f), "#FFFFFF", 2),S('o', floatArrayOf(112f,58f,115f,61f), "#FFFFFF", 2),S('p', floatArrayOf(94f,74f,106f,74f,100f,80f), "#1B1B1F", 0),S('l', floatArrayOf(100f,80f,100f,85f), "#1B1B1F", 0),S('l', floatArrayOf(92f,83f,100f,88f), "#1B1B1F", 0),S('l', floatArrayOf(100f,88f,108f,83f), "#1B1B1F", 0),S('l', floatArrayOf(76f,76f,38f,70f), "#EDEDF2", 0),S('l', floatArrayOf(76f,82f,40f,88f), "#EDEDF2", 0),S('l', floatArrayOf(124f,76f,162f,70f), "#EDEDF2", 0),S('l', floatArrayOf(124f,82f,160f,88f), "#EDEDF2", 0))
private fun a4() = listOf(S('l', floatArrayOf(82f,30f,48f,0f), "#C77B3A", 1),S('l', floatArrayOf(118f,30f,152f,0f), "#C77B3A", 1),S('l', floatArrayOf(68f,116f,30f,96f), "#C77B3A", 0),S('l', floatArrayOf(64f,140f,24f,146f), "#C77B3A", 0),S('l', floatArrayOf(72f,164f,40f,194f), "#C77B3A", 0),S('l', floatArrayOf(132f,116f,170f,96f), "#C77B3A", 0),S('l', floatArrayOf(136f,140f,176f,146f), "#C77B3A", 0),S('l', floatArrayOf(128f,164f,160f,194f), "#C77B3A", 0),S('o', floatArrayOf(58f,70f,142f,188f), "#8A4B22", 0),S('l', floatArrayOf(100f,108f,100f,184f), "#5A2E12", 0),S('o', floatArrayOf(66f,24f,134f,92f), "#A45F2E", 0),S('o', floatArrayOf(82f,48f,92f,60f), "#1B1B1F", 2),S('o', floatArrayOf(108f,48f,118f,60f), "#1B1B1F", 2),S('o', floatArrayOf(85f,50f,88f,53f), "#FFFFFF", 2),S('o', floatArrayOf(111f,50f,114f,53f), "#FFFFFF", 2),S('p', floatArrayOf(94f,68f,106f,68f,100f,74f), "#1B1B1F", 0),S('l', floatArrayOf(100f,74f,100f,79f), "#1B1B1F", 0),S('l', floatArrayOf(92f,77f,100f,82f), "#1B1B1F", 0),S('l', floatArrayOf(100f,82f,108f,77f), "#1B1B1F", 0))
private fun a5() = listOf(S('o', floatArrayOf(46f,96f,154f,184f), "#3B3B44", 0),S('o', floatArrayOf(72f,108f,128f,166f), "#77737C", 0),S('o', floatArrayOf(26f,96f,62f,184f), "#31313A", 0),S('o', floatArrayOf(138f,96f,174f,184f), "#31313A", 0),S('o', floatArrayOf(62f,164f,96f,192f), "#31313A", 0),S('o', floatArrayOf(104f,164f,138f,192f), "#31313A", 0),S('o', floatArrayOf(44f,44f,64f,72f), "#77737C", 0),S('o', floatArrayOf(136f,44f,156f,72f), "#77737C", 0),S('o', floatArrayOf(54f,22f,146f,108f), "#3B3B44", 0),S('o', floatArrayOf(68f,44f,132f,78f), "#A39B9B", 0),S('o', floatArrayOf(72f,62f,128f,104f), "#A39B9B", 0),S('o', floatArrayOf(82f,54f,92f,66f), "#1B1B1F", 2),S('o', floatArrayOf(108f,54f,118f,66f), "#1B1B1F", 2),S('o', floatArrayOf(85f,56f,88f,59f), "#FFFFFF", 2),S('o', floatArrayOf(111f,56f,114f,59f), "#FFFFFF", 2),S('p', floatArrayOf(94f,76f,106f,76f,100f,82f), "#1B1B1F", 0),S('l', floatArrayOf(100f,82f,100f,87f), "#1B1B1F", 0),S('l', floatArrayOf(92f,85f,100f,90f), "#1B1B1F", 0),S('l', floatArrayOf(100f,90f,108f,85f), "#1B1B1F", 0))
private val SHAPES by lazy { mapOf("aslan" to a0(), "tavşan" to a1(), "köpek" to a2(), "kedi" to a3(), "hamam böceği" to a4(), "goril" to a5()) }

/** Nefes alan, göz kırpan ve duyguya göre hareket eden hayvan. */
private class PetView(c: Context) : View(c) {
    var kind = ""
    private var mood = ""
    private var since = 0L
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tick = object : Runnable { override fun run() { invalidate(); postDelayed(this, 33) } }

    fun react(m: String) { mood = m; since = SystemClock.uptimeMillis() }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); post(tick) }
    override fun onDetachedFromWindow() { removeCallbacks(tick); super.onDetachedFromWindow() }

    override fun onDraw(canvas: Canvas) {
        val now = SystemClock.uptimeMillis()
        val t = (now - since) / 1000f
        val m = if (t < 2.4f) mood else ""
        val k = minOf(width / 230f, height / 235f)
        var dx = 0f
        var dy = sin(now / 450.0).toFloat() * 2
        var turn = 0f
        when (m) {
            "mutlu", "sevgi" -> dy = -abs(sin(t * 7.0)).toFloat() * 20
            "üzgün" -> { dy = 10f; turn = -6f }
            "şaşkın" -> dx = sin(t * 30.0).toFloat() * 7
            "düşünceli" -> turn = sin(t * 3.0).toFloat() * 9
        }
        canvas.translate(width / 2f - 100 * k, height - 205 * k)
        canvas.scale(k, k)
        canvas.translate(dx, dy)
        canvas.rotate(turn, 100f, 180f)
        val blink = now % 3500 < 140 || m == "sevgi"
        val wag = sin(now / (if (m == "mutlu") 70.0 else 300.0)).toFloat() * 6
        for (s in SHAPES.getValue(kind)) {
            paint.color = Color.parseColor(s.c)
            paint.strokeWidth = if (s.g == 1 || s.c == "#C77B3A") 5f else 2.5f
            paint.strokeCap = Paint.Cap.ROUND
            val p = s.p
            canvas.save()
            if (s.g == 1) canvas.translate(wag, 0f)
            if (s.g == 2 && blink) canvas.scale(1f, 0.15f, 100f, p[1] + 5)
            when (s.t) {
                'o' -> canvas.drawOval(p[0], p[1], p[2], p[3], paint)
                'l' -> canvas.drawLine(p[0], p[1], p[2], p[3], paint)
                else -> canvas.drawPath(Path().apply {
                    moveTo(p[0], p[1])
                    for (i in 2 until p.size step 2) lineTo(p[i], p[i + 1])
                    close()
                }, paint)
            }
            canvas.restore()
        }
        if (m == "sevgi" || m == "şaşkın" || m == "düşünceli" || m == "üzgün") {
            paint.textSize = 30f
            val sign = mapOf("sevgi" to "❤️", "şaşkın" to "❗", "düşünceli" to "💭", "üzgün" to "💧").getValue(m)
            canvas.drawText(sign, 158f, 40f - t * 8, paint)
        }
    }
}

private fun moodOf(text: String): String {
    val t = text.lowercase(java.util.Locale("tr", "TR"))
    return Regex("\\[(mutlu|üzgün|şaşkın|sevgi|düşünceli)]").find(t)?.groupValues?.get(1) ?: when {
        Regex("üzgün|üzül|kötü|ağla|maalesef").containsMatchIn(t) -> "üzgün"
        Regex("seviyorum|seni sev|canım|❤").containsMatchIn(t) -> "sevgi"
        Regex("vay|inanamıyorum|gerçekten mi|aa+ ").containsMatchIn(t) -> "şaşkın"
        t.contains("?") || t.contains("hmm") -> "düşünceli"
        else -> "mutlu"
    }
}
