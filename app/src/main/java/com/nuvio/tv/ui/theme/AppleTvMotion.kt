package com.nuvio.tv.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.tv.core.player.AnimationStyle
import com.nuvio.tv.core.player.JioStbPreferences
import kotlinx.coroutines.delay

/**
 * Shared GPU-only Apple TV-style motion primitives for Nuvio Echo.
 *
 * Every animation in this file runs exclusively in Compose's draw/graphicsLayer phase
 * (scaleX/scaleY, translationX/Y, alpha, shadowElevation, drawWithContent) with zero
 * layout re-measurement, keeping 60 fps on Amlogic S905X4 / 2 GB RAM devices.
 * Respects [JioStbPreferences.animationStyle] (Apple TV Fluid / Snappy / Off).
 */
object AppleTvMotion {

    val DecelerateEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

    @Composable
    fun currentStyle(): AnimationStyle {
        val style by JioStbPreferences.animationStyle.collectAsStateWithLifecycle()
        return style
    }

    fun focusScaleSpec(style: AnimationStyle): FiniteAnimationSpec<Float> = when (style) {
        AnimationStyle.APPLE_TV_FLUID -> spring(
            dampingRatio = 0.78f,
            stiffness = 420f
        )
        AnimationStyle.SNAPPY -> spring(
            dampingRatio = 0.88f,
            stiffness = 780f
        )
        AnimationStyle.OFF -> snap()
    }

    fun sheetScaleSpec(style: AnimationStyle): FiniteAnimationSpec<Float> = when (style) {
        AnimationStyle.APPLE_TV_FLUID -> spring(
            dampingRatio = 0.82f,
            stiffness = 360f
        )
        AnimationStyle.SNAPPY -> spring(
            dampingRatio = 0.90f,
            stiffness = 720f
        )
        AnimationStyle.OFF -> snap()
    }

    fun drawerSlideSpec(style: AnimationStyle): FiniteAnimationSpec<IntOffset> = when (style) {
        AnimationStyle.APPLE_TV_FLUID -> spring(
            dampingRatio = 0.84f,
            stiffness = 380f
        )
        AnimationStyle.SNAPPY -> spring(
            dampingRatio = 0.92f,
            stiffness = 760f
        )
        AnimationStyle.OFF -> snap()
    }

    fun focusLiftScale(style: AnimationStyle): Float = when (style) {
        AnimationStyle.APPLE_TV_FLUID -> 1.07f
        AnimationStyle.SNAPPY -> 1.045f
        AnimationStyle.OFF -> 1.0f
    }

    fun pressedBounceScale(style: AnimationStyle): Float = when (style) {
        AnimationStyle.APPLE_TV_FLUID -> 1.02f
        AnimationStyle.SNAPPY -> 1.01f
        AnimationStyle.OFF -> 1.0f
    }

    fun drawerEnter(style: AnimationStyle): EnterTransition = when (style) {
        AnimationStyle.OFF -> EnterTransition.None
        AnimationStyle.SNAPPY ->
            fadeIn(animationSpec = tween(140)) +
                slideInHorizontally(
                    animationSpec = drawerSlideSpec(style),
                    initialOffsetX = { fullWidth -> (fullWidth * 0.08f).toInt().coerceIn(24, 48) }
                )
        AnimationStyle.APPLE_TV_FLUID ->
            fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                slideInHorizontally(
                    animationSpec = drawerSlideSpec(style),
                    initialOffsetX = { fullWidth -> (fullWidth * 0.10f).toInt().coerceIn(32, 72) }
                )
    }

    fun drawerExit(style: AnimationStyle): ExitTransition = when (style) {
        AnimationStyle.OFF -> ExitTransition.None
        AnimationStyle.SNAPPY ->
            fadeOut(animationSpec = tween(110)) +
                slideOutHorizontally(
                    animationSpec = tween(110),
                    targetOffsetX = { fullWidth -> (fullWidth * 0.06f).toInt().coerceIn(20, 40) }
                )
        AnimationStyle.APPLE_TV_FLUID ->
            fadeOut(animationSpec = tween(170, easing = FastOutSlowInEasing)) +
                slideOutHorizontally(
                    animationSpec = tween(170, easing = FastOutSlowInEasing),
                    targetOffsetX = { fullWidth -> (fullWidth * 0.08f).toInt().coerceIn(28, 56) }
                )
    }

    fun osdEnter(style: AnimationStyle): EnterTransition = when (style) {
        AnimationStyle.OFF -> EnterTransition.None
        AnimationStyle.SNAPPY ->
            fadeIn(animationSpec = tween(130)) +
                slideInVertically(animationSpec = tween(140), initialOffsetY = { it / 28 })
        AnimationStyle.APPLE_TV_FLUID ->
            fadeIn(animationSpec = tween(220, easing = DecelerateEasing)) +
                slideInVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = 400f
                    ),
                    initialOffsetY = { it / 20 }
                )
    }

    fun osdExit(style: AnimationStyle): ExitTransition = when (style) {
        AnimationStyle.OFF -> ExitTransition.None
        AnimationStyle.SNAPPY ->
            fadeOut(animationSpec = tween(110)) +
                slideOutVertically(animationSpec = tween(110), targetOffsetY = { it / 32 })
        AnimationStyle.APPLE_TV_FLUID ->
            fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing)) +
                slideOutVertically(animationSpec = tween(180), targetOffsetY = { it / 24 })
    }
}

/**
 * Subtle diagonal glass highlight sweep across a newly focused card.
 * GPU-only draw pass; triggers once per focus gain and stays silent when [AnimationStyle.OFF].
 */
fun Modifier.appleTvCardSheen(
    isFocused: Boolean,
    style: AnimationStyle
): Modifier = composed {
    if (style == AnimationStyle.OFF) return@composed this

    val sweepProgress = remember { Animatable(-0.5f) }
    LaunchedEffect(isFocused, style) {
        if (isFocused) {
            sweepProgress.snapTo(-0.5f)
            val durationMs = if (style == AnimationStyle.SNAPPY) 300 else 520
            sweepProgress.animateTo(
                targetValue = 1.6f,
                animationSpec = tween(durationMillis = durationMs, easing = AppleTvMotion.DecelerateEasing)
            )
        } else {
            sweepProgress.snapTo(-0.5f)
        }
    }

    this.drawWithContent {
        drawContent()
        val p = sweepProgress.value
        if (isFocused && p > -0.45f && p < 1.55f) {
            val w = size.width
            val h = size.height
            val centerX = w * p
            val bandHalf = w * 0.28f
            val peakAlpha = if (style == AnimationStyle.SNAPPY) 0.11f else 0.15f
            val brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.45f to Color.White.copy(alpha = peakAlpha * 0.45f),
                    0.50f to Color.White.copy(alpha = peakAlpha),
                    0.55f to Color.White.copy(alpha = peakAlpha * 0.45f),
                    1.0f to Color.Transparent
                ),
                start = Offset(centerX - bandHalf, 0f),
                end = Offset(centerX + bandHalf, h)
            )
            drawRect(brush = brush)
        }
    }
}

/**
 * Staggered Apple TV cascade reveal for Details hero blocks (logo -> metadata -> buttons -> synopsis).
 */
fun Modifier.appleTvStaggeredReveal(
    key: Any?,
    stepIndex: Int,
    style: AnimationStyle
): Modifier = composed {
    if (style == AnimationStyle.OFF) return@composed this

    var revealed by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key, style) {
        revealed = false
        val stepDelayMs = if (style == AnimationStyle.SNAPPY) 25L else 55L
        val delayMs = stepIndex * stepDelayMs
        if (delayMs > 0L) delay(delayMs)
        revealed = true
    }

    val durationMs = if (style == AnimationStyle.SNAPPY) 180 else 340
    val travelPx = if (style == AnimationStyle.SNAPPY) 14f else 26f
    val alpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = durationMs, easing = AppleTvMotion.DecelerateEasing),
        label = "appleTvRevealAlpha_$stepIndex"
    )
    val translationY by animateFloatAsState(
        targetValue = if (revealed) 0f else travelPx,
        animationSpec = tween(durationMillis = durationMs, easing = AppleTvMotion.DecelerateEasing),
        label = "appleTvRevealY_$stepIndex"
    )

    this.graphicsLayer {
        this.alpha = alpha
        this.translationY = translationY
    }
}

/**
 * Spring pop-in (0.92x -> 1.0x + fade) for floating glass dialogs like NewLookOptionsMenu
 * and PlayerOptionsSheet.
 */
fun Modifier.appleTvPopIn(
    key: Any? = Unit,
    style: AnimationStyle
): Modifier = composed {
    if (style == AnimationStyle.OFF) return@composed this

    var shown by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key) {
        shown = true
    }

    val scale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.92f,
        animationSpec = AppleTvMotion.sheetScaleSpec(style),
        label = "appleTvPopInScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (style == AnimationStyle.SNAPPY) 120 else 200,
            easing = FastOutSlowInEasing
        ),
        label = "appleTvPopInAlpha"
    )

    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        this.alpha = alpha
    }
}


/**
 * Bottom-right anchored Apple TV pop-up menu (0.86x -> 1.0x + gentle rise + fade)
 * for floating player popovers anchored above the focused control button.
 */
fun Modifier.appleTvAnchoredPopUp(
    key: Any? = Unit,
    style: AnimationStyle
): Modifier = composed {
    if (style == AnimationStyle.OFF) return@composed this

    var shown by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key) {
        shown = true
    }

    val scale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.86f,
        animationSpec = AppleTvMotion.sheetScaleSpec(style),
        label = "appleTvAnchoredPopScale"
    )
    val risePx by animateFloatAsState(
        targetValue = if (shown) 0f else 18f,
        animationSpec = AppleTvMotion.sheetScaleSpec(style),
        label = "appleTvAnchoredPopRise"
    )
    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (style == AnimationStyle.SNAPPY) 110 else 190,
            easing = FastOutSlowInEasing
        ),
        label = "appleTvAnchoredPopAlpha"
    )

    this.graphicsLayer {
        transformOrigin = TransformOrigin(1f, 1f)
        scaleX = scale
        scaleY = scale
        translationY = risePx
        this.alpha = alpha
    }
}
