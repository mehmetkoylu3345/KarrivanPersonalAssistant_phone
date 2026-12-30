package com.jarvis.app

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object Code {
    private fun base32(s: String): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        var buffer = 0
        var bits = 0
        for (ch in s) {
            buffer = (buffer shl 5) or "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567".indexOf(ch)
            bits += 5
            if (bits >= 8) {
                bits -= 8
                out.write((buffer shr bits) and 0xFF)
                buffer = buffer and ((1 shl bits) - 1)
            }
        }
        return out.toByteArray()
    }

    fun daily(key: String, day: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(base32(key), "HmacSHA256"))
        val h = mac.doFinal(day.toByteArray())
        var n = 0L
        for (i in 0 until 4) n = (n shl 8) or (h[i].toLong() and 0xFF)
        return (n % 1000000).toString().padStart(6, '0')
    }
}
