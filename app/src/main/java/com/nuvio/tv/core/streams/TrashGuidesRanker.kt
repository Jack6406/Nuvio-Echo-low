package com.nuvio.tv.core.streams

import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.domain.model.StreamDebridCacheState

/**
 * TRaSH Guides-inspired stream scorer used to identify the single best release
 * in a stream list and drive the white "BEST" badge.
 *
 * Scoring prioritizes:
 * 1. Instant / Debrid-cached availability
 * 2. Resolution & source tier (Remux > BluRay > WEB-DL > WEBRip > HDTV; penalizes CAM/TS)
 * 3. TRaSH Tier-1/Tier-2 release groups (penalizes known micro-encode / LQ groups)
 * 4. Audio & HDR quality (TrueHD/Atmos/DTS-HD MA, DV/HDR10+, HEVC/AV1, PROPER/REPACK)
 */
object TrashGuidesRanker {

    private val CAM_REGEX = Regex(
        """(?i)\b(cam|camrip|hdcam|ts|hdts|telesync|telecine|tc|scr|dvdscr|r5|workprint|sample)\b"""
    )
    private val HARDCODED_REGEX = Regex(
        """(?i)\b(hc|korsub|hardsub|3d|hsbs|hou)\b"""
    )
    private val REMUX_REGEX = Regex("""(?i)\bremux\b""")
    private val BLURAY_REGEX = Regex("""(?i)\b(blu[-.\s]?ray|bdrip|brrip|uhd[-.\s]?rip)\b""")
    private val WEBDL_REGEX = Regex("""(?i)\b(web[-.\s]?dl|webdl)\b""")
    private val WEBRIP_REGEX = Regex("""(?i)\bweb[-.\s]?rip\b""")
    private val HDTV_REGEX = Regex("""(?i)\b(hdtv|pdtv)\b""")
    private val DVDRIP_REGEX = Regex("""(?i)\b(dvdrip|dvd)\b""")

    private val RES_4K_REGEX = Regex("""(?i)\b(2160p|4k|uhd)\b""")
    private val RES_1080_REGEX = Regex("""(?i)\b(1080p|1080i|fhd)\b""")
    private val RES_720_REGEX = Regex("""(?i)\b(720p|hd)\b""")
    private val RES_SD_REGEX = Regex("""(?i)\b(480p|360p|576p|sd)\b""")

    private val TIER1_BLURAY_GROUPS = Regex(
        """(?i)(?:^|[\s.\-_\[(\/])(framestor|epsilon|cinephiles|kralimarko|triton|bmf|ctrlhd|don|ebp|hidt|hifi|ncmt|ntb|sbr|tayto|zq|hone|playbd|w4nk3r|c0ke|decibel|d-z0n3|ift|pter|viethd|wiki)(?:$|[\s.\-_\]\)\/])"""
    )
    private val TIER1_WEB_GROUPS = Regex(
        """(?i)(?:^|[\s.\-_\[(\/])(flux|ntb|ntg|cmrg|kitsune|tepes|smurf|peculate|ethel|nosivid|playweb|rawr|rtn|successfulcrab|t6d|tommy|xebec|monkee|byndr|kings|mzabi|cakes|glhf|ggez|syg|edith|kogi|syncopy|deflate)(?:$|[\s.\-_\]\)\/])"""
    )
    private val LOW_QUALITY_GROUPS = Regex(
        """(?i)(?:^|[\s.\-_\[(\/])(yify|yts|psa|megusta|eztv|fgt|stuttershit|bone|pahe|galaxyrg|galaxytv|tgx|x0r|rmteam|worldmkv|ion10|rarbg)(?:$|[\s.\-_\]\)\/])"""
    )

    private val DV_REGEX = Regex("""(?i)\b(dv|dovi|dolby[\s.\-]?vision)\b""")
    private val HDR10PLUS_REGEX = Regex("""(?i)\bhdr10\+|hdr10plus\b""")
    private val HDR_REGEX = Regex("""(?i)\b(hdr10|hdr|hlg)\b""")
    private val TEN_BIT_REGEX = Regex("""(?i)\b10[\s.\-]?bit\b""")

    private val LOSSLESS_AUDIO_REGEX = Regex("""(?i)\b(truehd|atmos|dts[\s.\-]?hd[\s.\-]?ma|dts[\s.\-]?x|lpcm|flac)\b""")
    private val DDP_REGEX = Regex("""(?i)\b(ddp|dd\+|eac3|e-ac-3|dd5\.1|ac3)\b""")
    private val DTS_REGEX = Regex("""(?i)\bdts\b""")

    private val HEVC_REGEX = Regex("""(?i)\b(hevc|x265|h\.?265)\b""")
    private val AV1_REGEX = Regex("""(?i)\bav1\b""")
    private val AVC_REGEX = Regex("""(?i)\b(avc|x264|h\.?264)\b""")

    private val PROPER_REGEX = Regex("""(?i)\b(proper|repack|rerip)\b""")
    private val CACHED_TEXT_REGEX = Regex("""(?i)(⚡|\bcached\b|\binstant\b|\[(tb|rd|ad|pm|dl|ed|oc)\+\])""")

    fun score(stream: Stream): Int {
        if (com.nuvio.tv.core.player.JioStbPreferences.deadLinkAutoSkipEnabled.value &&
            com.nuvio.tv.core.player.JioStbPreferences.isBlacklistedForSession(stream.url ?: stream.infoHash)
        ) {
            return -50_000
        }
        val maxGb = com.nuvio.tv.core.player.JioStbPreferences.effectiveMaxFileSizeGb()
        val profile = com.nuvio.tv.core.player.JioStbPreferences.streamProfile.value
        val text = buildString {
            stream.name?.let { append(it).append(' ') }
            stream.title?.let { append(it).append(' ') }
            stream.description?.let { append(it).append(' ') }
            stream.behaviorHints?.filename?.let { append(it).append(' ') }
            stream.debridCacheStatus?.cachedName?.let { append(it).append(' ') }
            stream.quality?.let { append(it).append(' ') }
        }

        var total = 0

        // 1. Cached / Instant playback strongly preferred
        val isCached = stream.debridCacheStatus?.state == StreamDebridCacheState.CACHED ||
            stream.clientResolve?.isCached == true ||
            CACHED_TEXT_REGEX.containsMatchIn(text)
        if (isCached) total += 1000

        // 2. Reject CAM / TS / Hardcoded / 3D
        if (CAM_REGEX.containsMatchIn(text)) total -= 1500
        if (HARDCODED_REGEX.containsMatchIn(text)) total -= 400

        if (maxGb > 0) {
            val sizeBytes = com.nuvio.tv.core.player.AutoPlayPreferences.sizeOf(stream)
            if (sizeBytes != null && sizeBytes > maxGb.toLong() * 1024L * 1024L * 1024L) {
                total -= 1200
            }
        }

        // 3. Resolution (unified with JioStbPreferences.streamProfile)
        val prefer1080 = profile == com.nuvio.tv.core.player.StreamSelectionProfile.BEST_1080P
        total += when {
            stream.qualityValue >= 2160 || RES_4K_REGEX.containsMatchIn(text) -> if (prefer1080) 120 else 360
            stream.qualityValue >= 1080 || RES_1080_REGEX.containsMatchIn(text) -> if (prefer1080) 360 else 180
            stream.qualityValue >= 720 || RES_720_REGEX.containsMatchIn(text) -> 80
            RES_SD_REGEX.containsMatchIn(text) -> -150
            else -> 0
        }

        // 4. Source tier (4K Blu-ray Encode & WEB-DL sit cleanly above 4K Remux)
        total += when {
            BLURAY_REGEX.containsMatchIn(text) && !REMUX_REGEX.containsMatchIn(text) -> 220
            WEBDL_REGEX.containsMatchIn(text) -> 200
            REMUX_REGEX.containsMatchIn(text) -> 120
            WEBRIP_REGEX.containsMatchIn(text) -> 80
            HDTV_REGEX.containsMatchIn(text) -> 40
            DVDRIP_REGEX.containsMatchIn(text) -> -100
            else -> 0
        }

        // 5. TRaSH release group reputation
        if (TIER1_BLURAY_GROUPS.containsMatchIn(text)) total += 150
        else if (TIER1_WEB_GROUPS.containsMatchIn(text)) total += 130
        if (LOW_QUALITY_GROUPS.containsMatchIn(text)) total -= 220

        // 6. HDR / Dynamic range (HDR10 & Hybrid DV+HDR10 prioritized; DV-only Profile 5 penalized)
        val hasDv = DV_REGEX.containsMatchIn(text)
        val hasHdr10Plus = HDR10PLUS_REGEX.containsMatchIn(text)
        val hasHdr = hasHdr10Plus || HDR_REGEX.containsMatchIn(text)
        total += when {
            hasDv && !hasHdr -> -350
            hasHdr10Plus && !hasDv -> 160
            hasHdr && !hasDv -> 145
            hasDv && hasHdr -> 130
            else -> 25
        }
        if (TEN_BIT_REGEX.containsMatchIn(text)) total += 15

        // 7. Audio
        total += when {
            DDP_REGEX.containsMatchIn(text) -> 45
            LOSSLESS_AUDIO_REGEX.containsMatchIn(text) -> 35
            DTS_REGEX.containsMatchIn(text) -> 25
            else -> 0
        }

        // 8. Video codec (S905X4 hardware decodes HEVC, AV1, and AVC)
        total += when {
            HEVC_REGEX.containsMatchIn(text) -> 35
            AV1_REGEX.containsMatchIn(text) -> 30
            AVC_REGEX.containsMatchIn(text) -> 15
            else -> 0
        }

        // 9. Repack / Proper bonus
        if (PROPER_REGEX.containsMatchIn(text)) total += 30

        return total
    }

    /**
     * Returns the index of the highest-scoring stream in [streams], or -1 if empty.
     * Ties preserve the earlier stream in the list.
     */
    fun bestIndex(streams: List<Stream>): Int {
        if (streams.isEmpty()) return -1
        var bestIdx = 0
        var bestScore = Int.MIN_VALUE
        for (i in streams.indices) {
            val s = score(streams[i])
            if (s > bestScore) {
                bestScore = s
                bestIdx = i
            }
        }
        return bestIdx
    }

    private fun resolutionBucket(stream: Stream): Int {
        if (stream.qualityValue >= 2160) return 2160
        if (stream.qualityValue >= 1080) return 1080
        if (stream.qualityValue >= 720) return 720
        val text = buildString {
            stream.name?.let { append(it).append(' ') }
            stream.title?.let { append(it).append(' ') }
            stream.description?.let { append(it).append(' ') }
            stream.quality?.let { append(it).append(' ') }
        }
        return when {
            RES_4K_REGEX.containsMatchIn(text) -> 2160
            RES_1080_REGEX.containsMatchIn(text) -> 1080
            RES_720_REGEX.containsMatchIn(text) -> 720
            else -> 0
        }
    }

    /**
     * Caps [streams] to at most [maxPerResolution] highest-scoring releases per resolution tier
     * (4K, 1080p, 720p, Other) to prevent UI/RAM slowdown when addons return 500+ links,
     * and promotes the single highest-scoring BEST stream to index 0.
     */
    fun capAndPromoteBest(streams: List<Stream>, maxPerResolution: Int = 30): List<Stream> {
        if (streams.size <= 1) return streams
        val scored = streams.mapIndexed { idx, stream ->
            Triple(stream, score(stream), idx)
        }
        val capped = if (streams.size > maxPerResolution) {
            val buckets = LinkedHashMap<Int, MutableList<Triple<Stream, Int, Int>>>()
            for (entry in scored) {
                val b = resolutionBucket(entry.first)
                buckets.getOrPut(b) { ArrayList() }.add(entry)
            }
            val keptIndices = HashSet<Int>(maxPerResolution * buckets.size)
            for (list in buckets.values) {
                if (list.size <= maxPerResolution) {
                    for (e in list) keptIndices.add(e.third)
                } else {
                    list.sortedWith(compareByDescending<Triple<Stream, Int, Int>> { it.second }.thenBy { it.third })
                        .take(maxPerResolution)
                        .forEach { keptIndices.add(it.third) }
                }
            }
            scored.filter { it.third in keptIndices }
        } else {
            scored
        }
        if (capped.isEmpty()) return emptyList()
        var bestPos = 0
        var bestScore = Int.MIN_VALUE
        for (i in capped.indices) {
            if (capped[i].second > bestScore) {
                bestScore = capped[i].second
                bestPos = i
            }
        }
        if (bestPos == 0) return capped.map { it.first }
        val result = ArrayList<Stream>(capped.size)
        result.add(capped[bestPos].first)
        for (i in capped.indices) {
            if (i != bestPos) result.add(capped[i].first)
        }
        return result
    }
}
