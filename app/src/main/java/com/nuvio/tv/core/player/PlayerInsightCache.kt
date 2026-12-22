package com.nuvio.tv.core.player

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

data class PlayerInsightQuote(
    val quote: String,
    val speaker: String? = null
)

data class PlayerInsightSnapshot(
    val title: String,
    val director: String? = null,
    val budget: String? = null,
    val boxOffice: String? = null,
    val filmedIn: String? = null,
    val basedOn: String? = null,
    val quotes: List<PlayerInsightQuote> = emptyList()
) {
    val hasFacts: Boolean
        get() = !director.isNullOrBlank() ||
            !budget.isNullOrBlank() ||
            !boxOffice.isNullOrBlank() ||
            !filmedIn.isNullOrBlank() ||
            !basedOn.isNullOrBlank()

    val hasAnyContent: Boolean
        get() = hasFacts || quotes.isNotEmpty()
}

/**
 * Lightweight in-memory bridge carrying Director / Production Facts & Wikiquotes from
 * NewDetailsViewModel into the in-player InSight drawer (with a lazy Wikiquote fallback
 * if playback started directly from Continue Watching without opening Details first).
 */
object PlayerInsightCache {
    private val cache = ConcurrentHashMap<String, PlayerInsightSnapshot>()

    private fun keyFor(title: String?): String =
        title.orEmpty().trim().lowercase()

    fun putFacts(
        title: String?,
        director: String? = null,
        budget: String? = null,
        boxOffice: String? = null,
        filmedIn: String? = null,
        basedOn: String? = null
    ) {
        val k = keyFor(title)
        if (k.isEmpty()) return
        if (cache.size > 48) cache.clear()
        val prev = cache[k]
        cache[k] = PlayerInsightSnapshot(
            title = title.orEmpty().trim(),
            director = director?.takeIf { it.isNotBlank() } ?: prev?.director,
            budget = budget?.takeIf { it.isNotBlank() } ?: prev?.budget,
            boxOffice = boxOffice?.takeIf { it.isNotBlank() } ?: prev?.boxOffice,
            filmedIn = filmedIn?.takeIf { it.isNotBlank() } ?: prev?.filmedIn,
            basedOn = basedOn?.takeIf { it.isNotBlank() } ?: prev?.basedOn,
            quotes = prev?.quotes.orEmpty()
        )
    }

    fun putQuotes(title: String?, quotes: List<PlayerInsightQuote>) {
        val k = keyFor(title)
        if (k.isEmpty() || quotes.isEmpty()) return
        if (cache.size > 48) cache.clear()
        val prev = cache[k]
        cache[k] = PlayerInsightSnapshot(
            title = title.orEmpty().trim(),
            director = prev?.director,
            budget = prev?.budget,
            boxOffice = prev?.boxOffice,
            filmedIn = prev?.filmedIn,
            basedOn = prev?.basedOn,
            quotes = quotes
        )
    }

    fun get(title: String?): PlayerInsightSnapshot? {
        val k = keyFor(title)
        if (k.isEmpty()) return null
        return cache[k]
    }

    suspend fun fetchQuotesFallbackIfMissing(title: String?): PlayerInsightSnapshot? {
        val cleanTitle = title?.trim().orEmpty()
        if (cleanTitle.isEmpty()) return null
        val existing = get(cleanTitle)
        if (existing != null && existing.quotes.isNotEmpty()) return existing

        val fetchedQuotes = withContext(Dispatchers.IO) {
            runCatching { fetchWikiquotes(cleanTitle) }.getOrDefault(emptyList())
        }
        if (fetchedQuotes.isNotEmpty()) {
            putQuotes(cleanTitle, fetchedQuotes)
        }
        return get(cleanTitle)
    }

    private fun fetchWikiquotes(title: String): List<PlayerInsightQuote> {
        val encoded = URLEncoder.encode(title, "UTF-8")
        val searchUrl = URL("https://en.wikiquote.org/w/api.php?action=opensearch&search=$encoded&limit=3&format=json")
        val searchConn = (searchUrl.openConnection() as HttpURLConnection).apply {
            connectTimeout = 4000
            readTimeout = 4000
            setRequestProperty("User-Agent", "NuvioTV/1.1")
        }
        val pageTitle = try {
            val raw = searchConn.inputStream.bufferedReader().readText()
            val arr = org.json.JSONArray(raw)
            val titles = arr.optJSONArray(1)
            if (titles != null && titles.length() > 0) titles.optString(0) else null
        } finally {
            searchConn.disconnect()
        } ?: return emptyList()

        val encodedPage = URLEncoder.encode(pageTitle, "UTF-8")
        val extractUrl = URL(
            "https://en.wikiquote.org/w/api.php?action=query&prop=extracts&explaintext=1&titles=$encodedPage&format=json"
        )
        val extractConn = (extractUrl.openConnection() as HttpURLConnection).apply {
            connectTimeout = 4000
            readTimeout = 4000
            setRequestProperty("User-Agent", "NuvioTV/1.1")
        }
        val extract = try {
            val raw = extractConn.inputStream.bufferedReader().readText()
            val pages = JSONObject(raw).optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
            val firstKey = pages.keys().asSequence().firstOrNull() ?: return emptyList()
            pages.optJSONObject(firstKey)?.optString("extract").orEmpty()
        } finally {
            extractConn.disconnect()
        }
        if (extract.isBlank()) return emptyList()

        val results = mutableListOf<PlayerInsightQuote>()
        var inCastOrLinks = false
        for (rawLine in extract.lineSequence()) {
            val line = rawLine.trim()
            if (line.startsWith("==")) {
                val lower = line.lowercase()
                inCastOrLinks = lower.contains("cast") || lower.contains("external links") ||
                    lower.contains("see also") || lower.contains("about") || lower.contains("tagline")
                continue
            }
            if (inCastOrLinks || line.length < 28 || line.length > 220) continue
            if (line.startsWith("[") || line.startsWith("http")) continue
            val colonIdx = line.indexOf(':')
            val entry = if (colonIdx in 2..28 && !line.substring(0, colonIdx).contains('.')) {
                val speaker = line.substring(0, colonIdx).trim()
                val quote = line.substring(colonIdx + 1).trim().trim('"')
                if (quote.length >= 20) PlayerInsightQuote(quote = quote, speaker = speaker) else null
            } else {
                PlayerInsightQuote(quote = line.trim('"'), speaker = null)
            }
            if (entry != null) {
                results.add(entry)
                if (results.size >= 4) break
            }
        }
        return results
    }
}
