# TJK DERBİ ARENA 3D — ULTIMATE MEGA GAME PROMPT
## Gerçek TJK yarış programı ve safkan verileriyle çalışan, fotogerçekçi, mobil öncelikli 3D jokey kariyer oyunu

**Sürüm:** Ultimate Consolidated Edition  
**Birleştirilen kaynaklar:** `TJK_DERBI_ARENA_3D_MEGA_PROMPT_v2.md`, `TJK_DERBI_ARENA_3D_MEGA_PROMPT_v3.md`, `tjk_derbi_arena_ai_studio_mega_oyun_promptu (2).md` (v4 FINAL)  
**Hedef:** Google AI Studio'da mevcut oyun projesini inceleyip geliştirmek; web/PWA olarak oynanabilen ve aynı kod tabanından Android uygulamasına paketlenebilen tam kapsamlı oyun üretmek.

**Oyunun çekirdek kimliği:** Gerçek bir TJK yarış programındaki gerçek safkanlardan birini seç, jokey koltuğuna geç, atını akıllıca yönet, yarışın akışını oku, güçlü rakipleri geç, düşük ihtimalli bir atla sürpriz yap, kazandığın XP ve PTS ile kariyerinde yüksel ve daha iyi binek seçeneklerinin kilidini aç.

---

# 0. AI STUDIO İÇİN ANA TALİMAT — ÖNCE TAMAMINI OKU

Bu belge ürün gereksinimi, teknik mimari, oyun tasarımı, veri doğrulama standardı, görsel/ses hedefi ve test sözleşmesidir. Uygulamaya başlamadan önce belgenin tamamını oku. Mevcut projeyi ve bütün dosyalarını incele; daha önce yazılmış sistemleri anlamadan rastgele dosya değiştirme.

## 0.1 Kesin üretim ilkeleri

1. **Mevcut projeyi önce analiz et.** Dosya ağacını, `package.json`, `tsconfig`, `vite.config`, mevcut `App`/`main` dosyalarını, Three.js sahne sistemini, at modelini, animasyon motorunu, TJK veri adaptörünü, sunucu uç noktalarını, kayıt sistemini ve oyun akışını incele.
2. Mevcut proje React + TypeScript + Three.js veya benzeri modüler bir mimarideyse bunu koru. Sırf kolayına geldiği için bütün projeyi tek bir devasa HTML dosyasına dönüştürme. Mevcut mimari vanilla HTML ise modüler ES Modules düzeniyle sürdür. **Tek dosya zorunluluğu, yalnızca mevcut proje teknik olarak bunu gerektiriyorsa uygulanır.**
3. Mevcut çalışan özellikleri, gerçek TJK veri bağlantılarını, at/jokey kimliklerini ve oyun kayıtlarını koru. Çalışan kodu yeniden yazmadan önce neden gerekli olduğunu belirle.
4. Yarım fonksiyon, `TODO`, boş buton, sahte sonuç, rastgele uydurulmuş gerçek at, uydurma hipodrom adı, bozuk link veya çalışmayan menü bırakma.
5. Gerçek veri yokken gerçekmiş gibi davranma. Demo verisi yalnızca açıkça **DEMO MODU** etiketiyle ve canlı veriden görsel olarak ayrılmış biçimde kullanılabilir.
6. Önce sağlam bir dikey dilim oluştur: gerçek programı yükle → hipodrom seç → koşu seç → at seç → start → oynanabilir yarış → sonuç → kariyer ödülü. Ardından görsel, hikâye ve sosyal özellikleri çalışan temele ekle.
7. Sadece ekran görüntüsü veya tasarım mockup'ı üretme. Butonlar, kontroller, veri akışı, yarış fiziği, ses, kayıt ve ekran geçişleri gerçekten çalışmalı.
8. Üretilen kodu projeye uygula; derle, çalıştır, test et ve hataları düzelt. Test edilmemiş bir özelliği test edilmiş gibi sunma.
9. Geliştirme sırasında dosyaları küçük, görev odaklı modüllere ayır. Tek bir dosyada binlerce satır kodla bütün oyunu yönetme.
10. Kritik aşamalarda mevcut davranışı bozmadığını doğrula. Özellikle TJK verisi ile yarış simülasyonu sonuçlarını birbirine karıştırma.

## 0.2 Önceki üç prompt arasındaki çelişkilerin kesin çözümü

Bu birleşik promptta aşağıdaki kararlar geçerlidir:

- **Ana oyun akışı:** Ana Menü → Günün Hipodromları → Koşular → Binek Seçimi → Start Kutusu → Yarış → Foto-Finiş/Sonuç → Kariyer Ödülü. v3/v4'ün sade akışı temel alınır.
- **Ayrı Atlar/Jokeyler sekmeleri:** Yok. Oyuncu jokeydir; atlar seçilen gerçek koşunun katılımcıları arasından seçilir. At bilgileri binek seçimi ve koşu detaylarında gösterilir.
- **Gerçek para ve gerçek bahis:** Yok. Gerçek para, gerçek bahis, bahis yatırma/çekme veya kumar mekaniği oluşturma. XP ve PTS yalnızca oyun içi ilerleme/kozmetik/erişim ekonomisidir. v2'deki bahis miktarı ve bahis sekmesi kaldırılmıştır.
- **Üç binek seçim hakkı:** Korunur. İlk sunulan üç adaydan birini seçmek hak harcatmaz; yeni aday istemek hak harcar. RASTGELE AT ayrı, isteğe bağlı risk seçeneğidir.
- **At hızları:** Eski promptlardaki Arap/İngiliz için sabit `48/55/56–58/64 km/h` değerleri doğrulanmış evrensel biyolojik gerçekler olarak kullanılmayacaktır. Bunlar eski prototipin oynanış referanslarıdır. Nihai hız modeli mesafe ve resmi yarış derecelerinden elde edilen tarihsel hızlarla kalibre edilmelidir.
- **Hız birimi:** İç hesaplamada SI birimleri kullanılacaktır: mesafe metre, süre saniye, hız m/s. Kullanıcı arayüzünde hız `km/h` gösterilecektir. `km/s` (kilometre/saniye) ifadesi hız birimi olarak kullanılmayacaktır.
- **At modeli:** Three.js örnek `Horse.glb` yalnızca yedek/demo modelidir; fotogerçekçi ana at modeli olarak kabul edilmez. Lisansı uygun, yüksek kaliteli, rig'li yarış atı modeli önceliklidir. Önceden yüklenen `HorseMeshBuilder.ts` ve mevcut rig API'leri yeni varlık entegrasyonuna uyarlanarak korunur.
- **Canlı veri:** TJK programı, koşu katılımcıları, jokey, antrenör, AGF, ganyan, koşmayan atlar ve resmi sonuçlar kaynakta mevcut olduğu ölçüde alınır. Oyun içi yarış ise gerçek katılımcılarla oynanan **simülasyondur**; gerçek TJK yarışının canlı yayın/konum takibi gibi gösterilmez.
- **Menü tasarımı:** Altın/lacivert premium kimlik korunur; ancak eski v2 alt sekme yığını yerine sade, oyun hissi yüksek, tek ana aksiyonlu lobi kullanılır.
- **Mobil ve web:** Mobil dikey 9:16 birincil tasarımdır. Masaüstünde responsive geniş görünüm ve klavye kontrolü bulunur. PWA olarak kurulabilir; Android için aynı web uygulaması Capacitor veya uygun paketleme yöntemiyle APK/AAB'ye dönüştürülebilir.

## 0.3 Tasarım ilkesi

Oyuncu şu duyguyu yaşamalı:

> “Bugünün gerçek yarış programını açtım. Koşuyu ve atları tanıdım. Doğru biniği seçtim. Startta nefesimi tuttum. Yarış boyunca tempoyu ve rakipleri okudum. Son düzlükte doğru kararları verdim. Beklenmedik bir atla favorileri geçtim. Kazandığım puanlarla yeni lisans seviyesine ve daha güçlü binek seçeneklerine ulaştım. Bir yarış daha oynamak istiyorum.”

Oyunun ana eğlencesi yalnızca atın otomatik koşmasını izlemek değildir. Oyuncu yarışa anlamlı biçimde müdahale etmeli, kararlarının sonucunu hissetmeli ve kaybettiğinde de neden kaybettiğini anlayabilmelidir.

---

# 1. ÜRÜN KİMLİĞİ, HEDEF PLATFORM VE TEKNİK YAPI

## 1.1 Ürün tanımı

**TJK DERBİ ARENA 3D**, resmi TJK yarış programı ve mevcutsa resmi safkan verilerini kullanan, gerçek para içermeyen, 3D jokey kariyer ve yarış simülasyonu oyunudur.

Oyuncu:
- Günlük yarış takvimini inceler.
- Türkiye'deki gerçek hipodromlardan o gün programı bulunan birini seçer.
- Gerçek koşulardaki katılımcı atları, jokeyleri, antrenörleri ve performans verilerini inceler.
- Lisans seviyesine açık atlardan binek seçer.
- Start çıkışını zamanlar.
- Tempo, stamina, kulvar, rakip pozisyonu ve finiş zamanlamasını yönetir.
- İsterse **AI Jokey Yardımı** veya tam otomatik AI sürüşü kullanır.
- Yarış sonunda simülasyon sıralamasını, tahmini güç/olasılıkla ve gerçek resmi sonuçla birbirinden ayrı görür.
- XP, PTS, rozet ve kariyer seviyesi kazanır.
- Daha yüksek lisansla daha güçlü/favori atların binek olarak seçilmesine hak kazanır.

## 1.2 Platform stratejisi

**Birinci hedef:** Mobil tarayıcıda hızlı açılan, dikey 9:16 oynanan, kurulabilir PWA.

**İkinci hedef:** Aynı kaynak kodundan Android uygulaması. Uygun olduğunda Capacitor benzeri katmanla Android APK/AAB üretilebilsin. Dokunmatik, ses, titreşim, güvenli alanlar, ekran yönü ve uygulama yaşam döngüsü Android'de test edilsin.

**Üçüncü hedef:** Masaüstü web. Masaüstünde oyun alanı 9:16 telefon oranında ortalanabilir veya geniş ekran için özel sinematik yarış yerleşimi kullanılabilir. Dış alan bulanık hipodrom görseli/tema ile doldurulabilir. Klavye ve fare kontrolleri desteklenir. Mobil HUD masaüstüne zorla sıkıştırılmamalıdır.

## 1.3 Teknoloji seçimi

Mevcut projenin teknoloji yığınını koru. Proje yeni kuruluyorsa şu seçenekleri değerlendir:
- TypeScript: veri modeli, algoritma ve simülasyon.
- Three.js ve GLTFLoader: 3D sahne.
- SkeletonUtils: skinned mesh çoğaltma.
- Web Audio API: ses miksajı ve mekânsal ses.
- Web Speech API: Türkçe spiker; destek yoksa altyazı.
- Pointer Events: çoklu dokunma ve fare girişleri.
- PWA manifest + Service Worker: çevrimdışı uygulama kabuğu ve dosya önbelleği.
- IndexedDB: yarış verisi önbelleği, kariyer kaydı ve büyük yerel veriler.
- localStorage: küçük ayarlar ve tercihler.
- Mevcut backend varsa onu koru. Backend yoksa TJK veri kaynağı için sunucu tarafında proxy/adaptör oluştur; tarayıcıdan doğrudan ve kırılgan veri çekmeye güvenme.

## 1.4 Önerilen modüler mimari

Mevcut proje adlandırmalarına uyarlayarak şu sorumlulukları ayrı tut:

```text
src/
  app/       App, GameStateMachine, GameSession, RouteManager
  data/      TjkApiClient, TjkProgramAdapter, TjkResultAdapter,
             TjkSchemaNormalizer, TjkDataValidator, DataProvenance, CacheRepository
  domain/    Horse, Jockey, Trainer, Race, Racecourse, RaceCondition, RaceResult
  scoring/   FeatureBuilder, HorsePowerModel, MarketProbabilityAdapter,
             WinProbabilityModel, ProbabilityCalibration, ModelDiagnostics
  simulation/ RaceSimulation, HorsePerformance, StaminaModel, RaceAI,
              LaneManager, TrafficModel, EventDirector, SimulationReplay
  player/    CareerProgression, MountPickSystem, RewardEngine,
             AchievementEngine, DailyChallengeEngine, SaveRepository
  three/     SceneManager, HorseFactory, HorseAssetLoader, HorseRigAdapter,
             JockeyFactory, TrackBuilder, RacecourseCatalog, CameraDirector,
             LightingProfiles, ParticlePool, LODManager
  audio/     AudioManager, AudioManifest, SynthFallbacks, AnnouncerTR, SubtitleQueue
  ui/        screens/, components/, RaceHUD, TouchControls, Accessibility
  tests/     fixtures/, data/, scoring/, simulation/, ui/
```

Tek `index.html` istenirse aynı sorumlulukları yorum başlıklarıyla ayır; ancak üretim kalitesi, test edilebilirlik ve hata ayıklama için modüler yapı tercih edilir.

---

# 2. GERÇEK TJK VERİ ENTEGRASYONU — EN YÜKSEK ÖNCELİK

Bu bölüm oyunun güvenilirliğinin temelidir. Yanlış hipodrom, yanlış koşu, başka yarışın at listesi veya yanlış jokey oyunun bütün değerini düşürür. Veri katmanı görsel sistemden önce doğrulanmalıdır.

## 2.1 Kaynak hiyerarşisi

Veri çekme işlemini tek bir `TjkApiClient` ve adaptör katmanı üzerinden gerçekleştir.

Öncelik sırası:
1. **Projede hâlihazırda çalışan yerel backend/API.** Varsa mevcut adresleri ve veri formatını inceleyip koru. Örnek sözleşme:
   - `GET /api/hips?date=YYYY-MM-DD`
   - `GET /api/race?date=YYYY-MM-DD&key={KEY}`
   - Gerekirse `GET /api/agf?date=YYYY-MM-DD&key={KEY}`
   - Gerekirse `GET /api/results?date=YYYY-MM-DD&key={KEY}`
2. **TJK e-Bayi JSON uç noktaları.** Önce mevcut projede çalışan gerçek endpoint ve response yapısını doğrula. Önceki promptlarda geçen yollar aday adaptörlerdir; değişmez veya resmi olarak garanti edilmiş API sözleşmesi olduklarını varsayma:
   - `https://ebayi.tjk.org/s/d/program/{YYYYMMDD}/yarislar.json`
   - `https://ebayi.tjk.org/s/d/program/{YYYYMMDD}/full/{KEY}.json`
   - `https://ebayi.tjk.org/s/d/program/{YYYYMMDD}/agf/{KEY}.json`
   - `https://ebayi.tjk.org/s/d/sonuclar/{YYYYMMDD}/full/{KEY}.json`
3. TJK'nın resmi program ve sonuç sayfaları, gerekiyorsa izin verilen/kararlı bir sunucu adaptörü üzerinden ek doğrulama kaynağıdır.
4. Son başarılı ve şeması doğrulanmış veri `IndexedDB`/backend cache üzerinden gösterilebilir; ancak **CACHE / ESKİ VERİ** etiketi ve son güncellenme zamanı gösterilmelidir.
5. Canlı veri bulunamazsa kullanıcıya **DEMO MODU** seçeneği sun. Demo veri canlı program listesine veya gerçek koşuymuş gibi karıştırılamaz.

**Önemli:** CORS, 403, 404, 429, DNS veya endpoint değişikliği gibi durumları tarayıcıdan gizlemeye çalışma. Mümkünse sunucu tarafı proxy kullan. TJK kullanım şartları, erişim politikaları, hız sınırları ve lisans koşulları kontrol edilmelidir. Gizli anahtar, oturum çerezi veya özel erişim bilgisi istemci koduna gömülmemelidir.

## 2.2 Tarih ve saat doğruluğu

- Oyun ve yarış tarihleri `Europe/Istanbul` saat diliminde değerlendirilir.
- Kullanıcı arayüzündeki tarih `YYYY-MM-DD`, endpoint formatı gerekiyorsa `YYYYMMDD` olur.
- UTC ile yerel saat karıştırılmaz.
- Program tarihi ile cihazın bugünkü tarihi ayrıştırılır.
- Geçmiş gün, bugün ve gelecek gün seçildiğinde doğru program istenir.
- Yarış saatleri kaynakta nasıl verildiyse korunur; saat dilimi bilinmiyorsa sessizce UTC varsayılmaz.
- Programda gece yarışı bilgisi varsa doğru etiketlenir.
- Veri bulunmayan tarih için gerçek dışı koşu oluşturulmaz.

## 2.3 Günlük hipodrom alanları

Aşağıdaki alan varyasyonlarını adaptörde destekle; kaynağın gerçek JSON yapısına göre kesin eşleştirme yap:
- `KEY` / `KOD` / hipodrom anahtarı
- `AD` / `SEHIR` / `YER`
- hipodromun resmi görünen adı
- ülke/şehir
- gündüz/gece bilgisi (`GECE`)
- program tarihi
- koşu sayısı ve ilk koşu saati (veriden hesaplanabilir)

Hipodrom adı, şehir, yarış tarihi ve anahtar birbiriyle çelişiyorsa kartı sessizce göstermeyip doğrulama uyarısı ver.

## 2.4 Koşu alanları

Her koşu için kaynakta bulunan alanları normalize et:
- `KOSU_NO` / `NO`
- `SAAT`
- `MESAFE`
- `PISTADI_TR` / `PIST`
- `CINSDETAY_TR` / `KOSU_ADI` / `TUR`
- `GRUP_TR` / `GRUPKISA`
- koşu şartları, yaş sınırı, cinsiyet, sıklet şartı, handikap/şartlı/maiden/Grup vb.
- ikramiye bilgisi (yalnızca doğru alan varsa)
- koşu durumu: programda, ertelendi, iptal edildi, tamamlandı vb. Kaynakta yoksa uydurma.
- pist durumu ve hava durumu yalnızca veri sağlanıyorsa.

Irk belirleme:
- Kaynak koşu tanımında Arap ifadesi geçiyorsa `ARAP`.
- Kaynak koşu tanımında İngiliz/Thoroughbred ifadesi veya resmi alan bunu gösteriyorsa `INGILIZ`.
- Sadece Arap ifadesi yok diye otomatik İngiliz ataması yapma; bilinmeyen ırkı `UNKNOWN` tut ve yarışa uygunluk doğrulaması yap.

## 2.5 Safkan/koşucu alanları

Önceki promptlarda listelenen alan adlarının farklı yazım ve tiplerini destekle:
- `NO` / `START_NO`: atın koşu numarası
- `AD`: atın resmi adı
- `YAS`: yaş, cinsiyet ve don bilgisi içerebilen metin
- `START` / `KULVAR`: start kutusu/kulvar
- `JOKEYADI`: jokey
- `ANTRENORADI`: antrenör
- `SAHIPADI` / benzeri: sahip (varsa)
- `KILO` / `KG`: taşınan sıklet
- `HANDIKAP` / `HP`: handikap puanı
- `KGS` / `ARA` / `GUN`: son koşudan bu yana gün (alanın anlamını doğrula)
- `SON6`: son altı koşu sonucu/performansı
- `SON20`: son yirmi koşu verisi veya puanı (formatı doğrula)
- `AGF1`, `AGF2` vb.: AGF yüzdesi/sıralaması
- `GANYAN`: resmi/piyasa oranı (formatı doğrula)
- `FORMA`: jokeyin eküri forma tarif metni
- `KOSMAZ`, koşmaz/çıkarıldı/çekildi/DSQ vb. durum alanları
- kaynakta mevcutsa atın resmi performans puanı, derece, pist/mesafe istatistiği, kulvar geçmişi.

### Koşmayan ve değişen katılımcılar

- `KOSMAZ=true` veya resmi olarak koşmaz/çekildi durumundaki atı **aktif yarış simülasyonuna sokma**.
- Atı veriden silip geçmişi kaybetme; kartta “Koşmuyor / Çıkarıldı” olarak göster.
- Koşan at sayısını gerçek aktif katılımcılardan hesapla.
- Jokey değişikliği, at değişikliği, son dakika çıkarılma ve koşu iptalini destekle.
- Aynı atı aynı koşuya iki kez ekleme.
- Aynı numaranın farklı koşuda bulunması normal olabilir; kimlik yalnızca at numarasından oluşturulmaz.
- At kimliği `tarih + hipodrom anahtarı + koşu no + at no + normalize at adı` gibi bileşik anahtarla oluşturulur.
- Eşleşme belirsizse isim benzerliğine göre otomatik yanlış at birleştirme; belirsizliği kullanıcıya veya loga bildir.

## 2.6 Türkçe `FORMA` metnini 3D kıyafete çevir

`parseSilk(formaStr, horseNo)` fonksiyonu oluştur.

**Renk sözlüğü:** kırmızı/al → `#dc2626`; mavi/lacivert → `#1d4ed8` / `#1e3a8a`; turkuaz → `#06b6d4`; yeşil → `#16a34a`; sarı → `#eab308`; turuncu → `#f97316`; beyaz → `#f8fafc`; siyah → `#18181b`; mor/eflatun → `#7e22ce`; pembe → `#ec4899`; bordo → `#881337`; kahverengi → `#78350f`; gri → `#64748b`.

**Desen sözlüğü:** çizgili/şeritli → dikey/yatay şerit; kareli/damalı → dama; çapraz/kuşaklı → çapraz bant; yıldızlı → yıldız deseni; benekli/puantiyeli → benek; düz → tek renk; kollu/halka kollu → kol bölgesine ayrı renk/desen; kasket/bone → başlık rengi/deseni.

Metin eksikse at numarasına göre deterministik, ayırt edilebilir renk oluştur; ancak veri eksikliği `FORMA: kaynakta yok` şeklinde görünür. Üretilen renk gerçek TJK forma bilgisiymiş gibi etiketlenmez. Üst, iki kol, kasket, göğüs/sırt numarası ve eyer örtüsü tutarlı olmalıdır.

## 2.7 Veri kökeni ve durum etiketleri

Gerektiğinde şu durumlar anlaşılır olmalı:
- `CANLI TJK`: bu oturumda kaynaktan başarıyla alınmış ve doğrulanmış güncel veri.
- `DOĞRULANDI`: kaynak yanıtı ve şema kontrollerinden geçen veri.
- `ÖNBELLEK`: daha önce alınmış, son güncellenme saati gösterilen veri.
- `DEMO`: yapay test verisi.
- `VERİ BEKLENİYOR`: henüz yüklenmedi.
- `VERİ HATASI`: veri alınamadı veya doğrulanamadı.

At kartı, hipodrom veya koşu; farklı kaynaklardan karışık ve tarih uyuşmazlığı olan alanları birleştirerek sahte bir bütün oluşturmasın. Her nesnede `source`, `retrievedAt`, `programDate`, `schemaVersion`, `isStale`, `confidence` alanları tut.

## 2.8 Şema doğrulama, cache ve hata yönetimi

- JSON parse öncesi HTTP status ve content-type kontrol et.
- Her endpoint'e timeout, sınırlı retry ve exponential backoff uygula.
- 429 durumunda agresif tekrar deneme.
- JSON alanları değişirse adapter hatası üret ve örnek response'u güvenli logla.
- Ham JSON'u (kişisel/gizli veri içermeyen) sürüm bilgisiyle sakla; normalize edilmiş canonical veriyi ayrı sakla.
- Cache anahtarları tarih ve hipodrom anahtarını içersin.
- Aynı tarih ve hipodrom için gereksiz tekrar istek atma.
- Program verisi, AGF ve sonuç verisini ayrı yenile.
- İnternet kesildiğinde cache varsa görünür biçimde göster.
- Cache yoksa Demo Modu butonu sun; kullanıcı onaylamadan demo veriye geçme.
- Kaynağın yayınlamadığı alanı sıfır, tahmini değer veya rastgele isimle doldurma.

## 2.9 Program, simülasyon ve resmi sonuç ayrımı

Üç kavramı kesin biçimde ayır:

1. **TJK resmi yarış programı:** Yarışa kaydedilmiş/declare edilmiş atların ve koşu bilgilerinin listesi.
2. **Oyun simülasyonu:** Aynı koşudaki aktif gerçek katılımcılar ve bunların verilerinden oluşturulan, oyuncu kontrolüyle ilerleyen sanal yarış.
3. **TJK resmi sonuç:** Gerçek yarış tamamlandığında TJK tarafından yayınlanan sıralama/derece.

Oyuncunun simülasyonda kazandığı yarış, TJK'nın gerçek yarış sonucunu değiştirmez. Resmi sonuç yayınlanınca ayrıca “Resmi TJK sonucu” panelinde göster; simülasyonla karşılaştır ama iki sıralamayı aynı tabloda karıştırma. TJK canlı pozisyon verisi sağlamıyorsa oyunda “gerçek zamanlı TJK canlı yarış takibi” iddiasında bulunma.

---

# 3. GERÇEK HİPODROMLAR VE PİST MODELLEME

## 3.1 Hipodrom kataloğu

Günün programından gelen hipodromlar önceliklidir. Türkiye'deki bilinen hipodromlar için görsel katalog oluşturulabilir; ancak yalnızca resmi programda o tarih için koşu varsa “Bugün yarış var” etiketi göster.

Örnek katalog kimlikleri:
- İstanbul Veliefendi
- Ankara 75. Yıl
- İzmir Şirinyer
- Adana Yeşiloba
- Bursa Osmangazi
- Kocaeli Kartepe
- Elazığ
- Diyarbakır
- Şanlıurfa
- Diğer güncel TJK yarış merkezleri

Bu liste sabit aktif program listesi değildir. Günlük aktif hipodromları API cevabı belirler.

## 3.2 Gerçek hipodrom geometrisi

Her hipodrom için ayrı `RacecourseProfile` oluştur:
- resmi ad ve şehir
- pist türleri (çim/kum/sentetik) — kaynakta/hipodrom profilinde mevcutsa
- pist çevresi/uzunluğu
- düzlük uzunluğu
- viraj yarıçapı ve eğriliği
- bariyer ve kulvar düzeni
- tribün konumu
- start noktalarının mesafeye göre konumu
- foto-finiş çizgisi
- seyirci alanları ve karakteristik bina/çatı/kule
- pist yönü
- gece projektör düzeni
- bilinen pist özellikleri ve kaynak linki

**Geometrik ölçüler doğrulanmış veri yoksa kesin ölçü diye yazılmaz.** Görsel model, ölçü kaynağı bulunana kadar “3D rekonstrüksiyon / yaklaşık görsel model” olarak tanımlanır. Gerçek hipodrom adı altında uydurulmuş yanlış yerleşim sunma.

## 3.3 Pist türü ve zemin

**Çim:** gerçekçi biçilmiş çim katmanları ve doğal renk varyasyonu; tekrarsız tile/shader veya kontrollü CanvasTexture; toynak darbelerinde çim parçacığı ve hafif toprak; kaynakta pist durumu varsa ağır/yumuşak/normal benzeri yüzey parametresi; yağış sonrası koyulaşma ve daha belirgin iz.

**Kum:** granüllü albedo, normal ve roughness; toynak darbelerinde toz; hızla geriye savrulan ince parçacık; kuru/ıslak kum görünümü yalnız gerçek pist/hava bilgisi destekliyorsa.

**Sentetik:** homojen fakat mikro detaylı sentetik yüzey; çim/kumdan farklı sürtünme ve toynak sesi; yüzey parıltısı gerçekçi ve abartısız.

## 3.4 Hava ve zaman

- Gündüz, bulutlu, gün batımı ve gece aydınlatma profilleri.
- Yarış saati ve mevcut hava verisine göre atmosfer seçimi.
- Kaynakta hava yoksa rastgele yağmur veya sis yaratıp “gerçek hava” gibi gösterme; yalnızca sergi/demo modu hava efekti kullanılabilir.
- Gece yarışında projektör direkleri, ışık hüzmeleri, yumuşak sis ve ışığa göre gölgeler.
- Gökyüzü, tribün, bariyer, çit, çim alan, padok/start kutusu ve foto-finiş kulesi detaylandırılır.

---

# 4. AT SEÇİMİ, AT ANATOMİSİ VE FOTOGERÇEKÇİ 3D KALİTE

## 4.1 Görsel hedef

Oyundaki at çizgi film, oyuncak, plastik heykel veya tüp/küre parçalarının birleşimi gibi görünmemeli. Ana model, gerçek İngiliz safkan yarış atı anatomisine dayanan yüksek kaliteli 3D karakter olmalı.

Öncelik:
1. Lisansı açıkça uygun, gerçekçi, rig'li, yarış hareket klipleri olan yüksek kaliteli `horse_race.glb` veya eşdeğer yerel varlık.
2. Modeldeki anatomik eksikleri materyal/normal/roughness, groom hair ve ek geometriyle tamamla.
3. Uygun ana model mevcut değilse mevcut prosedürel sistemi iyileştir; fakat demo modelin fotogerçekçi olduğunu iddia etme.
4. Three.js resmi örnek `Horse.glb` yalnızca yükleme yedeği, test veya uzak LOD için değerlendirilebilir; düşük poligonlu örnek modeli gerçekçi ana karakter olarak kullanma.

## 4.2 Atın anatomik hedefleri

- Uzun, atletik, fakat gerçek oranlı gövde.
- Derin göğüs kafesi ve kalp çevresi.
- Belirgin ama abartısız omuz ve skapula geçişleri.
- Güçlü sağrı/kalça ve arka bacak kasları.
- Bel ve sırt hattında doğal geçiş.
- Anatomik boyun, ense, boğaz ve gırtlak bölgesi.
- Gerçek at kafa oranı: alın, göz çukuru, elmacık/yanak, çene, burun kemiği, burun deliği ve ağız.
- Kafa ile boyun birleşimi doğal olmalı.
- Dört bacak anatomik eksenleri ve eklemleriyle doğru konumlanmalı.
- İnce tendon bölgesi ve eklemlerde doğal şekil.
- Gerçekçi fetlock, pastern, coronet ve toynak.
- Toynak açısı, taban genişliği ve arka/ön toynak farkları.
- Kulakların baş üzerindeki doğal konumu.
- Gözlerin kafa yüzeyine yerleşimi; oyuncak gibi çıkıntı yapmamalı.
- Burun ve ağız çevresinde farklı deri yüzeyi.
- Yele ve kuyruk gerçek saç kümeleri/strand sistemine benzemeli.

Geometri birleştirmelerinde açık dikiş, birbirine giren mesh, görünür kesik veya boşluk olmamalı. Model 360 derece incelendiğinde anatomik tutarlılık korunsun.

## 4.3 At donları ve görünüş varyasyonları

TJK verisinde don bilgisi bulunuyorsa normalize et: Doru, Yağız, Kır, Al, Kula, Boz ve diğer kaynak donları.

Renk, yele, kuyruk, burun, göz çevresi, alt bacak ve işaretler birbirini tamamlamalı. Donu yalnızca gövdeye tek renk materyal atayarak çözme. Beyaz alın işareti, sekiler ve beyaz ayak gibi bireysel işaretler yalnızca gerçek model/metadata varsa uygulanır; yoksa rastgele gerçek at özelliği gibi sunulmaz.

## 4.4 PBR yüzey ve tüy

- Albedo/baseColor
- Normal map
- Roughness map
- Ambient occlusion
- Uygun modelde displacement/detail normal
- Saten benzeri doğal deri yansıması; plastik clearcoat aşırılığı yok
- İnce kıl yönü shader veya texture ile görünür
- Don rengine göre kıl/deri tonları değişir
- Nefes, burun buharı, ter ve ıslaklık yalnız hareket/ortam durumuna göre kontrollü gösterilir
- Stamina azalırken roughness ve sheen değişimi kademeli olur; bütün atı yağlı/plastik göstermemeli

## 4.5 Yele ve kuyruk

- Yele, boyun hattına doğal olarak bağlanmalı.
- Yele saç tutamları tek tek değil kümeli groom/strand yaklaşımıyla oluşturulabilir.
- Kuyruk kökü, orta bölüm ve uç kısım ayrı hareket edebilir.
- Rüzgâr, hız, sıçrama ve dönüşe göre ikincil hareket.
- Hareket için spring-damper veya verlet tabanlı hafif fizik.
- Saçlar gövdeye keskin biçimde saplanmamalı; kamera arkasından da dolgun görünmeli.

## 4.6 Model yükleme ve rig kuralları

- Ana model: `assets/models/horse_race.glb` (lisans ve kaynak manifestinde kayıtlı).
- Yedek: three.js örnek `Horse.glb` (MIT; gerçekçi ana model yerine geçmez).
- Son yedek: prosedürel at.
- Skinned model klonlamada `SkeletonUtils.clone()` kullan.
- Her atın ayrı `AnimationMixer` örneği olmalı.
- Morph-target ve skinned mesh için ayrı yükleme/animasyon kod yolları.
- `Box3` ile modelin boyutu ve yönü ölçülmeli; ölçek otomatik normalize edilmeli.
- İleri yön, yer düzlemi, ayak tabanı ve orijin ortak koordinat sözleşmesiyle belirlenmeli.
- Model farklı kaynaklardan gelse de `HorseRigAdapter` ortak oyun API'sini sunmalı.
- Animasyon klipleri `Idle`, `Walk`, `Trot`, `Canter`, `Gallop`, `Sprint`, `Start`, `Turn`, `Stop` benzeri adlarla eşleştirilmeli; isim yoksa klip süre/metadata incelenmeli. İlk klibi körlemesine gallop kabul etme.
- Hız animasyon `timeScale` değeri sabit `speed/45` formülüne körlemesine bağlanmamalı. Klip gait frekansı, stride length, gerçek hız ve animasyon klibi süresi birlikte kalibre edilmeli.
- Model yüklenirken progress göster; hata halinde yedek moda geç ve kullanıcıya bildir.
- At sahneden kaldırıldığında geometry, material, texture, mixer ve event listener kaynaklarını temizle.

## 4.7 Önceden yüklenen HorseMeshBuilder.ts dosyası

Mevcut `HorseMeshBuilder.ts` dosyasında zaten:
- Catmull-Rom ve TubeGeometry anatomik geometri üretimi,
- gövde, boyun ve baş eğrileri,
- omuz/kalça kas konturları,
- bacak rig'leri ve eklemler,
- göz, burun deliği, kulak, yele ve kuyruk parçaları,
- dinamik coat shader, sweat/wetness,
- jokey alt rig'i,
- gait animasyonu ve spring physics,
- cache ve kaynak temizleme yapıları
bulunuyor.

Bu dosyayı sıfırdan silme. Yeni gerçekçi GLB modeline geçilirse `buildHorseRig()` ve `updateHorseRigAnimation()` gibi çağıran kodların sözleşmesini koruyan adaptör yaz. Yeni modelin at profili, don, forma, jokey, eyer, numara örtüsü, başlık ve ekipmanlarını almasını sağla. Mevcut prosedürel rig yedek ve düşük kalite modu olarak saklanabilir.

## 4.8 LOD / performans

- Yakın at: yüksek poligon, gölge, yüz ve saç detayı.
- Orta mesafe: orta LOD, daha az saç/partikül.
- Uzak at: düşük LOD, basit gölge, azaltılmış animasyon güncellemesi.
- Görüş dışında animasyon güncellemelerini azalt.
- Birden fazla at aynı geometry/material paylaşabiliyorsa paylaş; skinned mesh ve kişisel materyal klonlamasını doğru yönet.
- InstancedMesh'i bariyer, tribün koltuğu, bitki ve tekrar eden parçalar için kullan.
- GPU kaynaklarını temizle ve bellek sızıntısı testi yap.

---

# 5. JOKEY, FORMA, EYER VE YARIŞ EKİPMANI

## 5.1 Jokey görünüşü

- Gerçekçi yarış pozisyonu: kalça yükselmiş, gövde öne eğilmiş, dizler ata yakın, ayaklar üzengide.
- Kask, gözlük, eldiven, beyaz/saha pantolonu, parlak siyah çizme.
- Jokey vücudu atın omuz/sırt yüksekliği ve eyer pozisyonuna göre otomatik oturtulur.
- Her model boyutunda jokey havada yüzmemeli veya atın içine gömülmemeli.
- Dizginler elden gem/bit bölgesine doğru bağlanmalı.
- Kamçı/teşvik animasyonu omuz ve dirsek eklemlerini kullanmalı; kol tek parça dönmemeli.

## 5.2 Forma ve numara örtüsü

- Forma rengi/deseni TJK `FORMA` metninden ayrıştırılır.
- Gövde, iki kol ve kasket farklı kurallarla kaplanabilir.
- Eyer örtüsünde gerçek koşu numarası büyük ve okunaklı olmalı.
- Renkli numara örtüsü kaynaktaki resmi renk kuralı veya mevcut metadata doğrultusunda belirlenmeli; veri yoksa at numarası için okunaklı nötr tasarım oluştur.
- Aynı koşuda forma desenleri mümkün olduğunca ayırt edilebilir olmalı.
- At adı, jokey adı ve numarası sonuç ekranında veriyle aynı olmalı.

## 5.3 Ekipman fiziksel yerleşimi

- Eyer, kolon, dizgin, burunluk, gem ve göğüslük doğru anatomik konuma oturmalı.
- Klip sırasında ekipman mesh'leri at vücudundan kopmamalı.
- Kamera 360 derece döndüğünde kayma/çakışma olmamalı.
- Kozmetik sistemi mevcut projede varsa korunmalı; oyuncunun kozmetik seçimi gerçek TJK forma bilgisini değiştirmemeli.

---

# 6. 14 FAKTÖRLÜ AT GÜÇ PUANI VE KAZANMA OLASILIĞI

## 6.1 Temel kural: güç puanı ile kazanma yüzdesi farklıdır

Her at için iki ayrı kavram göster:
1. **Güç Puanı (0–100):** Bu koşudaki göreli performans niteliğinin özet göstergesi.
2. **Tahmini Kazanma Olasılığı (%):** Aynı koşudaki tüm aktif atlar arasındaki model olasılığı. Bütün atların olasılıklarının toplamı yaklaşık %100 olmalıdır.

Bir atın 82 güç puanı olması, %82 kazanma ihtimali olduğu anlamına gelmez. İkisini UI'da ayrı göster.

## 6.2 Özellikler

v4 promptunda verilen 14 temel faktörü başlangıç feature set'i olarak kullan:

| Özellik | Anlam | Başlangıç önceliği |
|---|---|---:|
| `hp` | Resmi handikap/HP | +0.30 |
| `form` | Son 6 koşunun alan büyüklüğü ve koşu sınıfına göre normalize performansı | +0.45 |
| `win6` | Son 6 koşuda galibiyet oranı | +0.20 |
| `top3_6` | Son 6 koşuda ilk 3 oranı | +0.15 |
| `trend` | Son koşuların gelişme/düşüş eğilimi | +0.10 |
| `kilo` | Koşuda taşıdığı sıkletin koşu şartlarına göre etkisi | -0.10 |
| `kgs` | Son koşudan beri geçen gün ve dinlenme uygunluğu | -0.15 |
| `gate` | Start kulvarının bu pist/mesafedeki geçmiş avantajı | -0.05 |
| `age` | Yaşın ırk, cinsiyet ve mesafe bağlamındaki etkisi | -0.05 |
| `s20` | Son 20 koşu/puan geçmişi (format doğrulanırsa) | +0.10 |
| `surf` | Çim/kum/sentetik yüzey uyumu | +0.10 |
| `rating` | Kaynaktaki resmi veya geçmişe dayalı performans rating'i | +0.40 |
| `jock` | Jokeyin aynı ırk/mesafe/pist/grup bağlamındaki istatistiği | +0.15 |
| `trn` | Antrenörün aynı bağlamdaki istatistiği | +0.10 |

Bu ağırlıklar **başlangıç öncelikleridir**, istatistiksel gerçek veya değişmez katsayı değildir. Geçmiş yarış verisiyle backtest yaparak kalibre et. Ağırlıkları değiştirirken test metriklerini kaydet.

## 6.3 Veriyi doğru yorumlama

- Son 6 derece metnini yalnızca karakter sayarak puanlama.
- Birincilik `1`, ikincilik `2` vb. ise düşük sayı daha iyidir; ancak koşu dışı kalma, diskalifiye, start alamama, bitirememe ve geçersiz kayıtlar ayrı kategoridir.
- Sıralamayı koşudaki at sayısı ve yarış sınıfına göre normalize et.
- Eski yarışın mesafesi, pisti, ırkı, grup seviyesi, yaş/handikap koşulu ve tarihi varsa kullan.
- Son koşulara zaman ağırlığı ver; yeni performans daha etkili olabilir fakat tek sonuca aşırı ağırlık verme.
- `SON20` alanının gerçekten puan mı, sıra dizisi mi, metin mi olduğunu response örneklerinden doğrula.
- Kilo etkisini tüm koşular için sabit doğrusal ceza yapma; koşu türü ve atın geçmiş taşıma performansıyla değerlendir.
- `KGS` değerini “22 gün kesin ideal” diye kabul etme. 22 gün, önceki prompttan gelen başlangıç varsayımıdır; gerçek veriyle test edilmelidir.
- Kulvar avantajı pist/hipodrom/mesafe/koşu yönüne özgü tarihsel veri gerektirir. Veri yoksa nötr ağırlık ver.
- Jokey/antrenör istatistiği mevcut değilse uydurma başarı yüzdesi üretme; özellik nötr kabul edilir ve model güveni düşürülür.
- Atın yüzey/mesafe geçmişi yoksa uyum puanı sıfır değil “bilinmiyor” olarak ele alınmalı; belirsizlik kaydedilmelidir.
- Aynı istatistiği hem `hp` hem `rating` olarak iki kere sayma. Korelasyon/feature importance incelemesi yap.

## 6.4 Normalizasyon

- Sayısal özellikleri tip/ölçek/aykırı değer kontrolünden geçir.
- Tarihsel veri yeterliyse ırk, mesafe bandı, pist ve yarış sınıfı kohortlarında normalize et.
- Sadece aynı koşudaki 8–14 at arasında z-score kullanmak küçük/benzer alanlarda dengesiz sonuç yaratabilir. Robust z-score, winsorization veya tarihsel cohort standardizasyonu kullan.
- Standart sapma sıfırsa z-score sıfır kabul edilir.
- Eksik veri, varsayılan değer ve veri kalitesi ayrı alanlarda tutulur.
- Z-score: `z = (x - median_or_mean) / robust_scale`; kullanılan yaklaşım config içinde açıkça yazılsın.
- Sadece yarış alanı içindeki sıralamaya göre normalize edilecek özelliklerde tie ve küçük örneklem güvenli şekilde işlenmeli.

## 6.5 Başlangıç ağırlıkları ve güç puanı

v4'teki başlangıç ağırlıklarını konfigürasyona aktar:

```ts
const PRIOR_W = {
  hp: 0.30, form: 0.45, win6: 0.20, top3_6: 0.15,
  trend: 0.10, kilo: -0.10, kgs: -0.15, gate: -0.05,
  age: -0.05, s20: 0.10, surf: 0.10, rating: 0.40,
  jock: 0.15, trn: 0.10
};
```

Ağırlıkları işaret yönü ve feature tanımıyla kontrol et. Negatif ağırlık kullanılan özellikte normalize feature değerinin yüksek olması gerçekten dezavantaj anlamına gelmelidir.

```ts
linearScore = sum(weight[k] * normalizedFeature[k]);
powerScore = round(100 * sigmoid(calibratedScale * linearScore + calibratedBias));
```

`calibratedScale` ve `calibratedBias` backtest ile belirlenebilir. Model kalibrasyonu yoksa skor “ön değerlendirme” olarak gösterilmeli.

## 6.6 Kazanma olasılığı ve piyasa bilgisi

- Model olasılığı, yarışa katılan aktif atlar arasında `softmax(score / temperature)` veya uygun kalibre edilmiş multinomial/Plackett-Luce yaklaşımıyla hesaplanır.
- `temperature`, yarış alanı sayısı ve model kalibrasyonuna göre belirlenir.
- Olasılıkların toplamı %100 olmalı; yuvarlama hatası kontrollü düzeltilir.
- AGF yüzdesi ve ganyan oranı piyasa sinyalleridir; model özelliğiyle aynı şey değildir.
- Ganyan ondalık oran ise implied probability `1 / odds` ile başlanabilir; bütün aktif atlar için normalize edilmelidir.
- AGF payı doğrudan pazar payı formatındaysa yüzdeyi normalize et.
- AGF ve ganyan aynı piyasa bilgisini yansıtabileceğinden ikisini bağımsız iki tam ağırlıkla üst üste ekleme.
- Model tahmini ve piyasa verisi açıkça ayrı kolonlarda yer alır.
- Başlangıçtaki `70% model + 30% piyasa` yaklaşımını yalnızca başlangıç config'i olarak test et. Piyasa verisi taze/güvenilir ise ağırlığı artırılabilir; eksik/gecikmişse azaltılır. Bu ağırlık tahmin metriklerine göre belirlenmelidir.
- Model tarafından üretilen oran “Model oranı” diye etiketlenir; TJK Ganyan verisi gibi gösterilmez.
- Piyasa verisi hiç yoksa model-only tahmin hesapla ve bunu bildir.

Örnek:
```ts
pModel = softmax(logits);
pMarket = normalizeMarket(agfOrOdds); // yalnız güvenilir ve geçerli ise
pFinal = blendAndCalibrate(pModel, pMarket, dataConfidence, marketFreshness);
```

## 6.7 Olasılık kalibrasyonu ve test

Sadece 1000 rastgele yarışta favori %35 kazansın diye modelin olasılığını zorla ayarlama. Gerçek koşu geçmişinde Brier score, log loss, calibration curve, top-1 accuracy, top-3 coverage, favori/sürpriz bucket kalibrasyonu ve yarış alanı büyüklüğüne göre kalibrasyon ölç.

1000 veya daha fazla simülasyonlu test ayrıca oyun simülasyonunun beklenen dağılımını ölçer; gerçek dünya tahmin başarısının yerine geçmez. Favorilerin her zaman kazanması yasak; ancak favori kazanma oranı için sabit %30–35 hedefi evrensel doğru kabul edilmez. Tarihsel örneklem ne gösteriyorsa model kalibrasyonu onu izler.

## 6.8 Belirsizlik ve açıklanabilirlik

At kartında güç puanı, tahmini kazanma olasılığı, risk seviyesi (Favori/Dengeli/Sürpriz), model güveni (Yüksek/Orta/Düşük), en güçlü 2–3 faktör, en önemli risk faktörü ve veri güncelliği göster.

Örnek açıklama: “Son koşu formu ve bu mesafedeki geçmiş performansı olumlu. Ancak bugün taşıdığı sıklet ve dış kulvar dezavantaj yaratabilir.”

Veri eksikse: “Jokey istatistiği alınamadı; bu nedenle tahmin güveni sınırlı.” gibi doğrudan açıklama sun.

---
# 7. YARIŞ SİMÜLASYONU VE FİZİK MOTORU

## 7.1 Simülasyon ilkeleri

- Sabit zaman adımlı simülasyon kullan: hedef `1/60 s`; render döngüsü simülasyondan bağımsız olabilir.
- Fizik hesaplarında metre, saniye ve m/s kullan.
- UI hızını gerektiğinde `km/h = m/s × 3.6` dönüştür.
- Yarış mesafesi gerçek programdaki metre değeridir.
- Her yarış için seed kaydet; aynı seed, aynı başlangıç durumu ve aynı kullanıcı girdisiyle tekrar oynatılabilir.
- Rastgele form sapması her at için sınırlı ve kayıtlı olmalı; yarışın ortasında sonuca göre gizli değişmemeli.
- Gerçek katılımcı listesi dışında yeni at ekleme. Demo modunda farklı.
- Simülasyonun yarış sonucu TJK resmi sonucu değildir.
- Lastik bant/rubber-band yok. Rakipler oyuncu yakalasın diye gizli hız kazanmasın.

## 7.2 Gerçekçi performans modeli

Her at için şu parametreleri üret:
- base ability
- start acceleration
- early pace
- cruising speed
- stamina capacity
- fatigue curve
- sprint reserve
- response to pace
- turn efficiency
- surface efficiency
- traffic response
- race style
- variability/confidence

**Sabit hız tablosunu gerçek performans verisi olarak kullanma.** Yarış mesafesi, önceki derece, pist, yarış sınıfı ve atın performans geçmişi üzerinden beklenen yarış süresi/hız aralığı oluştur. Tarihsel hız yoksa ırk/mesafe için yalnızca ayarlanabilir prototip bandı kullan ve bu parametreleri oyun dengesi amaçlı tahmini değer olarak işaretle.

Önceki promptlardaki eski referanslar:
- Arap: orta bölüm yaklaşık 48 km/h ve son düzlük 56–58 km/h
- İngiliz: orta bölüm yaklaşık 55 km/h ve son düzlük 64 km/h

Bu rakamları genel ve her koşuda geçerli gerçekler olarak kullanma. Gerçek TJK derece arşivleriyle karşılaştır; ırk, mesafe, pist ve sınıf bazında ayrı kalibre et. Oyun içinde hız sınırı kullanılıyorsa `CONFIG` üzerinden değiştirilebilir ve test raporunda görünür olmalı.

## 7.3 At yarış stili

Atları performans verisi ve yarış geçmişine göre sınıflandır:
- `KAÇAK`: başlangıçta ön sıraları hedefler.
- `ÖN GRUP`: liderin hemen arkasında pozisyon alır.
- `ORTA`: tempoyu dengeli takip eder.
- `BEKLEME`: ilk bölümde enerjisini koruyup son bölümde sprint yapar.
- `SÜRATLİ KAPANIŞ`: son bölümde güçlü hızlanır.

Stil, atın gerçek geçmişi yoksa düşük güvenle tahmin edilir; kesin gerçek gibi sunulmaz.

## 7.4 Yarış fazları

Mesafeye göre 6–8 faz oluştur:
1. Start ve çıkış
2. İlk pozisyon alma
3. İlk viraj/ilk düz bölüm
4. Orta mesafe tempo yönetimi
5. Son viraja yaklaşma
6. Son virajdan çıkış
7. Son 400 m sprint
8. Son 100 m ve finiş

Her fazın uzunluğu yarış mesafesine göre hesaplanır. 1200 m ve 2400 m koşuda aynı faz sürelerini/mesafelerini sabit kullanma.

## 7.5 Tempo kadranı

Oyunun ana mekaniği:

> “Tempoyu tut, atı yorma, doğru anda hamle yap.”

- Yarım daire/kompakt tempo göstergesi.
- İbre anlık hızı gösterir.
- Yeşil bant hedef tempo; sarı tolerans, kırmızı aşırı düşük/yüksek tempo.
- Hedef bant atın özellikleri, yarış mesafesi, stil, faz ve yorgunluk durumuyla değişir.
- Yeni fazda bant kısa süre parlar, spiker ve görsel rehberlik verir.
- Yeşil bölgede geçirilen süre Tempo Skorunu artırır.
- Seri/streak göstergesi artar; arka arkaya iyi tempo “FLOW” durumunu açar.
- Yeşil tempo stamina tüketimini azaltır.
- Kırmızı yüksek tempo stamina tüketimini artırır.
- Kırmızı düşük tempo pozisyon kaybı riskini artırır.
- Oyuncuya yanlış tempo yüzünden hangi kaybı yaşadığı gösterilir.

Örnek model:
```ts
drainRate =
  baseDrain
  * pow(max(currentSpeed, epsilon) / max(targetSpeed, epsilon), 2.0)
  * zoneMultiplier
  * fatigueCurve(distanceRatio)
  * surfaceFactor;
stamina = clamp(stamina - drainRate * dt, 0, staminaMax);
```

Çarpanlar gerçek dışı ani çöküş oluşturmamalı. Düşük stamina hız tavanını aşamalı düşürmeli.

## 7.6 Tatlı hızlandırma

- Sol alt büyük buton; basılı tutulduğunda hedef hız kademeli artar.
- Tek dokunuşla kontrolsüz hız sıçraması olmaz.
- Bırakıldığında at hedef ritmine yumuşak döner.
- Basma süresi, opsiyonel pointer pressure ve atın tempo toleransı ile kademeli etki.
- Uzun süre aşırı basılı tutulursa stamina tüketimi artar.
- Oyuncuya “fazla yüklendin”, “tempoyu koru”, “şimdi hamle zamanı” gibi bağlamsal feedback ver.

## 7.7 Kamçı / finiş teşviki zamanlama mekaniği

- Sağ alt buton, 5 kullanım hakkı ve yaklaşık 1.6 saniye cooldown başlangıç config'i.
- Etki özellikle son 400 m'de artar; yarış mesafesi ve at stamina'sına göre zaman penceresi ayarlanır.
- Buton çevresinde ritim/zamanlama halkası.
- Doğru pencere: `MÜKEMMEL`, yakın pencere: `İYİ`, hatalı pencere: `ZAYIF`.
- Mükemmel: geçici sprint katkısı ve tatmin edici haptic/ışık/ses.
- Erken kullanım: stamina/tempo cezası; aşırı tekrar spam'i önle.
- Stamina çok düşükken etkinlik azalır.
- Jokey sağ kol animasyonu ve ekipman hareketi senkron olsun.
- Bu mekanik oyun içi bir sinyal/teşvik animasyonudur; hayvana zarar veren veya şiddet içeren görsel anlatım kullanma.

## 7.8 FLOW sistemi

- 3 saniye kesintisiz yeşil bantta kalınca FLOW açılır.
- Ekran kenarında ince altın parıltı, ritim sesi, hafif titreşim.
- FLOW hız/stamina bonusu küçük ve sınırlandırılmış olsun (ör. +%0.6 hız ve düşük stamina maliyeti; ayarlanabilir).
- FLOW kazanmak oyuncunun becerisiyle ilişkili olmalı; atın doğal kabiliyetini tamamen ezmemeli.

## 7.9 Kulvar yönetimi

- Sağa/sola swipe veya açık yön tuşları.
- Tek swipe tek kulvar değiştirir.
- Değişim ease/spring ile yaklaşık 0.35 s içinde gerçekleşir.
- Dış kulvar virajda daha uzun yol ve enerji maliyeti doğurabilir.
- İç kulvarda rakip/engel varsa `boxed-in` riski oluşur.
- Rakibin yanına geçmek için yeterli boşluk yoksa atların mesh'leri iç içe geçmez.
- Minimum yanal güvenlik mesafesi pist genişliğine göre belirlenir; önceki `0.9` birim değeri ancak koordinat ölçeği uygunsa kullanılır.
- Oyuncuya “içeride kapandın”, “dışarıda boşluk var”, “virajı geniş alıyorsun” açıklamaları göster.

## 7.10 Start çıkışı

- Start kutusu sahnesi, kapı animasyonu, atın nefesi, jokeyin hazırlanması.
- `3-2-1` geri sayım ve zil.
- Oyuncu doğru zaman aralığında dokunursa “Mükemmel Çıkış” bonusu.
- Erken dokunma/reaksiyon cezası küçük ve anlaşılır olsun.
- İlk 3 yarışta mini eğitim göster; sonrasında ayarlardan tekrar açılabilir.

## 7.11 AI rakipler

Rakip AI yalnızca güç puanına göre sabit çizgide ilerlemesin. Şunları simüle et:
- start reaksiyonu
- yarış stili
- hedef pozisyon
- tempo tutma
- stamina yönetimi
- kulvar seçimi
- önünde at olduğunda yol arama
- son viraj atağı
- finiş sprinti
- trafik yoğunluğu
- atın performans değişkenliği

Basitleştirilmiş yapı:
```ts
pace = styleCurve[horse.style][racePhase];
fatigue = fatigueResponse(horse.stamina, horse.staminaMax);
traffic = trafficModel.getPenalty(horse, fieldState);
surface = surfaceResponse(horse, trackCondition);
noise = seededBoundedVariation(horse.seed, simulationTime);
speed = clamp(
  horse.baseSpeed * pace * fatigue * traffic * surface * (1 + horse.dayForm + noise),
  horse.minSpeed,
  horse.maxSpeed
);
```

AI stilleri: erken liderlik kuran; liderin arkasında bekleyen; iç kulvarı kollayan; dıştan uzun sprint yapan; son 400 m'yi bekleyen; kapalı koridordan çıkmaya çalışan.

AI davranışları gözle görünür ve spiker tarafından anlatılabilir olsun. Ancak oyuncuyu kaybettirmek/kazandırmak için yarış sırasında gizli güç ayarı yapılmasın.

## 7.12 AI Jokey Yardımı ve otomatik sürüş

Kullanıcı için üç mod sun:

1. **Manuel Jokey:** Tüm tempo, kulvar ve finiş kararlarını kullanıcı verir.
2. **AI Yardımcı Jokey:** Sistem tempo bandı, stamina, kulvar ve kamçı için öneri verir; kontrol kullanıcıda kalır.
3. **AI Otomatik Sürüş:** AI rakiplerle aynı kurallara bağlı şekilde oyuncu atını yönetir. Oyuncu isterse yarışın herhangi bir anında manuel kontrole geçebilir.

AI sürüş:
- Tahmini yarış olasılığına ve atın stiline göre strateji seçer.
- Staminayı korur, trafik boşluğu arar, son düzlük hamlesini zamanlar.
- Kullanıcıya yarış sonunda AI'nın karar özetini gösterir.
- AI sürüş, manuel oyuncudan haksız derecede güçlü olmamalı; zorluk seviyesiyle dengelenmeli.
- Otomatik sürüş ödülleri tamamen anlamsız hale gelmemeli; fakat manuel beceriye özel başarımlar da bulunmalı.

---

# 8. OYUNCU KONTROLLERİ VE MOBİL OYNANABİLİRLİK

## 8.1 Başparmak dostu HUD

Dikey ekran 9:16 tasarlanır:
- Üst sol: anlık sıra, lider bilgisi.
- Üst sağ: kalan metre, mini pist ilerleme.
- Üst orta: ilk 4 atın forması/numarası ve fark.
- Alt orta: stamina barı, anlık hız (km/h), tempo etiketi ve hedef bant.
- Sol alt: Tatlı Hızlandırma (basılı tut).
- Sağ alt: Kamçı/zamanlama.
- Ekran swipe: kulvar değiştirme.
- Alt/orta altyazı bandı: canlı spiker.
- Ekrandaki kritik metinler yarış görüntüsünü kapatmayacak.

Kontroller en az 72×72 CSS px dokunma hedefi veya eşdeğer geniş hit-area kullanmalı. Kritik butonların görseli küçük olabilir ancak dokunma alanı büyük olmalı.

## 8.2 Pointer Events ve çoklu dokunma

Yalnız Pointer Events kullan: `pointerdown`, `pointermove`, `pointerup`, `pointercancel`.

Kurallar:
- `touch-action: none` yalnız yarış kontrol alanında; bütün uygulamada menü kaydırmalarını gereksiz yere kilitleme.
- `user-select: none`.
- Basılan kontrol için `setPointerCapture`.
- `pointercancel`, pencere odağı kaybı ve `visibilitychange` anında basılı tüm kontrolleri sıfırla.
- Sol başparmak hızlandırma + sağ başparmak kamçı + gerekirse swipe aynı anda çalışabilmeli.
- Kontrol gecikmesi hedefi görsel feedback için 1 frame'den az; oyun simülasyon girişi sonraki sabit tick'te güvenli uygulanır.
- Kamçı cooldown bitimine çok yakın dokunuşlar için en fazla 150 ms input buffer kullanılabilir.
- Swipe yatay eşik yaklaşık 28 px veya hız 0.5 px/ms; dikey hareket belirginse yanlış kulvar değişimi oluşturma.
- Aynı swipe olayından iki kez kulvar değiştirme.
- Android/iOS çentik ve alt gezinme alanı `safe-area-inset-*` ile korunur.
- Pull-to-refresh, çift dokunma zoom ve bağlam menüsü yalnız oyun ekranında uygun şekilde yönetilir; erişilebilirlik ve tarayıcı davranışları tüm uygulamada bozulmamalı.

## 8.3 Masaüstü kontrolleri

Örnek klavye:
- `W` / `Space`: tempo yükselt
- `Shift`: finiş teşviki
- `A` / `D` veya `←` / `→`: kulvar
- `Esc`: duraklat
- `R`: tekrar/yeniden başlat (onaylı)

Fare ile ekrandaki butonlar da çalışmalı. Tuşlar ayarlardan yeniden eşlenebilir. Kullanıcı metin alanına odaklıyken kısayollar çalışmamalı.

## 8.4 Eğitim ve kontrol kolaylığı

İlk girişte kısa, atlatılabilir eğitim:
1. At seçimi ve güç/olasılık farkı.
2. Start zamanlama.
3. Tempo kadranı.
4. Stamina.
5. Kulvar.
6. Finiş hamlesi.
7. Sonuç ve ödül.

Ayrıca “Basitleştirilmiş Kontrol” modu: ekranda daha az gösterge, daha geniş tempo bandı, AI önerileri ve daha toleranslı giriş zamanı. “Usta” modda bant daralır ve trafik daha zor hale gelir.

---

# 9. KARIYER, LİSANS, BİNEK SEÇİMİ VE ÖDÜL EKONOMİSİ

## 9.1 Kariyer fikri

Oyuncu Çırak Jokey olarak başlar. Yarış kazanır, XP toplar, PTS biriktirir, lisans yükseltir ve daha güçlü/favori atların binek olarak seçilmesine hak kazanır.

Oyuncu her zaman seçtiği gerçek koşunun gerçek katılımcı atlarından biner. Kariyer sistemi TJK programında yer almayan uydurma atı gerçek koşuya ekleyemez.

## 9.2 Lisans seviyeleri

| Seviye | Ünvan | Açılış şartı | Açık güç yüzdeliği | Grup erişimi |
|---|---|---|---|---|
| 1 | Çırak | Başlangıç | %35–65 | Handikap / Maiden / Şartlı (programın izin verdiği ölçüde) |
| 2 | Stajyer | 3 galibiyet + 600 XP | %25–75 | Açık yarışlar |
| 3 | Jokey | 10 galibiyet + 2.000 XP | %15–85 | Grup 3 |
| 4 | Usta | 25 galibiyet + 6.000 XP | %10–92 | Grup 2 |
| 5 | Şampiyon | 50 galibiyet + 15.000 XP | %0–100 | Grup 1 ve tüm uygun binekler |

- Lisans seviyesi kalıcıdır; düşmez.
- Grup erişimi gerçek koşunun şartlarına ve atın uygunluğuna tabidir.
- Lisans gerçek yarış koşullarını değiştirmez; yalnızca oyun içi seçim hakkını yönetir.
- Kilitli atlar listede görünebilir; açıkça “Seviye 4 gerekli” yazar.

## 9.3 Üç aday / üç yenileme hakkı

- Seçilen koşudaki oyuncunun lisansına açık aktif atlardan 3 aday göster.
- İlk üç adaydan birini seçmek ücretsizdir.
- “Yenile” yeni bir 3'lü aday grubu getirir ve 1 seçim hakkı harcar.
- Toplam 3 yenileme hakkı.
- Haklar biterse uygun havuzdan orta yüzdelikte bir at otomatik önerilir.
- `RASTGELE AT` ayrı bir seçenek; lisansına açık atlardan seçer ve risk bonusu verir.
- Adaylar rastgele değil, aynı koşuda gerçekten bulunan ve koşan atlardan seçilir.
- Tekrar eden aday gösterimini mümkün olduğunca engelle.
- Oyuncu seçtiği atı; jokey, kilo, kulvar, son 6, HP, stil, power, win probability ve risk etiketleriyle karşılaştırabilir.

## 9.4 Daha iyi binek erişimi ve PTS kullanımı

Kazandıkça daha iyi atlara erişim oyun motivasyonunun ana parçasıdır:
- XP lisans seviyesini yükseltir.
- Galibiyet sayısı lisans koşuludur.
- PTS oyun içi harcanabilir para birimidir.
- PTS ile binek seçiminde ek aday yenileme, scouting raporu, sezonluk lisans kartı, kozmetik eyer/kişisel aksesuar, at bakım teması veya görsel öğeler açılabilir.
- Daha yüksek güçteki gerçek atları seçebilmek için lisans ve gerekirse oyun içi erişim maliyeti kullanılabilir; ancak bu maliyet oyuncunun gerçek koşudaki atı satın aldığı anlamına gelmez.
- PTS ile satın alınan avantajlar tahmini sonucu otomatik kazandırmamalı.
- Kalıcı performans upgrade'i varsa küçük, sınırlandırılmış ve dengeyi bozmayan olmalı; ör. stamina/ritim/sprint parametrelerine toplam +%1–3 gibi kontrollü tavan.
- Oyuncunun daha güçlü atı seçmesi için öncelik **kariyer başarısı ve lisans** olmalı; PTS destekleyici erişim/kozmetik ekonomisi olsun.
- Gerçek para satın alma ve bahis yoktur.

## 9.5 XP ve PTS ödül formülü

Ödül oyuncuyu sürpriz atla kazandığında daha fazla ödüllendirmeli; ancak sonsuz/istismar edilebilir kazanç yaratmamalı.

Örnek başlangıç:
```ts
const placementXP = { 1: 100, 2: 60, 3: 40, 4: 25, 5: 15, other: 5 };
riskMultiplier = clamp(
  1 + 0.75 * sqrt(max(0, medianWinProbability - selectedHorseWinProbability)
                  / max(medianWinProbability, 0.015)),
  1.0, 1.8
);
tempoMultiplier = 1.0 + clamp(tempoScore / 100 * 0.25, 0, 0.25);
surpriseBonus = selectedHorseWinProbability < 0.08 && finishPosition === 1 ? 0.50 : 0;
randomMountBonus = usedRandomMount ? 0.15 : 0;
streakMultiplier = clamp(1.0 + streak * 0.05, 1.0, 1.5);
earnedXP = round(placementXP[finishPosition] * riskMultiplier * tempoMultiplier
                 * (1 + surpriseBonus + randomMountBonus) * streakMultiplier);
```

Bu yalnız ilk oyun dengesi formülüdür. Çok yüksek oranlı atla kazanma ödülü daha yüksek olmalı; fakat olasılık 0'a yaklaştığında sonsuz çarpan yaratmamalı. Risk katsayısı yarış başlamadan önce hesaplanıp kilitlenmeli. Yarış içi manipülasyon ödül katsayısını değiştirememeli.

PTS, XP'den ayrı hesaplanabilir: yarışa katılım, derece, iyi tempo, sürpriz başarısı, günlük görev, rozet ve sezon hedefi. XP lisansı ilerletir; PTS harcanabilir oyun ekonomisidir.

## 9.6 Seri ve başarım

- Üst üste galibiyet serisi: ör. x1.1 → x1.5.
- Seri kaybı oyuncuyu oyundan soğutacak kadar cezalandırıcı olmamalı.
- İsteğe bağlı seri koruma bileti yalnız oyun içinde kazanılabilir.
- Rozetler: Ağır Top (kazanma olasılığı <%5 olan atla kazan); Sürpriz Avcısı (<%8 ihtimalli atla kazan); Metronom (yarışın %90'ını tempo bandında geçir); Fotofiniş Ustası (çok küçük farkla kazan); Kapalı Koridor (boxed-in durumundan çıkıp kazan); Hat-trick (üç galibiyet üst üste); Hipodrom Gezgini (farklı hipodromlarda kazan); Usta Finiş (zamanlama penceresinde birden fazla mükemmel hamle); AI'ya Karşı Usta (AI sürüşünü manuel sürüşle yen).
- Başarım koşulları ölçülebilir ve tekrar test edilebilir olmalı.

## 9.7 Günlük/haftalık görevler ve sezon

Örnek günlük görevler:
- 3 yarış tamamla.
- Tempo skorunu 80+ yap.
- En az bir kez mükemmel start al.
- Düşük ihtimalli bir atla ilk 3'e gir.
- İki farklı pist türünde yarış.
- Bir yarışı AI yardımı açıkken bitir.

Haftalık etkinlikler: Usta Jokey Kupası, Sürpriz At Gecesi, Uzun Mesafe Mücadelesi, Sprint Serisi, Hipodrom Turu.

Gerçek TJK programı dışındaki turnuva/etkinlikler **oyun içi kurgusal etkinlik** olarak etiketlenir; TJK'nın resmi etkinliğiymiş gibi sunulmaz.

---

# 10. OYUN SENARYOLARI VE SÜRÜKLEYİCİ İÇERİK

## 10.1 Kariyer hikâyesi

Oyuncuyu yalnızca yarış listesine bırakma. Kısa, tempolu ve atlanabilir bir kariyer hikâyesi sun:
- İlk gün: Çırak Jokey, temel kontroller, ilk binek seçimi.
- İlk galibiyet: mentorun tebriki, ilk rozet ve lisans ilerlemesi.
- İlk sürpriz: düşük olasılıklı atla favorileri geçme.
- İlk büyük hipodrom yarışı: yeni pist, tribün, daha kalabalık saha.
- Usta Jokey aşaması: güçlü rakip jokeyler ve daha zorlu tempo bandı.
- Şampiyonluk hedefi: sezon finali/Derbi kupası.

Mentor ve rakip jokey karakterleri oyunun kurgusal karakterleri olabilir. Gerçek jokeylerin adına uydurma hikâye, söz veya kişilik atfetme.

## 10.2 Yarış senaryosu çeşitliliği

Her koşu, gerçek at gücü/stili ve saha büyüklüğüne göre farklı akış üretebilmeli:
- kaçak liderin tempoyu yükselttiği koşu
- favorilerin birbirini takip ettiği taktik mücadele
- bekleme atının son düzlükte dıştan geldiği koşu
- iç kulvarda kapanma/boşluk arama
- son 200 metrede iki güçlü at arasında yakın mücadele
- liderin stamina kaybetmesi
- oyuncunun erken hızlanıp son bölümde zorlanması
- düşük ihtimalli atın doğru stratejiyle sürpriz yapması
- kalabalık saha, trafik ve kulvar kararı

Senaryo başlığı ve spiker, gerçek simülasyon state'inden üretilmelidir. Önceden yazılmış “sürpriz geliyor” cümlesini rastgele söyleyip sonuca uymayan anlatım yapma.

## 10.3 Yarış yönetmeni

`EventDirector` yarış boyunca olayları takip eder:
- start başarısı
- liderlik değişimi
- ilk viraja yaklaşma
- tempo fazı değişimi
- boxed-in
- dış kulvardan atak
- liderin yorulması
- son 400 m
- son 200 m
- fotofiniş ihtimali
- sürpriz atın yükselişi
- finiş sonucu

Aynı olay aynı yarışta tekrar tekrar tetiklenmesin. Spiker, kamera, ses, altyazı ve haptic bu olayın tek bir event ID'sine bağlı çalışsın.

## 10.4 Seyirci ve atmosfer

- Tribün doluluğu, bayraklar, ışık, pist görevlileri, start ekibi, foto-finiş kulesi gibi detaylar.
- Seyirciler için `InstancedMesh`/impostor kullan.
- Animasyonlar uzaktan basit, yakında daha belirgin.
- Son 400 m'de ses ve tribün animasyonu kademeli yükselir.
- Sürpriz galibiyette seyirci coşkusu, konfeti/ışık ve podyum sahnesi.
- Atmosfer oyunun okunabilirliğini boğmamalı.

## 10.5 Yarış sonu tekrar izleme

- Yarışın önemli anlarını kaydet: start, kulvar değişimleri, kamçı, liderlik değişimi, son 400 m, finiş.
- Sonuçtan sonra kısa otomatik özet veya tekrar oynatma sun.
- Replay aynı seed ve input kayıtlarıyla deterministik üretilebilmeli.
- Kullanıcı isterse yarışın tamamını veya kritik anları izleyebilmeli.
- Tekrar izlemede kamera serbest döndürülebilir; performans nedeniyle kalite seviyesi düşürülebilir.

---

# 11. PREMIUM MENÜ, GÖRSEL TASARIM VE KULLANICI DENEYİMİ

## 11.1 Tasarım dili

Ana kimlik:
- Derin gece laciverti `#050914`
- Altın `#F5C451`
- Daha koyu altın `#B8860B`
- Neon turkuaz/mavi `#38BDF8`
- Buzlu cam paneller ve hafif blur
- İnce kenarlıklar, derinlik, kontrollü glow
- Başlık fontu: Barlow Condensed / Rajdhani / benzeri sportif font
- Gövde: Inter / system-ui fallback
- Türkçe karakterler eksiksiz görünmeli.

Görsel kalite basit kutular, düz gradient panel yığını veya standart admin dashboard gibi olmamalı. Profesyonel spor oyunu lobisi tasarla.

## 11.2 Ana menü / Lobi

- Arka planda canlı 3D hipodrom sahnesi; atlar düşük hızda geçebilir.
- Oyuncu profil kartı: jokey seviyesi, XP ilerleme halkası, PTS, galibiyet, seri.
- Gün/tarih seçici: bugün, önceki/sonraki program günü.
- Büyük ana CTA: `YARIŞA GİR`.
- “Bugünün programı” kartları; yalnız programı doğrulanan hipodromlar.
- Son yarış özeti ve günlük görev ilerlemesi.
- Tek ekranda çok fazla kartla kalabalık yapma.
- Oyuncunun bir sonraki anlamlı aksiyonu belirgin olmalı.

## 11.3 Hipodrom seçimi

Kart:
- resmi hipodrom adı ve şehir
- o gün yarış var/yok
- koşu sayısı
- ilk koşu saati
- pist türü özeti (koşuların verisine göre)
- gündüz/gece rozeti
- karakteristik 3D görsel/thumbnail
- veri durumu etiketi

Sadece veri kaynağında bulunan hipodromları günlük listeye koy. Sabit katalog kartı ancak arşiv/hipodrom rehberinde gösterilir.

## 11.4 Koşu listesi

Her koşu kartında:
- koşu numarası ve saati
- mesafe
- pist
- Arap/İngiliz
- sınıf/grup/koşu şartı
- aktif at sayısı
- koşu durumu
- veri güncelliği
- oyuncunun lisansına uygun at sayısı
- tahmini zorluk seviyesi

Kart açıldığında koşunun tamamı ve at listesi gösterilir. Koşu sırası ve verinin sıralaması değiştirilmez.

## 11.5 Koşu analizi ve binek seçimi

- Üstte hipodrom/koşu özeti.
- At kartlarında: koşu numarası, at adı, yaş/don/ırk, jokey, antrenör, kilo, kulvar/start, HP, son 6, AGF/ganyan (yalnız kaynakta mevcut ve güncelse), güç puanı, kazanma olasılığı, risk seviyesi, model güveni ve forma renkli numara göstergesi.
- Seçim hakkı göstergesi `●●●`.
- `YENİLE`, `RASTGELE AT`, `BİN / START AL`.
- Kilitli atlar görünür ama seçilemez; kilit nedeni gösterilir.
- At kartını açınca detaylı analiz ve 3D önizleme.
- Karşılaştırma modunda en fazla 3 at yan yana göster; mobilde yatay kaydırmalı.

## 11.6 Start ekranı

- Seçilen at ve jokey 3D yakın çekim.
- Start kutusu numarası.
- At nefesi/kulak hareketi.
- Kısa eğitim/strateji ipucu.
- Geri sayım, start zili, kapı açılışı.
- İyi çıkış mini testi.
- Başlangıçta aşırı uzun bekleme yok; kullanıcı isterse atlayabilir.

## 11.7 Yarış ekranı

- 3D pist ana alanı.
- Minimal ama kolay okunan HUD.
- Atın konumu ve rakipler net.
- Yarış kontrol butonları başparmağa yakın.
- Stamina, km/h, tempo, kalan mesafe ve sıra doğru.
- Spiker altyazısı okunur, kısa ve görüntüyü kapatmayan yerde.
- İstendiğinde HUD sadeleştirilebilir.
- Yarış sırasında menüye kaçışla simülasyonun istemsiz devam etmesi engellensin; duraklatma kontrolü açıkça gösterilsin.

## 11.8 Foto-finiş ve sonuç

- Finiş çizgisi kamera açısı.
- Kısa bullet-time (ör. 0.25x) yalnız görsel gösterim; simülasyon sonucunu değiştirmez.
- 1.2 saniyelik gerilim beklemesi opsiyonel ve kullanıcı tarafından atlanabilir.
- Podyumda ilk üç.
- Oyuncu atı belirgin.
- Yarış simülasyon sırası, derece ve fark.
- Seçilen atın başlangıç tahmini olasılığı.
- Oyuncu tempo skoru, FLOW süresi, start kalitesi, kamçı zamanlaması, kulvar kararları.
- XP, PTS, sürpriz bonusu, seri, seviye ilerlemesi.
- Varsa resmi TJK sonucu ayrı panelde.
- `TEKRAR OYNA`, `KOŞULARA DÖN`, `ANA MENÜ`.
- Kullanıcıya tek satırlık yarış analizi: “İlk 800 m fazla hız kullandın; son 200 m stamina kaybı yaşandı.”

## 11.9 Animasyon ve geçiş

- Ekran geçişleri 120–220 ms aralığında, akıcı.
- Kart açılma/kapanma hareketleri hızlı.
- Altın glow çok sınırlı; neon ışık her yere yayılmasın.
- Skeleton loader ve veri yükleme progress'i.
- Boş ekran yerine açıklayıcı empty state.
- Hatalı veri halinde kullanıcıyı kilitlemeyen hata ekranı ve tekrar dene aksiyonu.
- Küçük ekranlarda metin kırpılmasın; kart içerikleri kontrollü scroll olsun.

---

# 12. KAMERA, IŞIK VE POST-PROCESSING

## 12.1 Kamera yönetmeni

`CameraDirector` yarış fazına göre kamera seçsin:
- Start öncesi geniş sinematik plan.
- Start anında kısa kamera hareketi.
- Yarışta atın arkasından hafif çapraz takip.
- Rakip ata atak anında kısa cutaway.
- Virajda pist eğrisiyle uyumlu takip.
- Son 400 m'de kamera yaklaşır.
- Son 200 m'de alçak hero angle, FOV kontrollü 60→72.
- Finişte çizgi hizalı foto-finiş kamerası.
- Sonuçta podyum kamerası.

Kamera spring-damper ile yumuşatılır. Ani sıçrama ve rahatsız edici aşırı camera shake kullanma. Hareket bulanıklığı ve FOV etkileri erişilebilirlik ayarlarından azaltılabilir.

## 12.2 Işık

- Gündüzde fiziksel tabanlı güneş yönü ve yumuşak gölgeler.
- Gün batımında sıcak key light.
- Gece yarışında projektör spotları ve yumuşak volumetric görünüm.
- At gövdesinde kas/deri detayını ortaya çıkaran rim light.
- ACES tonemapping veya projede kullanılan tutarlı tone mapping.
- Renkler don ve forma detaylarını boğmamalı.

## 12.3 Post-processing

- İnce vignette.
- Foto-finişte hafif depth-of-field.
- Son düzlükte kenar hız çizgileri.
- Mobil düşük kalite modunda bloom ve pahalı efektleri kapat.
- Chromatic aberration gibi rahatsız edici efektler kapalı veya minimum.
- Motion blur gerçek konum/ışık bilgisini bozmasın.

---

# 13. SES MOTORU VE GERÇEK SES EFEKTLERİ

## 13.1 AudioManager

`assets/audio/` manifest'i oluştur. Harici sample dosyaları varsa gerçek ses kullan; dosya yoksa Web Audio sentez yedeğine düş. Dosya yokken “gerçek ses yüklendi” gibi bilgi gösterme.

Önerilen dosyalar:
- `ui_click.ogg`, `ui_confirm.ogg`, `ui_back.ogg`, `ui_tab.ogg`
- `levelup.ogg`, `win_jingle.ogg`, `coin.ogg`
- `gate_clank.ogg`, `thud.ogg`
- `hoof_turf_loop.ogg`, `hoof_sand_loop.ogg`, `hoof_synthetic_loop.ogg`
- `whip.ogg`, `crowd_loop.ogg`, `crowd_cheer.ogg`, `bell.ogg`
- `horse_breath.ogg`, `horse_snort.ogg`, `wind_race.ogg`

Yalnızca lisansı doğrulanmış CC0, public domain veya gerekli atıf koşulları yerine getirilebilen varlıkları kullan. Lisans ve kaynakları `assets/manifest.json` ve Ayarlar → Hakkında sayfasında listele. Harici sesleri doğrudan hotlink etme; mümkünse yerel projeye indirip statik servis et.

## 13.2 Ses katmanları

- Menü ambiyansı
- UI tık/onay/geri
- Start zili
- Start kapısı metal sesi
- Dörtnala nal sesleri
- Pist türüne göre nal/zemin farkı
- Jokey kıyafet/ekipman foley
- Kamçı/teşvik sesi
- At nefesi ve burun sesi
- Tribün uğultusu
- Son 400 m tezahürat artışı
- Finiş coşkusu
- Galibiyet/ödül jingle'ı
- Menüye dönüş ve ödül sesleri

## 13.3 Dinamik ses

- Nal sesi hızı atın hızına göre değişsin.
- Çim, kum ve sentetikte farklı filtre/katman kullan.
- Yakındaki atlar daha yüksek, uzaktakiler daha düşük duyulsun.
- Three.js konumları ile Web Audio `PannerNode` mekânsal ses.
- Tribün seviyesi yarışın heyecanı/konumu ile artsın.
- Son 200 m'de düşük frekanslı kalp atışı kullanılabilir; rahatsız edici olursa ayardan kapansın.
- Tempo yeşil giriş/çıkış tonları kısa ve tatmin edici.
- Mükemmel start/kamçıda özel onay sesi.
- Aynı ses aynı frame içinde onlarca kez tetiklenmesin; ses yoğunluğu limiter kullan.

## 13.4 Web Audio yedekleri

- Nal: kısa noise burst + low-pass + 70→40 Hz sinüs/kick bileşeni; BPM hızla ölçeklenir. Çim daha tok, kum daha hışırtılı.
- Kamçı: kısa high-pass noise ve hızlı frequency sweep.
- Start zili: iki sinüs bileşeni, yaklaşık 880/1320 Hz; süre yaklaşık 0.6 s.
- Kapı: metalik square/bandpass noise, kısa decay.
- Tribün: pink/brown noise + bandpass 600–1200 Hz; ses seviyesi kontrollü.
- UI: kısa, yumuşak tonal click.
- Mükemmel zamanlama: hafif yükselen crystal tick.

Sentez sesi gerçek kayıt gibi tanıtılmaz; fallback sesidir.

## 13.5 Otomatik oynatma ve ayarlar

- Tarayıcı autoplay kısıtını yönet: ilk kullanıcı etkileşiminde `AudioContext.resume()`.
- iOS/Android için “Sesleri etkinleştir” ilk açılış ekranı.
- Ana ses, efekt, tribün, spiker ve titreşim ayrı ayarlanır.
- Ayarlar kayıt altına alınır.
- Sekme arka plana geçtiğinde sesi kıs ve yarış simülasyonunu güvenli şekilde duraklat.
- Ses dosyası decode edilemezse oyun kilitlenmez.

---

# 14. TÜRKÇE CANLI SPİKER VE OYUN İÇİ KOÇ

## 14.1 Spiker

Web Speech API'de `tr-TR` sesi bul:
- `getVoices()` yüklenmesini bekle.
- `tr-TR`, ardından `tr` içeren uygun ses seç.
- Ses yoksa altyazı tek başına çalışır.
- Aynı anda yalnızca bir konuşma.
- Öncelikli olay son düzlük/finiş ise düşük öncelikli konuşmayı kes.
- Cümleler 3–5 varyasyonlu olsun; aynı kalıp tekrar tekrar kullanılmasın.
- `rate` ve `pitch` yarış heyecanına göre kontrollü artırılsın.
- Altyazı 3–4 sn görünür; önemli olayda daha uzun kalabilir.

## 14.2 Spiker yalnızca simülasyon durumunu anlatmalı

Spiker şunları RaceSimulation'dan alır: gerçek simülasyon sıralaması, at adı ve jokey adı, kalan mesafe, boy farkı, kulvar, stamina ve atak, oyuncunun tempo durumu, kapanma/boşluk, son viraj ve finiş.

Örnek cümleler:
- Start: “Start verildi! [At] kapıdan iyi çıktı, [At] iç kulvarda yerini aldı!”
- Orta: “Liderlik [At]'ta, hemen dışında [At] baskıyı artırıyor!”
- Oyuncu: “[Oyuncu Atı], [Jokey] yönetiminde temposunu koruyor!”
- Kapanma: “[Oyuncu Atı] içeride kapandı; dışarıda boşluk arıyor!”
- Son düzlük: “Son viraj dönüldü! Dış kulvardan [At] güçlü geliyor!”
- Son 100 m: “Son yüz metre! [At] ve [At] arasında nefes kesen mücadele!”
- Finiş: “Çizgiyi geçti! Simülasyon yarışını [Kazanan] kazandı!”
- Sürpriz: “Büyük sürpriz! Düşük olasılıklı [At], güçlü rakiplerini geride bıraktı!”

Finiş cümlesi “TJK gerçek yarışını kazandı” dememeli; oyun simülasyonu sonucu olduğunu doğru ifade et.

## 14.3 AI Yarış Koçu

Yarış öncesi ve sonrası koç şu soruları yanıtlamalı:
- Bu atın güçlü yönü ne?
- En önemli risk faktörü ne?
- Yarışın hangi bölümünde tempo korumalı?
- At kaçak mı bekleme mi?
- Start kulvarı ve trafik riski ne?
- Oyuncu hangi kontrol hatasını yaptı?
- Bir sonraki yarışta neyi değiştirmeli?

Öneriler veriyle gerekçelendirilir. “Bu at kesin kazanır” gibi garanti ifadeler kullanma.

---

# 15. HAPTIC, ERİŞİLEBİLİRLİK VE KULLANICI KONFORU

- Tempo yeşile girdiğinde kısa 8 ms titreşim (cihaz destekliyorsa).
- Kamçı 18 ms.
- Mükemmel kamçı 25 ms.
- Finiş 60 ms.
- Hepsi ayarlardan kapatılabilir.
- Haptic API desteklenmiyorsa hata vermeden devam et.
- Yazı boyutu ayarlanabilir.
- Renk körlüğü için yeşil/sarı/kırmızı yanında ikon/desen/etiket kullan.
- Spiker altyazısı ve önemli ses olayları görsel karşılık taşımalı.
- Motion blur, camera shake, flash/glow yoğunluğu azaltılabilmeli.
- Basitleştirilmiş kontroller ve otomatik jokey modu erişilebilirlik seçeneği olsun.

---

# 16. KAYIT, ÇEVRİMDIŞI ÇALIŞMA VE UYGULAMA DURUMLARI

## 16.1 SaveManager

Kaydet:
- oyuncu adı/rumuzu (lokal)
- lisans seviyesi
- XP
- PTS
- galibiyet ve yarış sayısı
- seri
- rozetler
- görev ilerlemesi
- ayarlar
- açılmış binek erişimleri
- seçilen kontrol modu
- son yarış özeti
- replay seed/input kaydı (limitli)

Save şeması sürüm numarası taşımalı. Eski kayıtlar yeni sürüme göç ettirilmeli; bozuk save halinde yedek/varsayılan profil oluşturulmalı. Kayıt kaybını önle.

## 16.2 Offline davranışı

- Uygulama kabuğu, menü ve yerel varlıklar önbelleğe alınabilir.
- Son başarılı TJK programı cache'den gösterilebilir, tarih ve saat bilgisiyle.
- Canlı veri yoksa cache eskiyse “Önbellekteki veri” etiketi.
- Kullanıcı isterse Demo Modu'nda oynayabilir.
- Demo verisi gerçek TJK koşularına eklenmez.
- Canlı veri geri geldiğinde yeniden senkronizasyon yapılır.
- Yarış ortasında internet kesilirse simülasyon durmadan devam edebilir; sonuç ve kayıt yerel tutulur.
- Resmi sonuç kontrolü internet geri geldiğinde tekrar denenir.

## 16.3 PWA/Android

- Manifest: isim, ikonlar, tema rengi, standalone display, portrait orientation.
- Service Worker: app shell ve izin verilen yerel varlıklar.
- Güncelleme bildirimi; aktif yarış ortasında zorla reload yapma.
- Android geri tuşu: yarışta önce pause confirmation; menüde bir önceki ekrana dön.
- Ekran uyanık tutma API desteklenirse yarış boyunca kullanılabilir; kullanıcı ayarıyla kapatılabilir.
- Safe area, tam ekran, durum çubuğu ve ses odak yönetimi test edilir.
- Capacitor kullanılırsa haptics/audio/status bar/screen orientation pluginleri platform kontrolünden geçirilir.
- Android uygulaması için ayrı kaynak kodu değil, aynı oyun mantığı kullanılmalı.

---

# 17. GÜVEN, ETİKETLEME VE TELİF

- Oyun, TJK'nın resmi ürünü değildir; gerekli haklar alınmadıysa “TJK ile resmi bağlantısı bulunmayan yarış simülasyonu” açıklaması koy.
- TJK logosu, resmi görseller, at fotoğrafları, pist fotoğrafları ve yarış kayıtları kullanım hakları doğrulanmadan kopyalanmamalı.
- Her model, texture, ses ve font için kaynak/lisans manifest'i tut.
- Üçüncü taraf modellerin lisansını sadece “ücretsiz indirilebilir” olduğu için açık lisans sayma.
- CC0, MIT, CC-BY ve diğer lisansların koşullarına uy.
- GPL lisanslı örnek projelerin kodunu kopyalama; mimari fikirden ilham alınabilir ancak lisans yükümlülüklerini ihlal etme.
- Oyuncu hesabı zorunlu değil; lokal kariyerle oynanabilir.
- Gerçek para, gerçek bahis ve bahis operatörüne yönlendirme bulunmaz.

---

# 18. TEST VE KALİTE GÜVENCE SİSTEMİ

Kod tamamlandı demek için aşağıdaki testlerin tamamı uygulanmalıdır.

## 18.1 Veri testleri

- [ ] Bugün için program varsa doğru hipodromlar geliyor.
- [ ] Geçmiş ve gelecek tarih seçimi doğru çalışıyor.
- [ ] Hipodrom key ile koşu programı eşleşiyor.
- [ ] Koşu sayısı ve koşu sırası kaynağa uyuyor.
- [ ] Mesafe, pist, ırk, grup ve saat alanları doğru parse ediliyor.
- [ ] At adları ve numaraları doğru.
- [ ] Jokey ve antrenör isimleri doğru.
- [ ] Kilo, HP, kulvar, yaş ve son 6 verisi doğru.
- [ ] `KOSMAZ` / çekilen at aktif yarıştan çıkarılıyor ama kartta durumu gösteriliyor.
- [ ] Forma renk/desen ayrıştırma çalışıyor.
- [ ] AGF/ganyan verisi varsa doğru kaynağa bağlı.
- [ ] Eksik alan uydurulmuyor.
- [ ] Cache ve stale etiketi çalışıyor.
- [ ] Demo veri canlı veri olarak görünmüyor.
- [ ] Resmi TJK sonucu simülasyon sonucu ile karıştırılmıyor.

## 18.2 Algoritma testleri

- [ ] 14 feature doğru yönde çalışıyor.
- [ ] Son 6 performans sonucu doğru yorumlanıyor.
- [ ] Eksik veri model güvenini düşürüyor.
- [ ] HP ve rating çift sayılmıyor.
- [ ] AGF/ganyan normalize ediliyor.
- [ ] pModel/pMarket/pFinal ayrımı doğru.
- [ ] Bütün kazanma olasılıkları toplamı %100.
- [ ] Güç puanı ile kazanma olasılığı ayrı.
- [ ] Olasılık kalibrasyonu Brier/log-loss raporu veriyor.
- [ ] Tarihsel backtest veri sızıntısı (gelecek bilgiyi geçmişe katma) içermiyor.
- [ ] Yarış simülasyonunda her atın yalnız bir bitiş pozisyonu var.
- [ ] Simülasyon seed'i replay için saklanıyor.

## 18.3 Oynanış testleri

- [ ] Start testi doğru zamanda bonus veriyor.
- [ ] Sol hızlandırma basılı tutma ile kademeli.
- [ ] Bırakınca hız yumuşak şekilde düşüyor.
- [ ] Tempo kadranı fazlara göre değişiyor.
- [ ] Yeşil/sarı/kırmızı bölgeler stamina ve pozisyonu etkiliyor.
- [ ] FLOW doğru koşulda açılıyor.
- [ ] Kamçı 5 hak, cooldown ve ritim halkası ile çalışıyor.
- [ ] Erken kamçı cezası işliyor.
- [ ] Kulvar geçişi akıcı.
- [ ] Boxed-in algılanıyor ve çıkış mümkün.
- [ ] AI stilleri farklı ve anlaşılır.
- [ ] AI otomatik sürüş kazanmak için hile yapmıyor.
- [ ] Rubber-band yok.
- [ ] Yarış simülasyonu sonucu seed/input ile tekrar üretilebiliyor.
- [ ] Foto-finiş sırası gerçek simülasyon mesafesine göre hesaplanıyor.

## 18.4 Kariyer testleri

- [ ] 3 aday sunuluyor.
- [ ] Yenileme hakları doğru tüketiliyor.
- [ ] Haklar bitince otomatik uygun at öneriliyor.
- [ ] Rastgele at yalnız açık havuzdan.
- [ ] Kilitli at lisans gereği seçilemiyor.
- [ ] XP ve PTS ayrı hesaplanıyor.
- [ ] Düşük kazanma olasılıklı atla galibiyet daha yüksek risk bonusu veriyor.
- [ ] Ödül çarpanı sonsuza çıkmıyor.
- [ ] Seviye/galibiyet eşiği doğru.
- [ ] Kayıt yenileme ve göç çalışıyor.

## 18.5 Görsel ve performans testi

- [ ] 360×640 CSS viewport.
- [ ] 390×844 viewport.
- [ ] 412×915 viewport.
- [ ] Android Chrome gerçek cihaz.
- [ ] iOS Safari destekleniyorsa gerçek cihaz.
- [ ] Masaüstü Chrome/Edge.
- [ ] 3D at ön, yan, arka ve 3/4 açıdan incelendi.
- [ ] Atın gövdesi, kafa, bacak, toynak, yele ve kuyrukta mesh hatası yok.
- [ ] Ekipman atın içine gömülmüyor.
- [ ] Jokey üzengide ve dizginleri tutuyor.
- [ ] Atlar birbirinin içinden geçmiyor.
- [ ] LOD geçişleri fark edilir şekilde patlamıyor.
- [ ] Mobil cihazda 60 FPS hedefi, düşük cihazda stabil 30 FPS.
- [ ] Dinamik kalite düşürme ve geri yükseltme çalışıyor.
- [ ] GPU bellek sızıntısı yok.
- [ ] Arka plana geçince yarış ve ses güvenli pause oluyor.

## 18.6 Ses ve etkileşim testi

- [ ] Sample sesleri yüklenirse gerçekten çalıyor.
- [ ] Sample yoksa synth fallback devreye giriyor.
- [ ] Ses fallback olduğu UI'da belirtiliyor.
- [ ] `tr-TR` spiker varsa çalışıyor.
- [ ] Spiker yoksa altyazı çalışıyor.
- [ ] Aynı cümle/olay spam olmuyor.
- [ ] Haptics destekli cihazda çalışıyor.
- [ ] Multi-touch sol tempo + sağ kamçı çalışıyor.
- [ ] `pointercancel` sonrası takılı buton kalmıyor.
- [ ] Android geri tuşu beklenen davranışta.

---

# 19. GELİŞTİRME AŞAMALARI — AI STUDIO UYGULAMA PLANI

Projeyi tek seferde kontrolsüz biçimde dönüştürme. Aşağıdaki aşamaları sırayla uygula; her aşamada çalışan yapı bırak.

## Aşama 1 — Mevcut proje analizi
- Dosya ağacını ve kullanılan teknolojiyi çıkar.
- TJK data adapter'ını, endpoints ve response örneklerini incele.
- `HorseMeshBuilder.ts` ve at animasyon sistemini incele.
- Mevcut ekranları ve oyunun açılma akışını tespit et.
- Eksik ve bozuk alanları listele.
- Çalışan özellikleri kaydet; silme.

## Aşama 2 — Veri doğrulama katmanı
- TJK program ve koşu adaptörünü düzenle.
- JSON normalizasyonu ve şema doğrulama kur.
- At, jokey, antrenör, pist, mesafe, grup ve tarih eşleşmesini doğrula.
- Cache ve demo/live ayrımı ekle.
- Önce gerçek günlük programı ekranda doğru gösterdiğini doğrula.

## Aşama 3 — Model ve yarış dikey dilimi
- Mevcut gerçekçi model varlıklarını kontrol et.
- HorseFactory/GLB adapter kur.
- HorseMeshBuilder yedeğini koru.
- Bir koşuda en az 6–14 atı sahnede göster.
- Doğru pistte starttan bitişe oynanabilir bir simülasyon çalıştır.

## Aşama 4 — Güç puanı ve olasılık modeli
- 14 özellikleri doğru parse et.
- Veri kalitesi/confidence ekle.
- Power score ve win probability ayrımı yap.
- Piyasa verisini opsiyonel blend et.
- Backtest ve simülasyon testi ekle.

## Aşama 5 — Kontrol ve yarış AI'sı
- Tempo, stamina, kulvar, kamçı, start, rakip AI.
- AI Yardımcı Jokey ve AI Otomatik Sürüş.
- Race replay/seed.
- Oyuncu performansını açıklayan sonuç raporu.

## Aşama 6 — Kariyer ve ekonomi
- 3 aday/3 yenileme hakkı.
- Lisans seviyesi.
- XP/PTS.
- Sürpriz bonusu.
- Görev/rozet/seri.
- PTS harcama ve binek erişimi dengesi.

## Aşama 7 — Grafik, ses ve hikâye
- Fotogerçekçi at/hipodrom materyalleri.
- UI polish.
- Kamera yönetmeni.
- Gerçek sample sesler ve synth fallback.
- Türkçe spiker ve AI koç.
- Kariyer hikâyesi ve etkinlikler.

## Aşama 8 — PWA/Android ve kalite
- PWA kurulum.
- Offline cache.
- Android paketleme hazırlığı.
- Gerçek cihaz testleri.
- Performans ve bellek testleri.
- Son hata düzeltmeleri.

Her aşama sonunda değişen dosyaları, çalıştırılan testleri, başarısız testleri ve bilinen eksikleri listele. Sonraki aşamaya geçmeden kritik hataları düzelt.

---

# 20. SON KESİN AI STUDIO TALİMATI

Şimdi mevcut oyun projesini ve bu belgenin tamamını esas alarak **TJK DERBİ ARENA 3D'yi üretim kalitesinde, gerçek TJK yarış programı verileriyle çalışan, oynanabilir ve sürükleyici bir mobil/web 3D oyun** seviyesine yükselt.

Aşağıdaki şartlardan hiçbirini atlama:

1. Önce bütün mevcut kaynak dosyaları incele; özellikle TJK veri bağlantısı, `HorseMeshBuilder.ts`, at rig/animasyonları, yarış kontrolü, `App`/UI ve server dosyalarını analiz et.
2. Var olan proje mimarisini koru ve gerektiğinde modülerleştir. Çalışan veri bağlantılarını veya oyun sistemlerini sebepsiz yere silme.
3. TJK'dan gelen gerçek tarih, hipodrom, koşu, mesafe, pist, ırk, at, jokey, antrenör, kilo, HP, kulvar, son 6, AGF ve ganyan bilgilerini mümkün olan alanlarda doğru kullan.
4. Canlı veri, cache ve demo verisini açıkça ayır. Demo veriyi gerçek gibi gösterme. Kaynakta olmayan at/jokey/koşu/sonuç uydurma.
5. TJK resmi yarış programı ile oyun simülasyonu sonucunu birbirine karıştırma. Oyun simülasyonu gerçek TJK katılımcılarıyla oynanan sanal yarıştır.
6. 14 faktörlü güç puanını ve kazanma olasılığını birbirinden ayır; eksik veriyi ve model güvenini göster; olasılıkları kalibre et.
7. Favori, dengeli ve sürpriz atların risk/ödül dengesini kur. Düşük ihtimalli atla galibiyet daha fazla XP/PTS kazandırsın, ancak ödül sistemi sonsuz çarpan üretmesin.
8. Üç binek seçim hakkı, lisans kilidi, PTS ekonomisi, rozet, seri, günlük görev, sezon ve kariyer ilerlemesini uygula.
9. Gerçekçi ve yüksek kaliteli at anatomisi, rig, yele/kuyruk, PBR doku, jokey, forma ve ekipman üret. Basit silindir/küre oyuncak at görünümünü kabul etme.
10. Gerçek hipodromların ve pist türlerinin görsel/oyun etkilerini doğru veriyle oluştur. Doğrulanmamış geometriyi resmi ölçü gibi gösterme.
11. Yarışta tempo kadranı, stamina, kademeli hızlandırma, start zamanlaması, kulvar, traffic/boxed-in, finiş teşviki, farklı AI at stilleri ve AI Jokey modları çalışsın.
12. Kullanıcının oyun kontrolü kolay, başparmak dostu ve tatmin edici olsun. Aynı anda çoklu dokunma; masaüstünde klavye/fare kontrolü de çalışsın.
13. Canlı Türkçe spiker, altyazı, AI yarış koçu, gerçek sample sesler, Web Audio fallback ve haptic geri bildirim ekle.
14. Yarışı yalnızca istatistik ekranı gibi değil; sinematik kamera, güçlü ses, pist/tribün atmosferi, farklı senaryolar, foto-finiş ve tekrar izleme ile duygusal bir deneyim haline getir.
15. Web/PWA'yı mobil öncelikli geliştir; Android'e aynı kod tabanından paketlenebilir hale getir.
16. Performansı gerçek mobil cihazlarda ölç; düşük donanım için otomatik kalite düşürme uygula.
17. Kodda `TODO`, boş fonksiyon, göstermelik API, sahte canlı veri, tepkisiz buton veya bozuk ekran bırakma.
18. Derleme, çalışma zamanı, veri, algoritma, simülasyon, UI, mobil ve ses testlerini gerçekleştir. Test edilmemiş şeyi başarılı diye sunma.
19. Eksik bir harici varlık veya API erişimi varsa bunu saklama; çalışan alternatif/yedek oluştur ve kullanıcıya hangi bölümün gerçek, hangisinin yedek olduğunu açıkça göster.
20. Son teslimde eksiksiz çalışan proje dosyalarını, veri kaynaklarının durumunu, model/ses lisans manifest'ini, test raporunu ve çalıştırma/Android paketleme adımlarını ver.

**Öncelik sırası:**  
**Veri doğruluğu → oynanabilir çekirdek yarış → adil ve açıklanabilir puanlama → fotogerçekçi at/hipodrom → mobil kontrol ve performans → kariyer/ekonomi → ses/spiker/senaryo → görsel son rötuş.**

Sonuç, yalnızca güzel görünen bir demo değil; oyuncunun her gün gerçek programı açıp farklı koşul/at/stratejiyle tekrar oynamak isteyeceği, güvenilir verili ve profesyonel hissettiren bir yarış oyunu olmalıdır.

---

# EK A — KAYNAK DOKÜMANLARDAN KORUNAN ÖZELLİKLER

Bu birleşik prompt hazırlanırken önceki üç dokümandaki aşağıdaki özellikler korunmuştur:

- **v2:** tempo kadranı, stamina, 5 hamleli zamanlama/kamçı mekaniği, FLOW, kulvar değiştirme, boxed-in, AI rakip stilleri, multi-touch, haptic, ses sentez yedekleri, kamera dramaturjisi, pist parçacıkları ve ödül hissi.
- **v3:** oyuncunun jokey olması, sade menü, 3 binek adayı/yenileme sistemi, lisans seviyeleri, favori/sürpriz riski, 3D at/jokey, PBR pist, gerçek ses ve Türkçe spiker, AI stili ve kariyer.
- **v4:** TJK e-Bayi endpoint adayları, alan adları, `FORMA` ayrıştırma sözlüğü, 14 faktör başlangıç ağırlıkları, Plackett-Luce/Softmax yaklaşımı, lisans eşiği, yarış hızı prototip referansları ve test listesi.

Önceki belgelerde çelişen veya doğrulanmamış noktalar bu sürümde açıkça ayrıştırılmıştır:
- Sanal bahis/alt menü yaklaşımı kaldırılmış, gerçek para içermeyen XP/PTS kariyer ekonomisi esas alınmıştır.
- `km/s` yazımı `km/h` arayüz birimine düzeltilmiş, fizik hesaplaması SI birimlerine taşınmıştır.
- Sabit ırk hızları kesin gerçek olarak değil, tarihsel derece ile doğrulanması gereken prototip referansı olarak korunmuştur.
- Three.js örnek `Horse.glb` fotogerçekçi ana model değil yedek/demo olarak tanımlanmıştır.
- Sabit favori kazanma yüzdesi hedefi yerine tarihsel kalibrasyon ve olasılık ölçümü esas alınmıştır.
- TJK programı, oyun simülasyonu ve resmi sonuç birbirinden ayrılmıştır.

# EK B — RESMİ VERİ KAYNAĞI REFERANSLARI

Aşağıdaki sayfalar TJK'nın kamuya açık program/sonuç navigasyonu ve doğrulama referanslarıdır. JSON endpoint'leri ayrıca uygulama sırasında canlı olarak test edilmelidir; web sayfasının var olması belirli bir JSON endpoint'inin kalıcı/garantili API olduğu anlamına gelmez.

- TJK ana sayfa: https://www.tjk.org/
- TJK günlük yarış programı: https://www.tjk.org/TR/YarisSever/Info/page/GunlukYarisProgrami
- TJK günlük yarış sonuçları: https://www.tjk.org/TR/Yarissever/Info/Page/GunlukYarisSonuclari
- TJK site haritası (program, sonuç, hipodrom ve pist bilgileri): https://www.tjk.org/TR/Yetistiricilik/Static/Page/SiteMap
- Önceki promptlarda aday olarak listelenen e-Bayi program uç noktası: `https://ebayi.tjk.org/s/d/program/{YYYYMMDD}/yarislar.json`
- Önceki promptlarda aday olarak listelenen tam hipodrom program uç noktası: `https://ebayi.tjk.org/s/d/program/{YYYYMMDD}/full/{KEY}.json`
- Önceki promptlarda aday olarak listelenen AGF uç noktası: `https://ebayi.tjk.org/s/d/program/{YYYYMMDD}/agf/{KEY}.json`
- Önceki promptlarda aday olarak listelenen resmi sonuç uç noktası: `https://ebayi.tjk.org/s/d/sonuclar/{YYYYMMDD}/full/{KEY}.json`

**Son not:** Bu belge bir uygulama talimatıdır; gerçek TJK endpoint erişimi, model dosyası, sample ses dosyaları, resmi pist geometrisi veya Android paketinin üretildiğini tek başına garanti etmez. AI Studio, bunların her birini projede gerçekten kurup test etmelidir.
