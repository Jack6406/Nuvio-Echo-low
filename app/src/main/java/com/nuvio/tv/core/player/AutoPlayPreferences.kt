package com.nuvio.tv.core.player

import com.nuvio.tv.core.streams.StreamQuality
import com.nuvio.tv.core.streams.StreamQualityParser
import com.nuvio.tv.domain.model.Stream

/**
 * Auto-play's preferred sources, picked as tap-to-toggle pills instead of writing a regex: the quality, size, video
 * codec, picture, release type, audio, and whether to leave out CAM and TS copies. Stored in [PlayerSettings] as the
 * set of [Pill.key] strings.
 */
object AutoPlayPreferences {

    enum class Group { QUALITY, SIZE, CODEC, PICTURE, RELEASE, AUDIO, CAM }

    enum class Pill(val key: String, val group: Group) {
        Q4K("4k", Group.QUALITY),
        Q1080("1080p", Group.QUALITY),
        Q720("720p", Group.QUALITY),
        SMALLEST("smallest", Group.SIZE),
        LARGEST("largest", Group.SIZE),
        HEVC("hevc", Group.CODEC),
        AVC("avc", Group.CODEC),
        HDR("hdr", Group.PICTURE),
        SDR("sdr", Group.PICTURE),
        REMUX("remux", Group.RELEASE),
        BLURAY("bluray", Group.RELEASE),
        WEB("web", Group.RELEASE),
        ATMOS_DTS("atmos", Group.AUDIO),
        NO_CAM("nocam", Group.CAM);

        companion object {
            fun of(key: String): Pill? = entries.firstOrNull { it.key == key }
        }
    }

    /** Quality below which a source counts as low-quality and is only picked when nothing better is there. */
    private const val LOW_QUALITY_BELOW = 720

    /**
     * Toggles [key] in [selected]. Size, codec and picture are one-of-two choices (picking the other replaces the
     * first); quality and release allow several at once.
     */
    fun toggle(selected: Set<String>, key: String): Set<String> {
        val pill = Pill.of(key) ?: return selected
        if (key in selected) return selected - key
        val exclusive = pill.group in setOf(Group.SIZE, Group.CODEC, Group.PICTURE)
        val cleared = if (exclusive) selected.filterNot { Pill.of(it)?.group == pill.group }.toSet() else selected
        return cleared + key
    }

    fun isConfigured(selected: Set<String>): Boolean = selected.any { Pill.of(it) != null }

    /**
     * True when [stream] states a resolution below 720p (480p, 360p, 240p, 144p, SD). Sources that don't state a
     * resolution are not marked low-quality, so addons that don't label their streams still play as before.
     */
    fun isLowQuality(stream: Stream): Boolean =
        StreamQualityParser.parse(stream)?.let { it.height < LOW_QUALITY_BELOW } == true

    /** Same check for a remembered link, from the name and filename kept with it. */
    fun isLowQuality(streamName: String?, filename: String?): Boolean =
        StreamQualityParser.cappedByName(StreamQualityParser.parse(filename, streamName), streamName)
            ?.let { it.height < LOW_QUALITY_BELOW } == true

    /** [streams] without the low-quality ones, unless that leaves nothing. */
    fun withoutLowQuality(streams: List<Stream>): List<Stream> = streams.filterNot(::isLowQuality).ifEmpty { streams }

    fun isUncachedOrDownload(stream: Stream): Boolean {
        val state = stream.debridCacheStatus?.state
        if (state == com.nuvio.tv.domain.model.StreamDebridCacheState.NOT_CACHED ||
            state == com.nuvio.tv.domain.model.StreamDebridCacheState.CHECKING
        ) return true
        val combined = listOfNotNull(
            stream.name,
            stream.title,
            stream.description,
            stream.badges.joinToString(" ") { it.name }
        ).joinToString(" ")
        if (UNCACHED_MARKER.containsMatchIn(combined)) return true
        if (stream.isTorrent() && stream.getStreamUrl() == null && !stream.isDirectDebrid()) return true
        return false
    }

    fun isCachedDebrid(stream: Stream): Boolean {
        if (isUncachedOrDownload(stream)) return false
        if (stream.debridCacheStatus?.state == com.nuvio.tv.domain.model.StreamDebridCacheState.CACHED) return true
        if (stream.isDirectDebrid()) return true
        val combined = listOfNotNull(
            stream.name,
            stream.title,
            stream.description,
            stream.badges.joinToString(" ") { it.name }
        ).joinToString(" ")
        if (CACHED_MARKER.containsMatchIn(combined)) return true
        return stream.getStreamUrl() != null && !stream.isTorrent()
    }

    private fun isLikelyVc1(stream: Stream): Boolean =
        VC1.containsMatchIn(text(stream))

    private fun isLikelyAv1(stream: Stream): Boolean =
        AV1.containsMatchIn(text(stream))

    private fun isDolbyVisionOnly(rawText: String): Boolean {
        val hasDv = DOLBY_VISION.containsMatchIn(rawText)
        if (!hasDv) return false
        val hasHdrFallback = HDR10_FALLBACK.containsMatchIn(rawText)
        return !hasHdrFallback
    }

    /**
     * Extracts the scene/P2P release group tag (e.g. "FLUX", "NTb", "BYOR", "FraMeSToR") from a stream's
     * filename/title/description for Smart "Same Release Group" Auto-Next matching.
     */
    fun extractReleaseGroup(stream: Stream): String? {
        val candidates = listOfNotNull(
            stream.behaviorHints?.filename,
            stream.clientResolve?.filename,
            stream.clientResolve?.stream?.raw?.filename,
            stream.clientResolve?.torrentName,
            stream.debridCacheStatus?.cachedName,
            stream.title,
            stream.description,
            stream.name
        )
        for (candidate in candidates) {
            extractReleaseGroupFromText(candidate)?.let { return it }
        }
        return null
    }

    fun extractReleaseGroupFromText(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val lines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
        for (line in lines) {
            val cleaned = line
                .replace(VIDEO_EXT, "")
                .replace(BRACKET_SUFFIX, "")
                .trim()
            val match = RELEASE_GROUP_REGEX.findAll(cleaned).lastOrNull()
            val tag = match?.groupValues?.getOrNull(1)?.trim()
            if (!tag.isNullOrBlank() && tag.length in 2..20 && tag.lowercase() !in IGNORED_GROUP_TOKENS) {
                return tag
            }
        }
        return null
    }

    /**
     * Ranks [streams] using a hardware-aware "Best 4K HDR10" profile tuned for
     * Jio Android STB (Amlogic S905X4, 2 GB RAM, 32 GB storage, HW AV1/HEVC) +
     * XGIMI Elfin Flip (1080p HDR10 projector):
     * 1. Cached Debrid / direct playable HTTP streams always come before uncached/P2P torrents.
     * 2. 4K (`StreamQuality.P2160`) comes first, gracefully falling back to 1080p when no 4K exists.
     * 3. Native HDR10 / HDR10+ and Hybrid DV+HDR10 are strongly preferred; DV-only (Profile 5) is penalized
     *    to prevent purple/green tint on HDR10-only displays.
     * 4. Source tier favors 4K Blu-ray Encodes & 4K WEB-DLs above 4K Remuxes.
     * 5. Hardware-decoded HEVC and AV1 are both first-class codecs on S905X4 (VC-1 remains penalized).
     */
    fun rank(
        streams: List<Stream>,
        selected: Set<String>,
        preferredReleaseGroup: String? = null,
        preferredBingeGroup: String? = null,
        isEpisode: Boolean = false
    ): List<Stream> {
        if (streams.isEmpty()) return streams
        val profile = JioStbPreferences.streamProfile.value
        val maxSizeGb = JioStbPreferences.effectiveMaxFileSizeGb()
        val skipDead = JioStbPreferences.deadLinkAutoSkipEnabled.value
        val effectiveSelected = if (profile == StreamSelectionProfile.BEST_1080P) {
            (selected - Pill.Q4K.key - Pill.SMALLEST.key) + setOf(Pill.Q1080.key, Pill.LARGEST.key)
        } else {
            (selected - Pill.SMALLEST.key) + setOf(Pill.Q4K.key, Pill.HDR.key, Pill.LARGEST.key)
        }
        val pills = effectiveSelected.mapNotNull(Pill::of).toSet()
        val livePool = if (skipDead) {
            streams.filterNot { JioStbPreferences.isBlacklistedForSession(it.url ?: it.infoHash) }.ifEmpty { streams }
        } else {
            streams
        }
        val sizeCappedPool = if (maxSizeGb > 0) {
            val maxBytes = maxSizeGb.toLong() * 1024L * 1024L * 1024L
            livePool.filter { stream ->
                val sz = sizeOf(stream)
                sz == null || sz <= maxBytes
            }.ifEmpty { livePool }
        } else {
            livePool
        }
        val nonCamPool = sizeCappedPool.filterNot { CAM.containsMatchIn(text(it)) }
        val pool = nonCamPool.ifEmpty { sizeCappedPool }
        val targetQualities = if (profile == StreamSelectionProfile.BEST_1080P) {
            listOf(StreamQuality.P1080)
        } else {
            listOf(StreamQuality.P2160)
        }
        val normalizedPrefGroup = preferredReleaseGroup?.trim()?.takeIf { it.isNotEmpty() }
        val normalizedPrefBinge = preferredBingeGroup?.trim()?.takeIf { it.isNotEmpty() }

        return pool.withIndex()
            .sortedWith(
                compareByDescending<IndexedValue<Stream>> { isCachedDebrid(it.value) }
                    .thenBy { isUncachedOrDownload(it.value) }
                    .thenBy { distance(StreamQualityParser.parse(it.value), targetQualities) }
                    .thenBy { isLowQuality(it.value) }
                    .thenBy { isLikelyVc1(it.value) }
                    .thenBy { isDolbyVisionOnly(text(it.value)) }
                    .thenByDescending { StreamQualityParser.parse(it.value) == StreamQuality.P2160 && IMAX_OPEN_MATTE.containsMatchIn(text(it.value)) }
                    .thenByDescending {
                        best4kHdr10Score(
                            stream = it.value,
                            pills = pills,
                            preferredReleaseGroup = normalizedPrefGroup,
                            preferredBingeGroup = normalizedPrefBinge,
                            isEpisode = isEpisode
                        )
                    }
                    .thenByDescending { entry -> sizeOf(entry.value) ?: -1L }
                    .thenBy { it.index }
            )
            .map { it.value }
    }

    /** Hardware-aware Best 4K HDR10 score for Jio STB (S905X4) + XGIMI Elfin Flip HDR10. */
    fun best4kHdr10Score(
        stream: Stream,
        pills: Set<Pill> = emptySet(),
        preferredReleaseGroup: String? = null,
        preferredBingeGroup: String? = null,
        isEpisode: Boolean = false
    ): Int {
        var score = 0
        val rawText = text(stream)
        val quality = StreamQualityParser.parse(stream)
        val activeProfile = JioStbPreferences.streamProfile.value
        when (quality) {
            StreamQuality.P2160 -> score += if (activeProfile == StreamSelectionProfile.BEST_1080P) 300 else 1200
            StreamQuality.P1080 -> score += if (activeProfile == StreamSelectionProfile.BEST_1080P) 1200 else 700
            else -> Unit
        }
        if (quality == StreamQuality.P2160 && IMAX_OPEN_MATTE.containsMatchIn(rawText)) {
            score += 400
        }

        // 1. Smart "Same Release Group" Auto-Next bonus
        if (!preferredBingeGroup.isNullOrBlank()) {
            val bg = stream.behaviorHints?.bingeGroup?.trim()
            if (!bg.isNullOrBlank() && bg.equals(preferredBingeGroup, ignoreCase = true)) {
                score += 220
            }
        }
        if (!preferredReleaseGroup.isNullOrBlank()) {
            val group = extractReleaseGroup(stream)
            if (!group.isNullOrBlank() && group.equals(preferredReleaseGroup, ignoreCase = true)) {
                score += 180
            }
        }

        // 2. Codec compatibility (Amlogic S905X4: HEVC, AV1, and AVC all hardware decoded)
        when {
            VC1.containsMatchIn(rawText) -> score -= 280
            HEVC.containsMatchIn(rawText) -> score += 60
            AV1.containsMatchIn(rawText) -> score += 55
            AVC.containsMatchIn(rawText) -> score += 40
        }

        // 3. Dynamic range (XGIMI Elfin Flip: HDR10 supported; no Dolby Vision Profile 5)
        val hasDv = DOLBY_VISION.containsMatchIn(rawText)
        val hasHdr10 = HDR10_FALLBACK.containsMatchIn(rawText)
        when {
            hasDv && !hasHdr10 -> score -= 400 // DV Profile 5 causes purple/green tint on Elfin Flip
            hasHdr10 && !hasDv -> score += 220 // Native HDR10 / HDR10+ top priority
            hasDv && hasHdr10 -> score += 190  // Hybrid DV+HDR10 cleanly falls back to HDR10 layer
            else -> score += 55                // Clean SDR fallback
        }

        // 4. Audio compatibility (projector speakers / Bluetooth earbuds stereo downmix)
        val hasCompatibleAudio = COMPATIBLE_AUDIO.containsMatchIn(rawText)
        val hasLosslessAudio = LOSSLESS_AUDIO.containsMatchIn(rawText)
        when {
            DDP_EAC3.containsMatchIn(rawText) -> score += 45
            hasCompatibleAudio -> score += 35
            hasLosslessAudio -> score -= 15 // S905X4 handles software downmix cleanly, slight preference for DD+
        }

        // 5. Source pedigree: 4K Blu-ray Encode & WEB-DL sit cleanly ABOVE 4K Remux
        when {
            BLURAY.containsMatchIn(rawText) && !REMUX.containsMatchIn(rawText) -> score += 180
            WEB_DL.containsMatchIn(rawText) -> score += 165
            REMUX.containsMatchIn(rawText) -> score += 95
            WEB.containsMatchIn(rawText) -> score += 45
        }

        // 6. High-quality 4K / 1080p file size curve (sweet spot for 4K BluRay encodes & WEB-DLs)
        val bytes = sizeOf(stream)
        if (bytes != null && bytes > 0L) {
            val gb = bytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
            score += if (isEpisode) {
                when {
                    gb in 3.0..12.0 -> 130 + ((gb - 3.0) / 9.0 * 30.0).toInt()
                    gb > 12.0 && gb <= 20.0 -> 115
                    gb in 1.5..3.0 -> 95
                    gb > 20.0 -> 70
                    gb in 0.6..1.5 -> 50
                    else -> -40
                }
            } else if (quality == StreamQuality.P2160) {
                when {
                    gb in 12.0..35.0 -> 140 + ((gb - 12.0) / 23.0 * 35.0).toInt()
                    gb > 35.0 && gb <= 55.0 -> 120
                    gb in 6.0..12.0 -> 105
                    gb > 55.0 -> 75
                    gb in 3.0..6.0 -> 55
                    else -> -40
                }
            } else {
                when {
                    gb in 8.0..28.0 -> 120 + ((gb - 8.0) / 20.0 * 35.0).toInt()
                    gb > 28.0 && gb <= 40.0 -> 110
                    gb in 4.0..8.0 -> 95
                    gb > 40.0 -> 75
                    gb in 2.0..4.0 -> 55
                    gb in 1.2..2.0 -> 20
                    else -> -40
                }
            }
        }

        // 7. Respect any explicit user preference pills as tie-breakers
        pills.firstOrNull { it.group == Group.CODEC }?.let { pill ->
            if ((if (pill == Pill.HEVC) HEVC else AVC).containsMatchIn(rawText)) score += 10
        }
        pills.firstOrNull { it.group == Group.PICTURE }?.let { pill ->
            if (HDR.containsMatchIn(rawText) == (pill == Pill.HDR)) score += 10
        }
        return score
    }

    /** Backwards-compatible alias for callers expecting [best1080pScore]. */
    fun best1080pScore(
        stream: Stream,
        pills: Set<Pill> = emptySet(),
        preferredReleaseGroup: String? = null,
        preferredBingeGroup: String? = null,
        isEpisode: Boolean = false
    ): Int = best4kHdr10Score(stream, pills, preferredReleaseGroup, preferredBingeGroup, isEpisode)

    /** Whether [stream] matches every picked group but size (for preparing debrid sources ahead). */
    fun matches(stream: Stream, selected: Set<String>): Boolean {
        if (CAM.containsMatchIn(text(stream))) return false
        val q = StreamQualityParser.parse(stream)
        return q == StreamQuality.P2160 || q == StreamQuality.P1080
    }

    private fun distance(quality: StreamQuality?, picked: List<StreamQuality>): Int {
        if (picked.isEmpty()) return 0
        if (quality == null) return 50
        return picked.minOf { target ->
            val steps = quality.ordinal - target.ordinal
            if (steps >= 0) steps * 2 else -steps * 2 - 1
        }
    }

    private fun Pill.quality(): StreamQuality? = when (this) {
        Pill.Q4K -> StreamQuality.P2160
        Pill.Q1080 -> StreamQuality.P1080
        Pill.Q720 -> StreamQuality.P720
        else -> null
    }

    /**
     * Canonical file size resolution in bytes:
     * 1. Structured byte fields (`behaviorHints.videoSize`, `clientResolve.stream.raw.size`, `debridCacheStatus.cachedSize`)
     *    always represent the exact single video file size and take priority over pack sizes in description text.
     * 2. If `💾` episode disk size is present in text, prefer that over `📦` pack size.
     * 3. Otherwise parse size tokens from `name`, `title`, `description`, `filename`, and `badges`.
     */
    fun sizeOf(stream: Stream): Long? {
        stream.behaviorHints?.videoSize?.takeIf { it > 0L }?.let { return it }
        stream.clientResolve?.stream?.raw?.size?.takeIf { it > 0L }?.let { return it }
        stream.debridCacheStatus?.cachedSize?.takeIf { it > 0L }?.let { return it }

        val rawText = text(stream)
        val episodeDiskSizes = EPISODE_DISK_SIZE.findAll(rawText).mapNotNull { m ->
            parseSizeMatch(m.groupValues[1], m.groupValues[2])
        }.toList()
        if (episodeDiskSizes.isNotEmpty()) {
            return episodeDiskSizes.max()
        }

        val textSizes = SIZE.findAll(rawText).mapNotNull { m ->
            parseSizeMatch(m.groupValues[1], m.groupValues[2])
        }.toList()
        if (textSizes.isEmpty()) return null
        if (textSizes.size > 1 && PACK_MARKER.containsMatchIn(rawText)) {
            return textSizes.min()
        }
        return textSizes.max()
    }

    private fun parseSizeMatch(numStr: String, unitStr: String): Long? {
        val normalizedNum = if (THOUSANDS_COMMA.matches(numStr)) {
            numStr.replace(",", "")
        } else {
            numStr.replace(',', '.')
        }
        val value = normalizedNum.toDoubleOrNull() ?: return null
        if (value <= 0.0) return null
        val unit = unitStr.lowercase()
        val factor = when {
            unit.startsWith("t") -> 1024.0 * 1024.0 * 1024.0 * 1024.0
            unit.startsWith("g") -> 1024.0 * 1024.0 * 1024.0
            unit.startsWith("m") -> 1024.0 * 1024.0
            unit.startsWith("k") -> 1024.0
            else -> 1024.0 * 1024.0
        }
        return (value * factor).toLong().takeIf { it > 0L }
    }

    private fun text(stream: Stream): String = listOfNotNull(
        stream.name,
        stream.title,
        stream.description,
        stream.behaviorHints?.filename,
        stream.clientResolve?.filename,
        stream.clientResolve?.torrentName,
        stream.clientResolve?.stream?.raw?.filename,
        stream.clientResolve?.stream?.raw?.torrentName,
        stream.debridCacheStatus?.cachedName,
        stream.badges.takeIf { it.isNotEmpty() }?.joinToString(" ") { it.name }
    ).joinToString(" ")

    private val THOUSANDS_COMMA = Regex("^\\d{1,3}(?:,\\d{3})+(?:\\.\\d+)?$")
    private val IMAX_OPEN_MATTE = Regex("\\b(imax(\\s+enhanced)?|open[\\s.\\-]?matte)\\b", RegexOption.IGNORE_CASE)
    private val CAM = Regex("(?<![a-z0-9])(cam|camrip|hdcam|ts|hdts|telesync|tc|telecine)(?![a-z0-9])", RegexOption.IGNORE_CASE)
    private val VC1 = Regex("(?<![a-z0-9])vc[- .]?1(?![a-z0-9])", RegexOption.IGNORE_CASE)
    private val AV1 = Regex("(?<![a-z0-9])av1(?![a-z0-9])", RegexOption.IGNORE_CASE)
    private val HEVC = Regex("(?<![a-z0-9])(hevc|x265|h\\.?265)(?![a-z0-9])", RegexOption.IGNORE_CASE)
    private val DOLBY_VISION = Regex("(?<![a-z0-9])(dv|dovi|dolby[ ._-]?vision)(?![a-z0-9])", RegexOption.IGNORE_CASE)
    private val HDR10_FALLBACK = Regex("(?<![a-z0-9])(hdr10\\+|hdr10plus|hdr10|hdr|hlg)(?![a-z0-9])", RegexOption.IGNORE_CASE)
    private val WEB_DL = Regex("(?<![a-z0-9])web[ ._-]?dl(?![a-z0-9])", RegexOption.IGNORE_CASE)
    private val DDP_EAC3 = Regex("(?<![a-z0-9])(ddp|dd\\+|e-?ac-?3|eac3)(?![a-z0-9])", RegexOption.IGNORE_CASE)
    private val COMPATIBLE_AUDIO = Regex("(?<![a-z0-9])(ddp|dd\\+|e-?ac-?3|eac3|ac-?3|dd5\\.?1|aac|opus)(?![a-z0-9])", RegexOption.IGNORE_CASE)
    private val LOSSLESS_AUDIO = Regex("(?<![a-z0-9])(truehd|dts-?hd|dts-?x|flac|lpcm)(?![a-z0-9])", RegexOption.IGNORE_CASE)
    private val VIDEO_EXT = Regex("\\.(mkv|mp4|avi|mov|m2ts|ts|webm)$", RegexOption.IGNORE_CASE)
    private val BRACKET_SUFFIX = Regex("\\s*\\[[^\\]]*\\]\\s*$")
    private val RELEASE_GROUP_REGEX = Regex("-([A-Za-z][A-Za-z0-9]{1,19})(?:\\b|$)")
    private val IGNORED_GROUP_TOKENS = setOf(
        "dl", "rip", "hd", "ma", "x", "10bit", "8bit", "hdr", "hdr10", "dv", "dovi",
        "hevc", "avc", "x264", "x265", "h264", "h265", "av1", "aac", "ac3", "eac3",
        "ddp", "atmos", "truehd", "dts", "bluray", "remux", "web", "webdl", "webrip",
        "hdtv", "1080p", "2160p", "720p", "4k", "dual", "multi", "eng", "hindi", "proper", "repack"
    )
    private val AVC = Regex("(?<![a-z0-9])(avc|x264|h\\.?264)(?![a-z0-9])", RegexOption.IGNORE_CASE)
    private val HDR = Regex("(?<![a-z0-9])(hdr|hdr10|hdr10\\+|hdr10plus|dv|dovi|dolby ?vision)(?![a-z0-9])", RegexOption.IGNORE_CASE)
    private val REMUX = Regex("(?<![a-z0-9])remux(?![a-z0-9])", RegexOption.IGNORE_CASE)
    private val BLURAY = Regex("(?<![a-z0-9])(blu-?ray|bdrip|brrip|bd)(?![a-z0-9])", RegexOption.IGNORE_CASE)
    private val WEB = Regex("(?<![a-z0-9])(web|web-?dl|web-?rip|webrip)(?![a-z0-9])", RegexOption.IGNORE_CASE)
    private val ATMOS_DTS = Regex("(?<![a-z0-9])(atmos|dts|dts-?hd|dts-?x|truehd)(?![a-z0-9])", RegexOption.IGNORE_CASE)
    private val PACK_MARKER = Regex("(📦|📁|\\bpack\\b|\\bcomplete\\b)", RegexOption.IGNORE_CASE)
    private val SIZE = Regex("(\\d+(?:[.,]\\d+)?)\\s*(TB|TiB|GB|GiB|MB|MiB)(?![a-z/])", RegexOption.IGNORE_CASE)
    private val EPISODE_DISK_SIZE = Regex("💾\\s*(\\d+(?:[.,]\\d+)?)\\s*(TB|TiB|GB|GiB|MB|MiB)(?![a-z/])", RegexOption.IGNORE_CASE)
    private val UNCACHED_MARKER = Regex("(\\[[a-z]{2,4}\\s*download\\]|\\buncached\\b|⏳|❌|magnet:)", RegexOption.IGNORE_CASE)
    private val CACHED_MARKER = Regex("(\\[[a-z]{2,4}\\+\\]|⚡|\\binstant\\b|\\bcached\\b)", RegexOption.IGNORE_CASE)
}
