# 66 (Altmışaltı)

Türk usulü Altmışaltı kart oyunu, Android için. Bilgisayara karşı tek oyunculu, internetsiz oynanır; reklam ve uygulama içi satın alma yok.

## Özellikler

- 24 kartlık deste (9–A), koz, evlilik (20 / kozda 40), koz 9 değişimi, desteyi kapatma
- İki kural seti: otomatik sayım ya da "Dur – 66!" diyerek elle bitirme
- 4 zorluk seviyesi; "Çok zor" deste bitince kalan eli sonuna kadar hesaplar
- Oyun hedefi 3, 7 ya da 11 puan
- Okunaklı büyük kart yüzleri ve üç farklı iskambil çizimi
- Ses ve titreşim geri bildirimi, ayarlanabilir duyuru süreleri

## Kurulum

[Releases](../../releases) sayfasından APK'yı indirip kurun (Android 5.0 ve üstü).

Uygulama yeni sürümleri `elektron-oyunlar.vercel.app` adresinden kontrol eder ve güncellemeyi size sorar. Güncelleme yalnızca aynı imzayla derlenmiş APK'ya yapılabilir.

## Derleme

JDK 17+ ile:

```sh
./gradlew :app:testDebugUnitTest :app:assembleRelease
```

Kural motoru ve bot saf Kotlin'dir (`Rules.kt`, `GameState.kt`, `Bot.kt`, `Endgame.kt`); birim testleri `AltmisaltiTest.kt`'de.

## Kaynaklar ve lisanslar

Kod [MIT](LICENSE) lisanslıdır. Oyunda kullanılan görseller ve sesler kendi lisanslarıyla gelir:

- Sesler: [Kenney](https://kenney.nl) ses setleri, CC0
- "Dört renk" kartlar: heratexx, [OpenGameArt](https://opengameart.org/content/classic-4-color-poker-deck-svg), CC0
- "Klasik" kartlar: Byron Knoll, [Vector-Playing-Cards](https://github.com/notpeter/Vector-Playing-Cards), kamu malı
- "Fransız" kartlar ve kart sırtları: David Bellot, [SVG-cards](https://github.com/htdebeer/SVG-cards), LGPL-2.1

Kart görselleri `araclar/kart_gorselleri.py` ile bu kaynaklardan üretilir.
