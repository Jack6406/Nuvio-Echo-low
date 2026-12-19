package com.nuvio.tv.core.player

import com.nuvio.tv.core.build.AppFeaturePolicy
import com.nuvio.tv.data.local.StreamAutoPlayMode
import com.nuvio.tv.data.local.StreamAutoPlaySource
import com.nuvio.tv.domain.model.AddonStreams
import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.domain.model.StreamDebridCacheState

object StreamAutoPlaySelector {
    @Volatile
    private var manualSelectionLocked: Boolean = false

    @Volatile
    private var manualSelectionStreamUrl: String? = null

    fun markManualSelection(streamUrl: String?) {
        manualSelectionLocked = true
        manualSelectionStreamUrl = streamUrl?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun clearManualSelection() {
        manualSelectionLocked = false
        manualSelectionStreamUrl = null
    }

    fun isManualSelectionLocked(currentStreamUrl: String?): Boolean {
        if (!manualSelectionLocked) return false
        val lockedUrl = manualSelectionStreamUrl ?: return true
        val activeUrl = currentStreamUrl?.trim()
        return activeUrl.isNullOrEmpty() || activeUrl == lockedUrl
    }
    fun orderAddonStreams(
        streams: List<AddonStreams>,
        installedOrder: List<String>
    ): List<AddonStreams> {
        if (streams.isEmpty()) return streams

        val addonRankByName = HashMap<String, Int>(installedOrder.size)
        installedOrder.forEachIndexed { index, addonName ->
            if (addonName !in addonRankByName) {
                addonRankByName[addonName] = index
            }
        }

        val (directDebridEntries, remainingEntries) = streams.partition {
            it.streams.any { stream -> stream.isDirectDebrid() }
        }
        if (installedOrder.isEmpty()) return directDebridEntries + remainingEntries
        val (addonEntries, pluginEntries) = remainingEntries.partition { it.addonName in addonRankByName }
        val orderedAddons = addonEntries.sortedBy { addonRankByName.getValue(it.addonName) }
        return directDebridEntries + orderedAddons + pluginEntries
    }

    private fun isPlayable(stream: Stream): Boolean {
        // External URL streams (e.g. error pages, web links) are not playable.
        if (stream.isExternal()) return false
        when (stream.debridCacheStatus?.state) {
            StreamDebridCacheState.CHECKING,
            StreamDebridCacheState.NOT_CACHED,
            StreamDebridCacheState.UNKNOWN -> return false
            StreamDebridCacheState.CACHED,
            null -> Unit
        }
        return !stream.getStreamUrl().isNullOrBlank() ||
            stream.isTorrent() ||
            stream.isDirectDebrid() ||
            // A YouTube id is resolved to a playable URL on the device when the stream is played.
            // Builds without in-app YouTube playback open the watch page instead, an external link.
            (AppFeaturePolicy.inAppTrailerPlaybackEnabled && stream.youTubeIdToResolve() != null)
    }

    /** Streams auto-play may pick from: the configured source scope and addon/plugin selection. */
    private fun scopedCandidates(
        streams: List<Stream>,
        source: StreamAutoPlaySource,
        installedAddonNames: Set<String>,
        selectedAddons: Set<String>,
        selectedPlugins: Set<String>
    ): List<Stream> {
        val bySource = when (source) {
            StreamAutoPlaySource.ALL_SOURCES -> streams
            StreamAutoPlaySource.INSTALLED_ADDONS_ONLY ->
                streams.filter { it.addonName in installedAddonNames }
            StreamAutoPlaySource.ENABLED_PLUGINS_ONLY ->
                streams.filter { it.addonName !in installedAddonNames }
        }
        return bySource.filter { stream ->
            val isAddonStream = stream.addonName in installedAddonNames
            if (isAddonStream) {
                when (source) {
                    StreamAutoPlaySource.ENABLED_PLUGINS_ONLY -> false
                    else -> selectedAddons.isEmpty() || stream.addonName in selectedAddons
                }
            } else {
                when (source) {
                    StreamAutoPlaySource.INSTALLED_ADDONS_ONLY -> false
                    else -> selectedPlugins.isEmpty() || stream.addonName in selectedPlugins
                }
            }
        }
    }

    /**
     * Beta source fallback: auto-play is on but every addon it is limited to came back empty
     * (failed, timed out or had nothing for this title). Rather than dropping to the manual list,
     * play the best ranked playable stream from the remaining addons.
     */
    fun fallbackWhenPreferredSourcesEmpty(
        streams: List<Stream>,
        mode: StreamAutoPlayMode,
        source: StreamAutoPlaySource,
        installedAddonNames: Set<String>,
        selectedAddons: Set<String>,
        selectedPlugins: Set<String>
    ): Stream? {
        if (mode == StreamAutoPlayMode.MANUAL || streams.isEmpty()) return null
        if (scopedCandidates(streams, source, installedAddonNames, selectedAddons, selectedPlugins).isNotEmpty()) {
            return null
        }
        val playable = streams.filter { isPlayable(it) && !it.isTorrent() }
        return AutoPlayPreferences.rank(playable, setOf(AutoPlayPreferences.Pill.Q4K.key, AutoPlayPreferences.Pill.HDR.key, AutoPlayPreferences.Pill.LARGEST.key)).firstOrNull()
    }

    fun selectAutoPlayStream(
        streams: List<Stream>,
        mode: StreamAutoPlayMode,
        regexPattern: String,
        source: StreamAutoPlaySource,
        installedAddonNames: Set<String>,
        selectedAddons: Set<String>,
        selectedPlugins: Set<String> = emptySet(),
        preferredBingeGroup: String? = null,
        preferBingeGroupInSelection: Boolean = true,
        bingeGroupOnly: Boolean = false,
        preferences: Set<String> = emptySet(),
        preferredReleaseGroup: String? = null,
        isEpisode: Boolean = false
    ): Stream? {
        if (streams.isEmpty()) return null

        val candidateStreams = scopedCandidates(streams, source, installedAddonNames, selectedAddons, selectedPlugins)
            .ifEmpty { streams }
        if (candidateStreams.isEmpty()) return null

        val playableCandidates = candidateStreams.filter { isPlayable(it) }
        if (playableCandidates.isEmpty()) return null

        val normalizedBinge = preferredBingeGroup?.trim()?.takeIf { it.isNotEmpty() && preferBingeGroupInSelection }
        val normalizedReleaseGroup = preferredReleaseGroup?.trim()?.takeIf { it.isNotEmpty() }

        if (bingeGroupOnly) {
            if (normalizedBinge == null && normalizedReleaseGroup == null) return null
            val matched = playableCandidates.filter { candidate ->
                val bingeMatch = normalizedBinge != null &&
                    candidate.behaviorHints?.bingeGroup?.trim()?.equals(normalizedBinge, ignoreCase = true) == true
                val groupMatch = normalizedReleaseGroup != null &&
                    AutoPlayPreferences.extractReleaseGroup(candidate)?.equals(normalizedReleaseGroup, ignoreCase = true) == true
                bingeMatch || groupMatch
            }
            if (matched.isEmpty()) return null
            val effectivePrefs = (preferences - AutoPlayPreferences.Pill.SMALLEST.key) +
                setOf(AutoPlayPreferences.Pill.Q4K.key, AutoPlayPreferences.Pill.HDR.key, AutoPlayPreferences.Pill.LARGEST.key)
            clearManualSelection()
            return AutoPlayPreferences.rank(
                streams = matched,
                selected = effectivePrefs,
                preferredReleaseGroup = normalizedReleaseGroup,
                preferredBingeGroup = normalizedBinge,
                isEpisode = isEpisode
            ).firstOrNull()
        }

        if (mode == StreamAutoPlayMode.MANUAL) return null

        val effectivePrefs = (preferences - AutoPlayPreferences.Pill.SMALLEST.key) +
            setOf(AutoPlayPreferences.Pill.Q4K.key, AutoPlayPreferences.Pill.HDR.key, AutoPlayPreferences.Pill.LARGEST.key)

        clearManualSelection()
        return AutoPlayPreferences.rank(
            streams = playableCandidates,
            selected = effectivePrefs,
            preferredReleaseGroup = normalizedReleaseGroup,
            preferredBingeGroup = normalizedBinge,
            isEpisode = isEpisode
        ).firstOrNull()
    }
}
