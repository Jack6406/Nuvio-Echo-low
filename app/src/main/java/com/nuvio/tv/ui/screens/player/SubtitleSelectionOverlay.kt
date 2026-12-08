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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatColorText
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.SubtitlesOff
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
import androidx.compose.ui.graphics.toArgb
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
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.data.local.SubtitleStyleSettings
import com.nuvio.tv.domain.model.Subtitle
import com.nuvio.tv.ui.util.languageCodeToName
import java.util.Locale
import kotlinx.coroutines.delay

private val SubtitlePresetColors = listOf(
    "White" to Color.White,
    "Ice" to Color(0xFFD6EFFF),
    "Sky" to Color(0xFF7CC4FF),
    "Yellow" to Color(0xFFFFEA55),
    "Cyan" to Color(0xFF47E5D5),
    "Coral" to Color(0xFFFF6B6B)
)

@Composable
internal fun SubtitleSelectionOverlay(
    visible: Boolean,
    internalTracks: List<TrackInfo>,
    selectedInternalIndex: Int,
    addonSubtitles: List<Subtitle>,
    selectedAddonSubtitle: Subtitle?,
    subtitleStyle: SubtitleStyleSettings,
    subtitleDelayMs: Int,
    installedSubtitleAddonOrder: List<String>,
    isLoadingAddons: Boolean,
    useLibass: Boolean,
    isUsingMpv: Boolean,
    onInternalTrackSelected: (Int) -> Unit,
    onAddonSubtitleSelected: (Subtitle) -> Unit,
    onDisableSubtitles: () -> Unit,
    onEvent: (PlayerEvent) -> Unit,
    onDismiss: () -> Unit,
    title: String = "",
    remainingMs: Long = 0L,
    modifier: Modifier = Modifier
) {
    var activeTab by remember(visible) { mutableIntStateOf(0) } // 0 = Tracks, 1 = Style
    val firstItemFocusRequester = remember { FocusRequester() }
    val firstStyleFocusRequester = remember { FocusRequester() }
    val tracksListState = rememberLazyListState()
    var focusedRowIndex by remember(visible) { mutableIntStateOf(1) }

    val orderedAddonSubtitles = remember(addonSubtitles, installedSubtitleAddonOrder) {
        if (installedSubtitleAddonOrder.isEmpty()) addonSubtitles
        else addonSubtitles.sortedBy { sub ->
            val idx = installedSubtitleAddonOrder.indexOf(sub.addonName)
            if (idx >= 0) idx else Int.MAX_VALUE
        }
    }

    val totalTracks = internalTracks.size + orderedAddonSubtitles.size
    val totalRows = 1 + totalTracks // Off + internal + addon
    val isOffSelected = selectedInternalIndex < 0 && selectedAddonSubtitle == null

    LaunchedEffect(visible, activeTab) {
        if (!visible) return@LaunchedEffect
        delay(80)
        runCatching {
            if (activeTab == 0) firstItemFocusRequester.requestFocus()
            else firstStyleFocusRequester.requestFocus()
        }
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

            // Header row: Subtitles title on left + [Tracks N | Style] pill toggle on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.subtitle_dialog_title),
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(999.dp))
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SubtitleTabPill(
                        label = if (totalTracks > 0) "Tracks $totalTracks" else "Tracks",
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 }
                    )
                    SubtitleTabPill(
                        label = "Style",
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 }
                    )
                }
            }

            if (activeTab == 0) {
                // Single-column Tracks list
                LazyColumn(
                    state = tracksListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // 1. Off row
                    item(key = "sub_off") {
                        SubtitleCompactRow(
                            badgeText = null,
                            badgeIcon = Icons.Outlined.SubtitlesOff,
                            title = "Off",
                            subtitle = "No subtitles",
                            selected = isOffSelected,
                            focusRequester = if (isOffSelected || totalTracks == 0) firstItemFocusRequester else null,
                            onFocused = { focusedRowIndex = 1 },
                            onRightKey = { activeTab = 1 },
                            onClick = onDisableSubtitles
                        )
                    }

                    // 2. Embedded / Internal tracks
                    itemsIndexed(internalTracks, key = { _, t -> "int_${t.index}" }) { idx, track ->
                        val isSelected = selectedAddonSubtitle == null && track.index == selectedInternalIndex
                        val langCode = track.language?.take(2)?.uppercase(Locale.ROOT) ?: "CC"
                        val displayName = track.language?.let { languageCodeToName(it) }
                            ?.takeIf { it.isNotBlank() }
                            ?: track.name
                        val detail = buildList {
                            add("Embedded")
                            track.codec?.takeIf { it.isNotBlank() }?.let(::add)
                            if (track.isForced) add("Forced")
                        }.joinToString(" · ")
                        SubtitleCompactRow(
                            badgeText = langCode,
                            badgeIcon = null,
                            title = displayName,
                            subtitle = detail,
                            selected = isSelected,
                            focusRequester = if (isSelected) firstItemFocusRequester else null,
                            onFocused = { focusedRowIndex = idx + 2 },
                            onRightKey = { activeTab = 1 },
                            onClick = { onInternalTrackSelected(track.index) }
                        )
                    }

                    // 3. Addon subtitles
                    itemsIndexed(orderedAddonSubtitles, key = { idx, s -> "addon_${s.id}_${s.url}_$idx" }) { idx, sub ->
                        val isSelected = selectedAddonSubtitle?.url == sub.url && selectedAddonSubtitle.id == sub.id
                        val langCode = sub.lang.take(2).uppercase(Locale.ROOT).ifBlank { "CC" }
                        val displayName = sub.getDisplayLanguage().ifBlank { sub.lang }
                        SubtitleCompactRow(
                            badgeText = langCode,
                            badgeIcon = null,
                            title = displayName,
                            subtitle = sub.addonName.ifBlank { "Addon" },
                            selected = isSelected,
                            focusRequester = if (isSelected) firstItemFocusRequester else null,
                            onFocused = { focusedRowIndex = internalTracks.size + idx + 2 },
                            onRightKey = { activeTab = 1 },
                            onClick = { onAddonSubtitleSelected(sub) }
                        )
                    }

                    if (isLoadingAddons) {
                        item(key = "sub_loading") {
                            Text(
                                text = "Searching addon subtitles...",
                                color = Color.White.copy(alpha = 0.70f),
                                fontSize = 10.5.sp,
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }
            } else {
                // Single-column compact Style controls (in-place inside the same 330dp card)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    item(key = "style_delay") {
                        SubtitleStyleCompactRow(
                            icon = Icons.Outlined.Timer,
                            title = "Delay",
                            subtitle = "◀ ▶ ±100ms · OK reset",
                            valueText = if (subtitleDelayMs == 0) "0 ms" else "${if (subtitleDelayMs > 0) "+" else ""}${subtitleDelayMs} ms",
                            focusRequester = firstStyleFocusRequester,
                            onLeft = { onEvent(PlayerEvent.OnAdjustSubtitleDelay(-100, showOverlay = false)) },
                            onRight = { onEvent(PlayerEvent.OnAdjustSubtitleDelay(100, showOverlay = false)) },
                            onClick = { onEvent(PlayerEvent.OnResetSubtitleDelay(showOverlay = false)) }
                        )
                    }
                    item(key = "style_size") {
                        SubtitleStyleCompactRow(
                            icon = Icons.Outlined.FormatSize,
                            title = "Font Size",
                            subtitle = "◀ ▶ adjust size",
                            valueText = "${subtitleStyle.size}%",
                            onLeft = { onEvent(PlayerEvent.OnSetSubtitleSize((subtitleStyle.size - 10).coerceIn(50, 200))) },
                            onRight = { onEvent(PlayerEvent.OnSetSubtitleSize((subtitleStyle.size + 10).coerceIn(50, 200))) },
                            onClick = { onEvent(PlayerEvent.OnSetSubtitleSize(100)) }
                        )
                    }
                    item(key = "style_bold") {
                        SubtitleStyleCompactRow(
                            icon = Icons.Outlined.FormatBold,
                            title = "Bold",
                            subtitle = "OK or ◀ ▶ to toggle",
                            valueText = if (subtitleStyle.bold) "On" else "Off",
                            onLeft = { onEvent(PlayerEvent.OnSetSubtitleBold(!subtitleStyle.bold)) },
                            onRight = { onEvent(PlayerEvent.OnSetSubtitleBold(!subtitleStyle.bold)) },
                            onClick = { onEvent(PlayerEvent.OnSetSubtitleBold(!subtitleStyle.bold)) }
                        )
                    }
                    item(key = "style_outline") {
                        SubtitleStyleCompactRow(
                            icon = Icons.Outlined.Tune,
                            title = "Outline",
                            subtitle = "OK or ◀ ▶ to toggle",
                            valueText = if (subtitleStyle.outlineEnabled) "On" else "Off",
                            onLeft = { onEvent(PlayerEvent.OnSetSubtitleOutlineEnabled(!subtitleStyle.outlineEnabled)) },
                            onRight = { onEvent(PlayerEvent.OnSetSubtitleOutlineEnabled(!subtitleStyle.outlineEnabled)) },
                            onClick = { onEvent(PlayerEvent.OnSetSubtitleOutlineEnabled(!subtitleStyle.outlineEnabled)) }
                        )
                    }
                    item(key = "style_color") {
                        val currentColorIdx = SubtitlePresetColors.indexOfFirst { it.second.toArgb() == subtitleStyle.textColor }
                            .let { if (it >= 0) it else 0 }
                        val (colorName, colorVal) = SubtitlePresetColors[currentColorIdx]
                        SubtitleStyleCompactRow(
                            icon = Icons.Outlined.FormatColorText,
                            title = "Text Color",
                            subtitle = "◀ ▶ cycle color",
                            valueText = colorName,
                            colorSwatch = colorVal,
                            onLeft = {
                                val next = (currentColorIdx - 1 + SubtitlePresetColors.size) % SubtitlePresetColors.size
                                onEvent(PlayerEvent.OnSetSubtitleTextColor(SubtitlePresetColors[next].second.toArgb()))
                            },
                            onRight = {
                                val next = (currentColorIdx + 1) % SubtitlePresetColors.size
                                onEvent(PlayerEvent.OnSetSubtitleTextColor(SubtitlePresetColors[next].second.toArgb()))
                            },
                            onClick = {
                                val next = (currentColorIdx + 1) % SubtitlePresetColors.size
                                onEvent(PlayerEvent.OnSetSubtitleTextColor(SubtitlePresetColors[next].second.toArgb()))
                            }
                        )
                    }
                }
            }

            PlayerGlassFooter(
                leftText = if (activeTab == 0) "${focusedRowIndex.coerceIn(1, totalRows)} of $totalRows" else "Style",
                hints = if (activeTab == 0) {
                    listOf("OK" to "Use", "→" to "Style", "Back" to "Close")
                } else {
                    listOf("◀▶" to "Adjust", "Back" to "Close")
                }
            )
        }
    }
}

@Composable
private fun SubtitleTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = CardDefaults.shape(RoundedCornerShape(999.dp)),
        colors = CardDefaults.colors(
            containerColor = if (selected) Color.White.copy(alpha = 0.88f) else Color.Transparent,
            focusedContainerColor = Color.White
        ),
        border = CardDefaults.border(border = Border.None, focusedBorder = Border.None),
        scale = CardDefaults.scale(focusedScale = 1.03f, pressedScale = 1f)
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF111111) else Color.White.copy(alpha = 0.88f),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun SubtitleCompactRow(
    badgeText: String?,
    badgeIcon: ImageVector?,
    title: String,
    subtitle: String,
    selected: Boolean,
    focusRequester: FocusRequester?,
    onFocused: () -> Unit,
    onRightKey: () -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .onPreviewKeyEvent { event ->
                if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN && event.key == Key.DirectionRight) {
                    onRightKey()
                    true
                } else false
            },
        colors = CardDefaults.colors(
            containerColor = if (selected) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f),
            focusedContainerColor = Color.White.copy(alpha = 0.32f)
        ),
        shape = CardDefaults.shape(shape),
        border = CardDefaults.border(
            border = Border(
                BorderStroke(0.75.dp, Color.White.copy(alpha = if (selected) 0.28f else 0.12f)),
                shape = shape
            ),
            focusedBorder = Border(BorderStroke(1.2.dp, Color.White.copy(alpha = 0.70f)), shape = shape)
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
                if (badgeIcon != null) {
                    Icon(badgeIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                } else {
                    Text(
                        text = badgeText.orEmpty(),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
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
                    color = Color.White.copy(alpha = 0.76f),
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

@Composable
private fun SubtitleStyleCompactRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    valueText: String,
    colorSwatch: Color? = null,
    focusRequester: FocusRequester? = null,
    onLeft: () -> Unit,
    onRight: () -> Unit,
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
                            onLeft()
                            true
                        }
                        Key.DirectionRight -> {
                            onRight()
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
            border = Border(BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)), shape = shape),
            focusedBorder = Border(BorderStroke(1.2.dp, Color.White.copy(alpha = 0.65f)), shape = shape)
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
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (colorSwatch != null) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(colorSwatch)
                            .border(0.75.dp, Color.White.copy(alpha = 0.7f), CircleShape)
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
}
