package com.example.data

import com.example.data.local.TjkCacheDao
import com.example.data.local.TjkCacheEntity
import com.example.domain.DataProvenance
import com.example.domain.DataSourceStatus
import com.example.domain.Hippodrome
import com.example.domain.OfficialRaceResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

sealed class TjkFetchResult<out T> {
    data class Success<T>(val data: T, val provenance: DataProvenance) : TjkFetchResult<T>()
    data class Error(val messageTr: String, val provenance: DataProvenance) : TjkFetchResult<Nothing>()
}

class TjkRepository(
    private val cacheDao: TjkCacheDao,
    private val httpClient: OkHttpClient = defaultOkHttpClient()
) {

    companion object {
        val ISTANBUL_TZ: TimeZone = TimeZone.getTimeZone("Europe/Istanbul")

        fun todayIstanbulIso(): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = ISTANBUL_TZ }
            return sdf.format(Calendar.getInstance(ISTANBUL_TZ).time)
        }

        fun shiftIstanbulIso(baseIso: String, deltaDays: Int): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = ISTANBUL_TZ }
            val parsed = runCatching { sdf.parse(baseIso) }.getOrNull() ?: Calendar.getInstance(ISTANBUL_TZ).time
            val cal = Calendar.getInstance(ISTANBUL_TZ).apply {
                time = parsed
                add(Calendar.DAY_OF_YEAR, deltaDays)
            }
            return sdf.format(cal.time)
        }

        fun toCompactDate(isoDate: String): String = isoDate.replace("-", "")

        private fun defaultOkHttpClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .writeTimeout(8, TimeUnit.SECONDS)
                .build()
        }
    }

    suspend fun loadDailyHippodromes(
        programDateIso: String,
        forceRefresh: Boolean = false
    ): TjkFetchResult<List<Hippodrome>> = withContext(Dispatchers.IO) {
        val compact = toCompactDate(programDateIso)
        val url = "https://ebayi.tjk.org/s/d/program/$compact/yarislar.json"
        val cacheKey = "${programDateIso}_YARISLAR"

        val cached = cacheDao.getByKey(cacheKey)
        val now = System.currentTimeMillis()
        if (!forceRefresh && cached != null && (now - cached.retrievedAtMillis) < 5 * 60 * 1000L) {
            val parsed = runCatching {
                val prov = DataProvenance(
                    source = DataSourceStatus.ONBELLEK,
                    retrievedAtMillis = cached.retrievedAtMillis,
                    programDate = programDateIso,
                    isStale = false,
                    note = "Önbellekten yüklendi"
                )
                TjkSchemaNormalizer.parseDailyHippodromes(cached.rawJson, programDateIso, prov)
            }.getOrNull()
            if (!parsed.isNullOrEmpty()) {
                return@withContext TjkFetchResult.Success(parsed, parsed.first().provenance)
            }
        }

        val liveBody = fetchJsonWithBackoff(url)
        if (liveBody != null) {
            val prov = DataProvenance(
                source = DataSourceStatus.CANLI_TJK,
                retrievedAtMillis = now,
                programDate = programDateIso,
                isStale = false,
                note = "TJK e-Bayi canlı programından doğrulandı"
            )
            val parsed = runCatching {
                TjkSchemaNormalizer.parseDailyHippodromes(liveBody, programDateIso, prov)
            }.getOrNull()

            if (!parsed.isNullOrEmpty()) {
                cacheDao.upsert(
                    TjkCacheEntity(
                        cacheKey = cacheKey,
                        programDate = programDateIso,
                        hipKey = "ALL",
                        payloadType = "YARISLAR",
                        rawJson = liveBody,
                        retrievedAtMillis = now
                    )
                )
                return@withContext TjkFetchResult.Success(parsed, prov)
            }
        }

        // Fall back to cache if available (clearly labeled ÖNBELLEK)
        if (cached != null) {
            val staleProv = DataProvenance(
                source = DataSourceStatus.ONBELLEK,
                retrievedAtMillis = cached.retrievedAtMillis,
                programDate = programDateIso,
                isStale = true,
                confidence = 0.8f,
                note = "Canlı bağlantı sağlanamadı; önceki önbellek gösteriliyor"
            )
            val parsed = runCatching {
                TjkSchemaNormalizer.parseDailyHippodromes(cached.rawJson, programDateIso, staleProv)
            }.getOrNull()
            if (!parsed.isNullOrEmpty()) {
                return@withContext TjkFetchResult.Success(parsed, staleProv)
            }
        }

        val errProv = DataProvenance(
            source = DataSourceStatus.VERI_HATASI,
            retrievedAtMillis = now,
            programDate = programDateIso,
            isStale = true,
            confidence = 0f,
            note = "$programDateIso için canlı TJK programına ulaşılamadı"
        )
        TjkFetchResult.Error(
            messageTr = "$programDateIso tarihli TJK yarış programı yüklenemedi. İnternet bağlantınızı kontrol edin veya Demo Modunu başlatın.",
            provenance = errProv
        )
    }

    suspend fun loadHippodromeRaces(
        hippodrome: Hippodrome,
        forceRefresh: Boolean = false
    ): TjkFetchResult<Hippodrome> = withContext(Dispatchers.IO) {
        if (hippodrome.provenance.source == DataSourceStatus.DEMO) {
            return@withContext TjkFetchResult.Success(hippodrome, hippodrome.provenance)
        }

        val compact = toCompactDate(hippodrome.programDate)
        val fullUrl = "https://ebayi.tjk.org/s/d/program/$compact/full/${hippodrome.key}.json"
        val agfUrl = "https://ebayi.tjk.org/s/d/program/$compact/agf/${hippodrome.key}.json"
        val fullCacheKey = "${hippodrome.programDate}_${hippodrome.key}_FULL"
        val agfCacheKey = "${hippodrome.programDate}_${hippodrome.key}_AGF"

        val cachedFull = cacheDao.getByKey(fullCacheKey)
        val cachedAgf = cacheDao.getByKey(agfCacheKey)
        val now = System.currentTimeMillis()

        if (!forceRefresh && cachedFull != null && (now - cachedFull.retrievedAtMillis) < 3 * 60 * 1000L) {
            val prov = DataProvenance(
                source = DataSourceStatus.ONBELLEK,
                retrievedAtMillis = cachedFull.retrievedAtMillis,
                programDate = hippodrome.programDate,
                isStale = false,
                note = "Önbellekten yüklendi"
            )
            val parsed = runCatching {
                TjkSchemaNormalizer.parseHippodromeProgram(cachedFull.rawJson, hippodrome, cachedAgf?.rawJson, prov)
            }.getOrNull()
            if (parsed != null && parsed.races.isNotEmpty()) {
                return@withContext TjkFetchResult.Success(parsed, prov)
            }
        }

        val fullJson = fetchJsonWithBackoff(fullUrl)
        val agfJson = fetchJsonWithBackoff(agfUrl)

        if (fullJson != null) {
            val prov = DataProvenance(
                source = DataSourceStatus.CANLI_TJK,
                retrievedAtMillis = now,
                programDate = hippodrome.programDate,
                isStale = false,
                note = "Canlı TJK koşu ve safkan listesi doğrulandı"
            )
            val parsed = runCatching {
                TjkSchemaNormalizer.parseHippodromeProgram(fullJson, hippodrome, agfJson ?: cachedAgf?.rawJson, prov)
            }.getOrNull()

            if (parsed != null && parsed.races.isNotEmpty()) {
                cacheDao.upsert(
                    TjkCacheEntity(fullCacheKey, hippodrome.programDate, hippodrome.key, "FULL", fullJson, now)
                )
                if (agfJson != null) {
                    cacheDao.upsert(
                        TjkCacheEntity(agfCacheKey, hippodrome.programDate, hippodrome.key, "AGF", agfJson, now)
                    )
                }
                return@withContext TjkFetchResult.Success(parsed, prov)
            }
        }

        if (cachedFull != null) {
            val staleProv = DataProvenance(
                source = DataSourceStatus.ONBELLEK,
                retrievedAtMillis = cachedFull.retrievedAtMillis,
                programDate = hippodrome.programDate,
                isStale = true,
                confidence = 0.8f,
                note = "Canlı yenileme başarısız; önbellekteki koşular gösteriliyor"
            )
            val parsed = runCatching {
                TjkSchemaNormalizer.parseHippodromeProgram(cachedFull.rawJson, hippodrome, cachedAgf?.rawJson, staleProv)
            }.getOrNull()
            if (parsed != null && parsed.races.isNotEmpty()) {
                return@withContext TjkFetchResult.Success(parsed, staleProv)
            }
        }

        TjkFetchResult.Error(
            messageTr = "${hippodrome.name} koşu detayları TJK kaynağından alınamadı.",
            provenance = DataProvenance(
                source = DataSourceStatus.VERI_HATASI,
                retrievedAtMillis = now,
                programDate = hippodrome.programDate,
                isStale = true,
                confidence = 0f
            )
        )
    }

    suspend fun loadOfficialRaceResult(
        programDateIso: String,
        hipKey: String,
        raceNo: Int
    ): OfficialRaceResult? = withContext(Dispatchers.IO) {
        if (hipKey.endsWith("_DEMO")) return@withContext null
        val compact = toCompactDate(programDateIso)
        val url = "https://ebayi.tjk.org/s/d/sonuclar/$compact/full/$hipKey.json"
        val body = fetchJsonWithBackoff(url) ?: return@withContext null
        val prov = DataProvenance(
            source = DataSourceStatus.CANLI_TJK,
            retrievedAtMillis = System.currentTimeMillis(),
            programDate = programDateIso,
            note = "Resmi TJK sonucu (simülasyondan bağımsız)"
        )
        runCatching { TjkSchemaNormalizer.parseOfficialResults(body, raceNo, prov) }.getOrNull()
    }

    private suspend fun fetchJsonWithBackoff(url: String): String? {
        var attempt = 0
        var backoffMs = 350L
        while (attempt < 2) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .header("User-Agent", "DerbiArenaAndroid/1.0")
                    .build()
                httpClient.newCall(request).execute().use { resp ->
                    if (resp.code == 429) {
                        // Never aggressively retry on rate limit
                        return null
                    }
                    if (resp.isSuccessful) {
                        val contentType = resp.header("Content-Type").orEmpty()
                        val body = resp.body?.string()?.trim().orEmpty()
                        if (body.isNotEmpty() && (contentType.contains("json", true) || body.startsWith("{") || body.startsWith("["))) {
                            return body
                        }
                    }
                }
            } catch (_: Exception) {
                // Handled by backoff/fallback
            }
            attempt++
            if (attempt < 2) {
                delay(backoffMs)
                backoffMs *= 2
            }
        }
        return null
    }
}
