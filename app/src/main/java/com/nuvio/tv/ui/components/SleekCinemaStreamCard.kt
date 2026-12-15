@file:OptIn(
    androidx.tv.material3.ExperimentalTvMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)

package com.nuvio.tv.ui.components

import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.nuvio.tv.core.player.AutoPlayPreferences
import com.nuvio.tv.core.streams.StreamQuality
import com.nuvio.tv.core.streams.StreamQualityParser
import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.domain.model.StreamBadge
import java.util.Locale

@Immutable
internal data class SleekStreamMetadata(
    val resolutionLabel: String,
    val qualityTier: StreamQuality?,
    val isCached: Boolean,
    val isUncached: Boolean,
    val sourceLine: String,
    val releaseGroup: String?,
    val hdrTag: String?,
    val audioTag: String?,
    val codecTag: String?,
    val isYourMedia: Boolean,
    val isTorbox: Boolean,
    val fileSizeNumber: String?,
    val fileSizeUnit: String?,
    val bitrateLabel: String?,
    val audioLanguages: String?,
    val subtitleLanguages: String?,
    val runtimeLabel: String?,
    val fallbackBadges: List<StreamBadge>,
    val rawFilename: String,
    val providerTag: String
)

private val HDR_DV_REGEX = Regex("(?<![a-z0-9])(dolby[ ._-]?vision|dovi|dv)(?![a-z0-9])", RegexOption.IGNORE_CASE)
private val HDR10_PLUS_REGEX = Regex("(?<![a-z0-9])(hdr10\\+|hdr10plus)(?![a-z0-9])", RegexOption.IGNORE_CASE)
private val HDR10_REGEX = Regex("(?<![a-z0-9])hdr10(?![a-z0-9+])", RegexOption.IGNORE_CASE)
private val HDR_GENERIC_REGEX = Regex("(?<![a-z0-9])(hdr|hlg)(?![a-z0-9])", RegexOption.IGNORE_CASE)

private val CODEC_HEVC_REGEX = Regex("(?<![a-z0-9])(hevc|x265|h\\.?265)(?![a-z0-9])", RegexOption.IGNORE_CASE)
private val CODEC_AVC_REGEX = Regex("(?<![a-z0-9])(avc|x264|h\\.?264)(?![a-z0-9])", RegexOption.IGNORE_CASE)
private val CODEC_AV1_REGEX = Regex("(?<![a-z0-9])av1(?![a-z0-9])", RegexOption.IGNORE_CASE)
private val CODEC_VC1_REGEX = Regex("(?<![a-z0-9])vc[- .]?1(?![a-z0-9])", RegexOption.IGNORE_CASE)

private val AUDIO_ATMOS_REGEX = Regex("(?<![a-z0-9])atmos(?![a-z0-9])", RegexOption.IGNORE_CASE)
private val AUDIO_TRUEHD_REGEX = Regex("(?<![a-z0-9])truehd(?![a-z0-9])", RegexOption.IGNORE_CASE)
private val AUDIO_DTS_HD_REGEX = Regex("(?<![a-z0-9])(dts-?hd(?:[ ._-]?ma)?|dts-?x)(?![a-z0-9])", RegexOption.IGNORE_CASE)
private val AUDIO_DDP_REGEX = Regex("(?<![a-z0-9])(ddp|dd\\+|e-?ac-?3|eac3)(?![a-z0-9])", RegexOption.IGNORE_CASE)
private val AUDIO_AC3_REGEX = Regex("(?<![a-z0-9])(ac-?3|dd5\\.?1|dolby[ ._-]?digital)(?![a-z0-9])", RegexOption.IGNORE_CASE)
private val AUDIO_DTS_REGEX = Regex("(?<![a-z0-9])dts(?![a-z0-9])", RegexOption.IGNORE_CASE)
private val AUDIO_AAC_REGEX = Regex("(?<![a-z0-9])aac(?![a-z0-9])", RegexOption.IGNORE_CASE)
private val AUDIO_CH_REGEX = Regex("(?<![0-9])(7\\.1|5\\.1|2\\.0)(?![0-9])")

private val SRC_REMUX_REGEX = Regex("(?<![a-z0-9])remux(?![a-z0-9])", RegexOption.IGNORE_CASE)
private val SRC_BLURAY_REGEX = Regex("(?<![a-z0-9])(blu-?ray|bdrip|brrip)(?![a-z0-9])", RegexOption.IGNORE_CASE)
private val SRC_WEBDL_REGEX = Regex("(?<![a-z0-9])web[ ._-]?dl(?![a-z0-9])", RegexOption.IGNORE_CASE)
private val SRC_WEBRIP_REGEX = Regex("(?<![a-z0-9])web[ ._-]?rip(?![a-z0-9])", RegexOption.IGNORE_CASE)
private val SRC_HDTV_REGEX = Regex("(?<![a-z0-9])hdtv(?![a-z0-9])", RegexOption.IGNORE_CASE)

private val SERVICE_PATTERNS: List<Pair<Regex, String>> = listOf(
    Regex("(?<![a-z0-9])(amzn|amazon|prime[ ._-]?video)(?![a-z0-9])", RegexOption.IGNORE_CASE) to "Prime Video",
    Regex("(?<![a-z0-9])(nf|netflix)(?![a-z0-9])", RegexOption.IGNORE_CASE) to "Netflix",
    Regex("(?<![a-z0-9])(atvp|apple[ ._-]?tv\\+?)(?![a-z0-9])", RegexOption.IGNORE_CASE) to "Apple TV+",
    Regex("(?<![a-z0-9])(dsnp|disney\\+?)(?![a-z0-9])", RegexOption.IGNORE_CASE) to "Disney+",
    Regex("(?<![a-z0-9])(hmax|max|hbo)(?![a-z0-9])", RegexOption.IGNORE_CASE) to "Max",
    Regex("(?<![a-z0-9])(hulu)(?![a-z0-9])", RegexOption.IGNORE_CASE) to "Hulu",
    Regex("(?<![a-z0-9])(pmtp|paramount\\+?)(?![a-z0-9])", RegexOption.IGNORE_CASE) to "Paramount+",
    Regex("(?<![a-z0-9])(pcok|peacock)(?![a-z0-9])", RegexOption.IGNORE_CASE) to "Peacock",
    Regex("(?<![a-z0-9])(ma|movies[ ._-]?anywhere)(?![a-z0-9])", RegexOption.IGNORE_CASE) to "Movies Anywhere"
)

private val YOUR_MEDIA_REGEX = Regex("(?<![a-z0-9])(your[ ._-]?media|cloud|my[ ._-]?library|personal)(?![a-z0-9])", RegexOption.IGNORE_CASE)
private val TORBOX_REGEX = Regex("(?<![a-z0-9])(torbox|tb\\+|tb[ ._-]?instant|\\[tb\\+?\\])(?![a-z0-9])", RegexOption.IGNORE_CASE)
private val AUDIO_LANG_LINE_REGEX = Regex("(?:audio|🔊|🗣)\\s*[:\\-]?\\s*([^\\n|•]+)", RegexOption.IGNORE_CASE)
private val SUB_LANG_LINE_REGEX = Regex("(?:subs?|subtitles?|💬)\\s*[:\\-]?\\s*([^\\n|•]+)", RegexOption.IGNORE_CASE)
private val CHANNEL_ONLY_REGEX = Regex("^[\\d.\\s/ch]+$", RegexOption.IGNORE_CASE)

internal fun parseSleekStreamMetadata(
    stream: Stream,
    runtimeMinutes: Int? = null
): SleekStreamMetadata {
    val combined = listOfNotNull(
        stream.name,
        stream.title,
        stream.description,
        stream.behaviorHints?.filename,
        stream.clientResolve?.filename,
        stream.clientResolve?.torrentName,
        stream.clientResolve?.stream?.raw?.filename,
        stream.debridCacheStatus?.cachedName,
        stream.addonName,
        stream.badges.takeIf { it.isNotEmpty() }?.joinToString(" ") { it.name }
    ).joinToString("\n")

    val quality = StreamQualityParser.parse(stream)
    val resolutionLabel = quality?.label
        ?: stream.quality?.takeIf { it.isNotBlank() }
        ?: "HD"

    val isCached = AutoPlayPreferences.isCachedDebrid(stream)
    val isUncached = AutoPlayPreferences.isUncachedOrDownload(stream)

    val sourceType = when {
        SRC_REMUX_REGEX.containsMatchIn(combined) -> "BluRay Remux"
        SRC_BLURAY_REGEX.containsMatchIn(combined) -> "BluRay"
        SRC_WEBDL_REGEX.containsMatchIn(combined) -> "WEB-DL"
        SRC_WEBRIP_REGEX.containsMatchIn(combined) -> "WEBRip"
        SRC_HDTV_REGEX.containsMatchIn(combined) -> "HDTV"
        else -> null
    }
    val serviceName = SERVICE_PATTERNS.firstOrNull { (regex, _) -> regex.containsMatchIn(combined) }?.second
    val sourceLine = when {
        sourceType != null && serviceName != null -> "$sourceType · $serviceName"
        sourceType != null -> sourceType
        serviceName != null -> serviceName
        else -> stream.getDisplayNameOrNull()
            ?.lines()
            ?.firstOrNull { it.isNotBlank() }
            ?.trim()
            ?.take(42)
            ?: stream.addonName
    }

    val releaseGroup = AutoPlayPreferences.extractReleaseGroup(stream)

    val hasDv = HDR_DV_REGEX.containsMatchIn(combined)
    val hasHdr10Plus = HDR10_PLUS_REGEX.containsMatchIn(combined)
    val hasHdr10 = HDR10_REGEX.containsMatchIn(combined)
    val hasHdrGeneric = HDR_GENERIC_REGEX.containsMatchIn(combined)
    val hdrTag = when {
        hasDv && (hasHdr10Plus || hasHdr10) -> "DV · HDR10"
        hasDv -> "Dolby Vision"
        hasHdr10Plus -> "HDR10+"
        hasHdr10 -> "HDR10"
        hasHdrGeneric -> "HDR"
        else -> null
    }

    val ch = AUDIO_CH_REGEX.find(combined)?.groupValues?.getOrNull(1)
    val hasAtmos = AUDIO_ATMOS_REGEX.containsMatchIn(combined)
    val audioBase = when {
        AUDIO_TRUEHD_REGEX.containsMatchIn(combined) -> if (hasAtmos) "TrueHD Atmos" else "TrueHD"
        AUDIO_DTS_HD_REGEX.containsMatchIn(combined) -> "DTS-HD MA"
        AUDIO_DDP_REGEX.containsMatchIn(combined) -> if (hasAtmos) "Atmos · DD+" else "DD+"
        AUDIO_AC3_REGEX.containsMatchIn(combined) -> "DD"
        AUDIO_DTS_REGEX.containsMatchIn(combined) -> "DTS"
        AUDIO_AAC_REGEX.containsMatchIn(combined) -> "AAC"
        hasAtmos -> "Atmos"
        else -> null
    }
    val audioTag = when {
        audioBase != null && ch != null -> "$audioBase $ch"
        audioBase != null -> audioBase
        ch != null -> ch
        else -> null
    }

    val codecTag = when {
        CODEC_AV1_REGEX.containsMatchIn(combined) -> "AV1"
        CODEC_HEVC_REGEX.containsMatchIn(combined) -> "HEVC"
        CODEC_AVC_REGEX.containsMatchIn(combined) -> "AVC"
        CODEC_VC1_REGEX.containsMatchIn(combined) -> "VC-1"
        else -> null
    }

    val isYourMedia = YOUR_MEDIA_REGEX.containsMatchIn(combined)
    val isTorbox = TORBOX_REGEX.containsMatchIn(combined) ||
        stream.clientResolve?.service?.equals("torbox", ignoreCase = true) == true

    val bytes = AutoPlayPreferences.sizeOf(stream)
    val (sizeNum, sizeUnit) = if (bytes != null && bytes > 0L) {
        val gb = bytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
        if (gb >= 1.0) {
            String.format(Locale.US, "%.2f", gb) to "GB"
        } else {
            val mb = bytes.toDouble() / (1024.0 * 1024.0)
            String.format(Locale.US, "%.0f", mb) to "MB"
        }
    } else {
        null to null
    }

    val bitrateLabel = if (bytes != null && bytes > 0L && runtimeMinutes != null && runtimeMinutes > 0) {
        val mbps = (bytes.toDouble() * 8.0) / (runtimeMinutes.toDouble() * 60.0 * 1_000_000.0)
        if (mbps in 0.2..250.0) {
            String.format(Locale.US, "%.1f Mbps", mbps)
        } else {
            null
        }
    } else {
        null
    }
    val runtimeLabel = runtimeMinutes?.takeIf { it > 0 }?.let { mins ->
        val h = mins / 60
        val m = mins % 60
        when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }
    val fallbackBadges = buildList {
        add(StreamBadge(name = resolutionLabel))
        sourceLine.takeIf { it.isNotBlank() }?.let { add(StreamBadge(name = it)) }
        hdrTag?.let { add(StreamBadge(name = it)) }
        audioTag?.let { add(StreamBadge(name = it)) }
        codecTag?.let { add(StreamBadge(name = it)) }
        if (isYourMedia) add(StreamBadge(name = "Your Media"))
    }.distinctBy { it.name.lowercase(Locale.US) }

    val audioLangs = AUDIO_LANG_LINE_REGEX.find(combined)?.groupValues?.getOrNull(1)
        ?.trim()
        ?.takeIf { it.isNotBlank() && !CHANNEL_ONLY_REGEX.matches(it) }
        ?.take(48)
    val subLangs = SUB_LANG_LINE_REGEX.find(combined)?.groupValues?.getOrNull(1)
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        ?.take(48)

    val rawFilename = listOfNotNull(
        stream.behaviorHints?.filename,
        stream.clientResolve?.filename,
        stream.clientResolve?.stream?.raw?.filename,
        stream.debridCacheStatus?.cachedName,
        stream.title?.lines()?.firstOrNull { it.isNotBlank() },
        stream.description?.lines()?.firstOrNull { it.isNotBlank() },
        stream.name
    ).firstOrNull { it.isNotBlank() }?.trim() ?: stream.addonName

    val providerTag = when {
        isTorbox -> "TORBOX"
        stream.clientResolve?.service?.isNotBlank() == true -> stream.clientResolve.service.uppercase(Locale.US)
        else -> stream.addonName.uppercase(Locale.US).take(14)
    }

    return SleekStreamMetadata(
        resolutionLabel = resolutionLabel,
        qualityTier = quality,
        isCached = isCached,
        isUncached = isUncached,
        sourceLine = sourceLine,
        releaseGroup = releaseGroup,
        hdrTag = hdrTag,
        audioTag = audioTag,
        codecTag = codecTag,
        isYourMedia = isYourMedia,
        isTorbox = isTorbox,
        fileSizeNumber = sizeNum,
        fileSizeUnit = sizeUnit,
        bitrateLabel = bitrateLabel,
        runtimeLabel = runtimeLabel,
        fallbackBadges = fallbackBadges,
        audioLanguages = audioLangs,
        subtitleLanguages = subLangs,
        rawFilename = rawFilename,
        providerTag = providerTag
    )
}

@Composable
internal fun SleekCinemaStreamCard(
    stream: Stream,
    onClick: () -> Unit,
    runtimeMinutes: Int? = null,
    isCurrentStream: Boolean = false,
    isBestMatch: Boolean = false,
    compact: Boolean = false,
    dynamicAccent: Color? = null,
    focusRequester: FocusRequester? = null,
    onFocusChanged: ((Boolean) -> Unit)? = null,
    onUpKey: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val meta = remember(stream, runtimeMinutes) {
        parseSleekStreamMetadata(stream, runtimeMinutes)
    }
    var isFocused by remember { mutableStateOf(false) }

    val cardShape = RoundedCornerShape(14.dp)
    val (tileBg, tileBorder, resTextColor, accentColor) = when (meta.qualityTier) {
        StreamQuality.P2160 -> QuadColor(
            Color.White.copy(alpha = 0.18f),
            Color.White.copy(alpha = 0.52f),
            Color.White,
            Color.White
        )
        StreamQuality.P1080 -> QuadColor(
            Color.White.copy(alpha = 0.14f),
            Color.White.copy(alpha = 0.44f),
            Color.White,
            Color.White
        )
        else -> QuadColor(
            Color.White.copy(alpha = 0.09f),
            Color.White.copy(alpha = 0.24f),
            Color.White.copy(alpha = 0.90f),
            Color.White
        )
    }

    // Clear neutral frosted-glass surface (no dark/blue tint) so artwork shines through
    val containerBg = if (isFocused) {
        Color.White.copy(alpha = 0.24f)
    } else {
        Color.White.copy(alpha = 0.06f)
    }
    val borderColor = when {
        isFocused -> Color.White.copy(alpha = 0.56f)
        isCurrentStream -> Color(0xFF34D399).copy(alpha = 0.72f)
        else -> Color.White.copy(alpha = 0.16f)
    }

    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(onClick) {
                detectTapGestures(onTap = { onClick() })
            }
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged {
                isFocused = it.isFocused
                onFocusChanged?.invoke(it.isFocused)
            }
            .then(
                if (onUpKey != null) {
                    Modifier.onKeyEvent { event ->
                        if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN && event.key == Key.DirectionUp) {
                            onUpKey()
                            true
                        } else {
                            false
                        }
                    }
                } else {
                    Modifier
                }
            ),
        colors = CardDefaults.colors(
            containerColor = containerBg,
            focusedContainerColor = Color.White.copy(alpha = 0.24f)
        ),
        shape = CardDefaults.shape(shape = cardShape),
        border = CardDefaults.border(
            border = Border(
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            if (isCurrentStream) Color(0xFF34D399).copy(alpha = 0.78f) else Color.White.copy(alpha = 0.30f),
                            if (isCurrentStream) Color(0xFF34D399).copy(alpha = 0.42f) else Color.White.copy(alpha = 0.10f)
                        )
                    )
                ),
                shape = cardShape
            ),
            focusedBorder = Border(
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White,
                            Color.White.copy(alpha = 0.72f)
                        )
                    )
                ),
                shape = cardShape
            )
        ),
        scale = CardDefaults.scale(focusedScale = 1.008f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Slim left vertical focus accent bar
            Box(
                modifier = Modifier
                    .width(if (isFocused) 3.5.dp else 0.dp)
                    .fillMaxHeight()
                    .padding(vertical = 7.dp)
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(accentColor)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(
                        horizontal = if (compact) 8.dp else 10.dp,
                        vertical = if (compact) 5.dp else 6.dp
                    )
            ) {
                // Compact primary row: [Resolution/Cached Tile] [Source + Chips] [Size + Bitrate]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Compact Resolution + Cache status tile
                    Column(
                        modifier = Modifier
                            .width(if (compact) 50.dp else 54.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(tileBg)
                            .border(1.dp, tileBorder, RoundedCornerShape(8.dp))
                            .padding(vertical = 4.dp, horizontal = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = meta.resolutionLabel,
                            color = resTextColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        val statusText = when {
                            meta.isCached -> "⚡ CACHED"
                            meta.isUncached -> "P2P"
                            else -> "DIRECT"
                        }
                        val statusColor = when {
                            meta.isCached -> Color(0xFF34D399)
                            meta.isUncached -> Color(0xFF9CA3AF)
                            else -> Color(0xFF93C5FD)
                        }
                        Text(
                            text = statusText,
                            color = statusColor,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.2.sp,
                            maxLines = 1
                        )
                    }

                    // Center: Source + release group + inline chips
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = meta.sourceLine,
                                color = Color.White,
                                fontSize = if (compact) 12.5.sp else 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (!meta.releaseGroup.isNullOrBlank()) {
                                Text(
                                    text = meta.releaseGroup,
                                    color = Color(0xFFB4BCC8),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                            if (isCurrentStream) {
                                SleekPillChip(
                                    text = "PLAYING",
                                    bg = Color(0xFF103628).copy(alpha = 0.85f),
                                    fg = Color(0xFF34D399)
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (isBestMatch && !isCurrentStream) {
                                SleekPillChip(
                                    text = "BEST",
                                    bg = Color.White.copy(alpha = 0.24f),
                                    fg = Color.White
                                )
                            }
                            meta.hdrTag?.let {
                                SleekPillChip(
                                    text = it,
                                    bg = Color(0xFF332610).copy(alpha = 0.78f),
                                    fg = Color(0xFFF5B841)
                                )
                            }
                            meta.audioTag?.let {
                                SleekPillChip(
                                    text = it,
                                    bg = Color.White.copy(alpha = 0.11f),
                                    fg = Color(0xFFE5E7EB)
                                )
                            }
                            meta.codecTag?.let {
                                SleekPillChip(
                                    text = it,
                                    bg = Color.White.copy(alpha = 0.09f),
                                    fg = Color(0xFFCBD5E1)
                                )
                            }
                            if (meta.isYourMedia) {
                                SleekPillChip(
                                    text = "Your Media",
                                    bg = Color(0xFF233063).copy(alpha = 0.78f),
                                    fg = Color(0xFF93B4FF)
                                )
                            }
                        }
                    }

                    // Right: File size + Bitrate
                    if (meta.fileSizeNumber != null) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = meta.fileSizeNumber,
                                    color = Color.White,
                                    fontSize = if (compact) 13.sp else 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    maxLines = 1
                                )
                                Text(
                                    text = meta.fileSizeUnit.orEmpty(),
                                    color = Color(0xFFB4BCC8),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(bottom = 1.dp)
                                )
                            }
                            val rightSub = listOfNotNull(meta.bitrateLabel, meta.runtimeLabel).joinToString(" · ")
                            if (rightSub.isNotEmpty()) {
                                Text(
                                    text = rightSub,
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 10.sp,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Fixed-height compact footer on ALL cards (eliminates D-pad scroll jank and ensures
                // consistent badges across every link).
                val effectiveBadges = remember(stream.badges, meta.fallbackBadges) {
                    if (stream.badges.isNotEmpty()) stream.badges else meta.fallbackBadges
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!meta.audioLanguages.isNullOrBlank() || !meta.subtitleLanguages.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            meta.audioLanguages?.let { audio ->
                                Text(
                                    text = "Audio: $audio",
                                    color = Color(0xFFE5E7EB),
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            meta.subtitleLanguages?.let { subs ->
                                Text(
                                    text = "Subs: $subs",
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                        }
                    }

                    if (effectiveBadges.isNotEmpty()) {
                        StreamBadgeChips(
                            badges = effectiveBadges,
                            fileSizeBytes = null,
                            showFileSizeBadge = false,
                            animate = false,
                            focused = isFocused
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = if (isFocused) 0.34f else 0.20f))
                            .padding(horizontal = 8.dp, vertical = 3.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = meta.rawFilename,
                            color = Color(0xFFD1D5DB).copy(alpha = if (isFocused) 1f else 0.78f),
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = meta.providerTag,
                            color = Color(0xFF9CA3AF),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SleekPillChip(
    text: String,
    bg: Color,
    fg: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
internal fun TorboxStatusPill(
    connected: Boolean,
    label: String = if (connected) "Torbox Connected" else "Debrid Ready",
    modifier: Modifier = Modifier
) {
    val bg = if (connected) Color(0xFF0E2920).copy(alpha = 0.65f) else Color(0xFF141824).copy(alpha = 0.55f)
    val border = if (connected) Color(0xFF288C65).copy(alpha = 0.7f) else Color.White.copy(alpha = 0.16f)
    val dot = if (connected) Color(0xFF34D399) else Color(0xFF9CA3AF)
    val fg = if (connected) Color(0xFF6EE7B7) else Color(0xFFD1D5DB)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dot)
        )
        Text(
            text = label,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

private data class QuadColor(
    val bg: Color,
    val border: Color,
    val text: Color,
    val accent: Color
)
