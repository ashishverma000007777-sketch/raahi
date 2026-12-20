package `in`.raahi.app.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import `in`.raahi.app.network.FuelRateDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Provides live Indian state-level Petrol, Diesel, and CNG rates.
 *
 * When the backend returns up-to-date LIVE_FEED or recent ADMIN_MANUAL rates, those are used
 * directly. When backend rows are stale (e.g. old SEED_INDICATIVE rows from months ago) or
 * unavailable, this service fetches live daily rates from Goodreturns' state tables and caches
 * them locally so the Live Ticker and Fuel Rates screen always reflect current rates.
 */
@Singleton
class LiveFuelRateService @Inject constructor(
    @ApplicationContext private val context: Context,
    baseOkHttpClient: OkHttpClient,
) {
    // Share OkHttp connection pool without attaching Raahi's auth token to third-party requests.
    private val httpClient = baseOkHttpClient.newBuilder()
        .apply { interceptors().clear() }
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val mutex = Mutex()

    @Volatile
    private var cachedRates: List<FuelRateDto> = emptyList()

    @Volatile
    private var cachedAtMs: Long = 0L

    suspend fun resolveRates(
        backendRates: List<FuelRateDto>,
        forceRefresh: Boolean = false,
    ): List<FuelRateDto> {
        if (!forceRefresh && areRatesFresh(backendRates)) {
            return backendRates
        }

        return mutex.withLock {
            val now = System.currentTimeMillis()
            if (!forceRefresh && cachedRates.isNotEmpty() && (now - cachedAtMs) < MEMORY_TTL_MS) {
                return@withLock mergeWithBackend(cachedRates, backendRates)
            }

            if (!forceRefresh) {
                val diskCached = loadFromPrefs(maxAgeMs = PREFS_TTL_MS)
                if (diskCached.isNotEmpty()) {
                    cachedRates = diskCached
                    cachedAtMs = now
                    return@withLock mergeWithBackend(diskCached, backendRates)
                }
            }

            val fetched = fetchLiveFromWeb()
            if (fetched.isNotEmpty()) {
                cachedRates = fetched
                cachedAtMs = now
                saveToPrefs(fetched, now)
                return@withLock mergeWithBackend(fetched, backendRates)
            }

            // Fallback to stale cached live rates before falling back to old backend seed data
            val staleDisk = loadFromPrefs(maxAgeMs = Long.MAX_VALUE)
            if (staleDisk.isNotEmpty()) {
                return@withLock mergeWithBackend(staleDisk, backendRates)
            }
            backendRates
        }
    }

    private fun areRatesFresh(rates: List<FuelRateDto>): Boolean {
        if (rates.isEmpty()) return false
        val cutoff = Instant.now().minus(STALE_HOURS, ChronoUnit.HOURS)
        val hasLiveOrRecentManual = rates.any { rate ->
            if (rate.source == "SEED_INDICATIVE") return@any false
            val parsed = runCatching { Instant.parse(rate.updatedAt) }.getOrNull() ?: return@any false
            parsed.isAfter(cutoff)
        }
        return hasLiveOrRecentManual
    }

    private suspend fun fetchLiveFromWeb(): List<FuelRateDto> = withContext(Dispatchers.IO) {
        val petrolDeferred = async { fetchHtml(PETROL_URL)?.let(::parseStatePricesFromHtml).orEmpty() }
        val dieselDeferred = async { fetchHtml(DIESEL_URL)?.let(::parseStatePricesFromHtml).orEmpty() }
        val cngDeferred = async { fetchHtml(CNG_URL)?.let(::parseStatePricesFromHtml).orEmpty() }

        val petrol = petrolDeferred.await()
        val diesel = dieselDeferred.await()
        if (petrol.isEmpty() || diesel.isEmpty()) {
            return@withContext emptyList()
        }
        val cng = cngDeferred.await()
        val nowIso = Instant.now().toString()

        val allStates = (petrol.keys + diesel.keys).toSortedSet()
        buildList {
            for (state in allStates) {
                val p = petrol[state] ?: continue
                val d = diesel[state] ?: continue
                add(
                    FuelRateDto(
                        state = state,
                        petrol = p,
                        diesel = d,
                        cng = cng[state],
                        updatedAt = nowIso,
                        source = LIVE_SOURCE,
                    )
                )
            }
        }
    }

    private fun fetchHtml(url: String): String? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
            .header("Accept", "text/html,application/xhtml+xml")
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) null else resp.body?.string()
        }
    }.getOrNull()

    private fun mergeWithBackend(live: List<FuelRateDto>, backend: List<FuelRateDto>): List<FuelRateDto> {
        if (live.isEmpty()) return backend
        val byLower = linkedMapOf<String, FuelRateDto>()
        live.forEach { byLower[it.state.lowercase(Locale.ENGLISH)] = it }
        // Keep legacy "UP" key updated from "Uttar Pradesh" so any older lookup for "UP" gets live rate
        val upRate = byLower["uttar pradesh"]
        if (upRate != null && backend.any { it.state.equals("UP", ignoreCase = true) } && !byLower.containsKey("up")) {
            byLower["up"] = upRate.copy(state = "UP")
        }
        backend.forEach { b ->
            val key = b.state.lowercase(Locale.ENGLISH)
            if (!byLower.containsKey(key)) {
                byLower[key] = b
            }
        }
        return byLower.values.sortedBy { it.state }
    }

    private fun saveToPrefs(rates: List<FuelRateDto>, savedAtMs: Long) {
        val arr = JSONArray()
        rates.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("state", r.state)
                    put("petrol", r.petrol)
                    put("diesel", r.diesel)
                    if (r.cng != null) put("cng", r.cng)
                    put("updatedAt", r.updatedAt)
                    put("source", r.source ?: LIVE_SOURCE)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_RATES_JSON, arr.toString())
            .putLong(KEY_SAVED_AT_MS, savedAtMs)
            .apply()
        runCatching { `in`.raahi.app.widget.RaahiWidgetUpdater.refreshAll(context) }
    }

    private fun loadFromPrefs(maxAgeMs: Long): List<FuelRateDto> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedAt = prefs.getLong(KEY_SAVED_AT_MS, 0L)
        if (savedAt <= 0L || (System.currentTimeMillis() - savedAt) > maxAgeMs) return emptyList()
        val json = prefs.getString(KEY_RATES_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        FuelRateDto(
                            state = obj.getString("state"),
                            petrol = obj.getDouble("petrol"),
                            diesel = obj.getDouble("diesel"),
                            cng = if (obj.has("cng") && !obj.isNull("cng")) obj.getDouble("cng") else null,
                            updatedAt = obj.getString("updatedAt"),
                            source = obj.optString("source", LIVE_SOURCE),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val PETROL_URL = "https://www.goodreturns.in/petrol-price.html"
        private const val DIESEL_URL = "https://www.goodreturns.in/diesel-price.html"
        private const val CNG_URL = "https://www.goodreturns.in/cng-price.html"
        private const val LIVE_SOURCE = "LIVE_FEED"
        private const val STALE_HOURS = 6L
        private const val MEMORY_TTL_MS = 30 * 60 * 1000L
        private const val PREFS_TTL_MS = 2 * 60 * 60 * 1000L
        private const val PREFS_NAME = "raahi_live_fuel_cache"
        private const val KEY_RATES_JSON = "rates_json"
        private const val KEY_SAVED_AT_MS = "saved_at_ms"

        private val ROW_REGEX = Regex("<tr[^>]*>(.*?)</tr>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        private val CELL_REGEX = Regex("<t[dh][^>]*>(.*?)</t[dh]>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        private val TAG_REGEX = Regex("<[^>]+>")
        private val PRICE_REGEX = Regex("""(\d+(?:\.\d{1,2})?)""")

        internal fun parseStatePricesFromHtml(html: String): Map<String, Double> {
            val out = linkedMapOf<String, Double>()
            var inStateTable = false
            for (rowMatch in ROW_REGEX.findAll(html)) {
                val cells = CELL_REGEX.findAll(rowMatch.groupValues[1])
                    .map { decodeHtmlEntities(TAG_REGEX.replace(it.groupValues[1], "")).trim() }
                    .toList()
                if (cells.size < 2) continue
                val first = cells[0]
                if (first.equals("State", ignoreCase = true)) {
                    inStateTable = true
                    continue
                }
                if (first.equals("City", ignoreCase = true)) {
                    inStateTable = false
                    continue
                }
                if (!inStateTable) continue

                val price = PRICE_REGEX.find(cells[1])?.groupValues?.get(1)?.toDoubleOrNull()
                if (price != null && price in 30.0..250.0 && first.isNotBlank()) {
                    out[normalizeStateName(first)] = price
                }
            }
            return out
        }

        private fun normalizeStateName(raw: String): String = when (raw.trim().lowercase(Locale.ENGLISH)) {
            "chhatisgarh" -> "Chhattisgarh"
            "pondicherry" -> "Puducherry"
            else -> raw.trim()
        }

        private fun decodeHtmlEntities(input: String): String = input
            .replace("&#x20b9;", "₹", ignoreCase = true)
            .replace("&#8377;", "₹")
            .replace("&amp;", "&")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
    }
}
