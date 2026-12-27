package com.jarvis.app

import android.app.*
import android.content.*
import android.media.*
import android.net.Uri
import android.os.*
import android.speech.*
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.*
import org.json.JSONObject

// Zamanlanmış görev: saati gelince uygulama "arar", okur ve onay ister.
object CallTask {
    private val time = Regex("^(?:saat )?([01]?\\d|2[0-3])[:. ]([0-5]\\d)(?:'?[dt]?[ae])? (.+)$")
    private fun prefs(c: Context) = c.getSharedPreferences("jarvis", Context.MODE_PRIVATE)

    fun parse(q: String): Triple<Int, Int, String>? {
        val m = time.find(q.lowercase(java.util.Locale("tr")).trim()) ?: return null
        val job = m.groupValues[3]
        if (!Regex("tasla|mesaj|ara beni|beni ara|sor").containsMatchIn(job)) return null
        return Triple(m.groupValues[1].toInt(), m.groupValues[2].toInt(), job)
    }

    fun type(job: String) = when {
        Regex("e-?posta|mail").containsMatchIn(job) -> "mail"
        job.contains("whatsapp") -> "whatsapp"
        job.contains("sms") -> "sms"
        else -> "info"
    }

    fun add(c: Context, hour: Int, minute: Int, type: String, text: String): String {
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.HOUR_OF_DAY, hour)
        cal.set(java.util.Calendar.MINUTE, minute)
        cal.set(java.util.Calendar.SECOND, 0)
        if (cal.timeInMillis <= System.currentTimeMillis()) cal.add(java.util.Calendar.DATE, 1)
        val id = (cal.timeInMillis / 60000).toInt()
        val all = JSONObject(prefs(c).getString("calls", "{}") ?: "{}")
        all.put("$id", JSONObject().put("at", cal.timeInMillis).put("type", type).put("text", text))
        prefs(c).edit().putString("calls", all.toString()).apply()
        schedule(c, id, cal.timeInMillis)
        return "%02d:%02d".format(hour, minute)
    }

    private fun pending(c: Context, id: Int) = PendingIntent.getBroadcast(c, id,
        Intent(c, CallReceiver::class.java).putExtra("id", id), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun schedule(c: Context, id: Int, at: Long) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(c, id))
        else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(c, id))
    }

    fun rescheduleAll(c: Context) {
        val all = JSONObject(prefs(c).getString("calls", "{}") ?: "{}")
        for (k in all.keys()) schedule(c, k.toInt(), maxOf(all.getJSONObject(k).getLong("at"), System.currentTimeMillis() + 5000))
    }

    fun clear(c: Context) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (k in JSONObject(prefs(c).getString("calls", "{}") ?: "{}").keys()) am.cancel(pending(c, k.toInt()))
        prefs(c).edit().remove("calls").apply()
    }

    fun ring(c: Context, type: String, text: String) {
        if (!prefs(c).getBoolean("calls_on", false)) return
        if (Build.VERSION.SDK_INT >= 26 && KarrivanCalls.ring(c, type, text)) return
        notifyCall(c, type, text, false)
    }

    fun notifyCall(c: Context, type: String, text: String, answered: Boolean) {
        val nm = c.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(
            NotificationChannel("mem_call", "Karrivan araması", NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(c, 7500,
            Intent(c, CallActivity::class.java).putExtra("type", type).putExtra("text", text).putExtra("answered", answered)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, "mem_call") else Notification.Builder(c)
        nm.notify(7500, b.setSmallIcon(android.R.drawable.sym_action_call).setContentTitle("Karrivan arıyor")
            .setContentText("Onayını bekleyen bir görev var").setCategory(Notification.CATEGORY_CALL)
            .setFullScreenIntent(open, true).setContentIntent(open).setAutoCancel(true).build())
    }
}

class CallReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val p = c.getSharedPreferences("jarvis", Context.MODE_PRIVATE)
        val all = JSONObject(p.getString("calls", "{}") ?: "{}")
        val task = all.optJSONObject("${i.getIntExtra("id", 0)}") ?: return
        all.remove("${i.getIntExtra("id", 0)}")
        p.edit().putString("calls", all.toString()).apply()
        CallTask.ring(c, task.getString("type"), task.getString("text"))
    }
}

class CallActivity : Activity() {
    private var ring: Ringtone? = null
    private var tts: TextToSpeech? = null
    private var ear: SpeechRecognizer? = null
    private var done = false

    private val type get() = intent.getStringExtra("type") ?: "info"
    private val text get() = intent.getStringExtra("text") ?: ""

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        screen("📞 Karrivan arıyor", "Aç" to { answer() }, "Reddet" to { finish() })
        ring = RingtoneManager.getRingtone(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE))
        if (intent.getBooleanExtra("answered", false)) answer()
        else {
            ring?.play()
            window.decorView.postDelayed({ ring?.stop() }, 30000)
        }
    }

    private fun screen(title: String, yes: Pair<String, () -> Unit>, no: Pair<String, () -> Unit>) {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(60, 120, 60, 60) }
        box.addView(TextView(this).apply { this.text = title; textSize = 24f })
        for ((label, act) in listOf(yes, no)) box.addView(Button(this).apply { this.text = label; setOnClickListener { act() } })
        setContentView(ScrollView(this).apply { addView(box) })
    }

    private fun answer() {
        ring?.stop()
        getSystemService(NotificationManager::class.java).cancel(7500)
        // kilitliyken içerik okunmaz
        val km = getSystemService(KeyguardManager::class.java)
        if (Build.VERSION.SDK_INT >= 26 && km.isKeyguardLocked) {
            km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() = speak()
            })
        } else speak()
    }

    private fun speak() {
        val question = if (type == "info") "Tamam mı?" else "Göndermek için açayım mı?"
        screen("$text\n\n$question", "Evet" to { confirm() }, "Hayır" to { finish() })
        WakeService.pauseFor(60000)
        tts = TextToSpeech(this) { status ->
            if (status != TextToSpeech.SUCCESS) return@TextToSpeech
            tts?.language = java.util.Locale("tr", "TR")
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onError(id: String?) {}
                override fun onDone(id: String?) = runOnUiThread { listen() }
            })
            tts?.speak("$text. $question", TextToSpeech.QUEUE_FLUSH, null, "q")
        }
    }

    private fun listen() {
        if (done || isFinishing || !SpeechRecognizer.isRecognitionAvailable(this)) return
        ear = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onResults(r: Bundle?) {
                    val words = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                        ?.lowercase(java.util.Locale("tr"))?.split(" ") ?: return
                    // yalnızca açık cevap işlem yapar
                    if ("hayır" in words) finish() else if ("evet" in words) confirm()
                }
                override fun onReadyForSpeech(p: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(v: Float) {}
                override fun onBufferReceived(b: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(e: Int) {}
                override fun onPartialResults(p: Bundle?) {}
                override fun onEvent(t: Int, p: Bundle?) {}
            })
            startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM))
        }
    }

    private fun confirm() {
        if (done) return
        done = true
        val subject = text.substringBefore('\n').removePrefix("Konu:").trim()
        val body = if (text.startsWith("Konu:")) text.substringAfter('\n').trim() else text
        val i = when (type) {
            "mail" -> Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"))
            "whatsapp" -> Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=${Uri.encode(body)}"))
            "sms" -> Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).putExtra("sms_body", body)
            else -> null
        }
        if (i != null) try { startActivity(i) } catch (e: Exception) {
            Toast.makeText(this, "Uygulama açılamadı", Toast.LENGTH_LONG).show()
        }
        finish()
    }

    override fun onDestroy() {
        ring?.stop()
        tts?.shutdown()
        ear?.destroy()
        WakeService.pauseFor(1500)
        super.onDestroy()
    }
}
