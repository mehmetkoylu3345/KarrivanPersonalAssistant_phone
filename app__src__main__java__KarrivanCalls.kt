package com.jarvis.app

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.*

// Android'in kendi arama ekranında "Karrivan" araması.
object KarrivanCalls {
    private fun handle(c: Context) = PhoneAccountHandle(ComponentName(c, KarrivanConnectionService::class.java), "karrivan")

    fun register(c: Context) {
        val tm = c.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
        tm.registerPhoneAccount(PhoneAccount.builder(handle(c), "Karrivan")
            .setCapabilities(PhoneAccount.CAPABILITY_CALL_PROVIDER)
            .addSupportedUriScheme(PhoneAccount.SCHEME_TEL).build())
    }

    // false dönerse uygulamanın kendi arama ekranı kullanılır
    fun ring(c: Context, type: String, text: String): Boolean = try {
        register(c)
        val extras = Bundle().apply {
            putParcelable(TelecomManager.EXTRA_INCOMING_CALL_ADDRESS, Uri.fromParts("tel", "Karrivan", null))
            putBundle(TelecomManager.EXTRA_INCOMING_CALL_EXTRAS, Bundle().apply { putString("type", type); putString("text", text) })
        }
        (c.getSystemService(Context.TELECOM_SERVICE) as TelecomManager).addNewIncomingCall(handle(c), extras)
        true
    } catch (e: Exception) {
        false
    }
}

class KarrivanConnectionService : ConnectionService() {
    override fun onCreateIncomingConnection(account: PhoneAccountHandle?, request: ConnectionRequest?): Connection {
        val outer = request?.extras
        val data = outer?.getBundle(TelecomManager.EXTRA_INCOMING_CALL_EXTRAS) ?: outer
        val type = data?.getString("type") ?: "info"
        val text = data?.getString("text") ?: ""
        return object : Connection() {
            private fun end(cause: Int) {
                setDisconnected(DisconnectCause(cause))
                destroy()
            }

            override fun onAnswer() {
                setActive()
                // cevaplanınca Karrivan ekranı okur ve onay ister
                CallTask.notifyCall(this@KarrivanConnectionService, type, text, true)
                try {
                    startActivity(Intent(this@KarrivanConnectionService, CallActivity::class.java)
                        .putExtra("type", type).putExtra("text", text).putExtra("answered", true)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (e: Exception) {
                }
                end(DisconnectCause.LOCAL)
            }

            override fun onReject() = end(DisconnectCause.REJECTED)
            override fun onDisconnect() = end(DisconnectCause.LOCAL)
        }.apply {
            setAddress(Uri.fromParts("tel", "Karrivan", null), TelecomManager.PRESENTATION_ALLOWED)
            setCallerDisplayName("Karrivan", TelecomManager.PRESENTATION_ALLOWED)
            if (Build.VERSION.SDK_INT >= 25) audioModeIsVoip = true
            setRinging()
        }
    }

    override fun onCreateIncomingConnectionFailed(account: PhoneAccountHandle?, request: ConnectionRequest?) {
        val data = request?.extras?.getBundle(TelecomManager.EXTRA_INCOMING_CALL_EXTRAS) ?: request?.extras
        CallTask.notifyCall(this, data?.getString("type") ?: "info", data?.getString("text") ?: "", false)
    }
}
