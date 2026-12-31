package com.jarvis.app

import android.Manifest
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.*
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** PC'den gelen şifreli arama isteklerini dinler. */
class CallService : Service() {
    @Volatile private var running = false
    private val handler = Handler(Looper.getMainLooper())
    private val seen = HashSet<String>()
    private var pending: Runnable? = null
    private var lastCall = 0L

    companion object {
        fun prefs(c: Context) = c.getSharedPreferences("pc_call", Context.MODE_PRIVATE)
        fun sync(c: Context) {
            val i = Intent(c, CallService::class.java)
            try {
                if (prefs(c).getBoolean("listen", false) && PcRemote.configured(c)) c.startForegroundService(i)
                else c.stopService(i)
            } catch (e: Exception) {}
        }
    }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onDestroy() { running = false; cancelPending(); super.onDestroy() }

    private fun note(text: String, tap: PendingIntent?, cancel: Boolean = false): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("pc_call", "PC'den arama", NotificationManager.IMPORTANCE_HIGH))
        val b = Notification.Builder(this, "pc_call").setSmallIcon(android.R.drawable.ic_menu_call)
            .setContentTitle("Karrivan").setContentText(text).setOnlyAlertOnce(false)
        if (tap != null) b.setContentIntent(tap).setAutoCancel(true)
        if (cancel) b.addAction(Notification.Action.Builder(null, "İPTAL", PendingIntent.getService(this, 2,
            Intent(this, CallService::class.java).setAction("cancel"), PendingIntent.FLAG_IMMUTABLE)).build())
        return b.build()
    }

    private fun show(text: String, tap: PendingIntent? = null, cancel: Boolean = false) =
        getSystemService(NotificationManager::class.java).notify(72, note(text, tap, cancel))

    private fun cancelPending() { pending?.let { handler.removeCallbacks(it) }; pending = null }

    override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int {
        startForeground(71, note("Bilgisayardan arama istekleri dinleniyor", null))
        if (i?.action == "cancel") { cancelPending(); show("Arama iptal edildi.") }
        if (!running) {
            running = true
            Thread { listen() }.start()
        }
        return START_STICKY
    }

    private fun listen() {
        while (running && prefs(this).getBoolean("listen", false)) {
            try {
                val code = PinVault.loadText(this, "pc_code") ?: return
                val keys = PcRemote.deriveKeys(code)
                val mac = Mac.getInstance("HmacSHA256")
                mac.init(SecretKeySpec(PcRemote.normalize(code).toByteArray(), "HmacSHA256"))
                val topic = "mem-" + mac.doFinal("mem/topic/phone".toByteArray())
                    .joinToString("") { "%02x".format(it) }.take(32)
                val relay = (getSharedPreferences("jarvis", Context.MODE_PRIVATE).getString("pc_relay", "") ?: "")
                    .trim().trimEnd('/').ifEmpty { "https://ntfy.sh" }
                val c = URL("$relay/$topic/json?since=30s").openConnection() as HttpURLConnection
                c.connectTimeout = 10000
                c.readTimeout = 90000
                c.inputStream.bufferedReader().useLines { lines ->
                    for (line in lines) {
                        if (!running) break
                        val event = JSONObject(line)
                        if (event.optString("event") != "message") continue
                        try {
                            val d = JSONObject(PcRemote.unseal(keys.key, event.getString("message"), "mem1p".toByteArray()))
                            val fresh = Math.abs(System.currentTimeMillis() / 1000 - d.getLong("ts")) <= 60
                            if (fresh && seen.add(d.getString("id"))) handler.post { request(d.getString("who")) }
                        } catch (e: Exception) {}
                    }
                }
            } catch (e: Exception) {}
            try { Thread.sleep(5000) } catch (e: InterruptedException) { return }
        }
    }

    /** Yalnızca tek bir numaraya denk gelen kişi için numara döner. */
    private fun lookup(who: String): String? {
        if (who.matches(Regex("\\+?[\\d ()-]{3,20}"))) return who.filter { it.isDigit() || it == '+' }
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return null
        val found = HashMap<String, String>()
        contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
            null, null, null)?.use {
            val tr = java.util.Locale("tr", "TR")
            while (it.moveToNext()) {
                val name = it.getString(0) ?: continue
                val number = (it.getString(1) ?: continue).filter { ch -> ch.isDigit() || ch == '+' }
                if (name.lowercase(tr) == who.lowercase(tr)) found[number.takeLast(10)] = number
            }
        }
        return found.values.singleOrNull()
    }

    private fun request(who: String) {
        val number = lookup(who)
        val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number ?: "")))
        val tap = PendingIntent.getActivity(this, 1, dial, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val digits = number?.filter { it.isDigit() } ?: ""
        val premium = digits.startsWith("0900") || digits.startsWith("900") || digits.startsWith("90900")
        val auto = prefs(this).getBoolean("auto", false) && number != null && digits.length >= 10 && !premium &&
            System.currentTimeMillis() - lastCall > 30000 &&
            checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
        cancelPending()
        if (!auto) return show("Bilgisayardan arama isteği: $who. Aramak için dokun.", tap)
        show("$who 5 saniye sonra aranacak.", tap, true)
        val job = Runnable {
            pending = null
            lastCall = System.currentTimeMillis()
            try {
                getSystemService(TelecomManager::class.java).placeCall(Uri.fromParts("tel", number, null), Bundle())
                show("Aranıyor: $who")
            } catch (e: SecurityException) { show("Arama izni yok. Aramak için dokun: $who", tap) }
        }
        pending = job
        handler.postDelayed(job, 5000)
    }
}

class PcCallActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(40, 40, 40, 40)
        root.fitsSystemWindows = true
        fun toggle(label: String, key: String) {
            val s = Switch(this)
            s.text = label
            s.isChecked = CallService.prefs(this).getBoolean(key, false)
            s.setPadding(0, 32, 0, 32)
            s.setOnCheckedChangeListener { _, on ->
                CallService.prefs(this).edit().putBoolean(key, on).apply()
                if (on) {
                    val want = mutableListOf(Manifest.permission.READ_CONTACTS)
                    if (key == "auto") want.add(Manifest.permission.CALL_PHONE)
                    if (Build.VERSION.SDK_INT >= 33) want.add(Manifest.permission.POST_NOTIFICATIONS)
                    requestPermissions(want.toTypedArray(), 1)
                }
                CallService.sync(this)
            }
            root.addView(s)
        }
        toggle("Bilgisayardan arama isteklerini dinle", "listen")
        toggle("Kendiliğinden ara (5 sn iptal süresi)", "auto")
        val info = TextView(this)
        info.text = if (PcRemote.configured(this)) "Dinlerken sürekli bir bildirim görünür. Telefon yeniden başlarsa uygulamayı bir kez aç."
            else "Önce bilgisayarla eşleştir."
        root.addView(info)
        setContentView(root)
    }
}
