# Koşan At + Jokey -> Android (Maske + Shader + Offline GLB)

## Varlıklar (`app/src/main/assets/`)
- `models/horse_jockey_gallop.glb` (~40.146 üçgen, 21 kemik, `gallop` döngüsü 0.8 sn)
- `models/color_mask.png` (1024x1024 UV maske dokusu: **R = at tüyü**, **G = jokey forması ceket + kollar**, **B = 0**)
- `horse-runner.js` (`loadGlbHorseAsset`, `setupRecolor`, `instantiateGlbHorseRig`, `startHorseScene`)
- `arena3d.html` (Derbi Arena 3D tam hipodrom ve yarış motoru)

## Android `WebView` Kullanımı
1. `assets/models/horse_jockey_gallop.glb` ve `assets/models/color_mask.png` dosyalarını `WebViewAssetLoader` veya `shouldInterceptRequest` üzerinden sunun (`model/gltf-binary` ve `image/png` MIME türleriyle).
2. Canlı sahnede renk ve hız kontrolü için:
```kotlin
// Tüy ve forma rengini çalışma anında (yeniden shader derlemesi olmadan) güncelleyin:
webView.evaluateJavascript("window.horse.setHorseColor('#1c1a19')", null)
webView.evaluateJavascript("window.horse.setSilkColor('#c8321e')", null)
webView.evaluateJavascript("window.horse.setSpeed(1.4)", null)
```
3. Maske dokusu (`models/color_mask.png`) `flipY = false`, `colorSpace = THREE.NoColorSpace` ve mipmap'li `Linear` filtreleme ile yüklenir. Maske dosyası eksik olsa bile sahne hatasız açılır; konsola uyarı yazılarak renk değiştirme sessizce devre dışı bırakılır.
