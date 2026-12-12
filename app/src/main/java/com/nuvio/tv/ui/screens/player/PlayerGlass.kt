@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.ui.newlook.focusRingColor
import com.nuvio.tv.ui.newlook.glassSurface
import com.nuvio.tv.ui.theme.LocalNuvioColors
import com.nuvio.tv.ui.theme.LocalNuvioExtendedColors
import com.nuvio.tv.ui.theme.LocalNuvioFocusRingStyle
import com.nuvio.tv.ui.theme.LocalThemePalette
import com.nuvio.tv.ui.theme.NuvioColorScheme
import com.nuvio.tv.ui.theme.ThemeColors
import com.nuvio.tv.ui.theme.createFocusRingStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * The player's palette, whatever the Appearance colour: white for what's picked or lit (the progress line, the ticked
 * track, the focused choice) with dark text on it, and see-through glass for its panels, cards and dialogs, as on Home
 * and in Settings. The panels sit over the video, so their glass is dark enough to read on any frame.
 */
private val PlayerGlassPalette = ThemeColors.White.copy(
    secondary = Color(0xFFF2F2F2),
    secondaryVariant = Color.White,
    onSecondary = Color(0xFF151515),
    onSecondaryVariant = Color(0xFF151515),
    accentGradient = listOf(Color.White),
    focusRing = Color.White,
    focusRingGradient = listOf(Color.White),
    focusBackground = Color.White.copy(alpha = 0.16f),
    backgroundElevated = Color(0xC7101012),
    backgroundCard = Color.White.copy(alpha = 0.07f),
    surface = Color.White.copy(alpha = 0.08f),
    surfaceVariant = Color.White.copy(alpha = 0.10f),
    panel = Color(0xC7101012),
    field = Color.White.copy(alpha = 0.08f),
    menu = Color(0xD9121214),
    modal = Color(0xE6101012)
)

/** Wraps the player in [PlayerGlassPalette]. */
@Composable
internal fun PlayerGlassTheme(content: @Composable () -> Unit) {
    val colors = remember { NuvioColorScheme(PlayerGlassPalette) }
    val extended = LocalNuvioExtendedColors.current.copy(
        backgroundElevated = colors.BackgroundElevated,
        backgroundCard = colors.BackgroundCard,
        focusRing = colors.FocusRing,
        focusBackground = colors.FocusBackground
    )
    CompositionLocalProvider(
        LocalThemePalette provides PlayerGlassPalette,
        LocalNuvioColors provides colors,
        LocalNuvioExtendedColors provides extended,
        LocalNuvioFocusRingStyle provides remember { createFocusRingStyle(PlayerGlassPalette) }
    ) {
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme.copy(
                secondary = colors.Secondary,
                onSecondary = colors.OnSecondary
            ),
            typography = MaterialTheme.typography,
            content = content
        )
    }
}

/** The player's floating buttons (skip intro or outro, next episode) are pills. */
internal val PlayerPillShape = RoundedCornerShape(percent = 50)

/** Floating Liquid Glass modal card shape shared by Subtitles, Audio, Quality & Sources. */
internal val PlayerLiquidGlassModalShape = RoundedCornerShape(18.dp)

/**
 * Floating clear neutral frosted-glass container for player menus (Audio, Subtitles, Quality, Sources):
 * zero color/blue tint — pure neutral translucency so the live video shines through cleanly,
 * framed by a crisp 1dp specular white rim.
 */
internal fun Modifier.playerLiquidGlassModal(
    shape: Shape = PlayerLiquidGlassModalShape,
    focusBiasY: Float = 0.22f
): Modifier = this
    .clip(shape)
    .background(Color.Black.copy(alpha = 0.16f))
    .background(
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.20f),
                Color.White.copy(alpha = 0.13f),
                Color.White.copy(alpha = 0.17f)
            )
        )
    )
    .drawWithCache {
        val clampedBias = focusBiasY.coerceIn(0.05f, 0.95f)
        val outline = shape.createOutline(size, layoutDirection, this)
        val cutEdgeBrush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = 0.46f),
                (clampedBias * 0.65f).coerceIn(0.02f, 0.90f) to Color.White.copy(alpha = 0.26f),
                clampedBias to Color.White.copy(alpha = 0.62f),
                (clampedBias + 0.22f).coerceAtMost(0.98f) to Color.White.copy(alpha = 0.14f),
                1.0f to Color.White.copy(alpha = 0.24f)
            )
        )
        onDrawWithContent {
            drawContent()
            drawOutline(
                outline = outline,
                brush = cutEdgeBrush,
                style = Stroke(width = 1.25.dp.toPx())
            )
        }
    }

/** Formats live clock ("h:mm a") and optional "ends at h:mm a" when [remainingMs] > 0. */
@Composable
internal fun PlayerGlassClockRow(
    remainingMs: Long,
    modifier: Modifier = Modifier
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMs = System.currentTimeMillis()
        }
    }
    val formatter = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    val nowText = remember(nowMs) { formatter.format(Date(nowMs)) }
    val endsAtText = remember(nowMs, remainingMs) {
        if (remainingMs > 60_000L) formatter.format(Date(nowMs + remainingMs)) else null
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = nowText,
            color = Color.White,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1
        )
        if (endsAtText != null) {
            Text(
                text = "·",
                color = Color.White.copy(alpha = 0.42f),
                fontSize = 12.sp,
                maxLines = 1
            )
            Text(
                text = "ends at $endsAtText",
                color = Color.White.copy(alpha = 0.80f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1
            )
        }
    }
}

/** Top Liquid Glass modal header with movie/episode title on the left and live clock + ends-at on the right. */
@Composable
internal fun PlayerGlassModalHeader(
    title: String,
    remainingMs: Long,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title.ifBlank { "Now Playing" },
                color = Color.White.copy(alpha = 0.94f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 16.dp)
            )
            PlayerGlassClockRow(remainingMs = remainingMs)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.14f))
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

/** Bottom Liquid Glass modal footer with optional count on the left and frosted D-pad key legend pills on the right. */
@Composable
internal fun PlayerGlassFooter(
    leftText: String?,
    hints: List<Pair<String, String>>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(7.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.14f))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = leftText.orEmpty(),
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                hints.forEach { (keyLabel, actionLabel) ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.22f))
                                .border(0.75.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = keyLabel,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = actionLabel,
                            color = Color.White.copy(alpha = 0.84f),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Liquid glass for the player's floating buttons, the same glass as Home's menu: clear over the video, with a bright
 * rim. Focused, the glass lights up and takes a ring in the Appearance colour ([ring]).
 */
internal fun Modifier.playerGlass(shape: Shape, focused: Boolean, ring: Color): Modifier = this
    .glassSurface(shape)
    .drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val lit = Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.26f),
            0.5f to Color.White.copy(alpha = 0.16f),
            1f to Color.White.copy(alpha = 0.20f)
        )
        onDrawBehind {
            if (!focused) return@onDrawBehind
            drawOutline(outline, lit)
            drawOutline(outline, ring, style = Stroke(1.5.dp.toPx()))
        }
    }

/** A liquid-glass pill button for the player's prompts; [primary] lights up white while focused. */
@Composable
internal fun PlayerGlassPillButton(
    text: String,
    onClick: () -> Unit,
    primary: Boolean,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val ring = focusRingColor
    Card(
        onClick = onClick,
        shape = CardDefaults.shape(shape = PlayerPillShape),
        colors = CardDefaults.colors(
            containerColor = Color.Transparent,
            focusedContainerColor = if (primary) Color.White else Color.Transparent
        ),
        border = CardDefaults.border(border = Border.None, focusedBorder = Border.None),
        scale = CardDefaults.scale(focusedScale = 1.04f),
        modifier = modifier
            .playerGlass(PlayerPillShape, focused && !primary, ring)
            .onFocusChanged { focused = it.isFocused }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (focused && primary) Color.Black else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 26.dp, vertical = 13.dp)
        )
    }
}
