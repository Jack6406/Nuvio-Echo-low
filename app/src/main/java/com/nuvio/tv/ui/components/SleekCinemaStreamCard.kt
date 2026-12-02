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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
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

    val audioLangs = AUDIO_LANG_LINE_REGEX.find(combined)?.groupValues?.getOrNull(1)?.trim()?.take(48)
    val subLangs = SUB_LANG_LINE_REGEX.find(combined)?.groupValues?.getOrNull(1)?.trim()?.take(48)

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
    focusRequester: FocusRequester? = null,
    onFocusChanged: ((Boolean) -> Unit)? = null,
    onUpKey: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val meta = remember(stream, runtimeMinutes) {
        parseSleekStreamMetadata(stream, runtimeMinutes)
    }
    var isFocused by remember { mutableStateOf(false) }

    val cardShape = RoundedCornerShape(if (compact) 14.dp else 16.dp)
    val (tileBg, tileBorder, resTextColor, accentColor) = when (meta.qualityTier) {
        StreamQuality.P2160 -> QuadColor(
            Color(0xFF2B2414),
            Color(0xFF6B5320),
            Color(0xFFF3C653),
            Color(0xFFF3C653)
        )
        StreamQuality.P1080 -> QuadColor(
            Color(0xFF132236),
            Color(0xFF284D7A),
            Color(0xFF60A5FA),
            Color(0xFF60A5FA)
        )
        else -> QuadColor(
            Color(0xFF1E2028),
            Color(0xFF353947),
            Color(0xFFD1D5DB),
            Color(0xFF9CA3AF)
        )
    }

    val containerBg = if (isFocused) Color(0xFF1C1F27) else Color(0xFF12141A)
    val borderColor = when {
        isFocused -> Color.White.copy(alpha = 0.28f)
        isCurrentStream -> Color(0xFF34D399).copy(alpha = 0.55f)
        else -> Color.White.copy(alpha = 0.08f)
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
            focusedContainerColor = Color(0xFF1C1F27)
        ),
        shape = CardDefaults.shape(shape = cardShape),
        border = CardDefaults.border(
            border = Border(
                border = BorderStroke(1.dp, borderColor),
                shape = cardShape
            ),
            focusedBorder = Border(
                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.30f)),
                shape = cardShape
            )
        ),
        scale = CardDefaults.scale(focusedScale = if (compact) 1.01f else 1.015f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Left vertical focus accent bar (Sleek Cinema signature detail)
            Box(
                modifier = Modifier
                    .width(if (isFocused) 4.dp else 0.dp)
                    .fillMaxHeight()
                    .padding(vertical = 10.dp)
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(accentColor)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(
                        horizontal = if (compact) 12.dp else 16.dp,
                        vertical = if (compact) 11.dp else 14.dp
                    )
            ) {
                // Primary row: [Resolution/Cached Tile] [Source + Chips] [Size + Bitrate]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)
                ) {
                    // Resolution + Cache status tile
                    Column(
                        modifier = Modifier
                            .width(if (compact) 62.dp else 72.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tileBg)
                            .border(1.dp, tileBorder, RoundedCornerShape(10.dp))
                            .padding(vertical = if (compact) 6.dp else 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = meta.resolutionLabel,
                            color = resTextColor,
                            fontSize = if (compact) 13.sp else 14.sp,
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
                            fontSize = if (compact) 8.5.sp else 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.3.sp,
                            maxLines = 1
                        )
                    }

                    // Center: Source + release group + metadata badges
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = meta.sourceLine,
                                color = Color.White,
                                fontSize = if (compact) 13.5.sp else 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (!meta.releaseGroup.isNullOrBlank()) {
                                Text(
                                    text = meta.releaseGroup,
                                    color = Color(0xFF9CA3AF),
                                    fontSize = if (compact) 11.5.sp else 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                            if (isCurrentStream) {
                                SleekPillChip(
                                    text = "PLAYING",
                                    bg = Color(0xFF103628),
                                    fg = Color(0xFF34D399)
                                )
                            } else if (isBestMatch && !compact) {
                                SleekPillChip(
                                    text = "BEST MATCH",
                                    bg = Color(0xFF162D47),
                                    fg = Color(0xFF60A5FA)
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            meta.hdrTag?.let {
                                SleekPillChip(
                                    text = it,
                                    bg = Color(0xFF332610),
                                    fg = Color(0xFFF5B841)
                                )
                            }
                            meta.audioTag?.let {
                                SleekPillChip(
                                    text = it,
                                    bg = Color(0xFF232630),
                                    fg = Color(0xFFD1D5DB)
                                )
                            }
                            meta.codecTag?.let {
                                SleekPillChip(
                                    text = it,
                                    bg = Color(0xFF232630),
                                    fg = Color(0xFF9CA3AF)
                                )
                            }
                            if (meta.isYourMedia) {
                                SleekPillChip(
                                    text = "Your Media",
                                    bg = Color(0xFF1F274A),
                                    fg = Color(0xFF93A8FF)
                                )
                            }
                        }
                    }

                    // Right: File size + Bitrate
                    if (meta.fileSizeNumber != null) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = meta.fileSizeNumber,
                                    color = Color.White,
                                    fontSize = if (compact) 14.sp else 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    text = meta.fileSizeUnit.orEmpty(),
                                    color = Color(0xFF9CA3AF),
                                    fontSize = if (compact) 10.sp else 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(bottom = 1.dp)
                                )
                            }
                            meta.bitrateLabel?.let { bitrate ->
                                Text(
                                    text = bitrate,
                                    color = Color(0xFF8B92A0),
                                    fontSize = if (compact) 10.5.sp else 11.5.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Expanded drawer when focused (Play on OK!)
                AnimatedVisibility(
                    visible = isFocused,
                    enter = fadeIn(tween(150)) + expandVertically(tween(170)),
                    exit = fadeOut(tween(100)) + shrinkVertically(tween(120))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (compact) 10.dp else 12.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Color.White.copy(alpha = 0.08f))
                        )

                        if (!compact && (!meta.audioLanguages.isNullOrBlank() || !meta.subtitleLanguages.isNullOrBlank())) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                meta.audioLanguages?.let { audio ->
                                    Text(
                                        text = "Audio: $audio",
                                        color = Color(0xFFD1D5DB),
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                                meta.subtitleLanguages?.let { subs ->
                                    Text(
                                        text = "Subs: $subs",
                                        color = Color(0xFF9CA3AF),
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // White CTA pill visual (pressing OK plays immediately)
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White)
                                    .padding(
                                        horizontal = if (compact) 12.dp else 16.dp,
                                        vertical = if (compact) 5.dp else 7.dp
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(if (compact) 14.dp else 16.dp)
                                )
                                Text(
                                    text = if (isCurrentStream) "Playing" else "Play Stream",
                                    color = Color.Black,
                                    fontSize = if (compact) 11.5.sp else 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (!compact) {
                                Text(
                                    text = "Press OK to play",
                                    color = Color(0xFF8B92A0),
                                    fontSize = 11.5.sp
                                )
                            }
                        }

                        // Filename + Provider tag footer bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0B0D11))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = meta.rawFilename,
                                color = Color(0xFF9CA3AF),
                                fontSize = if (compact) 10.5.sp else 11.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = meta.providerTag,
                                color = Color(0xFF6B7280),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                maxLines = 1
                            )
                        }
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
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 11.sp,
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
    val bg = if (connected) Color(0xFF0E2920) else Color(0xFF1A1D26)
    val border = if (connected) Color(0xFF1F6E50) else Color.White.copy(alpha = 0.14f)
    val dot = if (connected) Color(0xFF34D399) else Color(0xFF9CA3AF)
    val fg = if (connected) Color(0xFF6EE7B7) else Color(0xFFD1D5DB)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dot)
        )
        Text(
            text = label,
            color = fg,
            fontSize = 12.sp,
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
