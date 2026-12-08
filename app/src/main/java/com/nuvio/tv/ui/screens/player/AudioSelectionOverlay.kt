@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.player

import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.streams.AudioMenuOption
import com.nuvio.tv.ui.util.languageCodeToName
import java.util.Locale
import kotlinx.coroutines.delay

private const val AUDIO_DELAY_STEP_MS = 50
private const val AUDIO_DELAY_MIN_MS = -60_000
private const val AUDIO_DELAY_MAX_MS = 60_000
private const val AUDIO_AMPLIFICATION_MIN_DB = 0
private const val AUDIO_AMPLIFICATION_MAX_DB = 10
private const val CENTER_MIX_LEVEL_MIN_DB = -12
private const val CENTER_MIX_LEVEL_MAX_DB = 12

@Composable
internal fun AudioSelectionOverlay(
    visible: Boolean,
    tracks: List<TrackInfo>,
    selectedIndex: Int,
    audioDelayMs: Int,
    audioAmplificationDb: Int,
    isAmplificationAvailable: Boolean,
    centerMixLevelDb: Int,
    isCenterMixAvailable: Boolean,
    persistAmplification: Boolean,
    onTrackSelected: (Int) -> Unit,
    onAudioDelayChange: (Int) -> Unit,
    onAmplificationChange: (Int) -> Unit,
    onCenterMixLevelChange: (Int) -> Unit,
    onPersistAmplificationChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    languageOptions: List<AudioMenuOption>? = null,
    isLoadingSources: Boolean = false,
    onLanguageSelected: (AudioMenuOption) -> Unit = {},
    onLanguageSourcesRequested: (AudioMenuOption) -> Unit = {},
    sectionTabs: (@Composable () -> Unit)? = null,
    title: String = "",
    remainingMs: Long = 0L
) {
    val firstFocusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    var focusedTrackPosition by remember(visible) { mutableIntStateOf(0) }

    val availableLanguageOptions = remember(languageOptions) {
        languageOptions?.filter { it.isAvailable }
    }
    val totalTrackCount = availableLanguageOptions?.size ?: tracks.size

    LaunchedEffect(visible, totalTrackCount) {
        if (!visible) return@LaunchedEffect
        delay(90)
        runCatching { firstFocusRequester.requestFocus() }
    }

    PlayerOverlayScaffold(
        visible = visible,
        onDismiss = onDismiss,
        modifier = modifier,
        captureKeys = false,
        overlayTint = Color.Transparent,
        drawShade = false,
        contentPadding = PaddingValues(top = 18.dp, end = 22.dp, start = 22.dp, bottom = 18.dp)
    ) {
        Column(
            modifier = Modifier
                .width(330.dp)
                .align(Alignment.TopEnd)
                .playerLiquidGlassModal()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            PlayerGlassModalHeader(title = title, remainingMs = remainingMs)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (sectionTabs != null) {
                    Box { sectionTabs() }
                } else {
                    Text(
                        text = stringResource(R.string.audio_dialog_title),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (totalTrackCount > 0) {
                    Text(
                        text = if (totalTrackCount == 1) "1 track" else "$totalTrackCount tracks",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 310.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // 1. Audio Delay inline stepper row (Left/Right adjusts ±50ms, OK resets)
                item(key = "audio_delay") {
                    val delaySec = String.format(Locale.US, "%+.2fs", audioDelayMs / 1000f)
                    AudioCompactControlRow(
                        icon = Icons.Outlined.Timer,
                        title = "Audio Delay",
                        subtitle = "◀ ▶ ±50ms · OK reset",
                        valueText = if (audioDelayMs == 0) "0 ms" else delaySec,
                        focusRequester = if (totalTrackCount == 0) firstFocusRequester else null,
                        onDecrement = {
                            onAudioDelayChange((audioDelayMs - AUDIO_DELAY_STEP_MS).coerceIn(AUDIO_DELAY_MIN_MS, AUDIO_DELAY_MAX_MS))
                        },
                        onIncrement = {
                            onAudioDelayChange((audioDelayMs + AUDIO_DELAY_STEP_MS).coerceIn(AUDIO_DELAY_MIN_MS, AUDIO_DELAY_MAX_MS))
                        },
                        onClick = { onAudioDelayChange(0) }
                    )
                }

                // 2. Volume Boost / Amplification (if available)
                if (isAmplificationAvailable) {
                    item(key = "audio_amp") {
                        AudioCompactControlRow(
                            icon = Icons.Outlined.GraphicEq,
                            title = "Volume Boost",
                            subtitle = if (persistAmplification) "Saved for all videos" else "This video only",
                            valueText = if (audioAmplificationDb > 0) "+${audioAmplificationDb} dB" else "0 dB",
                            onDecrement = {
                                onAmplificationChange((audioAmplificationDb - 1).coerceIn(AUDIO_AMPLIFICATION_MIN_DB, AUDIO_AMPLIFICATION_MAX_DB))
                            },
                            onIncrement = {
                                onAmplificationChange((audioAmplificationDb + 1).coerceIn(AUDIO_AMPLIFICATION_MIN_DB, AUDIO_AMPLIFICATION_MAX_DB))
                            },
                            onClick = { onPersistAmplificationChange(!persistAmplification) }
                        )
                    }
                }

                // 3. Center Mix Level (if available)
                if (isCenterMixAvailable) {
                    item(key = "audio_center_mix") {
                        AudioCompactControlRow(
                            icon = Icons.Outlined.Tune,
                            title = "Center Mix",
                            subtitle = "Dialogue clarity",
                            valueText = "${if (centerMixLevelDb > 0) "+" else ""}$centerMixLevelDb dB",
                            onDecrement = {
                                onCenterMixLevelChange((centerMixLevelDb - 1).coerceIn(CENTER_MIX_LEVEL_MIN_DB, CENTER_MIX_LEVEL_MAX_DB))
                            },
                            onIncrement = {
                                onCenterMixLevelChange((centerMixLevelDb + 1).coerceIn(CENTER_MIX_LEVEL_MIN_DB, CENTER_MIX_LEVEL_MAX_DB))
                            },
                            onClick = { onCenterMixLevelChange(0) }
                        )
                    }
                }

                // 4. Audio Tracks or Language Options
                if (availableLanguageOptions != null) {
                    if (availableLanguageOptions.isEmpty() && isLoadingSources) {
                        item(key = "audio_loading") {
                            Text(
                                text = "Loading audio tracks...",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 11.5.sp,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                            )
                        }
                    } else {
                        val focusIdx = availableLanguageOptions.indexOfFirst { it.isCurrent }.coerceAtLeast(0)
                        itemsIndexed(availableLanguageOptions, key = { _, opt -> opt.key }) { index, option ->
                            val langCode = option.language?.code?.take(2)?.uppercase(Locale.ROOT) ?: "AU"
                            val langName = option.language?.code?.let { languageCodeToName(it) }
                                ?: option.trackName
                                ?: "Audio"
                            val displayTitle = if (option.isOriginal) "$langName (Original)" else langName
                            val detail = option.trackDetail?.takeIf { it.isNotBlank() }
                                ?: if (option.sourceCount > 0) "${option.sourceCount} sources" else "Embedded"
                            AudioCompactTrackRow(
                                badge = langCode,
                                title = displayTitle,
                                subtitle = detail,
                                selected = option.isCurrent,
                                focusRequester = if (index == focusIdx) firstFocusRequester else null,
                                onFocused = { focusedTrackPosition = index + 1 },
                                onClick = {
                                    val ti = option.trackIndex
                                    if (ti != null) onTrackSelected(ti) else onLanguageSelected(option)
                                },
                                onLongClick = { onLanguageSourcesRequested(option) }
                            )
                        }
                    }
                } else {
                    val focusIdx = tracks.indexOfFirst { it.index == selectedIndex }.coerceAtLeast(0)
                    itemsIndexed(tracks, key = { _, t -> "track_${t.index}" }) { index, track ->
                        val langCode = track.language?.take(2)?.uppercase(Locale.ROOT) ?: "AU"
                        val displayTitle = track.language?.let { languageCodeToName(it) }
                            ?.takeIf { it.isNotBlank() }
                            ?: track.name
                        val detailParts = buildList {
                            track.codec?.takeIf { it.isNotBlank() }?.let(::add)
                            track.channelCount?.takeIf { it > 0 }?.let { ch ->
                                add(when (ch) {
                                    8 -> "7.1"
                                    6 -> "5.1"
                                    2 -> "2.0"
                                    1 -> "1.0"
                                    else -> "${ch}ch"
                                })
                            }
                        }
                        val detail = detailParts.joinToString(" ").ifBlank { track.name }
                        AudioCompactTrackRow(
                            badge = langCode,
                            title = displayTitle,
                            subtitle = detail,
                            selected = track.index == selectedIndex,
                            focusRequester = if (index == focusIdx) firstFocusRequester else null,
                            onFocused = { focusedTrackPosition = index + 1 },
                            onClick = { onTrackSelected(track.index) }
                        )
                    }
                }
            }

            val footerLeft = if (totalTrackCount > 0) {
                val pos = focusedTrackPosition.coerceIn(1, totalTrackCount)
                "$pos of $totalTrackCount"
            } else null
            PlayerGlassFooter(
                leftText = footerLeft,
                hints = listOf("OK" to "Use", "◀▶" to "Adjust", "Back" to "Close")
            )
        }
    }
}

@Composable
private fun AudioCompactControlRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    valueText: String,
    focusRequester: FocusRequester? = null,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    when (event.key) {
                        Key.DirectionLeft -> {
                            onDecrement()
                            true
                        }
                        Key.DirectionRight -> {
                            onIncrement()
                            true
                        }
                        else -> false
                    }
                } else false
            },
        colors = CardDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.06f),
            focusedContainerColor = Color.White.copy(alpha = 0.30f)
        ),
        shape = CardDefaults.shape(shape),
        border = CardDefaults.border(
            border = Border(BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)), shape),
            focusedBorder = Border(BorderStroke(1.2.dp, Color.White.copy(alpha = 0.65f)), shape)
        ),
        scale = CardDefaults.scale(focusedScale = 1.01f, pressedScale = 1f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = if (focused) 0.30f else 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = valueText,
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AudioCompactTrackRow(
    badge: String,
    title: String,
    subtitle: String,
    selected: Boolean,
    focusRequester: FocusRequester? = null,
    onFocused: () -> Unit = {},
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Card(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            },
        colors = CardDefaults.colors(
            containerColor = if (selected) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f),
            focusedContainerColor = Color.White.copy(alpha = 0.32f)
        ),
        shape = CardDefaults.shape(shape),
        border = CardDefaults.border(
            border = Border(
                BorderStroke(0.75.dp, Color.White.copy(alpha = if (selected) 0.28f else 0.12f)),
                shape
            ),
            focusedBorder = Border(BorderStroke(1.2.dp, Color.White.copy(alpha = 0.70f)), shape)
        ),
        scale = CardDefaults.scale(focusedScale = 1.01f, pressedScale = 1f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = if (focused || selected) 0.32f else 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badge,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color(0xFFFFB74D),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
