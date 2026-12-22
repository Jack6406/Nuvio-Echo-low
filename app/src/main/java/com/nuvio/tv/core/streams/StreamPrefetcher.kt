package com.nuvio.tv.core.streams

import android.util.Log
import com.nuvio.tv.core.network.NetworkResult
import com.nuvio.tv.core.player.JioStbPreferences
import com.nuvio.tv.core.player.PlaybackConnectionPrewarmer
import com.nuvio.tv.core.player.StreamSelectionProfile
import com.nuvio.tv.data.local.BetaPerformanceSettingsDataStore
import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.domain.model.StreamDebridCacheState
import com.nuvio.tv.domain.model.enabledAddons
import com.nuvio.tv.domain.repository.AddonRepository
import com.nuvio.tv.domain.repository.StreamRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

private const val TAG = "StreamPrefetcher"
/** How long focus rests on an item before its sources are fetched (tightened for sub-2s start). */
const val PREFETCH_FOCUS_DWELL_MS = 450L
private const val FOCUS_DWELL_MS = PREFETCH_FOCUS_DWELL_MS
private const val PREWARM_WAIT_TIMEOUT_MS = 6_000L

/**
 * Starts source searches before the Streams screen asks for them AND speculatively pre-warms
 * the #1 cached stream's TCP/TLS socket + 302 redirect URL so pressing Play hits a hot connection.
 *
 * Searches live in [StreamRepository]'s session cache, which runs each search to completion
 * independently of whoever is collecting it. Prefetching therefore starts the session with the
 * exact (type, videoId, season, episode) the Streams screen will request, then watches for the
 * first cached playable stream to pre-resolve its 302 redirect in the background.
 */
@Singleton
class StreamPrefetcher @Inject constructor(
    private val streamRepository: StreamRepository,
    private val addonRepository: AddonRepository,
    private val betaSettings: BetaPerformanceSettingsDataStore,
    private val playbackConnectionPrewarmer: PlaybackConnectionPrewarmer,
    @Named("addonStreams") private val streamsHttpClient: OkHttpClient
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pendingFocusPrefetch: Job? = null

    /** A title was opened: search for what its Play button will launch. */
    fun prefetchOnOpen(type: String, videoId: String, season: Int? = null, episode: Int? = null) {
        if (!betaSettings.current.value.prefetchOnOpen) return
        startSpeculativeSearch(type, videoId, season, episode)
    }

    /**
     * For items that go straight to the Streams screen when clicked (Continue Watching, episode
     * rows): start the search once focus has rested on the item, so D-pad scrolling past a row
     * doesn't search every card it crosses.
     */
    fun prefetchAfterDwell(
        type: String,
        videoId: String,
        season: Int? = null,
        episode: Int? = null,
        dwellMs: Long = FOCUS_DWELL_MS
    ) {
        pendingFocusPrefetch?.cancel()
        if (!betaSettings.current.value.prefetchOnFocus) return
        pendingFocusPrefetch = scope.launch {
            delay(dwellMs)
            if (!betaSettings.current.value.prefetchOnFocus) return@launch
            startSpeculativeSearch(type, videoId, season, episode)
        }
    }

    /**
     * A regular row's poster opened out on Home (Fetch on expansion): search for what its Play would launch once
     * [dwellMs] has passed without focus moving on. Shares [prefetchAfterDwell]'s slot, so only one waits at a time.
     */
    fun prefetchOnExpansion(type: String, videoId: String, season: Int?, episode: Int?, dwellMs: Long) {
        pendingFocusPrefetch?.cancel()
        if (!betaSettings.current.value.fetchOnExpansion) return
        pendingFocusPrefetch = scope.launch {
            if (dwellMs > 0) delay(dwellMs)
            if (!betaSettings.current.value.fetchOnExpansion) return@launch
            startSpeculativeSearch(type, videoId, season, episode)
        }
    }

    private fun startSpeculativeSearch(type: String, videoId: String, season: Int?, episode: Int?) {
        if (type.isBlank() || videoId.isBlank()) return
        val key = "${type.lowercase()}|$videoId|${season ?: ""}|${episode ?: ""}"
        Log.i(TAG, "prefetch $key")
        scope.launch {
            runCatching {
                val firstWithStreams = withTimeoutOrNull(PREWARM_WAIT_TIMEOUT_MS) {
                    streamRepository.getStreamsFromAllAddons(
                        type = type,
                        videoId = videoId,
                        season = season,
                        episode = episode,
                        speculative = true
                    ).firstOrNull { result ->
                        result is NetworkResult.Success && result.data.any { it.streams.isNotEmpty() }
                    }
                }
                val streams = (firstWithStreams as? NetworkResult.Success)
                    ?.data
                    ?.flatMap { it.streams }
                    .orEmpty()
                val topCached = pickTopCachedStreamForPrewarm(streams)
                val targetUrl = topCached?.url
                if (!targetUrl.isNullOrBlank()) {
                    val headers = topCached.behaviorHints?.proxyHeaders?.request
                    playbackConnectionPrewarmer.prewarm(targetUrl, headers)
                    Log.i(TAG, "speculative prewarm queued for $key -> ${topCached.addonName}")
                }
            }.onFailure { Log.w(TAG, "prefetch failed $key: ${it.message}") }
        }
    }

    private fun pickTopCachedStreamForPrewarm(streams: List<Stream>): Stream? {
        if (streams.isEmpty()) return null
        val profile = JioStbPreferences.streamProfile.value
        val candidates = streams.filter { stream ->
            val u = stream.url
            !u.isNullOrBlank() &&
                (u.startsWith("http://", ignoreCase = true) || u.startsWith("https://", ignoreCase = true)) &&
                !stream.isTorrent() &&
                !JioStbPreferences.isBlacklistedForSession(u) &&
                stream.debridCacheStatus?.state != StreamDebridCacheState.NOT_CACHED
        }
        if (candidates.isEmpty()) return null
        return candidates.maxByOrNull { stream ->
            val text = "${stream.name.orEmpty()} ${stream.title.orEmpty()} ${stream.description.orEmpty()}".lowercase()
            var score = 0
            val is4k = text.contains("2160p") || text.contains("4k") || text.contains("uhd")
            val is1080 = text.contains("1080p")
            val isHdr10 = text.contains("hdr10") || text.contains("hdr")
            val isCached = stream.debridCacheStatus?.state == StreamDebridCacheState.CACHED ||
                text.contains("⚡") || text.contains("[tb+") || text.contains("tb+") || text.contains("cached")
            if (isCached) score += 100
            when (profile) {
                StreamSelectionProfile.BEST_1080P -> {
                    if (is1080) score += 60
                    if (is4k) score += 20
                }
                else -> {
                    if (is4k) score += 60
                    if (isHdr10) score += 25
                    if (is1080) score += 20
                }
            }
            if (text.contains("hevc") || text.contains("x265") || text.contains("h265") || text.contains("av1")) {
                score += 10
            }
            score
        }
    }

    /**
     * Opens pooled TLS connections to every stream addon host plus TorBox API so the first search
     * after launch skips DNS + handshake. Connections stay warm in the stream client's pool for 5 minutes.
     */
    fun warmUpAddonHosts() {
        scope.launch {
            val origins = addonRepository.getInstalledAddons().map { addons ->
                val addonOrigins = addons.enabledAddons()
                    .filter { addon -> addon.resources.any { it.name == "stream" } }
                    .mapNotNull { addon ->
                        addon.baseUrl.toHttpUrlOrNull()?.let { "${it.scheme}://${it.host}:${it.port}/" }
                    }
                    .toSet()
                if (addonOrigins.isNotEmpty()) addonOrigins + "https://api.torbox.app:443/" else emptySet()
            }
            val enabled = betaSettings.settings.map { it.warmUpAddonConnections }
            combine(origins, enabled) { hosts, on -> if (on) hosts else emptySet() }
                .distinctUntilChanged()
                .catch { Log.w(TAG, "addon list unavailable for warm-up: ${it.message}") }
                .collect { hosts -> warm(hosts) }
        }
    }

    private suspend fun warm(origins: Set<String>) = coroutineScope {
        if (origins.isEmpty()) return@coroutineScope
        val client = streamsHttpClient.newBuilder()
            .callTimeout(3, TimeUnit.SECONDS)
            .cache(null)
            .build()
        origins.map { origin ->
            async {
                withTimeoutOrNull(3_500L) {
                    runCatching {
                        client.newCall(Request.Builder().url(origin).head().build()).execute().close()
                    }
                }
            }
        }.awaitAll()
        Log.i(TAG, "warmed ${origins.size} addon/debrid host(s)")
    }
}
