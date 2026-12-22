package com.nuvio.tv.ui.screens.player

import android.view.KeyEvent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.People
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.core.player.PlayerInsightCache
import com.nuvio.tv.core.player.PlayerInsightSnapshot
import com.nuvio.tv.domain.model.MetaCastMember
import com.nuvio.tv.ui.theme.AppleTvMotion

internal enum class PlayerBottomDrawerTab {
    INFO,
    CAST,
    INSIGHT
}

/**
 * Apple TV-style non-pausing bottom drawer triggered by pressing Down from the Player OSD:
 *   1st Down -> Info (Title, Year/Genres, Synopsis)
 *   2nd Down -> Cast (Scrollable Cast strip without pausing playback)
 *   3rd Down -> InSight (Director, Production Facts, and Memorable Quotes)
 */
@Composable
internal fun PlayerBottomInsightDrawer(
    activeTab: PlayerBottomDrawerTab?,
    title: String,
    releaseYear: String?,
    genres: String?,
    description: String?,
    castMembers: List<MetaCastMember>,
    accentColor: Color,
    onSelectTab: (PlayerBottomDrawerTab) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animStyle = AppleTvMotion.currentStyle()
    val visible = activeTab != null
    val focusRequester = remember { FocusRequester() }
    val firstCastFocus = remember { FocusRequester() }
    var insightSnapshot by remember(title) { mutableStateOf<PlayerInsightSnapshot?>(PlayerInsightCache.get(title)) }
    var insightLoading by remember(title) { mutableStateOf(false) }

    LaunchedEffect(activeTab, title) {
        if (activeTab == PlayerBottomDrawerTab.INSIGHT) {
            val cached = PlayerInsightCache.get(title)
            if (cached != null) insightSnapshot = cached
            if (cached == null || cached.quotes.isEmpty()) {
                insightLoading = true
                insightSnapshot = PlayerInsightCache.fetchQuotesFallbackIfMissing(title) ?: cached
                insightLoading = false
            }
        }
    }

    LaunchedEffect(activeTab) {
        if (activeTab == PlayerBottomDrawerTab.CAST && castMembers.isNotEmpty()) {
            kotlinx.coroutines.delay(60)
            runCatching { firstCastFocus.requestFocus() }
        } else if (activeTab != null) {
            kotlinx.coroutines.delay(40)
            runCatching { focusRequester.requestFocus() }
        }
    }

    val accentInk = if (
        (accentColor.red * 0.299f + accentColor.green * 0.587f + accentColor.blue * 0.114f) > 0.62f
    ) Color(0xFF0A0C10) else Color.White

    AnimatedVisibility(
        visible = visible,
        enter = AppleTvMotion.osdEnter(animStyle),
        exit = AppleTvMotion.osdExit(animStyle),
        modifier = modifier
    ) {
        val currentTab = activeTab ?: PlayerBottomDrawerTab.INFO
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.48f to Color.Black.copy(alpha = 0.28f),
                        0.72f to Color.Black.copy(alpha = 0.78f),
                        1f to Color(0xF0080A0F)
                    )
                )
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    val native = keyEvent.nativeKeyEvent
                    if (native.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                    when (native.keyCode) {
                        KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> {
                            onDismiss()
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            when (currentTab) {
                                PlayerBottomDrawerTab.INFO -> onSelectTab(PlayerBottomDrawerTab.CAST)
                                PlayerBottomDrawerTab.CAST -> onSelectTab(PlayerBottomDrawerTab.INSIGHT)
                                PlayerBottomDrawerTab.INSIGHT -> Unit
                            }
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            when (currentTab) {
                                PlayerBottomDrawerTab.INFO -> onDismiss()
                                PlayerBottomDrawerTab.CAST -> onSelectTab(PlayerBottomDrawerTab.INFO)
                                PlayerBottomDrawerTab.INSIGHT -> onSelectTab(PlayerBottomDrawerTab.CAST)
                            }
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            if (currentTab == PlayerBottomDrawerTab.INFO) {
                                onSelectTab(PlayerBottomDrawerTab.CAST)
                                true
                            } else if (currentTab == PlayerBottomDrawerTab.INSIGHT) {
                                true
                            } else {
                                false
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            if (currentTab == PlayerBottomDrawerTab.INSIGHT) {
                                onSelectTab(PlayerBottomDrawerTab.CAST)
                                true
                            } else if (currentTab == PlayerBottomDrawerTab.INFO) {
                                true
                            } else {
                                false
                            }
                        }
                        else -> false
                    }
                },
            contentAlignment = Alignment.BottomStart
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 44.dp, vertical = 26.dp)
            ) {
                // Header Tab Strip: Info | Cast | InSight
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BottomDrawerTabPill(
                        label = "Info",
                        icon = Icons.Default.Info,
                        selected = currentTab == PlayerBottomDrawerTab.INFO,
                        accentColor = accentColor,
                        accentInk = accentInk
                    )
                    BottomDrawerTabPill(
                        label = "Cast",
                        icon = Icons.Default.People,
                        selected = currentTab == PlayerBottomDrawerTab.CAST,
                        accentColor = accentColor,
                        accentInk = accentInk
                    )
                    BottomDrawerTabPill(
                        label = "InSight",
                        icon = Icons.Default.AutoAwesome,
                        selected = currentTab == PlayerBottomDrawerTab.INSIGHT,
                        accentColor = accentColor,
                        accentInk = accentInk
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    val navHint = when (currentTab) {
                        PlayerBottomDrawerTab.INFO -> "▼ Cast   ·   ▲ Back to player"
                        PlayerBottomDrawerTab.CAST -> "▲ Info   ·   ▼ InSight"
                        PlayerBottomDrawerTab.INSIGHT -> "▲ Cast   ·   Back to close"
                    }
                    Text(
                        text = navHint,
                        color = Color.White.copy(alpha = 0.58f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Tab Content Area
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(130)) },
                    label = "playerBottomDrawerTabContent"
                ) { tab ->
                    when (tab) {
                        PlayerBottomDrawerTab.INFO -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xBF10141D))
                                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                                    .padding(horizontal = 20.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = title,
                                    color = Color.White,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val metaLine = listOfNotNull(
                                    releaseYear?.takeIf { it.isNotBlank() },
                                    genres?.takeIf { it.isNotBlank() }
                                ).joinToString("  ·  ")
                                if (metaLine.isNotBlank()) {
                                    Text(
                                        text = metaLine,
                                        color = Color.White.copy(alpha = 0.70f),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = description?.takeIf { it.isNotBlank() }
                                        ?: "No synopsis available for this title.",
                                    color = Color.White.copy(alpha = 0.90f),
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        PlayerBottomDrawerTab.CAST -> {
                            if (castMembers.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(110.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0xBF10141D))
                                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Cast information unavailable for this title.",
                                        color = Color.White.copy(alpha = 0.72f),
                                        fontSize = 13.sp
                                    )
                                }
                            } else {
                                val context = LocalContext.current
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    itemsIndexed(castMembers.take(16)) { idx, member ->
                                        var focused by remember { mutableStateOf(false) }
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(104.dp)
                                                .then(if (idx == 0) Modifier.focusRequester(firstCastFocus) else Modifier)
                                                .onFocusChanged { focused = it.isFocused }
                                                .focusable()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    if (focused) Color(0xDF1C2230) else Color(0xB310141D)
                                                )
                                                .border(
                                                    width = if (focused) 1.5.dp else 0.75.dp,
                                                    color = if (focused) accentColor else Color.White.copy(alpha = 0.14f),
                                                    shape = RoundedCornerShape(14.dp)
                                                )
                                                .padding(horizontal = 8.dp, vertical = 10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.10f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (!member.photo.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = remember(member.photo) {
                                                            ImageRequest.Builder(context)
                                                                .data(member.photo)
                                                                .crossfade(true)
                                                                .build()
                                                        },
                                                        contentDescription = member.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Text(
                                                        text = member.name.take(1).uppercase(),
                                                        color = Color.White.copy(alpha = 0.75f),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 18.sp
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = member.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (focused) FontWeight.Bold else FontWeight.SemiBold,
                                                color = if (focused) accentColor else Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            member.character?.takeIf { it.isNotBlank() }?.let { role ->
                                                Text(
                                                    text = role,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = Color.White.copy(alpha = 0.68f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        PlayerBottomDrawerTab.INSIGHT -> {
                            val snapshot = insightSnapshot
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xBF10141D))
                                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (snapshot != null && snapshot.hasFacts) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        snapshot.director?.let { InsightFactChip("Director", it) }
                                        snapshot.budget?.let { InsightFactChip("Budget", it) }
                                        snapshot.boxOffice?.let { InsightFactChip("Box Office", it) }
                                        snapshot.filmedIn?.let { InsightFactChip("Filmed In", it) }
                                        snapshot.basedOn?.let { InsightFactChip("Based On", it) }
                                    }
                                }
                                val quotes = snapshot?.quotes.orEmpty()
                                when {
                                    quotes.isNotEmpty() -> {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            quotes.take(2).forEach { q ->
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(Color.White.copy(alpha = 0.07f))
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = "\"${q.quote}\"",
                                                        color = Color.White.copy(alpha = 0.94f),
                                                        fontSize = 12.5.sp,
                                                        fontStyle = FontStyle.Italic,
                                                        lineHeight = 17.sp,
                                                        maxLines = 3,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    q.speaker?.takeIf { it.isNotBlank() }?.let { speaker ->
                                                        Text(
                                                            text = "— $speaker",
                                                            color = accentColor.copy(alpha = 0.92f),
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    insightLoading -> {
                                        Text(
                                            text = "Loading production facts & quotes…",
                                            color = Color.White.copy(alpha = 0.72f),
                                            fontSize = 12.5.sp
                                        )
                                    }
                                    snapshot == null || !snapshot.hasAnyContent -> {
                                        Text(
                                            text = "No production facts or quotes found for \"$title\".",
                                            color = Color.White.copy(alpha = 0.70f),
                                            fontSize = 12.5.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomDrawerTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    accentInk: Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) accentColor else Color.White.copy(alpha = 0.14f))
            .border(
                width = if (selected) 0.dp else 0.75.dp,
                color = if (selected) Color.Transparent else Color.White.copy(alpha = 0.22f),
                shape = RoundedCornerShape(999.dp)
            )
            .padding(horizontal = 13.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) accentInk else Color.White.copy(alpha = 0.88f),
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            color = if (selected) accentInk else Color.White.copy(alpha = 0.90f),
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun InsightFactChip(label: String, value: String) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(
            text = label.uppercase(),
            color = Color.White.copy(alpha = 0.56f),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp,
            maxLines = 1
        )
        Text(
            text = value,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
