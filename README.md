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
- **Kişisel:** hafıza, listeler, sohbet geçmişi, yedekleme, uygulama kilidi
- **PC bağlantısı:** bilgisayarı uzaktan yönetme, dosya ve pano paylaşımı
- **İsteğe bağlı:** namaz vakitleri, harcama defteri, günlük, bildirim özeti, Home Assistant

Uygulamadaki **💡 Komutlar** düğmesi örnek cümleleri gösterir.

## İzinler

Mikrofon, rehber, arama, takvim, konum, SMS okuma ve bildirim gibi izinler yalnızca ilgili özellikler için kullanılır. Bazı özellikler erişilebilirlik ya da bildirim erişimi de ister.

SMS izni açılamıyorsa: **Uygulama bilgisi → ⋮ → Kısıtlanmış ayarlara izin ver**.

## Gizlilik

- Sorular, seçtiğin fotoğraf ve PDF sayfaları ve özetletmek istediğin metinler, ayarladığın yapay zeka servisine gönderilir.
- SMS özetinde uzun sayılar gizlenir ve göndermeden önce onay istenir.
- API anahtarını depoya yazma.

## Derleme (yalnızca telefondan)

1. Dosyaları GitHub'a yükle. Klasör yolları dosya adında `__` ile yazılır (örnek: `app__src__main__AndroidManifest.xml`).
2. **Actions** otomatik olarak APK'yı derler ve **Releases** sayfasında yayınlar.
3. Güncellemenin eski uygulamanın üstüne kurulması için depoda `MEM_KEYSTORE_B64` ve `MEM_KS_PASS` gizli değerleri tanımlı olmalı.
