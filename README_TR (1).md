# Koşan At + Jokey -> Android (kemikli GLB)

## Dosyalar
| Dosya | Açıklama |
|---|---|
| `models/horse_jockey_gallop.glb` | **Mobil için önerilen.** ~40K üçgen, 1024 doku, ~2.1 MB |
| `models/horse_jockey_gallop_2k.glb` | Aynı model, 2048 doku (daha keskin, ~2.7 MB, GPU'da 4x bellek) |
| `horse-runner.js`, `index.html` | three.js sahnesi + WebView sayfası |
| `gallop_preview.png` | Animasyon döngüsünden 9 kare |

## Orijinal GLB'ye ne yapıldı
- 573.534 üçgen -> **40.146 üçgen** (meshopt sadeleştirme, UV/doku korundu). Orijinal mobil için fazla ağırdı.
- At ve jokey orijinalde **tek parça** mesh'ti; böyle kalıyor, ama artık **21 kemikli tek skin**.
- Ölçek: ~2,5 m uzunluk, ayaklar y=0'da, at **+Z** yönüne bakar.
- Animasyon adı: **`gallop`**, 0,8 sn, kusursuz döngü, ilk kare = orijinal poz.

## Kemikler
`root`, `spine_hip`, `spine_chest`, `neck`, `head`, `tail_01`, `tail_02`,
`jockey_torso`, `jockey_head`,
`leg_{fl,fr,rl,rr}_{upper,lower,hoof}`

Oyun kodunda `ctl.bone('jockey_torso')` gibi erişebilirsin (toz, ses, efekt bağlamak için).

## Önemli sınırlar (dürüst not)
- Model zaten **dondurulmuş bir dört nal pozunda**. Animasyon bu pozun etrafında salınan bacak/gövde/kuyruk/jokey hareketidir; elle animasyon yapılmış gerçek bir koşu döngüsü kadar doğal değildir. Hızlı oyun kamerasında iyi görünür, yakından bakınca "salınım" hissi verebilir.
- At ile jokey tek mesh olduğundan jokey bağımsız bir nesne değildir (renk/forma ayrı değiştirilemez). Ayrı jokey istersen Meshy'den ayrı üretmek gerekir.
- Ön bacaklar göğüste birbirine yakın olduğu için genlik bilerek düşük tutuldu; hız çok artırılırsa dirsek bölgesinde hafif gerilme görülebilir.
- Doku orijinaldeki gibi tek 2K JPEG; PBR (normal/roughness) haritası yok, düz roughness 0.8 kullanılıyor.

## Android (WebView)
Dosyaları `app/src/main/assets/` altına koy:
```
assets/
  index.html
  horse-runner.js
  models/horse_jockey_gallop.glb
```
`file://` ile GLB yüklemek WebView'de engellenir; `WebViewAssetLoader` kullan:
```kotlin
val assetLoader = WebViewAssetLoader.Builder()
    .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
    .build()

webView.settings.javaScriptEnabled = true
webView.webViewClient = object : WebViewClientCompat() {
    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest) =
        assetLoader.shouldInterceptRequest(request.url)
}
webView.loadUrl("https://appassets.androidplatform.net/assets/index.html")

// Uygulamadan hız kontrolü
webView.evaluateJavascript("window.horse.setSpeed(1.4)", null)
```
Gradle: `implementation("androidx.webkit:webkit:1.11.0")`

Çevrimdışı çalışması için `three.module.js` ve `examples/jsm/loaders/GLTFLoader.js` (+ `utils/BufferGeometryUtils.js`) dosyalarını `assets/lib/` altına koyup `index.html` içindeki import map yollarını yerel yap.

## Oyun içinde kullanım
- `ctl.setSpeed(v)`: 0 dur, 1 normal (0,8 sn/adım), 1.6 sprint.
- Atı ilerletmek için `ctl.model.position.z += hız*dt` (at +Z'ye bakar). Zemin/arka plan kaydırma genelde daha iyi sonuç verir.
- Model GLB'de `doubleSided` malzeme kullanır (kılıf, dizgin, kuyruk ince parçalar için).
