package com.jarvis.app

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Yapay zekâ servisine giden her istek gönderilmeden önce buradan geçer. */
object Privacy {
    private fun prefs(c: Context) = c.getSharedPreferences("privacy", Context.MODE_PRIVATE)
    fun isOn(c: Context) = prefs(c).getBoolean("on", false)
    fun maskOn(c: Context) = prefs(c).getBoolean("mask", true)
    fun set(c: Context, name: String, value: Boolean) = prefs(c).edit().putBoolean(name, value).apply()

    private fun logFile(c: Context) = File(c.filesDir, "gonderim.log")

    @Synchronized
    fun log(c: Context): List<String> = try { logFile(c).readLines() } catch (e: Exception) { emptyList() }

    @Synchronized
    fun clear(c: Context) { logFile(c).delete() }

    @Synchronized
    private fun add(c: Context, line: String) {
        try { logFile(c).writeText((log(c).takeLast(199) + line).joinToString("\n")) } catch (e: Exception) {}
    }

    private fun local(host: String) = host == "localhost" || host.endsWith(".local") ||
        host.matches(Regex("(127|10)(\\.\\d{1,3}){3}|192\\.168(\\.\\d{1,3}){2}|172\\.(1[6-9]|2\\d|3[01])(\\.\\d{1,3}){2}"))

    private fun luhn(d: String): Boolean {
        var sum = 0
        d.reversed().forEachIndexed { i, ch ->
            val n = (ch - '0') * (if (i % 2 == 1) 2 else 1)
            sum += if (n > 9) n - 9 else n
        }
        return sum % 10 == 0
    }

    fun mask(text: String): String {
        var t = text.replace(Regex("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+"), "[e-posta]")
        t = t.replace(Regex("\\bTR\\d{2}(?:[ -]?\\d){22}\\b", RegexOption.IGNORE_CASE), "[IBAN]")
        t = Regex("(?<!\\d)\\d(?:[ -]?\\d){12,18}(?!\\d)").replace(t) { m ->
            if (luhn(m.value.filter { it.isDigit() })) "[kart]" else m.value
        }
        t = t.replace(Regex("(?<!\\d)(?:\\+90|0)[ -]?\\(?5\\d\\d\\)?(?:[ -]?\\d){7}(?!\\d)"), "[telefon]")
        return t.replace(Regex("(?<!\\d)[1-9]\\d{10}(?!\\d)"), "[kimlik no]")
    }

    /** Gönderilecek gövdeyi döndürür. Gizlilik modu açıksa istisna fırlatır, hiçbir şey gönderilmez. */
    fun guard(c: Context, url: String, body: String): String {
        val host = try { URL(url).host } catch (e: Exception) { "?" }
        if (local(host)) return body
        val kind = if (body.contains("image_url")) "resim" else "metin"
        val time = SimpleDateFormat("dd.MM HH:mm", Locale("tr")).format(Date())
        if (isOn(c)) {
            add(c, "$time  $host  $kind  ENGELLENDİ")
            throw Exception("Gizlilik modu açık: buluta gönderilmedi.")
        }
        add(c, "$time  $host  $kind  ${body.length / 1024 + 1} KB")
        if (!maskOn(c)) return body
        val json = JSONObject(body)
        val msgs = json.optJSONArray("messages") ?: return body
        for (i in 0 until msgs.length()) {
            val m = msgs.getJSONObject(i)
            val content = m.opt("content")
            if (content is String) m.put("content", mask(content))
            else if (content is org.json.JSONArray) for (j in 0 until content.length()) {
                val part = content.optJSONObject(j) ?: continue
                if (part.has("text")) part.put("text", mask(part.getString("text")))
            }
        }
        return json.toString()
    }
}
