# 🏇 TJK DERBİ ARENA 3D — MEGA PROMPT v4
**Şahin Drift v5 fizik/motor mimarisi at yarışına uyarlandı · Gerçek TJK derecelerine göre kalibre · Olay tabanlı (fiziğe bağlı) ses motoru**

> **Bu dosya iki parçadır:**
> - **Bölüm A–C (analiz):** Ne bulundu, ne aktarıldı, hangi hatalar düzeltildi. *Okumak için.*
> - **Bölüm D (`=== PROMPT BAŞLANGIÇ ===` ile `=== PROMPT BİTİŞ ===` arası):** Google AI Studio'ya **olduğu gibi yapıştırılacak** v4 spesifikasyonu (kod + veri + linkler dahil).
> - **Bölüm E–F:** Linkler, doğrulama durumu ve dürüst notlar.
>
> **Etiketler (Şahin Drift belgesindeki dürüstlük sistemi aynen alındı):**
> - **[DOĞRULANDI]** = Bu oturumda web aramasıyla veya senin yüklediğin dosyalarda gerçekten görüldü.
> - **[HESAPLANDI]** = Doğrulanan verilerden bu oturumda hesaplandı (script çalıştırıldı).
> - **[ÇIKARIM]** = Veriden mantıksal çıkarım, kesin değil.
> - **[ÖNERİ]** = Tasarım kararı / başlangıç değeri; `CONFIG` ve ayar paneliyle kalibre edilir.

---

# BÖLÜM A — ŞAHİN DRIFT v5'TEN NE ALINDI? (ANALİZ)

Araba promptunun 14 bölümü tarandı. Bir arabayı sürmek ile bir atı yarıştırmak farklı problemler; ama **oynanabilirliği iyi yapan mühendislik kararları** büyük oranda aktarılabiliyor. Aktarma tablosu:

| Şahin Drift v5 (araba) | At yarışı karşılığı (v4) | Neden önemli |
|---|---|---|
| §2.1 **120 Hz sabit adım + render interpolasyonu** | Fizik 120 Hz, render ayrı; `alpha = acc/dt` ile iki durum arası interpolasyon | v3'te 60 Hz idi; kamçı zamanlama penceresi (±birkaç ms) ve temas çözümü 120 Hz'de daha adil. Telefonda 60/90/120 Hz ekranda aynı yarış sonucu. |
| §2.1 **Deterministik tohum (mulberry32), fizikte `Math.random` yasak** | Tohum = `tarih + hipodrom + koşuNo`. Aynı koşu = aynı "günün formu" | Replay, hayalet (ghost), `?sim=1000` testi, "günün yarışı" paylaşımı mümkün olur. Hata ayıklama kolaylaşır. |
| §2.1 **Girdi tick'e damgalı kuyruk** | Kamçı/tatlı hızlandırma/kaydırma tick'e yazılır | Girdi gecikmesi render hızından bağımsız; kamçı "MÜKEMMEL" penceresi tutarlı. |
| §2.3 **Durum makinesi + alt durumlar** | `RUN` altında: `NORMAL, BOXED, STARTLED, FADING, SPRINT` | Spiker, kamera ve ses bu alt durumlardan beslenir. |
| §3.3 **Sürtünme çemberi** (boyuna + yanal paylaşım) | **Tutuş bütçesi:** viraj yanal ivmesi + hızlanma aynı bütçeden yer | Virajda iç kulvar kısa ama yavaş; dış kulvar uzun ama hızlı → **gerçek stratejik karar** doğar. |
| §3.7 **Yüzey tablosu (mu, B, C, E…)** | **Pist tablosu:** çim/kum/sentetik × durum (iyi/yumuşak/ağır/nemli) → tutuş + hız çarpanı | v3'te pist sadece doku/ses değiştiriyordu; artık fiziği değiştirir. |
| §3.3 **Ağırlık aktarımı** | **Kilo (handikap) etkisi** + virajda iç ayak yükü → hafif hız kaybı | TJK programında her atın kilosu var; veriyle fiziği bağlar. |
| §3.8 **Drift asistanı** (oyuncu girdi vermezse toparla) | **Denge asistanı:** kaydırma yoksa at kendi kulvarında stabilize olur; ani kulvar değişimi hız cezası | Mobilde "atı kontrolden çıkardım" hissi yok; ama beceri hâlâ fark yaratır. |
| §3.4 **Arcade ölçekleme kaydırıcısı (G, A, Y)** | `gripScale (G)`, `accScale (A)`, `assist (Y)` — **Sim ↔ Arcade** tek kaydırıcı | Zorluk menüsünün fiziksel karşılığı. |
| §3.9 **Hıza bağlı direksiyon kilidi + dijital girdi yumuşatma** | Kulvar değişimi hıza bağlı yanal ivme sınırı; dijital kaydırma `1−exp(−t/0.08)` ile analoğa çevrilir | Dokunmatik kaydırma "titrek" olmaz. |
| §4 **SDF çarpışma + impulse + bölgesel hasar** | At–at **kapsül/daire teması**, ray (bariyer) kısıtı; **hasar yok** (at yarışında yok), ama **temas = hız kaybı + ses + titreşim** | Kapalı koridor, itişme, "boxed-in" gerçek bir mekanik olur. |
| §5 **Polis YZ: rol tabanlı, hile yok, adil rubber-band** | Rakip at YZ: `KAÇAK/ORTA/BEKLEME` rolleri, **rubber-band yok** (v3 kuralı korunur); aynı fizikle koşar | "Rakipler hile yapmıyor" güveni. |
| §5.7 **Altın pencere (adil kaçış fırsatı)** | Oyuncu kamçıda "MÜKEMMEL" penceresi; kötü çıkışta ilk 1 sn rakip start gecikmesi yok (adil) | Haksızlık şikâyeti azalır. |
| §6.3 **Fizik ↔ harita uyum denklemleri** | **Fizik ↔ pist geometrisi denklemleri** (Bölüm D-5): viraj yarıçapı, `vCorner`, dış kulvar ek mesafesi | Pist ve fizik birbirine göre ayarlanır; biri değişirse doğrulama aracı uyarır. |
| §7.1 **Look-ahead kamera + hızla zoom + yalnız darbede sarsıntı** | Kamera at önüne bakar; FOV hızla artar; sarsıntı **sadece temas/kamçı/finişte** | Tempo yeşilken akıcı, rastgele titreme yok. |
| §7.5 **Efektler fizik olaylarına bağlı** (iz, kıvılcım) | **Toynak parçacığı her toynak vuruşunda** (rastgele değil) | Görsel ve ses senkron olur. |
| §8.1 **Ses fizik girdilerine bağlı** (rpm→frekans) | **Adım fazı (stride phase) → toynak sesi/nefes/animasyon** | Aşağıda B-3: en büyük gerçekçilik kazancı. |
| §11 **GC≈0, nesne havuzu, kalite kademeleri, otomatik kalite** | Aynen: 3 kalite kademesi, havuzlar | Mobil 60 FPS. |
| §12 **Ayar paneli + telemetri + bot + otomatik fizik testleri + kabul tablosu** | `?tune=1` panel, `?test=1` başsız testler, `?sim=1000` | "Kalibrasyon turu zorunlu" ilkesi. |

**Aktarılmayanlar (bilerek):** Polis/yakalanma/ısı, drift puanı, NOS, hasar modeli, araç şanzıman/motor eğrisi, OSM harita üretimi. At yarışında karşılığı yok.

---

# BÖLÜM B — MEVCUT AT YARIŞI PROMPTLARINDA BULUNAN SORUNLAR (v2/v3/ses promptu analizi)

Yüklenen 3 at yarışı dosyası (v2, v3, AI Studio ses promptu) satır satır incelendi. Bulgular:

### B-1. `ekuri` terimi yanlış kullanılıyor **[DOĞRULANDI]**
v2/v3'te `ekuri:{ ana, ikinci, desen }` jokey **forması (silks)** anlamında kullanılmış. Ama TJK programında **"eküri" = aynı sahip/antrenörün atları (Stable Mates)**:
- TR program PDF'inde: `[(5)AFROZY RED LINE, (7)VICTORY BOSS], ekuridir .` (11.10.2025 Diyarbakır).
- EN program PDF'inde aynı satır: `[(8)HIÇGIDIK, (5)KINGKAYA], are Stable Mates .` (01.03.2024 Antalya) ve başlık "Stable Mate Information".
- Programın "Eküri Bilgileri" sütunu da bu.

**Sonuç:** (a) Program PDF'i **forma renklerini vermiyor** → forma, sahip adından **deterministik** üretilmeli (D-3). (b) `ekuri` alanı **eküri grubu** olarak yeniden tanımlandı; aynı eküri atları aynı formayı giyer ve YZ'de gevşek "takım" davranışı gösterir.

### B-2. Ses promptundaki `playbackRate` ile ritim değiştirme **[ÇIKARIM]**
Ses promptu `gallop_loop.mp3`'ün `playbackRate`'ini `0.6 + oran×1.0` (0.6–1.6×) ile değiştiriyor. Bir örneği hızlandırmak **perdeyi de değiştirir** (0.6× = ses çamurlaşır, 1.6× = "sincap sesi") ve nal darbeleri **animasyondaki ayak basışıyla senkron olmaz.**
**Çözüm (v4):** Nal sesi artık **loop değil, olay tabanlı**: fizik motorundaki adım fazı her toynak vuruşunda olay üretir → tek vuruşluk örnek (veya sentez) çalınır. Loop sadece uzaktaki kalabalık at gürültüsü için ve `playbackRate` en fazla **0.94–1.08** (D-8).

### B-3. v3'teki "BPM = f(km/s)" gerçek adım sıklığıyla uyuşmuyor **[HESAPLANDI + ÇIKARIM]**
v3: *45 km/s ≈ 140 BPM → 64 km/s ≈ 185 BPM*. Bu, hız artarken **adım sıklığının %32 artması** demek. Safkan atta hız artışı esas olarak **adım boyunun uzamasından** gelir; adım sıklığı yaklaşık 2.1–2.4 Hz bandında kalır (≈ 125–145 adım/dk) **[ÇIKARIM — literatür bilgisi, bu oturumda doğrulanmadı; `CONFIG.STRIDE` ile kalibre et]**.
Önerilen model (D-4): `f = 2.15 + 0.01316·(km/s − 45)` Hz →

| Hız | Adım sıklığı f | Adım boyu L = v/f |
|---|---|---|
| 45 km/s | 2.15 Hz | 5.81 m |
| 55 km/s | 2.28 Hz | 6.70 m |
| 64 km/s | 2.40 Hz | 7.41 m |

(Şunu da kullanır: her adımda 4 toynak vuruşu ve **1 nefes** — dörtnalada nefes ile adım 1:1 eşleşir **[ÇIKARIM]**.)

### B-4. Hız bantları gerçek TJK derecelerine ne kadar yakın? **[HESAPLANDI]**
v3'ün sabit bantları (Arap orta 48 / düzlük 57; İngiliz orta 55 / düzlük 64) ile "son 400 m düzlük, öncesi orta tempo" modeli kurulup, aramada bulunan **6 gerçek TJK sonucunun kazanan derecesiyle** karşılaştırıldı:

| Yarış (TJK sonuç PDF'i) | Mesafe | Pist | Gerçek derece | Gerçek ort. hız | Model süresi | Model/Gerçek |
|---|---|---|---|---|---|---|
| Antalya 01.03.2024 K1, 4y Arap | 1200 | Kum | 1.24.36 | 51.2 km/s | 85.26 s | **1.011** |
| Antalya 01.03.2024 K2, 4y+ İngiliz | 1400 | Sentetik | 1.24.01 | 60.0 km/s | 87.95 s | 1.047 |
| Adana 15.05.2022 K1, 4y+ Arap | 2000 | Çim | 2.20.03 | 51.4 km/s | 145.26 s | 1.037 |
| Adana 15.05.2022 K2, 4y+ İngiliz | 1300 | Çim | 1.17.38 | 60.5 km/s | 81.41 s | 1.052 |
| Kocaeli 11.01.2024 K1, 4y+ İngiliz | 2000 | Kum | 2.12.14 | 54.5 km/s | 127.23 s | 0.963 |
| Kocaeli 11.01.2024 K2, 4y Arap | 1500 | Kum | 1.48.90 | 49.6 km/s | 107.76 s | 0.990 |

**Yorum:** Bantlar gerçeğe **%1–5 içinde** denk geliyor (6 örnek; küçük ama tutarlı). Arap tarafı çok iyi; İngiliz kısa mesafede model biraz yavaş (+%4.7/+%5.2), uzun kum mesafede biraz hızlı (−%3.7). **Çıkarım:** pist ve mesafeye bağlı küçük bir düzeltme katsayısı gerekir. "Son 800 m" değerleri (Antalya 1200 Arap: 0.57.04 → 50.5 km/s; Adana 2000 Arap: 0.54.60 → 52.7 km/s; Kocaeli 2000 İngiliz: 0.54.17 → 53.2 km/s) kum/çim son 800 m ortalamasının **bantlardaki 64 km/s'nin altında** kaldığını gösterir — çünkü son 800 m viraj + düzlük karışımı; **64 km/s yalnız elit düzlük anlık hızı** olarak kalmalı. Bu yüzden `TIME_CALIB` tablosu (D-4.6) ve ≥200 yarışlık otomatik kalibrasyon scripti (D-3.5) eklendi.

### B-5. Dosya adı ve format çakışması **[DOĞRULANDI]**
- v3: `hoof_turf_loop.ogg, hoof_sand_loop.ogg, whip.ogg, crowd_loop.ogg, crowd_cheer.ogg, bell.ogg`
- Ses promptu: `gallop_loop.mp3, horse_neigh.mp3, whip_crack.mp3, crowd_cheer.mp3, race_bell.mp3, hoof_collision.mp3`
- Ses promptunun indirme listesinde **link metinleri var ama URL'ler kopyalama sırasında düşmüş** (sadece "Pixabay - Horse Gallop SFX" gibi görünüyor).
**Çözüm:** Tek manifest, **takma ad (alias) + uzantı yedeği** (`ogg → mp3 → wav`), dosya yoksa sentez (D-8.2). Gerçek linkler Bölüm E'de.

### B-6. Diğer bulgular
- **v2 → v3 tutarsızlığı:** v2'de bahis/ganyan/alt sekme çubuğu var, v3'te kaldırılmış (doğru karar: oyunda gerçek para yok). v4 v3'ü baz alır.
- **Kamçı→kişneme zinciri** (ses promptu): her kamçıda kişneme gerçekçi değil → **olasılık %35 + 6 sn bekleme** (D-8.4).
- **`hoof_collision`** at yarışında nadir: **temas olayı** (D-6) ile tetiklenir, sık çalmaz.
- `fetch('/api/program')` her zaman başarısız olabilir → mock veri yedeği v3'te var; v4'te **gerçek TJK PDF hattı** (D-3) eklendi.
- **TJK siteleri tarayıcıdan doğrudan `fetch` edilemez (CORS) [ÇIKARIM]** → veriyi mutlaka mevcut **Python sunucusu** üstünden proxy'le.

---

# BÖLÜM C — TJK VERİSİ: DOĞRULANAN KALIPLAR

### C-1. Günlük program PDF'i **[DOĞRULANDI]**
```
https://medya-cdn.tjk.org/raporftp/TJKPDF/{YYYY}/{YYYY-MM-DD}/PDFOzet/GunlukYarisProgrami/{DD.MM.YYYY}-{Hipodrom}-GunlukYarisProgrami-TR.pdf
```
Görülen gerçek örnekler:
- `.../TJKPDF/2026/2026-09-06/PDFOzet/GunlukYarisProgrami/06.09.2026-%C4%B0stanbul-GunlukYarisProgrami-TR.pdf`
- `.../TJKPDF/2025/2025-10-11/PDFOzet/GunlukYarisProgrami/11.10.2025-Diyarbakır-GunlukYarisProgrami-TR.pdf`
- Eski (2024 ve öncesi) örneklerde klasör `PDF` (Özet yok): `.../2024-03-15/PDF/GunlukYarisProgrami/15.03.2024-Antalya-GunlukYarisProgrami-TR.pdf` ve `-EN.pdf` varyantı da var.

### C-2. Sonuç PDF'i **[DOĞRULANDI]**
```
.../TJKPDF/{YYYY}/{YYYY-MM-DD}/PDF/GunlukYarisSonuclari/{DD.MM.YYYY}-{Hipodrom}-GunlukYarisSonuclari-EN.pdf      (2022–2024 örnekleri)
.../TJKPDF/{YYYY}/{YYYY-MM-DD}/PDFOzetSonuc/GunlukYarisSonuclari/{DD.MM.YYYY}-{Hipodrom}-GunlukYarisSonuclari-EN.pdf (14.11.2024 İzmir örneği)
```
Sonuç PDF'inde: derece sırası, **bitiş süresi (ör. 1.24.36)**, ganyan, fark ("3 Lengths"), **"last 800" süresi**, ödeme (Pick/Quinella/Exacta/Trifecta).

### C-3. Resmi program PDF'i **[DOĞRULANDI]**
`https://medya-cdn.tjk.org/resmiprogram/2024\20240510-resmi-program-Bursa.pdf` (kaçış karakteri `\` URL'de aynen görüldü; kodda `%5C` veya `/` dene).

### C-4. Alan sözlüğü (program PDF satırı) **[DOĞRULANDI + ÇIKARIM]**
Örnek satır (06.09.2026 İstanbul, K1): `1(1) ERÇETİN KG DB SK 3y 57 V.ABİŞ B. BOR. AKARSU 49 18 17 311775`

| Alan | Örnek | Durum |
|---|---|---|
| `Sıra (St.)` | `1(1)` | **[DOĞRULANDI]** başlıkta "Sıra (St.)": at numarası + **(start kapısı)** |
| At adı | `ERÇETİN` | |
| Takılar | `KG DB SK` | Kodlar örneklerde görüldü (`KG, DB, SK, SKG, K, GKR, (K)`); tam anlamları PDF lejantında — oyunda **küçük etki / sadece görsel rozet** |
| Yaş / Kilo | `3y 57` | |
| Jokey / sahip-antrenör | `V.ABİŞ B. BOR. AKARSU` | Özet PDF'te sahip/antrenör alanı tek parça gelebilir → ham metin sakla |
| `Handikap` | `49` | **[ÇIKARIM]** tek sayı: ilgili pist (çim/kum) handikap puanı. Hiç koşmamış 2 yaşlıda boş |
| `Koşmadığı Gün Sayısı` (KGS) | `18` | **[DOĞRULANDI]** başlıkta |
| `Son 20` | `17` | **[ÇIKARIM]** anlamı PDF'te açıklanmamış; yeni atlarda sadece `20` geliyor. **AlgoEngine'de ağırlık 0** (önce doğrula) |
| `Son 6` | `311775` | **[DOĞRULANDI]** başlıkta; rakam = bitiş derecesi; `-` ayırıcı görüldü (`6-90688`); `0` = 10 ve sonrası **[ÇIKARIM]** |
| Eküri | `[(5)A, (7)B], ekuridir` | **[DOĞRULANDI]** (B-1) |
| Koşu başlığı | `ŞARTLI 4/DHÖ, 3 Yaşlı Araplar, 57.00 kg` / `1200m. Çim İkramiye: …` | Irk (`Araplar`/`İngilizler`), mesafe, pist (`Çim/Kum/Sentetik`), ikramiye, **E.İ.D** (en iyi derece, ör. `1.16.50`) |

> **E.İ.D = o koşu kategorisindeki "en iyi derece"** — oyunda **hedef süre referansı** olarak kullanılır (bir at-pist-mesafe kombinasyonunun gerçekçi tavan süresi). 06.09.2026 İstanbul K1: 1200 m Çim, 3y Arap, E.İ.D 1.16.50 → ort. **56.5 km/s** **[HESAPLANDI]** — Arap elit düzeyi; v3 bandındaki "Arap düzlük 54–58.5" ile uyumlu.

### C-5. Hipodrom adayları **[DOĞRULANDI — aramada görülen]**
İstanbul (Veliefendi), Ankara (75. Yıl), İzmir (Şirinyer), Adana (Yeşiloba), Bursa (Osmangazi), Kocaeli (Kartepe), Diyarbakır, Elazığ, Şanlıurfa, Antalya. Pist tipleri PDF'lerde: **Çim / Kum / Sentetik** (EN: Turf / Dirt / Polytrack). İstanbul'da Polytrack sonuç örneği var (30.11.2022).

---

# BÖLÜM D — AI STUDIO'YA YAPIŞTIRILACAK PROMPT

=== PROMPT BAŞLANGIÇ ===

# 🏇 TJK DERBİ ARENA 3D — v4 (FİZİK MOTORLU)
Dikey (9:16) gerçekçi 3D at yarışı · Sen jokeysin · Gerçek TJK verisi · **Sabit adımlı deterministik fizik motoru** · **Adım fazına bağlı ses/animasyon/efekt**

**Hedef:** Tek dosya `index.html` (HTML5 + CSS + ES Modules). Three.js **sabit sürüm**: import map ile `three@0.160.0` (aşağıda). Web Audio API, Web Speech API, Pointer Events, Vibration API. Gerçek para/bahis **yok**; yalnız sanal XP/PTS.

## D-0. ÇALIŞMA KURALLARI
1. **Tek, eksiksiz, çalışır `index.html`.** "TODO", yarım fonksiyon, sahte placeholder yok.
2. Kod bölümleri (yorum başlığıyla): `CONFIG, DATA, ALGO, PROGRESSION, TRACK, SIM(HorseDynamics), INPUT, RENDER3D, AUDIO, ANNOUNCER, UI, GAME, TUNING`.
3. **Her dış kaynağın yedeği olsun** (model → prosedürel; ses → sentez; veri → mock). İnternet yokken tüm akış oynanır.
4. Menü akışı **v3 ile aynı** (Ana Menü → Hipodromlar → Koşular → Binek Seçimi [3 hak] → Start → Yarış → Fotofiniş/Sonuç). "Atlar/Jokeyler" sekmesi **yok**. Lisans seviyesi/XP/kilitli binek sistemi **v3 Bölüm 4–5 ile birebir aynı** (yüzdelik aralıkları, 3 seçim hakkı, rastgele at +%15).
5. **Fizik ile render ayrıdır.** `SIM` hiçbir DOM/THREE bilmez (başsız test edilebilir).
6. Dış kütüphane yalnız three + `GLTFLoader` + `SkeletonUtils`. Import map:
```html
<script type="importmap">
{ "imports": {
  "three": "https://cdn.jsdelivr.net/npm/three@0.160.0/build/three.module.js",
  "three/addons/": "https://cdn.jsdelivr.net/npm/three@0.160.0/examples/jsm/"
}}
</script>
```

## D-1. ÇEKİRDEK: SABİT ADIM + DETERMİNİZM + GİRDİ KUYRUĞU
- Fizik **120 Hz** (`dt = 1/120`). Render `requestAnimationFrame`; `accumulator` üst sınırı **0.1 s** (spiral-of-death engeli). Render, iki fizik durumu arasında `alpha = acc/dt` ile **interpolasyon** yapar (konum `s, n`, yaw, adım fazı).
- Fizikte `Math.random` **yasak**. Tek PRNG:
```js
function mulberry32(a){return function(){a|=0;a=a+0x6D2B79F5|0;let t=Math.imul(a^a>>>15,1|a);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296}}
function hash32(str){let h=2166136261;for(let i=0;i<str.length;i++){h^=str.charCodeAt(i);h=Math.imul(h,16777619)}return h>>>0}
const raceSeed = hash32(`${dateISO}|${hipodrom}|${kosuNo}`);   // aynı koşu = aynı "günün formu"
```
- Girdi (`tatlıHızlandırma` basılı mı, `kamçı` olayı, `kulvar` hedefi) **tick numarasıyla damgalanır**, `inputQueue`'ya yazılır; simülasyon her tick'te tüketir. Yarış boyunca **girdi kaydı** tutulur → fotofiniş **replay**'i ve `?ghost=1` mümkün.
- Durum makinesi: `MENU → TRACKS → RACES → PICK → GATE → RACING → PHOTO_FINISH → RESULTS`. `RACING` alt durumları: `NORMAL, BOXED, STARTLED, FADING, SPRINT`.
- **Performans hedefi:** sim ≤ 1.0 ms/kare (14 at), render ≤ 9 ms (orta cihaz), render döngüsünde `new` yok (havuz).

## D-2. SABİT HIZ BANTLARI (DEĞİŞTİRME — v3 ile aynı)
| Faz | ARAP km/s | İNGİLİZ km/s |
|---|---|---|
| Start çıkışı (0–200 m) | 42–46 | 48–52 |
| Son düzlüğe kadar (orta tempo) | ort. **48** (47–49) | ort. **55** (54–56) |
| Son düzlük (son 400 m) | **56–58** | **64** (elit anlık **65**) |
```js
orta   = lerp(ortaMin, ortaMax, power/100)   // Arap 46.5→49.5 | İngiliz 52.5→57
duzluk = lerp(duzMin,  duzMax,  power/100)   // Arap 54→58.5   | İngiliz 61→65
```
Bu bantlar **gerçek TJK derecelerine ±%1–5 içinde** denk gelir (B-4 tablosu). Fizik motoru bu bantları **hedef hız** olarak kullanır; bandın altını/üstünü fizik (stamina, viraj, trafik) belirler.

## D-3. VERİ: GERÇEK TJK HATTI (PYTHON SUNUCU) + MOCK YEDEK

### D-3.1 Mimari
Tarayıcı `fetch('/api/program?date=YYYY-MM-DD')` çağırır. **Python sunucu** (mevcut `HTML_APP` sunucusu) TJK PDF'ini indirir, ayrıştırır, **önbelleğe alır**, JSON döner. Tarayıcıdan `medya-cdn.tjk.org`'a doğrudan istek **atılmaz** (CORS güvenilmez). Başarısızsa `DATA.mock()`.
> Kullanım şartları: TJK içeriğini **yalnız kişisel/geliştirme amaçlı**, önbellekli ve düşük sıklıkla çek; yeniden dağıtma. TJK kullanım koşullarını kontrol et.

### D-3.2 URL kurucu (doğrulanmış kalıp)
```python
import datetime, urllib.parse, requests
HIPODROMLAR = ["İstanbul","Ankara","İzmir","Adana","Bursa","Kocaeli","Diyarbakır","Elazığ","Şanlıurfa","Antalya"]
BASE = "https://medya-cdn.tjk.org/raporftp/TJKPDF"

def program_urls(d: datetime.date, hip: str):
    ds_dash, ds_dot = d.strftime("%Y-%m-%d"), d.strftime("%d.%m.%Y")
    name = urllib.parse.quote(hip)               # İstanbul -> %C4%B0stanbul
    for folder in ("PDFOzet", "PDF"):           # yeni: PDFOzet, eski: PDF
        yield f"{BASE}/{d.year}/{ds_dash}/{folder}/GunlukYarisProgrami/{ds_dot}-{name}-GunlukYarisProgrami-TR.pdf"

def gunun_hipodromlari(d):
    bulunan = {}
    for hip in HIPODROMLAR:
        for url in program_urls(d, hip):
            try:
                r = requests.get(url, timeout=15, headers={"User-Agent":"Mozilla/5.0"})
                if r.status_code == 200 and r.content[:4] == b"%PDF":
                    bulunan[hip] = r.content; break
            except requests.RequestException:
                pass
    return bulunan   # {hipodrom: pdf_bytes}; boşsa -> mock
```

### D-3.3 Satır ayrıştırıcı (Özet PDF; `pdfplumber` veya `pypdf`)
```python
import re, io, pdfplumber
CODES = {"KG","DB","SK","SKG","K","GKR","(K)"}     # örneklerde görülen takı kodları
ROW  = re.compile(r"^(?P<no>\d{1,2})\((?P<st>\d{1,2})\)\s+(?P<pre>.+?)\s+(?P<yas>\d)y\s+(?P<kilo>\d{2}(?:[.,]\d)?)\s+(?P<rest>.+)$")
KOSU = re.compile(r"^(?P<n>\d+)\.\s*Koşu")
COND = re.compile(r"(?P<m>\d{3,4})m\.\s*(?P<pist>Çim|Kum|Sentetik)")
EKURI= re.compile(r"\[(?P<grp>.+?)\],?\s*ekuridir")
EID  = re.compile(r"E\.İ\.D:\s*(\d\.\d{2}\.\d{2})")

def irk_of(line):  return "ARAP" if "Araplar" in line else ("INGILIZ" if "İngilizler" in line else None)

def parse_program(pdf_bytes):
    kosular, cur = [], None
    with pdfplumber.open(io.BytesIO(pdf_bytes)) as pdf:
        text = "\n".join((p.extract_text() or "") for p in pdf.pages)
    for line in (l.strip() for l in text.splitlines()):
        if (m := KOSU.match(line)):
            cur = {"no": int(m["n"]), "atlar": [], "eid": None, "irk": None, "mesafe": None, "pist": None, "cins": "", "ekuri": []}
            kosular.append(cur); continue
        if not cur: continue
        if (irk := irk_of(line)) and not cur["irk"]: cur["irk"], cur["cins"] = irk, line
        if (m := COND.search(line)): cur["mesafe"], cur["pist"] = int(m["m"]), m["pist"].upper().replace("Ç","C").replace("İ","I")
        if (m := EID.search(line)):  cur["eid"] = m[1]
        if (m := EKURI.search(line)): cur["ekuri"].append(re.findall(r"\((\d+)\)", m["grp"]))
        if (m := ROW.match(line)):
            pre = m["pre"].split()
            takilar = []
            while pre and pre[-1] in CODES: takilar.insert(0, pre.pop())
            rest = m["rest"].split()
            son6 = rest.pop() if rest and re.fullmatch(r"[\d\-]+", rest[-1]) else ""
            nums = []
            while rest and re.fullmatch(r"\d+", rest[-1]): nums.insert(0, int(rest.pop()))
            # nums ≈ [handikap?, kgs, son20] (bkz. alan sözlüğü; son20 anlamı ÇIKARIM)
            cur["atlar"].append({
              "no": int(m["no"]), "st": int(m["st"]), "ad": " ".join(pre), "takilar": takilar,
              "yas": int(m["yas"]), "kilo": float(m["kilo"].replace(",", ".")),
              "jokey": rest[0] if rest else "", "sahip_raw": " ".join(rest[1:]),
              "hp": nums[0] if len(nums) >= 3 else None, "kgs": nums[-2] if len(nums) >= 2 else None,
              "s20": nums[-1] if nums else None, "son6": son6})
    return kosular
```
- Parser **çökmemeli**: satır eşleşmezse atla, `len(atlar) < 4` olan koşuyu mock ile tamamla.
- PDF'in **eski "PDF" varyantı** satırlarda ayrıca `don`, cinsiyet ve **baba-anne** adı içerir (örn. `4y a k 56 BAYDARŞAH-YADIGARIM`); varsa `don/cinsiyet/pedigri` alanlarına yaz **[ÇIKARIM: sütun anlamları]**. Yoksa don'u `hash32(ad)` ile deterministik seç.

### D-3.4 Çıktı JSON (v3 veri modeliyle uyumlu + yeni alanlar)
```js
Horse = { no, st /*start kapısı = başlangıç kulvarı*/, ad, yas, irk, don, jokey, sahip_raw, kilo, kgs, hp, s20, son6, takilar:[], 
          ekuriGrup: 0|1|2.., silks:{ana,ikinci,desen}, /* D-3.6 */ ... }
Race  = { no, mesafe, pist:"CIM"|"KUM"|"SENTETIK", irk, cins, eid:"1.16.50", ikramiye, pistDurumu, atlar:[Horse] }
Track = { ad, sehir, gece, kosular:[Race] }
```
`pistDurumu` (iyi/yumuşak/ağır/nemli vb.) PDF'te yoksa `"iyi"`; sonuç sayfalarında geliyorsa **bulanık eşleme** (`/sağlam|iyi/→iyi, /yumuşak/→yumusak, /ağır|çamur/→agir, /nemli|ıslak/→nemli`). **[ÇIKARIM: etiket adları]**

### D-3.5 Otomatik kalibrasyon (sunucu, bir kez çalıştır)
Sonuç PDF'lerinden (C-2 kalıbı) ≥200 koşuyu çek; her koşunun kazanan süresini ve `mesafe/pist/irk`'ini oku; modelin süresiyle oranla; **`TIME_CALIB[irk][pist][mesafeBandı] = ortalama(gerçek/model)`** olarak `calib.json`'a yaz. İstemci bunu `CONFIG.TIME_CALIB`'a yükler; yoksa varsayılan 1.0.
```python
TIME = re.compile(r"\b(\d\.\d{2}\.\d{2})\b")
def kazanan_sureleri(pdf_bytes):
    out, race = [], None
    with pdfplumber.open(io.BytesIO(pdf_bytes)) as pdf:
        text = "\n".join((p.extract_text() or "") for p in pdf.pages)
    for line in (l.strip() for l in text.splitlines()):
        if re.match(r"^\d+\.\s*(Race|Koşu)", line): race = {"mesafe":None,"pist":None,"t":None}; out.append(race); continue
        if race is None: continue
        if (m := re.search(r"(\d{3,4})m\.", line)): race["mesafe"] = int(m[1])
        if re.fullmatch(r"(Dirt|Turf|Polytrack|Kum|Çim|Sentetik)", line): race["pist"] = line
        if race["t"] is None and re.match(r"^\d", line) and (t := TIME.search(line)): race["t"] = t[1]   # ilk sıra = kazanan
    return [r for r in out if r["t"] and r["mesafe"]]
```
> Bu bölüm bu oturumda **çalıştırılmadı** (sandbox TJK'ya erişemiyor); kalıplar aramadaki PDF metinlerine göre yazıldı. İlk çalıştırmada 3–4 PDF'le elle doğrula.

### D-3.6 Forma (silks) — veriden değil, **sahipten deterministik**
Program PDF'i forma rengi vermez (B-1). Forma `sahip_raw` metninden üretilir; **aynı eküri/sahip = aynı forma**:
```js
const PALET=["#ef4444","#3b82f6","#22c55e","#eab308","#a855f7","#f97316","#14b8a6","#ec4899","#e5e7eb","#1e293b"];
const DESEN=["duz","cizgili","kareli","haclı","yildizli","halkali","yarim","elmas"];
function silksFromOwner(owner){const r=mulberry32(hash32((owner||"?").toUpperCase()));
  const a=PALET[(r()*PALET.length)|0]; let b=PALET[(r()*PALET.length)|0]; if(b===a) b=PALET[(PALET.indexOf(a)+3)%PALET.length];
  return {ana:a, ikinci:b, desen:DESEN[(r()*DESEN.length)|0]};}
```
Jokey üstü `CanvasTexture` (v3 Bölüm 10.3) bu üç alandan çizilir; kask = `ikinci`. Sırtta/eyer örtüsünde **at numarası**.

### D-3.7 Mock veri (yedek)
3 hipodrom × 6 koşu × 8–14 at; gerçekçi Türkçe isimler; mesafeler `1000–2400`, pist üçlüsü, ırk ikilisi; `hp 30–110`, `kgs 7–60`, `son6` 6 haneli; `mulberry32(tarih)` ile **deterministik**.

## D-4. FİZİK MOTORU: `HorseDynamics` (ŞAHİN DRIFT v5 MİMARİSİNİN AT UYARLAMASI)

### D-4.1 Birimler ve koordinatlar
SI: metre, saniye, **m/s** (UI'da ×3.6 → km/s). Pist koordinatı: `s` = **iç ray boyunca** ilerleme (m), `n` = iç raydan **dışa yanal ofset** (m; `0.6 ≤ n ≤ pistGenişliği−0.6`). Dünya konumu `pose(s,n)` ile hesaplanır (D-5.2).

### D-4.2 Durum
```js
// her at (SIM katmanı — THREE bilmez)
{ s,n, v,vn,                  // ileri hız, yanal hız
  vTarget,nTarget,            // niyet: hedef hız (m/s), hedef kulvar
  CS, vTop, D, Dmax,          // kritik hız, mutlak tavan, anaerobik rezerv (metre), kapasite
  phase, strideCount,         // adım fazı 0..1
  whipLeft, whipCd, whipBoost:{gain,t},
  draft, blocked, boxed, vLimit,
  dayForm, kilo, effort,      // günün formu, kilo, çaba çarpanı
  state }                     // NORMAL|BOXED|STARTLED|FADING|SPRINT
```

### D-4.3 `CONFIG` (tüm sayılar tek yerde; ayar paneli bunu değiştirir)
```js
const CONFIG = {
  SIM_HZ:120, MAX_FRAME:0.1, PICK_RIGHTS:3, CANDIDATES:3,
  SPEED:{ ARAP:{start:[42,46],orta:[46.5,49.5],duz:[54,58.5]},
          INGILIZ:{start:[48,52],orta:[52.5,57],duz:[61,65]} },   // km/s (D-2)
  PHYS:{                                                         // [ÖNERİ] başlangıç değerleri — kalibre et
    a0:3.4,            // m/s² başlangıç ivmesi (v=0'da)
    aBrake:4.5,        // m/s² azami yavaşlama
    gain:4.0,          // hız P-kontrol kazancı
    cornerALat:3.2,    // m/s² konforlu yanal ivme tavanı (G=1)
    gripScale:1.0,     // G: Sim ↔ Arcade (1.0–1.8)
    assist:0.55,       // Y: denge asistanı gücü
    vnMax:3.5, anMax:8.0, laneLoss:0.03, nMin:0.6,
    horseLen:2.4, horseW:0.7,
    kgPerKg:0.0006, refKg:57,           // her kg ≈ %0.06 hız
    Dmin:75, Dmax:130,                  // anaerobik kapasite (m): stamina 0..100'e göre
    recoverK:0.35,
    draft:{maxGain:0.05, zone:[2.6,7.0], width:0.9, costCut:6.0},
    contactSpeedLoss:0.015, contactCooldown:0.4
  },
  PIST:{                                    // grip: viraj tutuşu çarpanı | speed: tepe hız çarpanı  [ÖNERİ]
    CIM:{iyi:{grip:1.00,speed:1.000}, yumusak:{grip:0.90,speed:0.975}, agir:{grip:0.78,speed:0.940}, nemli:{grip:0.92,speed:0.985}},
    KUM:{iyi:{grip:0.95,speed:0.985}, nemli:{grip:1.02,speed:1.000}, yumusak:{grip:0.86,speed:0.965}, agir:{grip:0.78,speed:0.940}},
    SENTETIK:{iyi:{grip:0.97,speed:0.995}, nemli:{grip:0.97,speed:0.995}, yumusak:{grip:0.92,speed:0.980}, agir:{grip:0.85,speed:0.960}}
  },
  STRIDE:{ f45:2.15, slope:0.01316, beatOffsets:[0.00,0.12,0.30,0.46], breathPhase:0.55 },
  ANIM:{ stridesPerClip:1, phaseOffset:0.0 },
  TIME_CALIB:{},                            // sunucudan gelen calib.json (D-3.5)
  AUDIO:{ loopBaseHz:2.3, loopRate:[0.94,1.08], nearHorses:6, maxVoices:24, neighProb:0.35, neighCd:6.0 }
};
```

### D-4.4 Adım adım güncelleme (her tick)
```js
const clamp=(x,a,b)=>Math.max(a,Math.min(b,x)), lerp=(a,b,t)=>a+(b-a)*t;

function stepHorse(h, ctx, dt){
  const P=CONFIG.PHYS, T=ctx.track, S=CONFIG.STRIDE;
  // 1) Niyet: hedef hız (AI: stil×faz; oyuncu: tatlı hızlandırma rampası) — m/s
  let vT = h.vTarget;

  // 2) Viraj: yarıçap = iç ray yarıçapı + kulvar ofseti
  const inBend = T.curvature(h.s) > 0, R = T.R + h.n;
  const aLat = P.cornerALat * P.gripScale * ctx.pist.grip;          // sürtünme çemberi: yanal bütçe
  const vCorner = inBend ? Math.sqrt(aLat * R) : Infinity;           // vCorner = √(a_lat · R)
  const over = inBend ? Math.max(0, h.v / vCorner - 1) : 0;
  vT = Math.min(vT, vCorner * 1.06);                                 // yumuşak tavan (%6 tolerans)

  // 3) Çarpanlar: kilo, pist, günün formu, kayma akımı (draft)
  vT *= (1 - P.kgPerKg * (h.kilo - P.refKg)) * ctx.pist.speed * (1 + h.dayForm) * (1 + h.draft * 0.4);
  if (h.whipBoost.t > 0){ vT *= 1 + h.whipBoost.gain * (h.whipBoost.t / h.whipBoost.t0); h.whipBoost.t -= dt; }

  // 4) Trafik: önü kapalıysa hız tavanı (boxed-in)
  if (h.vLimit < Infinity) vT = Math.min(vT, h.vLimit);

  // 5) Stamina (kritik hız CS + anaerobik rezerv D′) -> hız tavanı
  const dFrac = h.D / h.Dmax;
  if (dFrac <= 0) vT = Math.min(vT, h.CS * 0.985);
  else if (vT > h.CS && dFrac < 0.15) vT = h.CS + (vT - h.CS) * 0.5 * (dFrac / 0.15);   // v3'teki "kesme" etkisi

  // 6) Boyuna dinamik: ivme tavanı hıza bağlı (güç eğrisi), P-kontrol
  const aMax = Math.max(0, P.a0 * (1 - (h.v / h.vTop) ** 2) * ctx.accScale * h.effort);
  h.v = Math.max(0, h.v + clamp((vT - h.v) * P.gain, -P.aBrake, aMax) * dt);

  // 7) Yanal dinamik: kulvar değişimi (hız-ivme sınırlı, dijital girdiyi yumuşatır)
  const vnWant = clamp((h.nTarget - h.n) * 3, -P.vnMax, P.vnMax);
  h.vn += clamp(vnWant - h.vn, -P.anMax * dt, P.anMax * dt);
  h.n = clamp(h.n + h.vn * dt, P.nMin, T.W - P.nMin);
  h.v *= 1 - P.laneLoss * Math.abs(h.vn) / P.vnMax * dt;            // ~%1–2 kayıp / kulvar değişimi

  // 8) İlerleme: dış kulvar daha uzun yol alır  (ds = v · R_iç/(R_iç+n))
  h.s += h.v * (inBend ? T.R / R : 1) * dt;

  // 9) Stamina bütçesi (CS/D′ modeli): CS üstünde D′ erir, altında toparlanır
  const zoneMul = ctx.zoneMul(h);                                    // yeşil bant 0.75 | sarı 1.0 | kırmızı-üst 1.8 (v3)
  const cost = zoneMul * (1 + 4 * over) * Math.max(0.4, 1 - P.draft.costCut * h.draft);
  if (h.v > h.CS) h.D -= (h.v - h.CS) * cost * dt;
  else            h.D += P.recoverK * (h.CS - h.v) * dt;
  h.D = clamp(h.D, 0, h.Dmax);

  // 10) Adım fazı (ses/animasyon/efekt için TEK saat)
  const kmh = h.v * 3.6, fLin = S.f45 + S.slope * (Math.max(kmh, 20) - 45);
  h.f = kmh < 20 ? fLin * kmh / 20 : fLin;
  const prev = h.phase; h.phase += h.f * dt;
  if (h.phase >= 1){ h.phase -= 1; h.strideCount++; }
  ctx.emitStrideEvents(h, prev, h.phase);                            // toynak/nefes olayları (D-8)

  // 11) NaN/sınır koruması
  if (!Number.isFinite(h.v)||!Number.isFinite(h.s)||!Number.isFinite(h.n)) ctx.recover(h);
  h.v = Math.min(h.v, h.vTop * 1.02);
}
```
**Kural:** Oyuncu etkisi (tempo + kamçı) toplamda **+%3.5 / −%4**'ü geçemez (v3). `ctx.playerAssist` bunu `clamp` eder; **rubber-band yok.**

### D-4.5 Atın fiziksel parametreleri (ALGO çıktısından)
```js
function bindPhysics(horse, race, rng){
  const sp=CONFIG.SPEED[horse.irk], sc=horse.power/100;
  horse.vOrta = lerp(sp.orta[0], sp.orta[1], sc)/3.6;
  horse.vSprint = lerp(sp.duz[0],  sp.duz[1],  sc)/3.6;
  horse.CS   = horse.vOrta * 0.995;                      // sürdürülebilir (yeşil bant altı) hız
  horse.vTop = horse.vSprint * 1.03;                     // mutlak tavan
  horse.Dmax = lerp(CONFIG.PHYS.Dmin, CONFIG.PHYS.Dmax, horse.stamina/100);
  horse.D = horse.Dmax;
  const sigma = 0.004 + 0.012*horse.volatilite;          // v3: favoriler %30–35 kalibrasyonu
  horse.dayForm = gauss(rng)*sigma;
  horse.effort = 1.0;
}
```
**Doğrulama hesabı:** son 400 m'de `(vSprint−CS) ≈ 2.5 m/s`, süre ≈ 22.5 s → D′ harcaması ≈ **56 m** < `Dmax` (75–130 m): ortalama at son düzlüğü bitirir; kamçı (−4 m/vuruş) ve kırmızı bantta fazla koşma **kesilmeye** yol açar. (v3: *"erken tüketirsen son 100 m'de kesilir"* — fizikten doğal çıkar.) **[HESAPLANDI/ÖNERİ]**

### D-4.6 Süre kalibrasyonu
`TIME_CALIB[irk][pist][mesafeBandı]` (D-3.5) fizik **hedef hızına** katsayı olarak uygulanır: `vT *= 1/calib`. Veri yoksa 1.0. Başlangıç beklentisi (6 örnek, B-4): Arap ≈ 1.00–1.04; İngiliz kısa çim/sentetik ≈ 1.05; İngiliz uzun kum ≈ 0.96.

### D-4.7 Trafik, kayma akımı, temas
```js
function updateTraffic(hs){
  const P=CONFIG.PHYS, L=P.horseLen, W=P.horseW;
  for(const h of hs){ h.draft=0; h.blocked=0; h.boxed=false; h.vLimit=Infinity; }
  for(const h of hs){ let left=false, right=false;
    for(const o of hs){ if(o===h) continue;
      const ds=o.s-h.s, dn=o.n-h.n;
      // kayma akımı: önde 2.6–7 m, yanal < 0.9
      if(ds>P.draft.zone[0] && ds<P.draft.zone[1] && Math.abs(dn)<P.draft.width){
        const k=1-(ds-P.draft.zone[0])/(P.draft.zone[1]-P.draft.zone[0]); h.draft=Math.max(h.draft,P.draft.maxGain*k); }
      // yakın takip: önde < boy+0.2 ve aynı hat -> hız tavanı
      if(ds>0 && ds<L+0.2 && Math.abs(dn)<W+0.2){ h.blocked=Math.max(h.blocked,1-ds/(L+0.2)); h.vLimit=Math.min(h.vLimit,o.v*0.995); }
      // yan kapanma
      if(Math.abs(ds)<L+0.6 && Math.abs(dn)<1.4 && Math.abs(dn)>=W){ if(dn<0) left=true; else right=true; }
      // temas: yanal itme + hız kaybı (cooldown'lu)
      if(Math.abs(ds)<L && Math.abs(dn)<W && o.no>h.no){
        const push=(W-Math.abs(dn))*0.5*Math.sign(dn||1);
        h.n-=push; o.n+=push; h.vn*=0.5; o.vn*=0.5;
        if(h.contactCd<=0&&o.contactCd<=0){ h.v*=1-P.contactSpeedLoss; o.v*=1-P.contactSpeedLoss; h.contactCd=o.contactCd=P.contactCooldown; EVENTS.emit('contact',h,o); } }
    }
    h.boxed = h.blocked>0.5 && left && right;
    h.state = h.boxed ? 'BOXED' : h.state;
  }
}
```
Başlangıç ofseti: `n0 = 0.6 + (st−1) × 1.0` (st = start kapısı = **gerçek TJK start numarası**, D-3.4).

### D-4.8 Kamçı
```js
function whip(h, quality, distLeft){            // quality: 'MUKEMMEL'|'IYI'|'ZAYIF' (halka zamanlaması)
  if(h.whipLeft<=0 || h.whipCd>0) return false;
  if(distLeft>400){ h.D=Math.max(0,h.D-8); h.state='STARTLED'; h.tempoScore-=5; }     // v3: erken kamçı = ürker
  else{ const g={MUKEMMEL:[0.022,1.1],IYI:[0.012,0.9],ZAYIF:[0.004,0.6]}[quality];
        h.whipBoost={gain:g[0],t:g[1],t0:g[1]}; h.D=Math.max(0,h.D-4); }
  h.whipLeft--; h.whipCd=1.6; EVENTS.emit('whip',h,quality); return true; }
```
Stamina `D/Dmax < 0.15` iken kazanç `×0.4` (buton soluk). 5 hak, 1.6 sn bekleme, 150 ms giriş tamponu (v3).

### D-4.9 Oyuncu girdisinden hedef hıza
`Tatlı Hızlandırma` basılı → `vTarget += ramp·dt` (ramp ≈ 6 km/s/sn), bırakınca `vTarget −= decay·dt` (decay ≈ 8 km/s/sn) ve **faz bandının alt sınırına** (tutarak) iner. Tek tık sıçraması yok. `vTarget` her zaman `[bandAlt·0.9, hıznTavan]` içinde.
**Tempo bandı (v3):** yeşil bant = `zoneMul 0.75`, sarı 1.0, kırmızı-üst 1.8; 3 sn kesintisiz yeşil = **FLOW** (+%0.6, altın kenar parıltısı).

### D-4.10 Rakip YZ (v3 + fizik)
`vTarget_i = band(irk,faz) × stilÇarpanı[stil][faz] × (1+dayForm) + perlin(t)·volatilite·0.012`. `KAÇAK/ORTA/BEKLEME` rolleri v3 Bölüm 7.6'daki gibi. **Aynı `stepHorse`** — YZ'ye ayrı hile yok. **Eküri atları** (aynı grup) birbirini kapatmaz (yan kapanma sayılmaz) ve lider eküri atı düşük stamina'da yer değiştirir.

## D-5. PİST GEOMETRİSİ ↔ FİZİK UYUM DENKLEMLERİ (araba §6.3'ün uyarlaması)

### D-5.1 Denklemler
```
(a) a_lat_max   = cornerALat · gripScale · pist.grip                  [m/s²]
(b) vCorner(n)  = √( a_lat_max · (R_iç + n) )                          [m/s]
(c) R_gerekli   = vHedefMax² / a_lat_max                              (örn. 65 km/s=18.06 m/s, a=3.2 → R ≥ 102 m; G=1.4 (a=4.48) → R ≥ 73 m)
(d) Dış kulvar ek mesafe  Δd = n · Δθ                                  (1 m dışta, iki 180° viraj: Δd = 1·2π ≈ 6.3 m ≈ 0.4 s @17 m/s)
(e) Yatış açısı = atan(v² / (R·g))                                     (R=100, 64 km/s → 17.9°; animasyon için ≤ 22° ile kırp)
```
**Doğrulama aracı (`?test=1`):** her hipodromun `R` değeri için `(c)`'yi hesaplar; `R < R_gerekli` ise **kırmızı** uyarı yazar ("bu pistte elit at iç kulvarda virajda yavaşlar; ya R'yi artır ya `cornerALat`'ı yükselt").
**Stratejik sonuç (tasarım hedefi):** iç kulvar **kısa ama yavaş**, dış kulvar **uzun ama hızlı** → doğru karar oyuncuya aittir. `cornerALat`'ı bu dengenin 1–2 sn'lik fark yaratacağı şekilde ayarla.

### D-5.2 Pist modeli (oval; iç ray merkez çizgisi)
```js
class Track{
  constructor({L=420,R=105,W=24,finishS=0}){ this.L=L; this.R=R; this.W=W; this.P=2*L+2*Math.PI*R; this.finishS=finishS; }
  wrap(s){ return ((s%this.P)+this.P)%this.P; }
  seg(s){ s=this.wrap(s); const A=Math.PI*this.R;
    if(s<this.L) return {t:'S1',u:s};
    if(s<this.L+A) return {t:'A1',u:s-this.L};
    if(s<2*this.L+A) return {t:'S2',u:s-this.L-A};
    return {t:'A2',u:s-2*this.L-A}; }
  curvature(s){ const g=this.seg(s).t; return (g==='A1'||g==='A2')?1/this.R:0; }
  pose(s,n){ const g=this.seg(s), R=this.R, rr=R+n, L=this.L;     // saat yönünün tersi; n = dışa doğru
    switch(g.t){
      case 'S1': return {x:-L/2+g.u, z:-rr, yaw:0};
      case 'A1': { const p=-Math.PI/2+g.u/R; return {x:L/2+rr*Math.cos(p), z:rr*Math.sin(p), yaw:p+Math.PI/2}; }
      case 'S2': return {x:L/2-g.u, z:rr, yaw:Math.PI};
      default:   { const p=Math.PI/2+g.u/R; return {x:-L/2+rr*Math.cos(p), z:rr*Math.sin(p), yaw:p+Math.PI/2}; } } }
}
```
Start çizgisi: `s0 = finishS − mesafe` (mod P); finiş çizgisi ev düzlüğünün sonuna yakın. **`TRACKS` değerleri (`L, R, W`) başlangıçta yer tutucudur [ÖNERİ]** — gerçek hipodrom ölçülerini TJK hipodrom sayfalarından/uydu görüntüsünden doğrulayıp `CONFIG.TRACKS`'e yaz. Son düzlük ≥ 400 m olmalıdır (v3 "son 400 m" kuralı).

### D-5.3 Faz (segment) planı
`Start → İlk Viraj → Düzlük → İkinci Viraj → Son Viraj → Son Düzlük (400 m) → Bitiş (100 m)` — fazlar **mesafeye ve pist geometrisine göre** (viraj `s` aralıklarından) hesaplanır; her faz için hedef tempo bandı (v3 D-2 ve v2 Bölüm 4.1 tablosu).

## D-6. KAMERA VE GÖRSEL (Şahin Drift §7'den)
- **Takip kamerası:** atın sağrısı arkasından hafif çapraz; **look-ahead:** `focus = at.pos + yön·(v·0.35)` (≤ 6 m); yumuşatma `1−exp(−dt/0.18)` (spring-damper).
- **FOV:** `60 + 12·smoothstep(v/vTop)`; son 200 m alçak kahraman açısı; fotofiniş bullet-time (`timeScale 0.25`).
- **Sarsıntı yalnız olaylarda:** temas, kamçı, finiş (`shake = clamp(J/…,0,1)`, 18–26 Hz, 0.3 sn). Tempo yeşilde akıcı; kırmızıda çok hafif titreme.
- **Yatış (lean):** `lean = atan(v²/(R·g))` → at gövdesi ve jokey içeri eğilir (≤ 22°); kamera roll'u lean'in %20'si.
- **Toynak parçacığı:** **her toynak vuruşunda** (adım fazı olayı) çim parçası / toz; `InstancedMesh` havuz (≤ 1500). Kumda yoğun toz bulutu, çimde parça.
- **Gece:** `SpotLight` projektör direkleri + `FogExp2`; far hüzmesi additive mesh. v3 Bölüm 10 görsel hedefleri geçerlidir (PBR don, ter parlaması `roughness 0.55→0.30`, prosedürel jokey, tribün instanced seyirci).
- **Kalite kademeleri (otomatik):** 2 sn boyunca `frameTime > 20 ms` → bir kademe düş.

| Kademe | Piksel oranı | Gölge | Partikül | Seyirci | Post |
|---|---|---|---|---|---|
| Düşük | 1.0 | yok | 500 | az | yok |
| Orta | 1.5 | tek küçük harita | 1000 | orta | ACES + vignette |
| Yüksek | ≤ 2 | yumuşak | 1500 | çok | + hafif bloom |

## D-7. MODEL VE ANİMASYON (FAZ KİLİTLİ)
- Yükleme sırası (v3 Bölüm 9): `assets/models/horse_race.glb` (CC0/CC-BY, iskeletli) → three.js `Horse.glb` (CDN sırası) → prosedürel at. **Her model/ses için lisansı kontrol et**, Ayarlar → Hakkında'da kredi ver.
- İskeletli modelde `SkeletonUtils.clone()`, her at için ayrı `AnimationMixer`. Morph-target (`Horse.glb`) için ayrı kod yolu.
- **Animasyon hıza bağlı değil, fiziğin adım fazına KİLİTLİ:**
```js
// action.paused = true; her karede (interpolasyonlu faz ile):
const ph = (lerp(h.prevPhase, h.phase, alpha) + CONFIG.ANIM.phaseOffset) % 1;
action.time = ph * clip.duration / CONFIG.ANIM.stridesPerClip;
mixer.update(0);                 // yalnız pozu uygula
```
Böylece **ayak basışı = ses = toynak parçacığı** aynı saatten gelir. `stridesPerClip` modelin klibine göre ayarlanır (`Horse.glb` için başlangıç 1; ayar panelinde canlı değiştirilir). Ayar panelinde **"ayak vuruşu işaretçisi"** (toynak vuruşunda sahnede kısa flaş) ile `phaseOffset` elle senkronlanır.
- Yorgunlukta baş sallama (`D/Dmax < 0.25`), kamçıda boyun uzatma, hızda burun deliği/kulak hareketi (v3 10.1).

## D-8. SES MOTORU: OLAY TABANLI, FİZİĞE BAĞLI

### D-8.1 Mimari
Tek `AudioContext`; bus yapısı: `master → [hooves, sfx, crowd, ui]`. İlk dokunuşta `resume()` ("Dokun ve başla" ekranı). Ses düğümü sayısı ≤ 40; ses sesi havuzu. `visibilitychange`'de sustur. Ayrı kaydırıcılar: Ana / Efekt / Kalabalık / Spiker / Titreşim (`localStorage`).

### D-8.2 Manifest (alias + uzantı yedeği + sentez yedeği)
```js
const AUDIO_MANIFEST = {
  hoof_hit:   { names:['hoof_hit_1','hoof_hit_2','hoof_hit_3','hoof_hit_4'], synth:'hoof' },   // tek vuruşluk örnekler
  gallop_loop:{ names:['hoof_turf_loop','gallop_loop','hoof_sand_loop'], synth:'gallopAmbience' },
  whip:       { names:['whip','whip_crack'],        synth:'whip' },
  neigh:      { names:['horse_neigh','neigh'],      synth:'neigh' },
  crowd_loop: { names:['crowd_loop','crowd'],       synth:'crowdLoop' },
  crowd_cheer:{ names:['crowd_cheer','cheer'],      synth:'cheer' },
  bell:       { names:['bell','race_bell'],         synth:'bell' },
  gate:       { names:['gate_clank','gate'],        synth:'gate' },
  bump:       { names:['hoof_collision','thud'],    synth:'bump' },
  ui:         { names:['ui_click','ui_confirm','ui_back','levelup','win_jingle','coin'], synth:'ui' }
};
async function loadSound(ctx, spec){
  for(const n of spec.names) for(const ext of ['ogg','mp3','wav']){
    try{ const r=await fetch(`assets/audio/${n}.${ext}`); if(!r.ok) continue;
         return await ctx.decodeAudioData(await r.arrayBuffer()); }catch(e){} }
  return null;                                    // -> sentez yedeği
}
```
Her ses **bağımsız** yüklenir; biri yoksa yalnız o sentezlenir. Yükleme ekranında "N/M gerçek ses yüklendi, kalanı sentez" bilgisi.

### D-8.3 Toynak vuruşları: adım fazından olay
```js
// ctx.emitStrideEvents(h, prevPhase, phase) — sim içinde
function emitStrideEvents(h, p0, p1){
  const B=CONFIG.STRIDE.beatOffsets, wrapped = p1 < p0;
  B.forEach((off,i)=>{ if(crossed(p0,p1,off,wrapped)) EVENTS.emit('hoof',h,i); });
  if(crossed(p0,p1,CONFIG.STRIDE.breathPhase,wrapped)) EVENTS.emit('breath',h);      // dörtnalada nefes:adım ≈ 1:1
}
const crossed=(a,b,x,w)=> w ? (x>a || x<=b) : (x>a && x<=b);
```
**Ses katmanı:**
- Yalnız kameraya **en yakın `AUDIO.nearHorses` (6) at** kendi toynak olaylarını çalar (`PannerNode`, `equalpower`, mesafe azalımı). Diğerleri tek **kalabalık at gürültüsü loop'una** katkı yapar: `gain ∝ yakın at sayısı`, `playbackRate = clamp(f_ort / loopBaseHz, 0.94, 1.08)` (aralık dar → perde bozulmaz).
- Toynak örneği: `hoof_hit_*` varsa rastgele biri (tohumdan bağımsız, **ses için `Math.random` serbest**), `±%6` perde, `±%2 dB` genlik; yoksa sentez.
- **Yüzeye göre:** çim tok (alçak geçiren ~250 Hz), kum hışırtılı (~1.2 kHz), sentetik orta (~700 Hz); **ağır/yumuşak pistte** alçak geçiren 0.8× ve genlik +1.5 dB.
```js
function synthHoof(ac, t, {pist, gain=0.5, dest}){
  const dur=0.09, lpHz={CIM:250,KUM:1200,SENTETIK:700}[pist]||600;
  const nb=ac.createBuffer(1, ac.sampleRate*dur|0, ac.sampleRate), d=nb.getChannelData(0);
  for(let i=0;i<d.length;i++) d[i]=(Math.random()*2-1)*(1-i/d.length);
  const src=ac.createBufferSource(); src.buffer=nb;
  const lp=ac.createBiquadFilter(); lp.type='lowpass'; lp.frequency.value=lpHz;
  const g=ac.createGain(); g.gain.setValueAtTime(gain,t); g.gain.exponentialRampToValueAtTime(0.001,t+dur);
  const o=ac.createOscillator(); o.type='sine'; o.frequency.setValueAtTime(70,t); o.frequency.exponentialRampToValueAtTime(40,t+dur);
  const og=ac.createGain(); og.gain.setValueAtTime(gain*0.8,t); og.gain.exponentialRampToValueAtTime(0.001,t+dur);
  src.connect(lp).connect(g).connect(dest); o.connect(og).connect(dest); src.start(t); o.start(t); o.stop(t+dur);
}
```

### D-8.4 Diğer sesler
- **Start:** geri sayım bitince `bell` + `gate` (metal kapı) + toplu kişneme (`neigh`, 2–3 at, 80–250 ms kaydırmalı) + kalabalık düşük seviyede başlar.
- **Kamçı:** `whip` anında; `neighProb (%35)` olasılıkla ve `neighCd (6 s)` bekleme ile 180 ms sonra `neigh` + nal temposu geçici artmaz (adım fazı zaten hıza bağlı). "MÜKEMMEL" kamçıda ek "tık".
- **Nefes:** `breath` olayında bandpass gürültü; genlik `∝ (1 − D/Dmax)` (yorulunca ağırlaşır); son 200 m'de **kalp atışı** (`BPM = 60 + 80·(1−D/Dmax)`).
- **Kalabalık:** `gain = lerp(0.18, 0.55, ilerleme)`; **son %20 mesafede** kademeli artış; finişte `cheer` zirvesi; sürpriz/favori yenildi anında nida.
- **Temas:** `bump` (düşük olasılık/cooldown; `contact` olayı) + titreşim 12 ms.
- **Tempo bandı giriş/çıkış:** yükselen/düşen yumuşak ton; **FLOW** başlayınca perde +1 yarım ton.
- **Spiker:** `speechSynthesis tr-TR` (v3 Bölüm 12); spiker konuşurken kalabalık **duck −4 dB** (`speechSynthesis` ses grafiğine bağlanamaz; duck olay anında yapılır).
- **Haptik:** tempo yeşile giriş 8 ms, kamçı 18 ms, mükemmel kamçı 25 ms, temas 12 ms, finiş 60 ms (ayarlardan kapatılır).

## D-9. DOKUNMATİK (v3 Bölüm 13 aynen) + FİZİKLE İLGİLİ EKLER
- Sol alt **TATLI HIZLANDIRMA** (basılı), sağ alt **KAMÇI** (dokun + daralan halka), alt orta **stamina + km/s + tempo etiketi + hedef bant**, ekranın her yerinde **kaydırma = kulvar**.
- Pointer Events, çoklu dokunma, `setPointerCapture`, `pointercancel/visibilitychange`'de sıfırla, hit area ≥ 72×72 px, `<16 ms` görsel geri bildirim, 150 ms giriş tamponu, swipe eşiği 28 px veya 0.5 px/ms (dikey > yatay×%60 sayılmaz).
- **Dijital kaydırma → analog:** `steer = 1 − exp(−t/0.08)`; kulvar hedefi `nTarget ± 1.0 m`; hıza bağlı yanal ivme sınırı (`anMax`) fiziğin parçasıdır.
- **Kulvar asistanı (denge):** girdi yoksa `nTarget` en yakın tam kulvara oturur (`assist` ile ölçekli).

## D-10. AYAR PANELİ, TELEMETRİ, TESTLER (Şahin Drift §12'den)
### D-10.1 `?tune=1` canlı ayar paneli
`CONFIG.PHYS`, `STRIDE`, `PIST`, `ANIM`, `AUDIO` değerleri kaydırıcılarla; **JSON dışa/içe aktar**. **Sim ↔ Arcade** üçlü kaydırıcı: `gripScale (1.0–1.8)`, `accScale (1.0–1.3)`, `assist (0–1)`.
**Telemetri yer paylaşımı:** hız (km/s), `f` (Hz), adım boyu `L`, `D/Dmax`, `κ`, `vCorner`, `n`, `draft`, `blocked`, durum, `fps`, sim ms, **bant ve tavanlar çizimi**.

### D-10.2 `?test=1` başsız fizik testleri (konsola `console.table`)
| Test | Kabul |
|---|---|
| **T1** Determinizm: aynı tohum + girdi = aynı finiş sırası/süresi | fark ≤ 1e-6 |
| **T2** Gerçek süre uyumu: ortalama at (power≈50), `1200 Arap Kum`, `1400 İngiliz Sentetik`, `2000 Arap Çim`, `1300 İngiliz Çim`, `2000 İngiliz Kum`, `1500 Arap Kum` | gerçek derece (B-4 tablosu) ±%6; sapmayı `TIME_CALIB`'e yaz |
| **T3** Adım sıklığı/boyu: 45/55/64 km/s | f 2.0–2.5 Hz, L 5.5–7.6 m |
| **T4** D′ asla < 0 veya > Dmax; NaN yok (10⁶ tick) | geçer |
| **T5** Viraj uyumu: her pist için `R ≥ R_gerekli` | ihlal listesi (kırmızı) |
| **T6** Dış kulvar maliyeti: 3 m dışta, 2 viraj | Δd ≈ 18.8 m ±%5 |
| **T7** `?sim=1000` (oyuncusuz): favori kazanma | **%30–35**; 2. favori ≈ %20; outsider %2–6 |
| **T8** Kamçı kazancı: MÜKEMMEL vs hiç | süre farkı 0.1–0.4 s (yarışa göre); toplam oyuncu etkisi ≤ +%3.5 |
| **T9** Trafik: boxed-in at, boş koridora geçince | hız tavanı kalkar ≤ 0.8 s |
| **T10** Başsız sim süresi: 14 at × 2400 m | ≤ 1.0 ms/kare ortalama |

### D-10.3 Replay / ghost
Girdi kaydı + tohum ile fotofiniş replay'i (`bullet-time`), `?ghost=1`: aynı koşuda önceki en iyi koşunun hayaleti.

## D-11. KABUL KRİTERLERİ (hepsi çalışmalı)
- [ ] İnternet yokken menü → hipodrom → koşu → binek (3 hak) → yarış → sonuç akışı oynanır (mock veri).
- [ ] Sunucu varsa gerçek TJK programı gelir; ayrıştırma hatasında mock'a düşer; **konsolda hata yok**.
- [ ] Fizik 120 Hz sabit adım; render interpolasyonlu; **aynı koşu aynı tohum aynı sonuç** (T1).
- [ ] Hız bantları: Arap orta 48 / düzlük 56–58; İngiliz orta 55 / düzlük 64 (65) — `?test=1` T2 ±%6 içinde.
- [ ] Viraj: dış kulvar daha uzun ama daha hızlı; iç kulvar kısa ama virajda yavaş (T5, T6).
- [ ] Kapalı koridor/yan kapanma/temas çalışır; `Kapalı Koridor` rozeti tetiklenir.
- [ ] Animasyon **adım fazına kilitli**; toynak sesi, parçacık ve ayak basışı senkron (ayar panelinde işaretçi ile doğrula).
- [ ] Ses: gerçek örnek varsa kullanılır, yoksa sentez; `playbackRate` 0.94–1.08'i aşmaz; spiker `tr-TR` veya altyazı.
- [ ] Sol: kademeli hızlandırma; sağ: kamçı (5 hak, cooldown, halka); alt: stamina + km/s + tempo.
- [ ] Forma sahipten deterministik; eküri atları aynı forma.
- [ ] 360×640'ta taşma yok; FPS düşünce kalite otomatik düşer; sim ≤ 1.0 ms.
- [ ] `?tune=1`, `?test=1`, `?sim=1000` çalışır.

## D-12. UYGULAMA SIRASI (kodlayıcıya)
1. `CONFIG` + PRNG + sabit adım döngüsü + girdi kuyruğu.
2. `Track` + `pose` + `curvature` + D-5 doğrulama.
3. `HorseDynamics` (`stepHorse`, trafik, kamçı) + başsız testler T1–T10.
4. ALGO (14 faktör, v3) → `bindPhysics`; `DATA` (mock + sunucu adaptörü).
5. Render: prosedürel at/jokey (faz kilitli), pist, tribün, ışık, parçacık havuzu; sonra GLB.
6. Ses motoru (olay tabanlı) + spiker; sonra menüler/ilerleme (v3 Bölüm 2–5).
7. Ayar paneli + telemetri + kalite kademeleri.

## D-13. SON TALİMAT
> Yukarıdaki spesifikasyona göre **tek dosyalık, tam çalışır** `index.html` üret. **Fizik motorunu** (120 Hz, deterministik, CS/D′ stamina, viraj yarıçapı ↔ tutuş denklemleri, dış kulvar maliyeti, kayma akımı, temas), **adım fazına kilitli animasyon–ses–efekt** hattını, **gerçek TJK verisi adaptörünü** (mock yedekli), **v3'ün menü/ilerleme/binek sistemini** ve **ayar paneli + başsız testleri** eksiksiz yaz. Tüm sayılar `CONFIG`'ten okunsun. İş bitince `?test=1` çıktısını (T1–T10) konsola yaz ve geçmeyen testleri raporla.

=== PROMPT BİTİŞ ===

---

# BÖLÜM E — LİNKLER VE DOĞRULAMA DURUMU

### E-1. TJK verisi
| Ne | Link / kalıp | Durum |
|---|---|---|
| Günlük program PDF (özet) | `https://medya-cdn.tjk.org/raporftp/TJKPDF/2026/2026-09-06/PDFOzet/GunlukYarisProgrami/06.09.2026-%C4%B0stanbul-GunlukYarisProgrami-TR.pdf` | **[DOĞRULANDI]** (aramada içeriği görüldü) |
| Günlük program PDF (eski klasör) | `https://medya-cdn.tjk.org/raporftp/TJKPDF/2024/2024-03-15/PDF/GunlukYarisProgrami/15.03.2024-Antalya-GunlukYarisProgrami-TR.pdf` | **[DOĞRULANDI]** |
| Sonuç PDF | `https://medya-cdn.tjk.org/raporftp/TJKPDF/2024/2024-03-01/PDF/GunlukYarisSonuclari/01.03.2024-Antalya-GunlukYarisSonuclari-EN.pdf` | **[DOĞRULANDI]** |
| Sonuç PDF (özet-sonuç klasörü) | `https://medya-cdn.tjk.org/raporftp/TJKPDF/2024/2024-11-14/PDFOzetSonuc/GunlukYarisSonuclari/14.11.2024-İzmir-GunlukYarisSonuclari-EN.pdf` | **[DOĞRULANDI]** |
| Resmi program PDF | `https://medya-cdn.tjk.org/resmiprogram/2024\20240510-resmi-program-Bursa.pdf` | **[DOĞRULANDI]** |
| TJK web sitesi (program/sonuç sayfaları) | `https://www.tjk.org` (günlük program: `/TR/YarisSever/Info/Page/GunlukYarisProgrami`) | Ana alan adı doğrulandı; **alt sayfa yolu hafızadan, tarayıcıda aç ve doğrula** |

> Dikkat: PDF'ler **yalnız yarışın olduğu gün/hipodrom** için vardır; olmayan kombinasyon 404 döner (kod bunu `gunun_hipodromlari` ile yönetir).

### E-2. Ses
| Ne | Link | Lisans notu |
|---|---|---|
| Mixkit — ücretsiz at sesleri (kişneme, hızlı dörtnala) | https://mixkit.co/free-sound-effects/horse/ | **[DOĞRULANDI]** sayfa var (14 ses; Mixkit Lisansı) |
| Pixabay — at dörtnalası | https://pixabay.com/sound-effects/search/horse%20gallop/ | Arama sayfası **[hafızadan]**; her dosyanın lisansını kontrol et (Pixabay İçerik Lisansı: ticari kullanım serbest, dosyayı tek başına yeniden dağıtma yok) |
| Freesound — CC0 filtreli at dörtnalası | https://freesound.org/search/?q=horse+gallop&f=license%3A%22Creative+Commons+0%22 | Arama sayfası **[hafızadan]**; indirmek için giriş gerekir; **yalnız CC0** işaretli olanları al (CC-BY ise kredi şart) |
| Freesound — hipodrom/kalabalık | https://freesound.org/search/?q=crowd+cheer&f=license%3A%22Creative+Commons+0%22 | aynı |
| Kenney — UI/arayüz sesleri (CC0) | https://kenney.nl/assets/category:Audio | **[hafızadan]**; paket sayfasında lisansı kontrol et |
| OpenGameArt — ses arama | https://opengameart.org/art-search-advanced?keys=horse&field_art_type_tid%5B%5D=13 | **[hafızadan]**; lisans dosya bazında |

**Önerilen dosya hedefleri (`assets/audio/`):** `hoof_hit_1..4.ogg` (tek vuruş; yoksa sentez), `hoof_turf_loop.ogg` (loop; Ses promptundaki `gallop_loop.mp3` takma adı da kabul), `whip.ogg`, `horse_neigh.ogg`, `crowd_loop.ogg`, `crowd_cheer.ogg`, `bell.ogg`, `gate_clank.ogg`, `hoof_collision.ogg`, `ui_*.ogg`. Dosya **tek vuruş** değilse (uzun dörtnala kaydıysa) sadece `gallop_loop` olarak kullan; toynak olayları sentezden gelir.

### E-3. 3D model
| Ne | Link | Not |
|---|---|---|
| three.js `Horse.glb` (morph-target, düşük poli, MIT) | `https://threejs.org/examples/models/gltf/Horse.glb` · `https://raw.githubusercontent.com/mrdoob/three.js/master/examples/models/gltf/Horse.glb` · `https://cdn.jsdelivr.net/gh/mrdoob/three.js@master/examples/models/gltf/Horse.glb` | v3 dosyandan; **bu oturumda yeniden test edilmedi** — yükleme zinciri `try/catch` ile |
| three.js sabit sürüm (import map) | `https://cdn.jsdelivr.net/npm/three@0.160.0/build/three.module.js` | **[hafızadan]** sürüm 0.160.0; test et |
| Quaternius — CC0 animasyonlu hayvan paketi (OpenGameArt sayfası) | https://opengameart.org/node/66795 | **[DOĞRULANDI]** sayfa, lisans **CC0**, "5 low poly animated animals"; **içinde at/dörtnala klibi olup olmadığını indirmeden bilmiyorum** |
| Quaternius ana sayfa (güncel "animated animals" paketleri) | https://quaternius.com/ | **[hafızadan]**; paket içeriğini ve lisansı kontrol et |
| Sketchfab — indirilebilir, iskeletli yarış atı arama | https://sketchfab.com/search?q=racehorse+rigged&type=models&features=downloadable | Lisansı model bazında seç (CC0/CC-BY); CC-BY ise Ayarlar→Hakkında'da kredi |
| itch.io — düşük poligonlu at paketi (ücretsiz katman: 4 at, Idle/Walk/Run, GLTF) | https://ahmedamirdev.itch.io/amir-low-poly-horses-pack | **[DOĞRULANDI]** sayfa; **dörtnala klibi "Run"** — ticari lisans şartını sayfada oku |

> Gerçekçi yarış atı için ücretsiz + iskeletli + dörtnala klipli + açık lisanslı model **bulmak zor**; çoğu yüksek kaliteli model ücretli. Kod her üç yolu (yerel GLB → `Horse.glb` → prosedürel) destekler; **kalite kararını model dosyası verir**.

### E-4. Referans projeler (yalnız fikir; v3'teki lisans uyarıları geçerli)
`mrdoob/three.js` (GLTFLoader, AnimationMixer, SkeletonUtils) · `rrutt/HorseRaceGame` (parametrik at fizyolojisi fikri) · `fkitsantas/Horse-Racing-Game-JavaScript` (**GPL-3.0: kod alma**) · `Alperenkarslix/horseRace` (MIT; sıralama arayüzü akışı).

---

# BÖLÜM F — DÜRÜST NOTLAR (OKU)

1. **Hiçbir oyun kodu bu oturumda çalıştırılmadı.** Çalıştırılan tek şey **B-4'teki kalibrasyon hesabı** (Python) idi. Prompttaki JS/Python kodları **AI Studio'nun başlangıç iskeleti** olarak yazıldı; `?test=1` testleri (T1–T10) bunları doğrulamak içindir.
2. **Kalibrasyon örneği küçük (6 yarış).** "%1–5 uyum" cesaret verici ama istatistik değil. D-3.5'teki ≥200 yarışlık otomatik kalibrasyon bu yüzden var.
3. **Fizik sayıları [ÖNERİ]:** `a0, cornerALat, kgPerKg, Dmin/Dmax, draft, beatOffsets, grip/speed çarpanları` başlangıç değeridir. Adım sıklığı (2.1–2.4 Hz) ve nefes–adım 1:1 bilgisi **literatür hafızamdan**; bu oturumda kaynak doğrulaması yapılmadı — `CONFIG.STRIDE` ile ayarla.
4. **Pist ölçüleri (`L=420, R=105, W=24`) yer tutucu.** Gerçek hipodrom ölçüleri doğrulanmadı; D-5.1 (c) denklemi `R` yetersizse seni uyarır.
5. **PDF alan anlamları:** `Son 20` ve `Handikap` sütunlarının tam anlamı örnek satırlardan **çıkarıldı**; `Son 20` ağırlığı 0 bırakıldı. `pistDurumu` etiket adları (sağlam/yumuşak/ağır…) için resmi sözlük görmedim.
6. **TJK veri kullanımı:** otomatik indirme kullanım koşullarına tabi olabilir; önbellekle, düşük sıklıkla, yalnız kişisel/geliştirme için kullan.
7. **Referans araba oyunundaki gibi:** değer/ölçü tahminleri ±%25 hata payı taşır; **kalibrasyon turu (ayar paneli) zorunludur.** Telif: referans oyun/ses/model dosyalarını kopyalama; özgün üret veya açık lisanslı kullan, krediyi ver.
