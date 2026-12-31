package com.jarvis.app

/** Easter egg cümlelerini tanır. */
object Eggs {
    private fun clean(t: String) = t.lowercase(java.util.Locale("tr", "TR")).replace(Regex("[.,!?]"), " ").trim().replace(Regex("\\s+"), " ")
    private val skip = Regex("""mesaj|whatsapp|sms|hatırlat|(^| )ara( |${'$'})|doğum|numara|mail|e-posta""")

    fun friend(text: String): Boolean {
        val t = clean(text)
        return !skip.containsMatchIn(t) && Regex("""(^| )arkadaş(ın|ını|ınla|ınız|ınızı|ların|larını)( |${'$'})""").containsMatchIn(t) && Regex("""yok mu|var mı|göster|çağır|gelsin|nerede|kim|tanıştır|konuş|sohbet|(^| )aç( |${'$'})""").containsMatchIn(t)
    }

    fun boss(text: String): Boolean {
        val t = clean(text)
        return !skip.containsMatchIn(t) && Regex("""(geliştirici|yapımcı|yaratıcı|sahib|patron)(n|ni|in|ini|un|unu)( |${'$'})|seni kim (yaptı|geliştirdi|yarattı|kodladı|yazdı)""").containsMatchIn(t) && Regex("kim|söyle|göster|tanıt|nerede|adı").containsMatchIn(t)
    }
}
