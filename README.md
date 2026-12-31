# Karrivan Personal Assistant (Android)

Türkçe sesli ve yazılı çalışan kişisel asistan.

## Kurulum

1. Bu deponun **Releases** sayfasından en son `Karrivan.apk` dosyasını indir.
2. Dosyayı aç ve kurulum izni istenirse onayla.
3. Uygulamada **⚙ → Yapay zeka ayarları** bölümünden API anahtarını gir (Groq ya da Grok).

Gereksinim: Android 8.0 veya üzeri, 64 bit (arm64) telefon.

## Özellikler

- **Mesaj:** WhatsApp mesajı (saatli de), SMS hazırlama, gelen SMS'leri gösterme ve özetleme, konum gönderme
- **Zaman:** alarm, hatırlatıcı, takvim, rutinler, sabah özeti
- **Telefon:** uygulama açma, arama, fener, ses ve parlaklık, ekran kilidi
- **Medya:** YouTube ve Spotify, uyku zamanlayıcısı
- **Bilgi:** hava durumu, haberler, döviz, Vikipedi
- **Fotoğraf ve PDF:** çekilen ya da paylaşılan fotoğraf, ekran görüntüsü ve PDF hakkında soru sorma (PDF'in ilk 9 sayfası)
- **Yazı:** çeviri modu, özetleme, dağınık konuşmayı düzgün mesaja çevirme
- **Widget:** istediğin soruyu cevaplayan "tarifle kutu"
- **Çok adımlı görev:** uygulamalarda adım adım iş yapma; her adımı sen onaylarsın
- **Kişisel:** hafıza, listeler, sohbet geçmişi, yedekleme, uygulama kilidi
- **PC bağlantısı:** bilgisayarı uzaktan yönetme, dosya ve pano paylaşımı
- **İsteğe bağlı:** namaz vakitleri, harcama defteri, günlük, bildirim özeti, Home Assistant

Uygulamadaki **💡 Komutlar** düğmesi örnek cümleleri gösterir.

## Fotoğraf, SMS ve görev ekranları

Bu ekranlar ana ekranda **🧰 Araçlar** düğmesinin altında ve **⚙ → 🧰 Araçlar** bölümünde. Ayar bölümleri kapalı gelir; başlığa dokununca açılır, arama kutusu eşleşen satırları kendiliğinden gösterir.

| Düğme | Ne yapar |
|---|---|
| **📷 Fotoğraf / PDF** | Fotoğraf çek ya da dosya seç, sorunu yaz. Başka uygulamadan **Paylaş → Karrivan: fotoğraf / PDF** de olur |
| **✉️ SMS / Düzgün yaz** | Son 15 SMS'i gösterir ve özetler; 🎙️ ile söylediğini düzgün mesaja çevirir. Gönderme SMS uygulamasında onaylanır |
| **🤖 Görev yaptır** | Görevi yaz. Her adım altta görünür; **✅ Onayla** demeden dokunmaz, **✖ Kapat** ile durur |

**Tarifle kutu widget'ı:** Ana ekrana uzun bas → Widget'lar → **Karrivan: tarifle kutu**, ne göstermesini istediğini yaz. Yaklaşık 6 saatte bir yenilenmeyi dener; dokunarak da yenilenir.

"Görev yaptır" için erişilebilirlik ayarında Karrivan açık olmalı. Banka, ayar ve SMS ekranlarında ve şifre alanı görünce durur; her uygulamayı tanıyamayabilir.

## Gizlilik ekranı (**🧰 Araçlar → 🔒 Gizlilik**)

- **Gizlilik modu:** yapay zeka servisine hiçbir istek gönderilmez. Ev ağındaki yerel sunucu kullanıyorsan o çalışmaya devam eder.
- **Maskeleme:** e-posta, IBAN, kart, cep telefonu ve 11 haneli kimlik numarası gönderilmeden gizlenir. Sohbette numara ya da adres yazarak komut veriyorsan maskelemeyi kapatman gerekebilir.
- **Gönderim günlüğü:** neyin, ne zaman, nereye gittiği (içerik kaydedilmez).

Sesli tanıma ve resimlerin içeriği bu korumanın dışındadır.

## Okul kodu (**🧰 Araçlar → 🏫 Okul kodu**)

PC sürümündeki Okul modunun günlük kodunu gösterir. Bilgisayarın `okul modu kur` sırasında gösterdiği anahtarı bir kez gir. İnternet gerekmez; telefon ve bilgisayarın tarihi aynı olmalı. Telefonunu öğrencilere verme.

## 👥 Modlar

Büyük yazı, görme desteği, esnaf, saha ustası, öğrenci, ofis ve aile modları. Listeler yalnızca telefonda tutulur; paylaşım sen **Paylaş** dersen olur. Fotoğraf okuma yapay zeka servisine gider ve yanlış okuyabilir; ilaç ve son kullanma tarihini ayrıca kontrol ettir.

## 📞 PC'den arama

**🧰 Araçlar → 📞 PC'den arama**. İki seçenek de kapalı gelir. *Dinle* açıkken bildirimden dokunup ararsın. *Kendiliğinden ara* açıkken rehberde tek eşleşen kişi ya da numara 5 saniye sonra aranır; bildirimden iptal edilebilir. Kısa ve ücretli numaralar kendiliğinden aranmaz. Eşleştirme kodunu kimseyle paylaşma.

## Arkadaş

“Senin arkadaşın yok mu” diye sor. Adını sen koyarsın. Sohbeti yapay zekâ servisine gider.

## İzinler

Mikrofon, rehber, arama, takvim, konum, SMS okuma ve bildirim gibi izinler yalnızca ilgili özellikler için kullanılır. Bazı özellikler erişilebilirlik ya da bildirim erişimi de ister.

SMS izni açılamıyorsa: **Uygulama bilgisi → ⋮ → Kısıtlanmış ayarlara izin ver**.

## Gizlilik

- Sorular, seçtiğin fotoğraf ve PDF sayfaları ve özetletmek istediğin metinler, ayarladığın yapay zeka servisine gönderilir.
- SMS özetinde uzun sayılar gizlenir ve göndermeden önce onay istenir.
- "Görev yaptır" sırasında ekrandaki yazılar (açık sohbetler dahil) yapay zeka servisine gönderilir; uzun sayılar gizlenir.
- API anahtarını depoya yazma.

## Derleme (yalnızca telefondan)

1. Dosyaları GitHub'a yükle. Klasör yolları dosya adında `__` ile yazılır (örnek: `app__src__main__AndroidManifest.xml`).
2. **Actions** otomatik olarak APK'yı derler ve **Releases** sayfasında yayınlar.
3. Güncellemenin eski uygulamanın üstüne kurulması için depoda `MEM_KEYSTORE_B64` ve `MEM_KS_PASS` gizli değerleri tanımlı olmalı.
