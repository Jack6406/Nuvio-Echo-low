@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.nuvio.tv.ui.screens.detail

import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.Visibility
import com.nuvio.tv.core.runtime.DeviceMemoryTier
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.foundation.relocation.bringIntoViewResponder
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.nuvio.tv.core.image.customPosterFallback
import coil3.request.crossfade
import com.nuvio.tv.R
import com.nuvio.tv.data.local.TitleRating
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.MetaCastMember
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.TraktCommentReview
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.ui.components.ImdbRatingSourceLabel
import com.nuvio.tv.core.player.AnimationStyle
import com.nuvio.tv.ui.theme.AppleTvMotion
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.appleTvStaggeredReveal
import com.nuvio.tv.ui.util.localizedGenreLabel
import com.nuvio.tv.ui.util.rememberLongPressKeyTracker
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.outlined.Info

internal val NdText2 = Color(0xFFB3B3B3)
internal val NdText3 = Color(0xFF808080)
internal val NdPill = RoundedCornerShape(999.dp)

internal fun ndIsSelectKey(keyCode: Int): Boolean =
    keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER ||
        keyCode == AndroidKeyEvent.KEYCODE_ENTER ||
        keyCode == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER

/** Focusable and clickable with OK, plus an optional hold-OK action, without the default indication. */
@Composable
internal fun Modifier.ndClickable(
    focusRequester: FocusRequester? = null,
    onFocusChanged: (Boolean) -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier {
    val tracker = rememberLongPressKeyTracker()
    val interaction = remember { MutableInteractionSource() }
    return this
        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
        .onFocusChanged { onFocusChanged(it.isFocused) }
        .then(
            if (onLongClick == null) Modifier else Modifier.onPreviewKeyEvent { event ->
                tracker.handle(event.nativeKeyEvent, ::ndIsSelectKey) { onLongClick() }
            }
        )
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
}

/**
 * For a menu opened by holding OK: the remote keeps sending OK repeats while it's held, then the release, and once
 * the menu has focus those would select its first item. They're ignored until the hold ends (the release, or a
 * fresh press if the release went elsewhere).
 */
@Composable
internal fun Modifier.ignoreHeldSelect(): Modifier {
    var armed by remember { mutableStateOf(false) }
    return onPreviewKeyEvent { event ->
        val native = event.nativeKeyEvent
        if (armed || !ndIsSelectKey(native.keyCode)) return@onPreviewKeyEvent false
        when {
            native.action == AndroidKeyEvent.ACTION_DOWN && native.repeatCount == 0 -> {
                armed = true
                false
            }
            native.action == AndroidKeyEvent.ACTION_UP -> {
                armed = true
                true
            }
            else -> true
        }
    }
}

internal fun Meta.isSeriesLike(): Boolean =
    type == ContentType.SERIES || type == ContentType.TV || apiType.equals("series", true) || apiType.equals("tv", true)

/**
 * The title's YouTube trailers, teasers and clips (TMDB's when enrichment is on, else the addon's), one per video:
 * trailers first, then teasers, then the rest, each in the order given.
 */
internal fun Meta.playableTrailers(): List<com.nuvio.tv.domain.model.MetaTrailer> {
    val seen = HashSet<String>()
    val listed = trailers.filter { t ->
        val id = t.ytId?.trim().orEmpty()
        id.isNotEmpty() && seen.add(id)
    }
    val bare = trailerYtIds.map { it.trim() }.filter { it.isNotEmpty() && seen.add(it) }
        .map { com.nuvio.tv.domain.model.MetaTrailer(ytId = it, type = "Trailer") }
    fun rank(type: String?) = when (type?.trim()?.lowercase()) {
        "trailer" -> 0
        "teaser" -> 1
        else -> 2
    }
    return (listed + bare).sortedBy { rank(it.type) }
}

/** The logo left over the trailer once the page fades: bottom-left, a little larger than in the page. */
@Composable
private fun NdCornerLogo(meta: Meta) {
    val context = LocalContext.current
    var failed by remember(meta.logo) { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                // A soft shade from the bottom-left corner so a bright frame never swallows the logo.
                drawRect(
                    Brush.radialGradient(
                        0f to Color.Black.copy(alpha = 0.55f),
                        0.5f to Color.Black.copy(alpha = 0.25f),
                        1f to Color.Transparent,
                        center = androidx.compose.ui.geometry.Offset(0f, size.height),
                        radius = size.width * 0.55f
                    )
                )
            }
            .padding(start = 48.dp, bottom = 44.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        if (!meta.logo.isNullOrBlank() && !failed) {
            AsyncImage(
                model = remember(meta.logo) { ImageRequest.Builder(context).data(meta.logo).crossfade(true).build() },
                contentDescription = meta.name,
                onError = { failed = true },
                modifier = Modifier.height(80.dp).widthIn(max = 340.dp),
                contentScale = ContentScale.Fit,
                alignment = Alignment.BottomStart
            )
        } else {
            Text(meta.name, color = Color.White, fontSize = 36.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold, maxLines = 2,
                modifier = Modifier.widthIn(max = 420.dp))
        }
    }
}

/** Cast without the lead credits, and the lead credits (creators, else directors, else writers). */
internal fun Meta.castAndCrew(): Pair<List<MetaCastMember>, List<MetaCastMember>> {
    val all = if (castMembers.isNotEmpty()) castMembers else cast.map { MetaCastMember(name = it) }
    fun role(m: MetaCastMember, r: String) = m.character.equals(r, ignoreCase = true)
    val creators = all.filter { role(it, "Creator") }
    val directors = all.filter { role(it, "Director") }
    val writers = all.filter { role(it, "Writer") }
    val crew = when {
        creators.isNotEmpty() -> creators
        directors.isNotEmpty() -> directors
        writers.isNotEmpty() -> writers
        else -> director.map { MetaCastMember(name = it, character = "Director") }
    }
    val crewNames = (creators + directors + writers).map { it.name.lowercase() }.toSet()
    val castOnly = all.filterNot { m ->
        (role(m, "Creator") || role(m, "Director") || role(m, "Writer")) && m.name.lowercase() in crewNames
    }
    return castOnly to crew
}

private enum class NdPanel { EPISODES, CAST, BACKDROP }

/**
 * The new details page (Beta speed-ups → New details page). On the left, top to bottom: logo, details, synopsis
 * (focus it to open the full details sideways), credits, the rating row, then Play and a menu marked by a sliding
 * glass lens. Below: Similar titles, the collection, and Reviews. Episodes and Cast & Crew open full-screen panels.
 */
/** The details page takes its title's colours as its background (Appearance → Look & feel → Ambient colour). */
val LocalDetailsAmbient = androidx.compose.runtime.staticCompositionLocalOf { false }

@Composable
internal fun NewDetailsContent(
    modifier: Modifier = Modifier,
    meta: Meta,
    heroBackdropUrl: String?,
    state: MetaDetailsUiState,
    extras: NewDetailsViewModel,
    isTrailerPaused: Boolean,
    trailerSeekToken: Int,
    trailerSeekDeltaMs: Long,
    onTrailerControlKey: (Int, Int, Int) -> Boolean,
    onTrailerProgressChanged: (Long, Long) -> Unit,
    onTrailerEnded: () -> Unit,
    onPlayEpisode: (Video) -> Unit,
    /** An episode in the Episodes panel has focus. */
    onEpisodeFocused: (Video) -> Unit,
    onPlayTitle: (String) -> Unit,
    onPlayEpisodeManually: (Video) -> Unit,
    onPlayTitleManually: (String) -> Unit,
    onPlayEpisodeFromStart: (Video) -> Unit,
    onPlayTitleFromStart: (String) -> Unit,
    onTrailerSelected: (com.nuvio.tv.domain.model.MetaTrailer) -> Unit,
    onDismissSharedTrailer: () -> Unit,
    onRetrySharedTrailer: () -> Unit,
    onPlayButtonFocused: () -> Unit,
    onToggleLibrary: () -> Unit,
    onLibraryLongPress: () -> Unit,
    onBinPicked: (String) -> Unit,
    onBinPickerDismiss: () -> Unit,
    onCreateBin: suspend (String) -> String?,
    onToggleMovieWatched: () -> Unit,
    onToggleEpisodeWatched: (Video) -> Unit = {},
    onMarkSeasonWatched: (Int) -> Unit,
    onMarkSeasonUnwatched: (Int) -> Unit,
    isSeasonFullyWatched: (Int) -> Boolean,
    onTrailerClick: () -> Unit,
    restorePlayFocusToken: Int,
    onNavigateToCastDetail: (personId: Int, personName: String, preferCrew: Boolean) -> Unit,
    onNavigateToTmdbEntityBrowse: (entityKind: String, entityId: Int, entityName: String, sourceType: String) -> Unit,
    onNavigateToDetail: (itemId: String, itemType: String, addonBaseUrl: String?) -> Unit,
    onPosterLongPress: (MetaPreview) -> Unit
) {
    LaunchedEffect(meta.id) { extras.bind(meta) }
    LaunchedEffect(meta.id, state.nextToWatch?.nextVideoId, state.nextToWatch?.nextSeason, state.nextToWatch?.nextEpisode) {
        extras.observePreselectedStream(meta, state.nextToWatch)
    }
    val ratings by extras.ratings.collectAsStateWithLifecycle()
    val mdbListUserRating by extras.mdbListUserRating.collectAsStateWithLifecycle()
    val mdbListRatingPending by extras.mdbListRatingPending.collectAsStateWithLifecycle()
    val wikiquotes by extras.wikiquotes.collectAsStateWithLifecycle()
    val productionFacts by extras.productionFacts.collectAsStateWithLifecycle()
    val titleReviews by extras.titleReviews.collectAsStateWithLifecycle()
    val episodeReviews by extras.episodeReviews.collectAsStateWithLifecycle()
    val titleRating = ratings.title(meta.id)
    val episodeRatings = remember(ratings, meta.id) { ratings.episodesOf(meta.id) }
    val reminders by extras.reminders.collectAsStateWithLifecycle()
    val credits by extras.credits.collectAsStateWithLifecycle()
    val customBackdrops by extras.customBackdrops.collectAsStateWithLifecycle()
    val backdropPickerState by extras.backdropPicker.collectAsStateWithLifecycle()
    val preselectedStream by extras.preselectedStream.collectAsStateWithLifecycle()
    val customBackdropUrl = remember(customBackdrops, meta.id, meta.imdbId) {
        extras.resolveCustomBackdrop(meta)
    }

    val isSeries = meta.isSeriesLike()
    val heroVideo = remember(meta, state.nextToWatch, state.episodesForSeason) {
        resolveHeroPlaybackVideo(meta, state.nextToWatch, state.episodesForSeason)
    }
    // Not out yet (a movie, or a show whose next episode hasn't aired): Play becomes "Remind me".
    val upcoming: com.nuvio.tv.data.local.ReleaseReminder? = remember(meta, heroVideo, isSeries) {
        if (isSeries) heroVideo?.let { upcomingReminder(meta, it) } else upcomingReminder(meta)
    }
    val reminderOn = upcoming != null && upcoming.key in reminders
    val play: () -> Unit = {
        when {
            upcoming != null -> extras.toggleReminder(upcoming)
            heroVideo != null -> onPlayEpisode(heroVideo)
            else -> onPlayTitle(meta.id)
        }
    }
    // Holding OK on Play (not on "Remind me"): pick the source by hand, or start a Resume over.
    var playOptionsOpen by remember { mutableStateOf(false) }
    var playBounds by remember { mutableStateOf(Rect.Zero) }
    val binFocus = remember { FocusRequester() }
    var binBounds by remember { mutableStateOf(Rect.Zero) }
    var pageOrigin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    // However the list closes (a pick, Back, a new bin), focus goes back to the Bin button.
    var binPickerWasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(state.showBinPicker) {
        if (state.showBinPicker) {
            binPickerWasOpen = true
        } else if (binPickerWasOpen) {
            binPickerWasOpen = false
            delay(40)
            runCatching { binFocus.requestFocus() }
        }
    }
    val playManually: () -> Unit = {
        if (heroVideo != null) onPlayEpisodeManually(heroVideo) else onPlayTitleManually(meta.id)
    }
    val playFromStart: () -> Unit = {
        if (heroVideo != null) onPlayEpisodeFromStart(heroVideo) else onPlayTitleFromStart(meta.id)
    }
    // Series list their trailers in the Episodes panel's own Trailers tab, under the seasons.
    val trailers = remember(meta.trailers, meta.trailerYtIds) { meta.playableTrailers() }
    val seasonsWithEpisodes = remember(meta.videos) {
        meta.videos.mapNotNull { it.season }.distinct().sortedWith(compareBy { if (it == 0) Int.MAX_VALUE else it })
    }
    val allWatched = isSeries && seasonsWithEpisodes.filter { it > 0 }.let { s ->
        s.isNotEmpty() && s.all { isSeasonFullyWatched(it) }
    }
    val watched = if (isSeries) allWatched else state.isMovieWatched
    val toggleWatched: () -> Unit = {
        if (isSeries) {
            val seasons = seasonsWithEpisodes.filter { it > 0 }
            if (allWatched) seasons.forEach(onMarkSeasonUnwatched) else seasons.forEach(onMarkSeasonWatched)
        } else {
            onToggleMovieWatched()
        }
    }

    var panel by rememberSaveable { mutableStateOf<NdPanel?>(null) }
    var openReview by remember { mutableStateOf<Pair<List<TraktCommentReview>, Int>?>(null) }
    var reviewDirection by remember { mutableIntStateOf(0) }

    val playFocus = remember { FocusRequester() }
    val episodesItemFocus = remember { FocusRequester() }
    val castItemFocus = remember { FocusRequester() }
    val backdropItemFocus = remember { FocusRequester() }
    var returnFocusTo by remember { mutableStateOf<FocusRequester?>(null) }

    LaunchedEffect(meta.id) {
        repeat(4) {
            if (runCatching { playFocus.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            delay(80)
        }
    }
    LaunchedEffect(restorePlayFocusToken) {
        if (restorePlayFocusToken > 0) {
            delay(60)
            runCatching { playFocus.requestFocus() }
        }
    }
    LaunchedEffect(panel) {
        if (panel == null) {
            returnFocusTo?.let { requester ->
                delay(40)
                runCatching { requester.requestFocus() }
            }
        }
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // The trailer plays behind the page only while Play (or Resume) is focused; elsewhere it pauses on the backdrop.
    var playFocused by remember { mutableStateOf(false) }
    // Once the trailer has played a few seconds with no key pressed, the whole page fades away and leaves the logo
    // bottom-left over the video. Any key brings the page back (that key does nothing else) and restarts the wait.
    var trailerShowing by remember { mutableStateOf(false) }
    var immersive by remember { mutableStateOf(false) }
    var keyTick by remember { mutableIntStateOf(0) }
    var swallowKeyUp by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(trailerShowing, keyTick, panel, playOptionsOpen, state.showBinPicker) {
        immersive = false
        if (trailerShowing && panel == null && !playOptionsOpen && !state.showBinPicker) {
            delay(com.nuvio.tv.ui.newlook.home.TRAILER_FADE_DELAY_MS)
            immersive = true
        }
    }
    val rowSpec = androidx.compose.foundation.gestures.LocalBringIntoViewSpec.current
    val pageSpec = rememberMinimalPageScroll()
    val scrolledPast by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 }
    }

    // Backdrop, the same layer (and trailer player) as the original page.
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val context = LocalContext.current
    val widthPx = remember(configuration, density) {
        DeviceMemoryTier.clampBackdropWidth(with(density) { configuration.screenWidthDp.dp.roundToPx() })
    }
    val heightPx = remember(configuration, density) {
        DeviceMemoryTier.clampBackdropHeight(with(density) { configuration.screenHeightDp.dp.roundToPx() })
    }
    val backdropUrl = customBackdropUrl ?: meta.backdropUrl ?: meta.poster
    val seedUrl = heroBackdropUrl?.takeIf { it.isNotBlank() && it != backdropUrl }
    val backdropRequest = remember(context, backdropUrl, widthPx, heightPx) {
        ImageRequest.Builder(context).data(backdropUrl).crossfade(400).size(width = widthPx, height = heightPx).build()
    }
    val seedRequest = remember(context, seedUrl, widthPx, heightPx) {
        seedUrl?.let { ImageRequest.Builder(context).data(it).crossfade(false).size(width = widthPx, height = heightPx).build() }
    }
    val background = NuvioTheme.colors.Background
    val leftGradient = remember(background, widthPx) { detailLeftGradient(background, widthPx) }
    val emptyGradient = remember { android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { pageOrigin = it.positionInRoot() }
            .onPreviewKeyEvent { event ->
                val native = event.nativeKeyEvent
                when (native.action) {
                    android.view.KeyEvent.ACTION_DOWN -> {
                        keyTick++
                        if (immersive) {
                            immersive = false
                            swallowKeyUp = native.keyCode
                            true
                        } else {
                            swallowKeyUp == native.keyCode
                        }
                    }
                    android.view.KeyEvent.ACTION_UP -> if (swallowKeyUp == native.keyCode) {
                        swallowKeyUp = null
                        true
                    } else false
                    else -> false
                }
            }
    ) {
        // Ambient colour (Appearance → Look & feel): the title's colours, blurred, under the backdrop. They show where
        // the backdrop fades: past the hero, and through the left gradient's thinner part.
        if (LocalDetailsAmbient.current) {
            com.nuvio.tv.ui.newlook.home.AmbientPageWash(url = backdropUrl, modifier = Modifier.fillMaxSize())
        }
        val detailsAnimStyle = AppleTvMotion.currentStyle()
        var backdropExpanded by remember(meta.id) { mutableStateOf(false) }
        LaunchedEffect(meta.id, detailsAnimStyle) {
            backdropExpanded = true
        }
        val expandDurationMs = when (detailsAnimStyle) {
            AnimationStyle.OFF -> 0
            AnimationStyle.SNAPPY -> 220
            AnimationStyle.APPLE_TV_FLUID -> 440
        }
        val heroExpandScale by animateFloatAsState(
            targetValue = if (detailsAnimStyle == AnimationStyle.OFF || backdropExpanded) 1f else 0.90f,
            animationSpec = tween(durationMillis = expandDurationMs, easing = AppleTvMotion.DecelerateEasing),
            label = "ndHeroExpandScale"
        )
        val heroExpandAlpha by animateFloatAsState(
            targetValue = if (detailsAnimStyle == AnimationStyle.OFF || backdropExpanded) 1f else 0.25f,
            animationSpec = tween(durationMillis = (expandDurationMs * 0.7f).toInt(), easing = AppleTvMotion.DecelerateEasing),
            label = "ndHeroExpandAlpha"
        )
        val scrollRecedeScale by animateFloatAsState(
            targetValue = if (scrolledPast && detailsAnimStyle != AnimationStyle.OFF) 0.96f else 1f,
            animationSpec = tween(durationMillis = 360, easing = AppleTvMotion.DecelerateEasing),
            label = "ndScrollRecedeScale"
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val combinedScale = heroExpandScale * scrollRecedeScale
                    scaleX = combinedScale
                    scaleY = combinedScale
                    alpha = heroExpandAlpha
                    if (detailsAnimStyle != AnimationStyle.OFF) {
                        val rawOffset = if (listState.firstVisibleItemIndex == 0) {
                            listState.firstVisibleItemScrollOffset.toFloat()
                        } else {
                            size.height * 0.50f
                        }
                        val parallaxFactor = if (detailsAnimStyle == AnimationStyle.SNAPPY) 0.28f else 0.42f
                        translationY = -(rawOffset * parallaxFactor).coerceAtMost(size.height * 0.26f)
                    }
                }
        ) {
        BackdropLayer(
            backdropRequest = backdropRequest,
            heroBackdropRequest = seedRequest,
            trailerUrl = state.trailerUrl,
            trailerAudioUrl = state.trailerAudioUrl,
            isTrailerPlaying = state.isTrailerPlaying,
            isBackgroundTrailerPlaying = false,
            pauseBackgroundTrailerOnScroll = state.pauseBackgroundTrailerOnScroll,
            isTrailerPaused = isTrailerPaused,
            showTrailerControls = state.showTrailerControls,
            trailerSeekToken = trailerSeekToken,
            trailerSeekDeltaMs = trailerSeekDeltaMs,
            onTrailerControlKey = onTrailerControlKey,
            onTrailerProgressChanged = onTrailerProgressChanged,
            onTrailerEnded = onTrailerEnded,
            isScrolledPastHero = scrolledPast,
            leftGradient = emptyGradient,
            bottomGradient = emptyGradient,
            pauseBackgroundTrailer = !playFocused,
            onBackgroundTrailerShowing = { trailerShowing = it }
        )
        }
        // Hero bottom-left gradient scrim + balanced scroll-down veil so backdrop stays visible behind crisp text.
        val scrimAlpha by animateFloatAsState(
            if (state.isTrailerPlaying || scrolledPast || immersive) 0f else 0.85f,
            tween(if (scrolledPast) 280 else 650), label = "ndScrim"
        )
        val scrollDimAlpha by animateFloatAsState(
            if (scrolledPast && !state.isTrailerPlaying) 0.62f else 0f,
            tween(360, easing = AppleTvMotion.DecelerateEasing), label = "ndScrollDim"
        )
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    if (scrimAlpha > 0f) {
                        drawRect(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.42f to Color.Black.copy(alpha = 0.18f),
                                0.76f to Color.Black.copy(alpha = 0.74f),
                                1f to Color(0xFF090B0F).copy(alpha = 0.94f)
                            ),
                            alpha = scrimAlpha
                        )
                    }
                    if (scrollDimAlpha > 0f) {
                        drawRect(Color(0xFF10131A).copy(alpha = scrollDimAlpha))
                    }
                }
        )

        val contentAlpha by animateFloatAsState(
            if (state.isTrailerPlaying || immersive) 0f else 1f,
            tween(if (immersive) 900 else 400), label = "ndContent"
        )
        // What stays over the trailer once the page has faded: the logo, bottom-left.
        androidx.compose.animation.AnimatedVisibility(
            visible = immersive && !state.isTrailerPlaying,
            enter = androidx.compose.animation.fadeIn(tween(900, delayMillis = 300)),
            exit = androidx.compose.animation.fadeOut(tween(300)),
            modifier = Modifier.fillMaxSize()
        ) {
            NdCornerLogo(meta)
        }
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides pageSpec
        ) {
        val resolvedCast = remember(credits, meta.castMembers) {
            val fromCredits = credits.cast
            if (fromCredits.isNotEmpty()) fromCredits else meta.castMembers
        }
        val resolvedCrew = remember(credits, meta) {
            val leads = meta.castAndCrew().second
            val seen = LinkedHashSet<String>()
            buildList {
                (leads + credits.crew).forEach { member ->
                    val key = "${member.name.trim().lowercase()}|${member.character.orEmpty().trim().lowercase()}"
                    if (member.name.isNotBlank() && seen.add(key)) add(member)
                }
            }.take(16)
        }
        val studiosList = remember(meta.productionCompanies, meta.networks) {
            (meta.productionCompanies + meta.networks).distinctBy { it.name.lowercase() }.take(8)
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = contentAlpha }
                // While a panel is open, focus can't move into the page behind it.
                .focusProperties { onEnter = { if (panel != null) cancelFocusChange() } }
                .focusGroup()
        ) {
            item(key = "nd_hero", contentType = "nd_hero") {
                NdHero(
                    meta = meta,
                    state = state,
                    isSeries = isSeries,
                    playLabel = when {
                        upcoming != null && reminderOn -> stringResource(R.string.nd_reminder_on)
                        upcoming != null -> stringResource(R.string.nd_remind_me)
                        else -> state.nextToWatch?.displayText ?: stringResource(R.string.nd_play)
                    },
                    playIcon = when {
                        upcoming != null && reminderOn -> Icons.Filled.NotificationsActive
                        upcoming != null -> Icons.Outlined.NotificationsNone
                        else -> Icons.Filled.PlayArrow
                    },
                    playAside = upcoming?.let { shortReleaseDate(it.releaseDate) },
                    playFocus = playFocus,
                    episodesItemFocus = episodesItemFocus,
                    castItemFocus = castItemFocus,
                    backdropItemFocus = backdropItemFocus,
                    hasCustomBackdrop = customBackdropUrl != null,
                    activeBackdropUrl = backdropUrl,
                    preselectedStream = preselectedStream,
                    titleRating = titleRating,
                    mdbListUserRating = mdbListUserRating,
                    mdbListRatingPending = mdbListRatingPending,
                    watched = watched,
                    watchedPending = state.isMovieWatchedPending,
                    onRate = { extras.toggleTitleRating(meta, it) },
                    onRateMdbList = { score -> extras.setMdbListRating(meta, score) },
                    onRemoveMdbListRating = { extras.removeMdbListRating(meta) },
                    onToggleWatched = toggleWatched,
                    onToggleLibrary = onToggleLibrary,
                    onLibraryLongPress = onLibraryLongPress,
                    binFocus = binFocus,
                    onBinBounds = { binBounds = it },
                    onPlay = play,
                    onPlayHold = if (upcoming == null) ({ playOptionsOpen = true }) else null,
                    onPlayBounds = { playBounds = it },
                    hasTrailersTab = trailers.isNotEmpty(),
                    onPlayFocused = onPlayButtonFocused,
                    onPlayFocusChanged = { playFocused = it },
                    onOpenEpisodes = { returnFocusTo = episodesItemFocus; panel = NdPanel.EPISODES },
                    onOpenCast = { returnFocusTo = castItemFocus; panel = NdPanel.CAST },
                    onOpenBackdrop = {
                        returnFocusTo = backdropItemFocus
                        extras.loadBackdrops(meta)
                        panel = NdPanel.BACKDROP
                    },
                    onTrailer = onTrailerClick,
                    onRandomEpisode = {
                        meta.watchableEpisodes().randomOrNull()?.let(onPlayEpisode)
                    },
                    onFocusedInHero = {
                        if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
                            scope.launch { listState.animateScrollToItem(0) }
                        }
                    }
                )
            }
            // 1. Ratings (focusable so pressing Down from the Hero lands cleanly on Ratings)
            item(key = "nd_ratings_scorecard", contentType = "nd_ratings_scorecard") {
                var ratingsFocused by remember { mutableStateOf(false) }
                RowScroll(rowSpec) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleTvStaggeredReveal(key = meta.id, stepIndex = 3, style = detailsAnimStyle)
                            .ndClickable(onFocusChanged = { ratingsFocused = it }, onClick = {})
                    ) {
                        NdRatingsScorecardSection(
                            meta = meta,
                            isSeries = isSeries,
                            tmdbRating = state.tmdbRating,
                            mdbListRatings = state.mdbListRatings
                        )
                    }
                }
            }
            // 1b. How long to binge (below Ratings, above Cast — TV series only)
            if (isSeries && meta.videos.isNotEmpty()) {
                item(key = "nd_binge_time", contentType = "nd_binge_time") {
                    RowScroll(rowSpec) {
                        val bingeAccent = com.nuvio.tv.ui.screens.player.rememberDynamicArtworkAccent(
                            meta.background ?: meta.poster
                        )
                        NdBingeTimeSection(
                            meta = meta,
                            accent = bingeAccent
                        )
                    }
                }
            }
            // 2. Cast (below Ratings)
            if (resolvedCast.isNotEmpty()) {
                item(key = "nd_cast", contentType = "nd_cast") {
                    RowScroll(rowSpec) {
                        NdInlineCastRow(
                            cast = resolvedCast,
                            onActorClick = { member ->
                                member.tmdbId?.let { id -> onNavigateToCastDetail(id, member.name, false) }
                            }
                        )
                    }
                }
            }
            // 2b. Crew (directly below Cast, with roles under names)
            if (resolvedCrew.isNotEmpty()) {
                item(key = "nd_crew", contentType = "nd_crew") {
                    RowScroll(rowSpec) {
                        NdInlineCastRow(
                            title = "Crew",
                            cast = resolvedCrew,
                            onActorClick = { member ->
                                member.tmdbId?.let { id -> onNavigateToCastDetail(id, member.name, false) }
                            }
                        )
                    }
                }
            }
            // 3. Reviews from Trakt (below Cast & Crew)
            item(key = "nd_reviews", contentType = "nd_reviews") {
                RowScroll(rowSpec) {
                    NdReviewsRow(
                        subtitle = "reviews on Trakt",
                        reviews = titleReviews,
                        onOpen = { list, index -> reviewDirection = 0; openReview = list to index }
                    )
                }
            }
            // 4. Studios + Wikiquote Quotes & Production Facts (below Trakt Reviews)
            if (studiosList.isNotEmpty()) {
                item(key = "nd_studios", contentType = "nd_studios") {
                    RowScroll(rowSpec) {
                        NdStudiosRow(studios = studiosList)
                    }
                }
            }
            if (wikiquotes.isNotEmpty() || !productionFacts.isEmpty) {
                item(key = "nd_quotes_facts", contentType = "nd_quotes_facts") {
                    val accent = com.nuvio.tv.ui.screens.player.rememberDynamicArtworkAccent(backdropUrl)
                    RowScroll(rowSpec) {
                        NdQuotesAndFactsSection(
                            title = meta.name,
                            quotes = wikiquotes,
                            facts = productionFacts,
                            accent = accent
                        )
                    }
                }
            }
            // 5. Movie / Series Details (below Quotes & Production Facts)
            item(key = "nd_movie_details", contentType = "nd_movie_details") {
                NdDetailsTableSection(
                    meta = meta,
                    isSeries = isSeries,
                    facts = productionFacts
                )
            }
            // 6. Recommendations with Vertical Portrait Posters (at the bottom)
            if (state.moreLikeThis.isNotEmpty()) {
                item(key = "nd_similar", contentType = "nd_row") {
                    val accent = com.nuvio.tv.ui.screens.player.rememberDynamicArtworkAccent(backdropUrl)
                    RowScroll(rowSpec) {
                        NdPortraitRecommendationsRow(
                            title = "Recommendations",
                            items = state.moreLikeThis,
                            accent = accent,
                            onClick = { onNavigateToDetail(it.id, it.apiType, null) },
                            onLongClick = onPosterLongPress
                        )
                    }
                }
            }
            if (state.collection.isNotEmpty()) {
                item(key = "nd_collection", contentType = "nd_row") {
                    val accent = com.nuvio.tv.ui.screens.player.rememberDynamicArtworkAccent(backdropUrl)
                    RowScroll(rowSpec) {
                        NdPortraitRecommendationsRow(
                            title = state.collectionName ?: stringResource(R.string.tmdb_collections_title),
                            items = state.collection,
                            accent = accent,
                            onClick = { onNavigateToDetail(it.id, it.apiType, null) },
                            onLongClick = onPosterLongPress
                        )
                    }
                }
            }
        }
        }

        when (panel) {
            NdPanel.EPISODES -> EpisodesPanel(
                meta = meta,
                state = state,
                reminders = reminders,
                onToggleReminder = { video -> upcomingReminder(meta, video)?.let(extras::toggleReminder) },
                episodeRatings = episodeRatings,
                episodeReviews = episodeReviews,
                onPlayEpisode = { video -> panel = null; onPlayEpisode(video) },
                onToggleEpisodeWatched = onToggleEpisodeWatched,
                onRateEpisode = { video, rating -> extras.toggleEpisodeRating(meta, video, rating) },
                onLoadEpisodeReviews = { video -> extras.loadEpisodeReviews(meta, video) },
                onOpenReview = { list, index -> reviewDirection = 0; openReview = list to index },
                onAddToBin = onLibraryLongPress,
                trailers = trailers,
                onPlayTrailer = onTrailerSelected,
                onClose = { panel = null },
                onEpisodeFocused = onEpisodeFocused
            )
            NdPanel.CAST -> CastCrewPanel(
                meta = meta,
                credits = credits,
                onPerson = { member, preferCrew ->
                    member.tmdbId?.let { onNavigateToCastDetail(it, member.name, preferCrew) }
                },
                onCompany = { kind, company ->
                    company.tmdbId?.let { onNavigateToTmdbEntityBrowse(kind, it, company.name, meta.apiType) }
                },
                onClose = { panel = null }
            )
            NdPanel.BACKDROP -> BackdropPickerPanel(
                meta = meta,
                pickerState = backdropPickerState,
                currentBackdropUrl = backdropUrl,
                hasCustomOverride = customBackdropUrl != null,
                onSelectBackdrop = { chosenUrl -> extras.setCustomBackdrop(meta, chosenUrl) },
                onClose = { panel = null }
            )
            null -> Unit
        }

        if (state.showBinPicker) {
            val bounds = binBounds.translate(-pageOrigin)
            com.nuvio.tv.ui.screens.library.BinPicker(
                // Under the button, so it doesn't cover the buttons beside it.
                anchor = bounds,
                title = stringResource(R.string.nd_bin_picker_title),
                bins = state.bins,
                holding = state.titleBinIds,
                openedByHold = true,
                onPick = onBinPicked,
                onCreate = onCreateBin,
                onDismiss = onBinPickerDismiss
            )
        }

        if (playOptionsOpen) {
            val playMenuAccent = com.nuvio.tv.ui.screens.player.rememberDynamicArtworkAccent(backdropUrl)
            PlayOptionsMenu(
                anchor = playBounds,
                title = state.nextToWatch?.displayText ?: meta.name,
                showFromStart = state.nextToWatch?.isResume == true,
                onPlayManually = { playOptionsOpen = false; playManually() },
                onFromStart = { playOptionsOpen = false; playFromStart() },
                accent = playMenuAccent,
                onDismiss = {
                    playOptionsOpen = false
                    scope.launch {
                        delay(40)
                        runCatching { playFocus.requestFocus() }
                    }
                }
            )
        }

        if (state.isSharedTrailerOverlayVisible) {
            SharedTrailerOverlay(
                title = state.selectedSharedTrailer?.name?.takeIf { it.isNotBlank() }
                    ?: state.selectedSharedTrailer?.type?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.detail_tab_trailer),
                trailerUrl = state.sharedTrailerUrl,
                trailerAudioUrl = state.sharedTrailerAudioUrl,
                isLoading = state.isSharedTrailerLoading,
                errorMessage = state.sharedTrailerErrorMessage,
                onDismiss = onDismissSharedTrailer,
                onRetry = onRetrySharedTrailer
            )
        }

        openReview?.let { (list, index) ->
            val review = list.getOrNull(index)
            if (review == null) {
                openReview = null
            } else {
                CommentOverlay(
                    review = review,
                    episode = null,
                    canNavigatePrevious = index > 0,
                    canNavigateNext = index < list.lastIndex,
                    isLoadingNext = false,
                    transitionDirection = reviewDirection,
                    onPrevious = { reviewDirection = -1; openReview = list to (index - 1).coerceAtLeast(0) },
                    onNext = { reviewDirection = 1; openReview = list to (index + 1).coerceAtMost(list.lastIndex) },
                    onDismiss = { reviewDirection = 0; openReview = null }
                )
            }
        }
    }
}

/** The left gradient the original page draws over its backdrop: full background at the edge, clear at 78%. */
internal fun detailLeftGradient(background: Color, widthPx: Int): ImageBitmap {
    val w = widthPx.coerceAtLeast(1)
    val bmp = android.graphics.Bitmap.createBitmap(w, 2, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    val alphas = floatArrayOf(1f, 0.95f, 0.84f, 0.70f, 0.52f, 0.34f, 0.18f, 0.07f, 0f)
    val shader = android.graphics.LinearGradient(
        0f, 0f, w * 0.78f, 0f,
        IntArray(alphas.size) { background.copy(alpha = alphas[it]).toArgb() },
        floatArrayOf(0f, 0.10f, 0.22f, 0.36f, 0.52f, 0.66f, 0.78f, 0.90f, 1f),
        android.graphics.Shader.TileMode.CLAMP
    )
    canvas.drawRect(0f, 0f, w.toFloat(), 2f, android.graphics.Paint().apply { this.shader = shader })
    return bmp.asImageBitmap()
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun NdHero(
    meta: Meta,
    state: MetaDetailsUiState,
    isSeries: Boolean,
    playLabel: String,
    playIcon: ImageVector,
    playAside: String?,
    playFocus: FocusRequester,
    episodesItemFocus: FocusRequester,
    castItemFocus: FocusRequester,
    backdropItemFocus: FocusRequester,
    hasCustomBackdrop: Boolean,
    activeBackdropUrl: String? = null,
    preselectedStream: PreselectedStreamInfo? = null,
    titleRating: TitleRating?,
    mdbListUserRating: Double?,
    mdbListRatingPending: Boolean,
    watched: Boolean,
    watchedPending: Boolean,
    onRate: (TitleRating) -> Unit,
    onRateMdbList: (Double) -> Unit,
    onRemoveMdbListRating: () -> Unit,
    onToggleWatched: () -> Unit,
    onToggleLibrary: () -> Unit,
    onLibraryLongPress: () -> Unit,
    binFocus: FocusRequester,
    onBinBounds: (Rect) -> Unit,
    onPlay: () -> Unit,
    onPlayHold: (() -> Unit)?,
    onPlayBounds: (Rect) -> Unit,
    hasTrailersTab: Boolean,
    onPlayFocused: () -> Unit,
    onPlayFocusChanged: (Boolean) -> Unit,
    onOpenEpisodes: () -> Unit,
    onOpenCast: () -> Unit,
    onOpenBackdrop: () -> Unit,
    onTrailer: () -> Unit,
    onRandomEpisode: () -> Unit,
    onFocusedInHero: () -> Unit
) {
    val context = LocalContext.current
    var synopsisOpen by remember { mutableStateOf(false) }
    var logoFailed by remember(meta.logo) { mutableStateOf(false) }
    val (castOnly, crew) = remember(meta) { meta.castAndCrew() }
    val dim by animateFloatAsState(if (synopsisOpen) 0.1f else 1f, tween(300), label = "ndDim")
    val likeFocus = remember { FocusRequester() }
    // The column fits on the first screen: focus moving inside it never scrolls the page (it scrolls back to the
    // top instead, see onFocusedInHero).
    val noScroll = remember {
        object : androidx.compose.foundation.relocation.BringIntoViewResponder {
            override fun calculateRectForParent(localRect: Rect): Rect = Rect.Zero
            override suspend fun bringChildIntoView(localRect: () -> Rect?) {}
        }
    }

    val heroAccent = com.nuvio.tv.ui.screens.player.rememberDynamicArtworkAccent(activeBackdropUrl ?: meta.background ?: meta.poster)
    val heroAccentContent = if (
        (heroAccent.red * 0.299f + heroAccent.green * 0.587f + heroAccent.blue * 0.114f) > 0.62f
    ) Color(0xFF0A0C10) else Color.White

    val screenHeightDp = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp
    var optionsOpen by remember { mutableStateOf(false) }
    var ratingPickerInMenu by remember { mutableStateOf(false) }
    var synopsisExpanded by remember(meta.id) { mutableStateOf(false) }
    val synopsisFocus = remember { FocusRequester() }
    val optionsBtnFocus = remember { FocusRequester() }
    val firstMenuFocus = remember { FocusRequester() }

    BackHandler(enabled = synopsisExpanded) {
        synopsisExpanded = false
        runCatching { playFocus.requestFocus() }
    }
    BackHandler(enabled = optionsOpen && !synopsisExpanded) {
        if (ratingPickerInMenu) {
            ratingPickerInMenu = false
        } else {
            optionsOpen = false
            runCatching { optionsBtnFocus.requestFocus() }
        }
    }

    LaunchedEffect(optionsOpen) {
        if (optionsOpen) {
            ratingPickerInMenu = false
            delay(50)
            runCatching { firstMenuFocus.requestFocus() }
        }
    }

    Box(
        modifier = Modifier
            .bringIntoViewResponder(noScroll)
            .fillMaxWidth()
            .height(screenHeightDp)
            .padding(start = 52.dp, end = 52.dp, bottom = 36.dp)
            .onFocusChanged { if (it.hasFocus) onFocusedInHero() },
        contentAlignment = Alignment.BottomStart
    ) {
        val heroAnimStyle = AppleTvMotion.currentStyle()
        Column(modifier = Modifier.fillMaxWidth(0.62f)) {
            Box(modifier = Modifier.appleTvStaggeredReveal(key = meta.id, stepIndex = 0, style = heroAnimStyle)) {
            Column {
            if (!meta.logo.isNullOrBlank() && !logoFailed) {
                AsyncImage(
                    model = remember(meta.logo) { ImageRequest.Builder(context).data(meta.logo).crossfade(true).build() },
                    contentDescription = meta.name,
                    onError = { logoFailed = true },
                    modifier = Modifier.height(64.dp).fillMaxWidth(0.72f),
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart
                )
                Spacer(Modifier.height(14.dp))
            } else {
                Text(
                    meta.name,
                    color = Color.White,
                    fontSize = 36.sp,
                    lineHeight = 42.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2
                )
                Spacer(Modifier.height(12.dp))
            }

            }
            }

            var playBtnFocused by remember { mutableStateOf(false) }
            val playScale by animateFloatAsState(
                targetValue = if (playBtnFocused) AppleTvMotion.focusLiftScale(heroAnimStyle) else 1f,
                animationSpec = AppleTvMotion.focusScaleSpec(heroAnimStyle),
                label = "ndPlayScale"
            )
            val holding = state.bins.filter { it.id in state.titleBinIds }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.appleTvStaggeredReveal(key = meta.id, stepIndex = 1, style = heroAnimStyle),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Dynamic-colored Play / Resume pill
                    val hasInlineDesc = !meta.description.isNullOrBlank()
                    Row(
                        modifier = Modifier
                            .graphicsLayer { scaleX = playScale; scaleY = playScale }
                            .focusProperties {
                                if (hasInlineDesc) down = synopsisFocus
                            }
                            .onGloballyPositioned { onPlayBounds(it.boundsInRoot()) }
                            .height(40.dp)
                            .clip(NdPill)
                            .background(if (playBtnFocused) heroAccent else heroAccent.copy(alpha = 0.88f))
                            .border(
                                width = if (playBtnFocused) 1.5.dp else 0.5.dp,
                                color = if (playBtnFocused) Color.White else Color.White.copy(alpha = 0.25f),
                                shape = NdPill
                            )
                            .ndClickable(
                                focusRequester = playFocus,
                                onFocusChanged = { f ->
                                    playBtnFocused = f
                                    onPlayFocusChanged(f)
                                    if (f) onPlayFocused()
                                },
                                onLongClick = onPlayHold,
                                onClick = onPlay
                            )
                            .padding(horizontal = 22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(playIcon, null, tint = heroAccentContent, modifier = Modifier.size(18.dp))
                        Text(
                            text = playLabel,
                            color = heroAccentContent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        if (!playAside.isNullOrBlank()) {
                            Text(
                                text = "· $playAside",
                                color = heroAccentContent.copy(alpha = 0.80f),
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }

                    // 2. Episodes button right beside Play (for TV series)
                    if (isSeries) {
                        var epFocused by remember { mutableStateOf(false) }
                        Row(
                            modifier = Modifier
                                .height(40.dp)
                                .then(if (epFocused) Modifier.detailGlassLens(NdPill) else Modifier.clip(NdPill).background(Color.White.copy(alpha = 0.14f)))
                                .ndClickable(
                                    focusRequester = episodesItemFocus,
                                    onFocusChanged = { epFocused = it },
                                    onClick = onOpenEpisodes
                                )
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(Icons.Outlined.Tv, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.nd_menu_episodes),
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }

                    // 3. Compact Nuvio-Legacy (...) circle button right beside Play/Episodes
                    var optFocused by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (optFocused || optionsOpen) heroAccent else Color.White.copy(alpha = 0.16f))
                            .border(
                                width = if (optFocused || optionsOpen) 1.5.dp else 0.75.dp,
                                color = if (optFocused || optionsOpen) Color.White else Color.White.copy(alpha = 0.28f),
                                shape = CircleShape
                            )
                            .ndClickable(
                                focusRequester = optionsBtnFocus,
                                onFocusChanged = { optFocused = it },
                                onClick = { optionsOpen = !optionsOpen }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.MoreHoriz,
                            contentDescription = "Options",
                            tint = if (optFocused || optionsOpen) heroAccentContent else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Stretched resume progress bar with remaining time directly below the action row
                val resumeProgress = state.nextToWatch?.takeIf { it.isResume }?.watchProgress
                val resumeFraction = resumeProgress?.progressPercentage?.coerceIn(0f, 1f) ?: 0f
                if (resumeProgress != null && resumeFraction > 0.005f) {
                    val remMins = (resumeProgress.remainingTime / 60_000L).coerceAtLeast(1L)
                    val remLabel = if (remMins >= 60L) {
                        val h = remMins / 60L
                        val m = remMins % 60L
                        if (m > 0L) "${h}h ${m}m left" else "${h}h left"
                    } else {
                        "${remMins}m left"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(0.76f)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.24f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(resumeFraction)
                                    .clip(RoundedCornerShape(50))
                                    .background(heroAccent)
                            )
                        }
                        Text(
                            text = remLabel,
                            color = Color.White.copy(alpha = 0.86f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }

                // Compact 3-line synopsis that auto-expands inline in place when pressing Down from Play,
                // and collapses cleanly back on Up (to Play) or Down (to the next content row).
                val desc = meta.description?.trim().orEmpty()
                if (desc.isNotBlank()) {
                    val synopsisGlass = com.nuvio.tv.ui.theme.rememberPopupGlassTokens(heroAccent)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleTvStaggeredReveal(key = meta.id, stepIndex = 2, style = heroAnimStyle)
                            .animateContentSize(animationSpec = tween(180))
                            .focusRequester(synopsisFocus)
                            .focusProperties {
                                up = playFocus
                            }
                            .onFocusChanged { stateFocus ->
                                synopsisExpanded = stateFocus.isFocused
                            }
                            .onPreviewKeyEvent { keyEvent ->
                                if (keyEvent.type == KeyEventType.KeyDown) {
                                    when (keyEvent.key) {
                                        Key.DirectionUp -> {
                                            synopsisExpanded = false
                                            runCatching { playFocus.requestFocus() }
                                            true
                                        }
                                        Key.DirectionDown -> {
                                            synopsisExpanded = false
                                            false
                                        }
                                        else -> false
                                    }
                                } else {
                                    false
                                }
                            }
                            .focusable()
                            .then(
                                if (synopsisExpanded) {
                                    Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(synopsisGlass.fill)
                                        .border(1.dp, heroAccent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Text(
                            text = desc,
                            color = if (synopsisExpanded) Color.White.copy(alpha = 0.96f) else Color.White.copy(alpha = 0.88f),
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            maxLines = if (synopsisExpanded) Int.MAX_VALUE else 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Single sleek bottom metadata strip: Genres · Year · Runtime • [LB logo] 4.2 • [IMDb logo] 7.7 • [RT logo] 92%
                val prefixLine = remember(meta) {
                    val genresPart = meta.genres.take(2).joinToString(" · ").takeIf { it.isNotBlank() }
                    val yearPart = meta.releaseInfo?.trim()?.take(4)?.takeIf { it.length == 4 }
                    val runtimePart = formatReadableRuntime(meta.runtime)
                    listOfNotNull(genresPart, yearPart, runtimePart).joinToString("  •  ")
                }
                val lbVal = state.mdbListRatings?.letterboxd?.takeIf { it > 0.0 }
                val imdbVal = (state.mdbListRatings?.imdb ?: meta.imdbRating?.toDouble())?.takeIf { it > 0.0 }
                val rtVal = state.mdbListRatings?.tomatoes?.takeIf { it > 0.0 }
                val rtCertified = state.mdbListRatings?.tomatoesCertified == true
                val hasHeroMetaRow = prefixLine.isNotBlank() || lbVal != null || imdbVal != null || rtVal != null
                if (hasHeroMetaRow) {
                    val metaContext = LocalContext.current
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        var needsDot = false
                        if (prefixLine.isNotBlank()) {
                            Text(
                                text = prefixLine,
                                color = Color.White.copy(alpha = 0.86f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            needsDot = true
                        }
                        if (lbVal != null) {
                            if (needsDot) Text("•", color = Color.White.copy(alpha = 0.45f), fontSize = 12.sp)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AsyncImage(
                                    model = remember(metaContext) {
                                        ImageRequest.Builder(metaContext).data(R.raw.mdblist_letterboxd).build()
                                    },
                                    contentDescription = "Letterboxd",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = String.format(java.util.Locale.US, "%.1f", lbVal),
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                            needsDot = true
                        }
                        if (imdbVal != null) {
                            if (needsDot) Text("•", color = Color.White.copy(alpha = 0.45f), fontSize = 12.sp)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AsyncImage(
                                    model = remember(metaContext) {
                                        ImageRequest.Builder(metaContext).data(R.raw.imdb_logo_2016).build()
                                    },
                                    contentDescription = "IMDb",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.width(24.dp).height(13.dp)
                                )
                                Text(
                                    text = String.format(java.util.Locale.US, "%.1f", imdbVal),
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                            needsDot = true
                        }
                        if (rtVal != null) {
                            if (needsDot) Text("•", color = Color.White.copy(alpha = 0.45f), fontSize = 12.sp)
                            val rtRes = when {
                                rtCertified && rtVal >= 70.0 -> R.raw.mdblist_tomatoes_certified
                                rtVal >= 60.0 -> R.raw.mdblist_tomatoes
                                else -> R.raw.mdblist_tomatoes_rotten
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AsyncImage(
                                    model = remember(metaContext, rtRes) {
                                        ImageRequest.Builder(metaContext).data(rtRes).build()
                                    },
                                    contentDescription = "Rotten Tomatoes",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${rtVal.toInt()}%",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating Nuvio-Legacy Options Popup anchored ABOVE the (...) button (does not push synopsis down)
        if (optionsOpen) {
            val holding = state.bins.filter { it.id in state.titleBinIds }
            val binText = if (holding.isEmpty()) "Save to library" else "Saved in library"
            val ratingText = mdbListUserRating?.let { "MDBList ★ ${formatMdbScore(it)}/10" } ?: "Rate on MDBList"
            val menuStartPad = if (isSeries) 240.dp else 135.dp
            val menuGlass = com.nuvio.tv.ui.theme.rememberPopupGlassTokens(heroAccent)
            val menuGlassFill = menuGlass.fill
            val menuGlassBorder = menuGlass.border
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = menuStartPad, bottom = 148.dp)
                    .width(if (ratingPickerInMenu) 332.dp else 224.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(menuGlassFill)
                    .border(1.dp, menuGlassBorder, RoundedCornerShape(16.dp))
                    .focusGroup()
                    .padding(7.dp)
                    .zIndex(10f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                NdLegacyPopupRow(
                    icon = Icons.Outlined.StarBorder,
                    label = ratingText,
                    accent = heroAccent,
                    accentText = heroAccentContent,
                    focusRequester = firstMenuFocus,
                    onClick = { ratingPickerInMenu = !ratingPickerInMenu }
                )
                if (ratingPickerInMenu) {
                    val halfStepScores = remember { (2..20).map { it / 2.0 } }
                    val targetScore = mdbListUserRating ?: 8.0
                    val targetIndex = remember(targetScore) {
                        halfStepScores.indexOfFirst { kotlin.math.abs(it - targetScore) < 0.05 }.coerceAtLeast(0)
                    }
                    val scoreListState = rememberLazyListState(initialFirstVisibleItemIndex = (targetIndex - 2).coerceAtLeast(0))
                    LazyRow(
                        state = scoreListState,
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        items(halfStepScores.size, key = { idx -> halfStepScores[idx] }) { idx ->
                            val score = halfStepScores[idx]
                            var sFocused by remember { mutableStateOf(false) }
                            val isSelected = mdbListUserRating != null && kotlin.math.abs(mdbListUserRating - score) < 0.05
                            Box(
                                modifier = Modifier
                                    .height(26.dp)
                                    .widthIn(min = if (score % 1.0 == 0.0) 26.dp else 32.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(
                                        when {
                                            sFocused -> heroAccent
                                            isSelected -> heroAccent.copy(alpha = 0.30f)
                                            else -> Color.White.copy(alpha = 0.08f)
                                        }
                                    )
                                    .ndClickable(
                                        onFocusChanged = { sFocused = it },
                                        onClick = {
                                            onRateMdbList(score)
                                            ratingPickerInMenu = false
                                            optionsOpen = false
                                            runCatching { optionsBtnFocus.requestFocus() }
                                        }
                                    )
                                    .padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = formatMdbScore(score),
                                    color = if (sFocused) heroAccentContent else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (mdbListUserRating != null) {
                            item(key = "clear_popup_rating") {
                                var cFocused by remember { mutableStateOf(false) }
                                Box(
                                    modifier = Modifier
                                        .height(26.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(if (cFocused) Color.White else Color.White.copy(alpha = 0.14f))
                                        .ndClickable(
                                            onFocusChanged = { cFocused = it },
                                            onClick = {
                                                onRemoveMdbListRating()
                                                ratingPickerInMenu = false
                                                optionsOpen = false
                                                runCatching { optionsBtnFocus.requestFocus() }
                                            }
                                        )
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Clear", color = if (cFocused) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                NdLegacyPopupRow(
                    icon = if (holding.isNotEmpty()) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    label = binText,
                    accent = heroAccent,
                    accentText = heroAccentContent,
                    onClick = {
                        onToggleLibrary()
                        optionsOpen = false
                        runCatching { optionsBtnFocus.requestFocus() }
                    },
                    onLongClick = {
                        optionsOpen = false
                        onLibraryLongPress()
                    }
                )
                NdLegacyPopupRow(
                    icon = if (watched) Icons.Filled.Visibility else Icons.Outlined.Visibility,
                    label = if (watched) "Watched" else "Mark as watched",
                    accent = heroAccent,
                    accentText = heroAccentContent,
                    onClick = {
                        if (!watchedPending) {
                            onToggleWatched()
                            optionsOpen = false
                            runCatching { optionsBtnFocus.requestFocus() }
                        }
                    }
                )
                if (!state.trailerUrl.isNullOrBlank() || hasTrailersTab) {
                    NdLegacyPopupRow(
                        icon = Icons.Outlined.Movie,
                        label = "Watch trailer",
                        accent = heroAccent,
                        accentText = heroAccentContent,
                        onClick = {
                            optionsOpen = false
                            onTrailer()
                        }
                    )
                }
                NdLegacyPopupRow(
                    icon = Icons.Outlined.Image,
                    label = "Change artwork",
                    accent = heroAccent,
                    accentText = heroAccentContent,
                    onClick = {
                        optionsOpen = false
                        onOpenBackdrop()
                    }
                )
                if (isSeries && meta.videos.isNotEmpty()) {
                    NdLegacyPopupRow(
                        icon = Icons.Outlined.Shuffle,
                        label = "Random episode",
                        accent = heroAccent,
                        accentText = heroAccentContent,
                        onClick = {
                            optionsOpen = false
                            onRandomEpisode()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun NdMetaLines(
    meta: Meta,
    isSeries: Boolean,
    tmdbRating: Float?,
    mdbListRatings: com.nuvio.tv.domain.model.MDBListRatings? = null
) {
    val context = LocalContext.current
    val line1 = remember(meta, isSeries) {
        buildList {
            formatYearRange(meta.releaseInfo)?.let(::add)
            meta.genres.take(2).takeIf { it.isNotEmpty() }?.joinToString(", ") { localizedGenreLabel(context, it) }?.let(::add)
            if (isSeries) {
                val seasons = meta.videos.mapNotNull { it.season }.filter { it > 0 }.distinct().size
                if (seasons > 0) add(context.resources.getQuantityString(R.plurals.nd_seasons_title, seasons, seasons))
            } else {
                meta.runtime?.let { formatRuntime(it) }?.let(::add)
            }
        }
    }
    val text = Color(0xFFD6D6D6)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        line1.forEachIndexed { i, part ->
            if (i > 0) Box(Modifier.size(3.dp).clip(CircleShape).background(text.copy(alpha = 0.6f)))
            Text(part, color = text, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
    val cert = meta.ageRating?.trim()?.takeIf { it.isNotBlank() }
    NdInlineAllRatingsRow(
        cert = cert,
        meta = meta,
        isSeries = isSeries,
        tmdbRating = tmdbRating?.takeIf { it > 0f },
        mdbListRatings = mdbListRatings
    )
}

@Composable
private fun NdCredits(isSeries: Boolean, castOnly: List<MetaCastMember>, crew: List<MetaCastMember>) {
    val castLine = castOnly.take(3).joinToString(", ") { it.name }
    val crewLabel = when {
        crew.isEmpty() -> null
        crew.first().character.equals("Director", true) -> stringResource(R.string.nd_credit_director)
        isSeries && crew.size > 1 -> stringResource(R.string.nd_credit_creators)
        isSeries -> stringResource(R.string.nd_credit_creator)
        else -> stringResource(R.string.nd_credit_director)
    }
    Column {
        if (castLine.isNotBlank()) CreditLine(stringResource(R.string.nd_credit_cast), castLine)
        if (crewLabel != null) CreditLine(crewLabel, crew.joinToString(", ") { it.name })
    }
}

@Composable
private fun CreditLine(label: String, value: String) {
    Text(
        text = androidx.compose.ui.text.buildAnnotatedString {
            pushStyle(androidx.compose.ui.text.SpanStyle(color = NdText3, fontWeight = FontWeight.Medium))
            append(label)
            pop()
            append(" ")
            append(value)
        },
        color = NdText2,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * The synopsis. Focused, a glass panel grows sideways from it (the column's width out to about 840 dp) with the
 * full text and the title's facts; it doesn't push anything down, and shrinks back when focus moves on.
 */
@Composable
private fun NdSynopsis(
    meta: Meta,
    isSeries: Boolean,
    castOnly: List<MetaCastMember>,
    crew: List<MetaCastMember>,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val description = meta.description?.trim().orEmpty()
    val density = LocalDensity.current
    var collapsed by remember { mutableStateOf(IntSize.Zero) }
    var innerHeight by remember { mutableIntStateOf(0) }
    val padH = with(density) { 16.dp.roundToPx() }
    val padV = with(density) { 12.dp.roundToPx() }
    val expandedWidth = with(density) { 840.dp.roundToPx() }
    val easing = FastOutSlowInEasing
    val width by animateIntAsState(
        if (open) expandedWidth else collapsed.width + padH * 2, tween(460, easing = easing), label = "ndSynW"
    )
    val height by animateIntAsState(
        if (open) maxOf(innerHeight + padV * 2, collapsed.height + padV * 2) else collapsed.height + padV * 2,
        tween(460, easing = easing), label = "ndSynH"
    )
    val panelAlpha by animateFloatAsState(
        if (open) 1f else 0f, tween(if (open) 160 else 220, delayMillis = if (open) 0 else 300), label = "ndSynPanel"
    )
    val contentAlpha by animateFloatAsState(
        if (open) 1f else 0f, tween(if (open) 280 else 140, delayMillis = if (open) 180 else 0), label = "ndSynContent"
    )
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .ndClickable(onFocusChanged = onOpenChange, onClick = {})
    ) {
        Text(
            text = description,
            color = Color.White,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.25.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .onSizeChanged { collapsed = it }
                .alpha(1f - contentAlpha)
        )
        // Takes no space: drawn from the text's corner, over what's below and to the right. Kept (invisible) while
        // closed, so its height is known before it opens.
        Box(
            modifier = Modifier
                .layout { measurable, _ ->
                    val placeable = measurable.measure(Constraints.fixed(width.coerceAtLeast(1), height.coerceAtLeast(1)))
                    layout(0, 0) { placeable.place(-padH, -padV) }
                }
                .alpha(panelAlpha)
                .detailGlassPanel(shape)
                .clip(shape)
        ) {
            Box(
                modifier = Modifier
                    .layout { measurable, constraints ->
                        val innerWidth = expandedWidth - padH * 2
                        val placeable = measurable.measure(Constraints(minWidth = innerWidth, maxWidth = innerWidth))
                        layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(padH, padV) }
                    }
                    .alpha(contentAlpha)
            ) {
                NdSynopsisDetails(
                    meta = meta,
                    isSeries = isSeries,
                    castOnly = castOnly,
                    crew = crew,
                    modifier = Modifier.onSizeChanged { innerHeight = it.height }
                )
            }
        }
    }
}

@Composable
private fun NdSynopsisDetails(
    meta: Meta,
    isSeries: Boolean,
    castOnly: List<MetaCastMember>,
    crew: List<MetaCastMember>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val episodes = remember(meta.videos) { meta.videos.count { (it.season ?: 0) > 0 } }
    val seasons = remember(meta.videos) { meta.videos.mapNotNull { it.season }.filter { it > 0 }.distinct().size }
    val facts = buildList {
        meta.genres.takeIf { it.isNotEmpty() }?.let {
            add(stringResource(R.string.nd_fact_genres) to it.joinToString(", ") { g -> localizedGenreLabel(context, g) })
        }
        castOnly.take(4).takeIf { it.isNotEmpty() }?.let {
            add(stringResource(R.string.nd_fact_starring) to it.joinToString(", ") { m -> m.name })
        }
        if (crew.isNotEmpty()) {
            val label = if (crew.first().character.equals("Director", true) || !isSeries) R.string.nd_fact_director else R.string.nd_fact_created_by
            add(stringResource(label) to crew.joinToString(", ") { it.name })
        }
        if (isSeries) {
            if (seasons > 0) add(
                stringResource(R.string.nd_fact_seasons) to stringResource(
                    R.string.nd_fact_seasons_value,
                    context.resources.getQuantityString(R.plurals.nd_seasons_count, seasons, seasons),
                    episodes
                )
            )
            meta.status?.trim()?.takeIf { it.isNotBlank() }?.let {
                add(stringResource(R.string.nd_fact_status) to it.replaceFirstChar { c -> c.uppercase() })
            }
            meta.runtime?.let { formatRuntime(it) }?.let { add(stringResource(R.string.nd_fact_episode_length) to it) }
        } else {
            meta.runtime?.let { formatRuntime(it) }?.let { add(stringResource(R.string.nd_fact_runtime) to it) }
            formatYearRange(meta.releaseInfo)?.let { add(stringResource(R.string.nd_fact_released) to it) }
            meta.ageRating?.trim()?.takeIf { it.isNotBlank() }?.let { add(stringResource(R.string.nd_fact_rated) to it) }
        }
        meta.language?.trim()?.takeIf { it.isNotBlank() }?.let {
            val code = normalizeLanguageCodeForDisplay(it)
            add(stringResource(R.string.nd_fact_language) to code)
        }
        meta.country?.trim()?.takeIf { it.isNotBlank() }?.let {
            add(stringResource(R.string.nd_fact_country) to normalizeCountryLabel(it))
        }
    }
    val half = (facts.size + 1) / 2
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        Text(
            text = meta.description?.trim().orEmpty(),
            color = Color.White,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            letterSpacing = 0.2.sp,
            maxLines = 10,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1.35f)
        )
        FactColumn(facts.take(half), Modifier.weight(1f))
        FactColumn(facts.drop(half), Modifier.weight(1f))
    }
}

/** "en" → "English" in the device's language; anything else is shown as given. */
private fun normalizeLanguageCodeForDisplay(raw: String): String {
    val code = raw.trim()
    if (code.length in 2..3 && code.all { it.isLetter() }) {
        val name = java.util.Locale(code.lowercase()).getDisplayLanguage(java.util.Locale.getDefault())
        if (name.isNotBlank() && !name.equals(code, ignoreCase = true)) return name
    }
    return code
}

@Composable
private fun FactColumn(facts: List<Pair<String, String>>, modifier: Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        facts.forEach { (label, value) ->
            Column {
                Text(label, color = NdText3, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(value, color = Color(0xFFEEEEEE), fontSize = 13.sp, lineHeight = 18.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private data class NdRateButton(
    val key: String,
    val label: String,
    val activeLabel: String?,
    val active: Boolean,
    val enabled: Boolean,
    val icon: @Composable (Boolean, Color) -> Unit,
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)? = null
)

private fun formatMdbScore(score: Double): String =
    if (score % 1.0 == 0.0) score.toInt().toString() else String.format(java.util.Locale.US, "%.1f", score)

/** MDBList 1-10 (0.5 step) rating, watchlist/bin (Bookmark icon), watched, and backdrop: one row of glass circles. */
@Composable
private fun NdRatingRow(
    firstFocus: FocusRequester,
    mdbListUserRating: Double?,
    mdbListRatingPending: Boolean,
    inBin: Boolean,
    inBinLabel: String?,
    binFocus: FocusRequester,
    onBinBounds: (Rect) -> Unit,
    watched: Boolean,
    watchedPending: Boolean,
    hasCustomBackdrop: Boolean,
    onRateMdbList: (Double) -> Unit,
    onRemoveMdbListRating: () -> Unit,
    onToggleLibrary: () -> Unit,
    onLibraryLongPress: () -> Unit,
    onToggleWatched: () -> Unit,
    onOpenBackdrop: () -> Unit
) {
    var pickerOpen by remember { mutableStateOf(false) }
    val ratingActiveLabel = mdbListUserRating?.let { "MDBList ★ ${formatMdbScore(it)}/10" }
    val buttons = listOf(
        NdRateButton(
            key = "mdblist_rate",
            label = "Rate on MDBList",
            activeLabel = ratingActiveLabel,
            active = mdbListUserRating != null,
            enabled = !mdbListRatingPending,
            icon = { on, c ->
                if (on && mdbListUserRating != null) {
                    Text(
                        text = formatMdbScore(mdbListUserRating),
                        color = Color(0xFFCFDCE8),
                        fontSize = if (mdbListUserRating % 1.0 == 0.0) 12.sp else 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.StarBorder,
                        contentDescription = null,
                        tint = c,
                        modifier = Modifier.size(19.dp)
                    )
                }
            },
            onClick = { pickerOpen = !pickerOpen }
        ),
        // Bin (Saved / Watchlist): Bookmark icon so it is visually distinct from the ★ MDBList Rating button.
        NdRateButton("bin", stringResource(R.string.nd_bin_add), inBinLabel, inBin, true,
            { on, c ->
                Icon(
                    imageVector = if (on) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = null,
                    tint = c,
                    modifier = Modifier.size(18.dp)
                )
            }, onToggleLibrary, onLibraryLongPress),
        NdRateButton("watched", stringResource(R.string.nd_mark_watched), stringResource(R.string.nd_watched), watched, !watchedPending,
            { on, c -> Icon(if (on) Icons.Filled.Visibility else Icons.Outlined.Visibility, null, tint = c, modifier = Modifier.size(19.dp)) },
            onToggleWatched),
        NdRateButton("backdrop", stringResource(R.string.nd_menu_backdrop), stringResource(R.string.nd_backdrop_active_label), hasCustomBackdrop, true,
            { on, c -> Icon(if (on) Icons.Filled.Image else Icons.Outlined.Image, null, tint = c, modifier = Modifier.size(18.dp)) },
            onOpenBackdrop)
    )
    var focusedKey by remember { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            buttons.forEach { button ->
                val focused = focusedKey == button.key
                val scale by animateFloatAsState(if (focused) 1.08f else 1f, tween(140), label = "ndRateScale")
                Box(
                    modifier = Modifier
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .size(32.dp)
                        .then(if (focused) Modifier.detailGlassLens(CircleShape) else Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.08f)))
                        .then(if (button.key == "bin") Modifier.onGloballyPositioned { onBinBounds(it.boundsInRoot()) } else Modifier)
                        .ndClickable(
                            focusRequester = when (button.key) {
                                "mdblist_rate" -> firstFocus
                                "bin" -> binFocus
                                else -> null
                            },
                            onFocusChanged = { f ->
                                if (f) focusedKey = button.key else if (focusedKey == button.key) focusedKey = null
                            },
                            onLongClick = button.onLongClick,
                            onClick = { if (button.enabled) button.onClick() }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    button.icon(button.active, if (focused) Color.White else Color.White.copy(alpha = 0.88f))
                }
            }
            val label = buttons.firstOrNull { it.key == focusedKey }?.let { if (it.active) it.activeLabel ?: it.label else it.label }
            if (label != null) {
                Spacer(Modifier.width(4.dp))
                Text(label, color = NdText2, fontSize = 12.sp, maxLines = 1)
            }
        }
        if (pickerOpen) {
            val halfStepScores = remember { (2..20).map { it / 2.0 } }
            val targetScore = mdbListUserRating ?: 8.0
            val targetIndex = remember(targetScore) {
                halfStepScores.indexOfFirst { kotlin.math.abs(it - targetScore) < 0.05 }.coerceAtLeast(0)
            }
            val scoreListState = rememberLazyListState(initialFirstVisibleItemIndex = (targetIndex - 3).coerceAtLeast(0))
            val firstScoreFocus = remember { FocusRequester() }
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(40)
                runCatching { firstScoreFocus.requestFocus() }
            }
            LazyRow(
                state = scoreListState,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .detailGlassPanel(RoundedCornerShape(14.dp), strength = 1.4f)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                items(halfStepScores.size, key = { idx -> halfStepScores[idx] }) { idx ->
                    val score = halfStepScores[idx]
                    var scoreFocused by remember { mutableStateOf(false) }
                    val isSelected = mdbListUserRating != null && kotlin.math.abs(mdbListUserRating - score) < 0.05
                    val isWhole = score % 1.0 == 0.0
                    Box(
                        modifier = Modifier
                            .height(26.dp)
                            .widthIn(min = if (isWhole) 26.dp else 32.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                when {
                                    scoreFocused -> Color(0xFFCFDCE8)
                                    isSelected -> Color(0xFFCFDCE8).copy(alpha = 0.28f)
                                    else -> Color.White.copy(alpha = 0.08f)
                                }
                            )
                            .ndClickable(
                                focusRequester = if (idx == targetIndex) firstScoreFocus else null,
                                onFocusChanged = { scoreFocused = it },
                                onClick = {
                                    onRateMdbList(score)
                                    pickerOpen = false
                                    runCatching { firstFocus.requestFocus() }
                                }
                            )
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = formatMdbScore(score),
                            color = if (scoreFocused) Color.Black else Color.White,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected || scoreFocused) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
                if (mdbListUserRating != null) {
                    item(key = "clear_rating") {
                        var clearFocused by remember { mutableStateOf(false) }
                        Box(
                            modifier = Modifier
                                .height(26.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(if (clearFocused) Color.White else Color.White.copy(alpha = 0.12f))
                                .ndClickable(
                                    onFocusChanged = { clearFocused = it },
                                    onClick = {
                                        onRemoveMdbListRating()
                                        pickerOpen = false
                                        runCatching { firstFocus.requestFocus() }
                                    }
                                )
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Clear",
                                color = if (clearFocused) Color.Black else Color.White.copy(alpha = 0.88f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

internal data class NdMenuItem(
    val icon: ImageVector,
    val label: String,
    val aside: String?,
    val focusRequester: FocusRequester?,
    val onClick: () -> Unit
)

/** Play and the menu under it share one glass lens that glides to whatever is focused. */
@Composable
private fun NdPlayMenu(
    upFocus: FocusRequester,
    playLabel: String,
    playIcon: ImageVector,
    playAside: String?,
    playFocus: FocusRequester,
    onPlay: () -> Unit,
    onPlayHold: (() -> Unit)?,
    onPlayBounds: (Rect) -> Unit,
    onPlayFocused: () -> Unit,
    onPlayFocusChanged: (Boolean) -> Unit,
    items: List<NdMenuItem>
) {
    val bounds = remember { mutableStateMapOf<Int, Rect>() }
    var focused by remember { mutableIntStateOf(-1) }
    val target = bounds[focused]
    val lensY by animateIntAsState(target?.top?.toInt() ?: 0, tween(260, easing = FastOutSlowInEasing), label = "ndLensY")
    val lensH by animateIntAsState(target?.height?.toInt() ?: 0, tween(260, easing = FastOutSlowInEasing), label = "ndLensH")
    val lensW by animateIntAsState(target?.width?.toInt() ?: 0, tween(260, easing = FastOutSlowInEasing), label = "ndLensW")
    val lensAlpha by animateFloatAsState(if (target != null) 1f else 0f, tween(180), label = "ndLensAlpha")
    Box {
        if (lensAlpha > 0f && lensW > 0) {
            Box(
                Modifier
                    .layout { measurable, _ ->
                        val p = measurable.measure(Constraints.fixed(lensW, lensH.coerceAtLeast(1)))
                        layout(0, 0) { p.place(IntOffset(0, lensY)) }
                    }
                    .alpha(lensAlpha)
                    .detailGlassLens(NdPill)
            )
        }
        val compactMenu = items.size >= 4
        Column(verticalArrangement = Arrangement.spacedBy(if (compactMenu) 1.dp else 2.dp)) {
            Row(
                modifier = Modifier
                    .onGloballyPositioned {
                        bounds[0] = it.boundsInParent()
                        onPlayBounds(it.boundsInRoot())
                    }
                    .width(216.dp)
                    .height(if (compactMenu) 32.dp else 36.dp)
                    .then(
                        if (focused != 0) Modifier.clip(NdPill).background(Color(0xFFCFDCE8).copy(alpha = 0.22f))
                        else Modifier
                    )
                    // Up from Play goes to the first rating button, not whichever is nearest.
                    .focusProperties { up = upFocus }
                    .ndClickable(
                        focusRequester = playFocus,
                        onFocusChanged = { f ->
                            onPlayFocusChanged(f)
                            if (f) { focused = 0; onPlayFocused() } else if (focused == 0) focused = -1
                        },
                        onLongClick = onPlayHold,
                        onClick = onPlay
                    )
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(playIcon, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text(playLabel, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                    modifier = Modifier.weight(1f))
                if (playAside != null) {
                    Text(playAside, color = NdText2, fontSize = 11.sp, maxLines = 1)
                }
            }
            items.forEachIndexed { i, item ->
                val index = i + 1
                Row(
                    modifier = Modifier
                        .onGloballyPositioned { bounds[index] = it.boundsInParent() }
                        .width(216.dp)
                        .height(if (compactMenu) 27.dp else 30.dp)
                        .ndClickable(
                            focusRequester = item.focusRequester,
                            onFocusChanged = { f -> if (f) focused = index else if (focused == index) focused = -1 },
                            onClick = item.onClick
                        )
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val color = if (focused == index) Color.White else Color.White.copy(alpha = 0.84f)
                    Icon(item.icon, null, tint = color, modifier = Modifier.size(16.dp))
                    Text(item.label, color = color, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1,
                        modifier = Modifier.weight(1f))
                    if (item.aside != null) {
                        Text(item.aside, color = if (focused == index) NdText2 else NdText3, fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

/**
 * The page scrolls only as far as it must to show what's focused (with room for a row's title above and its
 * captions below), instead of the TV default of moving the focused item to a fixed spot, which shifted the
 * whole page on every step.
 */
@Composable
private fun rememberMinimalPageScroll(): androidx.compose.foundation.gestures.BringIntoViewSpec {
    val density = LocalDensity.current
    return remember(density) {
        val top = with(density) { 56.dp.toPx() }
        val bottom = with(density) { 60.dp.toPx() }
        object : androidx.compose.foundation.gestures.BringIntoViewSpec {
            @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
            override val scrollAnimationSpec: androidx.compose.animation.core.AnimationSpec<Float> =
                com.nuvio.tv.ui.newlook.Glide.scroll

            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                val leading = offset - top
                val trailing = offset + size - (containerSize - bottom)
                return when {
                    size + top + bottom > containerSize -> leading
                    leading < 0f -> leading
                    trailing > 0f -> trailing
                    else -> 0f
                }
            }
        }
    }
}

/** Gives a row back the app's usual sideways scrolling inside the page's minimal vertical scrolling. */
@Composable
private fun RowScroll(spec: androidx.compose.foundation.gestures.BringIntoViewSpec, content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides spec,
        content = content
    )
}

/** A "Remind me" for [video] when it hasn't aired yet; null when it's out or its date is unknown. */
internal fun upcomingReminder(meta: Meta, video: Video): com.nuvio.tv.data.local.ReleaseReminder? {
    if (com.nuvio.tv.core.util.isEpisodeReleaseAired(video.released) != false) return null
    val date = com.nuvio.tv.core.util.parseEpisodeReleaseLocalDate(video.released) ?: return null
    return com.nuvio.tv.data.local.ReleaseReminder(
        meta.id, meta.apiType, meta.name, video.season ?: return null, video.episode ?: return null,
        video.title.takeIf { it.isNotBlank() }, date
    )
}

/**
 * A "Remind me" for a movie that isn't out: its release date is still ahead, or (with no date) its year is.
 * A year alone reminds on the first of that year.
 */
internal fun upcomingReminder(meta: Meta): com.nuvio.tv.data.local.ReleaseReminder? {
    val today = java.time.LocalDate.now()
    val date = when (com.nuvio.tv.core.util.isEpisodeReleaseAired(meta.released)) {
        false -> com.nuvio.tv.core.util.parseEpisodeReleaseLocalDate(meta.released)
        true -> null
        null -> meta.releaseInfo?.trim()?.take(4)?.toIntOrNull()
            ?.takeIf { it > today.year }?.let { java.time.LocalDate.of(it, 1, 1) }
    } ?: return null
    return com.nuvio.tv.data.local.ReleaseReminder(meta.id, meta.apiType, meta.name, null, null, null, date)
}

/** "Jul 30" this year, "Jul 30, 2027" otherwise. */
internal fun shortReleaseDate(date: java.time.LocalDate): String {
    val pattern = if (date.year == java.time.LocalDate.now().year) "MMM d" else "MMM d, yyyy"
    return date.format(java.time.format.DateTimeFormatter.ofPattern(pattern, java.util.Locale.getDefault()))
}


private fun formatReadableRuntime(raw: String?): String? {
    val clean = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val pureMins = clean.removeSuffix("min").removeSuffix("m").trim().toIntOrNull()
    if (pureMins != null && pureMins > 0) {
        val h = pureMins / 60
        val m = pureMins % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }
    return clean
}

@Composable
private fun NdInlineCastRow(
    cast: List<MetaCastMember>,
    onActorClick: (MetaCastMember) -> Unit,
    title: String = "Cast"
) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 6.dp)) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 52.dp, vertical = 8.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 52.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(cast.take(16).size, key = { idx -> "${cast[idx].name}_${cast[idx].character.orEmpty()}_$idx" }) { idx ->
                val member = cast[idx]
                var focused by remember { mutableStateOf(false) }
                Column(
                    modifier = Modifier
                        .width(104.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (focused) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.08f))
                        .border(
                            width = if (focused) 1.5.dp else 0.5.dp,
                            color = if (focused) Color(0xFFCFDCE8) else Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .ndClickable(
                            onFocusChanged = { focused = it },
                            onClick = { onActorClick(member) }
                        )
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        val photo = member.photo?.takeIf { it.isNotBlank() }
                        if (photo != null) {
                            AsyncImage(
                                model = remember(context, photo) {
                                    ImageRequest.Builder(context).data(photo).size(140, 140).crossfade(true).build()
                                },
                                contentDescription = member.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = member.name.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString(""),
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = member.name,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    member.character?.takeIf { it.isNotBlank() }?.let { role ->
                        Text(
                            text = role,
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NdStudiosRow(studios: List<com.nuvio.tv.domain.model.MetaCompany>) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 6.dp)) {
        Text(
            text = "Studios",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 52.dp, vertical = 8.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 52.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(studios.size, key = { idx -> "${studios[idx].name}_$idx" }) { idx ->
                val company = studios[idx]
                var focused by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .height(44.dp)
                        .widthIn(min = 104.dp, max = 160.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (focused) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.10f))
                        .border(
                            width = if (focused) 1.5.dp else 0.5.dp,
                            color = if (focused) Color(0xFFCFDCE8) else Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .ndClickable(onFocusChanged = { focused = it }, onClick = {})
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val logoUrl = company.logo?.takeIf { it.isNotBlank() }
                    if (logoUrl != null) {
                        AsyncImage(
                            model = remember(context, logoUrl) {
                                ImageRequest.Builder(context).data(logoUrl).crossfade(true).build()
                            },
                            contentDescription = company.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = company.name,
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NdQuotesAndFactsSection(
    title: String,
    quotes: List<WikiquoteEntry>,
    facts: ProductionFacts,
    accent: Color
) {
    val accentText = if (
        (accent.red * 0.299f + accent.green * 0.587f + accent.blue * 0.114f) > 0.62f
    ) Color(0xFF0A0C10) else Color.White

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 52.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(32.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (quotes.isNotEmpty()) {
            Column(modifier = Modifier.weight(1.25f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Quotes", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "Wikiquote · \"$title\"",
                    color = Color.White.copy(alpha = 0.58f),
                    fontSize = 11.5.sp
                )
                quotes.forEach { entry ->
                    var focused by remember { mutableStateOf(false) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (focused) accent else Color.Transparent)
                            .ndClickable(onFocusChanged = { focused = it }, onClick = {})
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "“${entry.quote}”",
                            color = if (focused) accentText else Color.White.copy(alpha = 0.90f),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                        entry.speaker?.takeIf { it.isNotBlank() }?.let { sp ->
                            Text(
                                text = "— $sp",
                                color = if (focused) accentText.copy(alpha = 0.80f) else Color.White.copy(alpha = 0.58f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.14f)))
                }
            }
        }

        if (!facts.isEmpty) {
            var factsFocused by remember { mutableStateOf(false) }
            Column(
                modifier = Modifier
                    .weight(0.75f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (factsFocused) Color.White.copy(alpha = 0.06f) else Color.Transparent)
                    .border(
                        width = if (factsFocused) 1.dp else 0.dp,
                        color = if (factsFocused) Color(0xFFCFDCE8).copy(alpha = 0.45f) else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .ndClickable(onFocusChanged = { factsFocused = it }, onClick = {})
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Production facts", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "Wikidata fields",
                    color = Color.White.copy(alpha = 0.58f),
                    fontSize = 11.5.sp
                )
                val rows = listOfNotNull(
                    facts.budget?.let { "Budget" to it },
                    facts.boxOffice?.let { "Box office" to it },
                    facts.filmedIn?.let { "Filmed in" to it },
                    facts.basedOn?.let { "Based on" to it }
                )
                rows.forEach { (k, v) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(k, color = Color.White.copy(alpha = 0.58f), fontSize = 12.5.sp, modifier = Modifier.width(88.dp))
                        Text(v, color = Color.White.copy(alpha = 0.92f), fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    }
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.14f)))
                }
            }
        }
    }
}

private fun formatReadableReleaseDate(raw: String?): String? {
    val clean = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val isoPrefix = clean.substringBefore('T').trim()
    val parsed = runCatching { java.time.LocalDate.parse(isoPrefix) }.getOrNull()
    if (parsed != null) {
        return parsed.format(java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", java.util.Locale.ENGLISH))
    }
    return isoPrefix
}

private fun formatFullLanguageNames(raw: String?): String? {
    val clean = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
    return clean.split(",").mapNotNull { token ->
        val code = token.trim()
        if (code.isEmpty()) return@mapNotNull null
        if (code.length <= 3) {
            val full = java.util.Locale.forLanguageTag(code).getDisplayLanguage(java.util.Locale.ENGLISH)
            if (full.isNotBlank() && !full.equals(code, ignoreCase = true)) full else code.uppercase(java.util.Locale.ENGLISH)
        } else {
            code.replaceFirstChar { it.titlecase(java.util.Locale.ENGLISH) }
        }
    }.distinct().joinToString(", ").takeIf { it.isNotBlank() }
}

private fun formatFullCountryNames(raw: String?): String? {
    val clean = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
    return clean.split(",").mapNotNull { token ->
        val code = token.trim()
        if (code.isEmpty()) return@mapNotNull null
        if (code.length == 2) {
            val full = java.util.Locale("", code.uppercase(java.util.Locale.ENGLISH)).getDisplayCountry(java.util.Locale.ENGLISH)
            if (full.isNotBlank()) full else code.uppercase(java.util.Locale.ENGLISH)
        } else {
            code
        }
    }.distinct().joinToString(", ").takeIf { it.isNotBlank() }
}

@Composable
private fun NdLegacyPopupRow(
    icon: ImageVector,
    label: String,
    accent: Color,
    accentText: Color,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val rowGlass = com.nuvio.tv.ui.theme.rememberPopupGlassTokens(accent)
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (focused) accent else Color.Transparent)
            .ndClickable(
                focusRequester = focusRequester,
                onFocusChanged = { focused = it },
                onLongClick = onLongClick,
                onClick = onClick
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, null, tint = if (focused) accentText else rowGlass.primaryText.copy(alpha = 0.85f), modifier = Modifier.size(17.dp))
        Text(
            text = label,
            color = if (focused) accentText else rowGlass.primaryText.copy(alpha = 0.92f),
            fontSize = 13.sp,
            fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NdDetailsTableSection(
    meta: Meta,
    isSeries: Boolean,
    facts: ProductionFacts
) {
    val rows = remember(meta, facts) {
        listOfNotNull(
            formatReadableReleaseDate(meta.released?.takeIf { it.isNotBlank() } ?: meta.releaseInfo)?.let { "Release" to it },
            formatReadableRuntime(meta.runtime)?.let { "Runtime" to it },
            meta.ageRating?.takeIf { it.isNotBlank() }?.let { "Rating" to it },
            formatFullCountryNames(meta.country)?.let { "Country" to it },
            formatFullLanguageNames(meta.language)?.let { "Language" to it },
            facts.budget?.let { "Budget" to it },
            facts.boxOffice?.let { "Box office" to it },
            facts.filmedIn?.let { "Filmed in" to it },
            facts.basedOn?.let { "Based on" to it }
        )
    }
    if (rows.isEmpty()) return
    var sectionFocused by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth(0.58f)
            .padding(horizontal = 52.dp, vertical = 18.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (sectionFocused) Color.White.copy(alpha = 0.05f) else Color.Transparent)
            .ndClickable(onFocusChanged = { sectionFocused = it }, onClick = {})
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = if (isSeries) "Series details" else "Movie details",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        rows.forEach { (label, value) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Text(label, color = Color.White.copy(alpha = 0.58f), fontSize = 13.sp, modifier = Modifier.width(100.dp))
                Text(value, color = Color.White.copy(alpha = 0.92f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.14f)))
        }
    }
}

@Composable
private fun NdPortraitRecommendationsRow(
    title: String,
    items: List<MetaPreview>,
    accent: Color,
    onClick: (MetaPreview) -> Unit,
    onLongClick: (MetaPreview) -> Unit
) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 36.dp)) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 52.dp, vertical = 10.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 52.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(items.size, key = { idx -> "${items[idx].id}_$idx" }) { idx ->
                val item = items[idx]
                var focused by remember { mutableStateOf(false) }
                val scale by animateFloatAsState(if (focused) 1.05f else 1f, tween(140), label = "recScale")
                Box(
                    modifier = Modifier
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .width(124.dp)
                        .height(186.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF151820))
                        .border(
                            width = if (focused) 2.dp else 0.dp,
                            color = if (focused) accent else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .ndClickable(
                            onFocusChanged = { focused = it },
                            onLongClick = { onLongClick(item) },
                            onClick = { onClick(item) }
                        )
                ) {
                    val posterUrl = item.poster?.takeIf { it.isNotBlank() } ?: item.rawPosterUrl?.takeIf { it.isNotBlank() }
                    val fallbackVertical = item.rawPosterUrl?.takeIf { it.isNotBlank() && it != posterUrl }
                    if (posterUrl != null) {
                        AsyncImage(
                            model = remember(context, posterUrl, fallbackVertical) {
                                ImageRequest.Builder(context)
                                    .data(posterUrl)
                                    .customPosterFallback(posterUrl, fallbackVertical)
                                    .size(320, 480)
                                    .crossfade(false)
                                    .build()
                            },
                            contentDescription = item.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun NdBingeTimeSection(
    meta: Meta,
    accent: Color
) {
    val bingeStats = remember(meta.id, meta.videos, meta.runtime) {
        val regularEpisodes = meta.videos.filter { (it.season ?: 0) > 0 }
        val targetEpisodes = regularEpisodes.ifEmpty { meta.videos }
        if (targetEpisodes.isEmpty()) return@remember null
        val fallbackRuntime = meta.runtime
            ?.let { Regex("(\\d+)").find(it)?.groupValues?.getOrNull(1)?.toIntOrNull() }
            ?.takeIf { it in 5..240 }
            ?: 42
        val totalMinutes = targetEpisodes.sumOf { ep ->
            ep.runtime?.takeIf { it in 3..240 } ?: fallbackRuntime
        }
        if (totalMinutes <= 0) return@remember null
        val seasonCount = targetEpisodes.mapNotNull { it.season }.filter { it > 0 }.distinct().size.coerceAtLeast(1)
        val totalHours = totalMinutes / 60.0
        val nonstopDays = totalHours / 24.0
        val threeHoursPerDayDays = kotlin.math.ceil(totalHours / 3.0).toInt().coerceAtLeast(1)
        val totalLabel = if (totalHours >= 10.0) {
            "${kotlin.math.round(totalHours).toInt()}"
        } else {
            String.format(java.util.Locale.US, "%.1f", totalHours)
        }
        val nonstopLabel = String.format(java.util.Locale.US, "%.1f", nonstopDays)
        QuadBingeStats(
            totalHoursValue = totalLabel,
            nonstopDaysValue = nonstopLabel,
            threeHoursDaysValue = "$threeHoursPerDayDays",
            episodesCount = targetEpisodes.size,
            seasonsCount = seasonCount
        )
    } ?: return

    val glass = com.nuvio.tv.ui.theme.rememberPopupGlassTokens(accent)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "How long to binge",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(glass.fill)
                .border(1.dp, glass.border, RoundedCornerShape(14.dp))
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NdBingeStatTile(
                value = bingeStats.totalHoursValue,
                unit = "hours",
                subtitle = "total watch time",
                accent = accent,
                modifier = Modifier.weight(1f)
            )
            NdBingeDivider(glass.divider)
            NdBingeStatTile(
                value = bingeStats.nonstopDaysValue,
                unit = "days",
                subtitle = "watching nonstop",
                accent = accent,
                modifier = Modifier.weight(1f)
            )
            NdBingeDivider(glass.divider)
            NdBingeStatTile(
                value = bingeStats.threeHoursDaysValue,
                unit = "days",
                subtitle = "at 3 h a day",
                accent = accent,
                modifier = Modifier.weight(1f)
            )
            NdBingeDivider(glass.divider)
            NdBingeStatTile(
                value = "${bingeStats.episodesCount}",
                unit = "episodes",
                subtitle = "in ${bingeStats.seasonsCount} ${if (bingeStats.seasonsCount == 1) "season" else "seasons"}",
                accent = accent,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private data class QuadBingeStats(
    val totalHoursValue: String,
    val nonstopDaysValue: String,
    val threeHoursDaysValue: String,
    val episodesCount: Int,
    val seasonsCount: Int
)

@Composable
private fun NdBingeStatTile(
    value: String,
    unit: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = value,
                color = accent,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = unit,
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 3.dp),
                maxLines = 1
            )
        }
        Text(
            text = subtitle,
            color = Color.White.copy(alpha = 0.62f),
            fontSize = 12.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun NdBingeDivider(color: Color) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(34.dp)
            .background(color)
    )
}
