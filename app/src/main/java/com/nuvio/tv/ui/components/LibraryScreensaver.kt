package com.nuvio.tv.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.allowRgb565
import coil3.request.crossfade
import com.nuvio.tv.R
import com.nuvio.tv.core.network.NetworkResult
import com.nuvio.tv.data.local.CustomBackdropStore
import com.nuvio.tv.data.repository.MDBListRepository
import com.nuvio.tv.domain.model.LibraryEntry
import com.nuvio.tv.domain.repository.LibraryRepository
import com.nuvio.tv.domain.repository.MetaRepository
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

enum class ScreensaverTimeoutOption(val minutes: Int, val label: String) {
    OFF(0, "Off"),
    THREE_MIN(3, "3 min"),
    FIVE_MIN(5, "5 min"),
    TEN_MIN(10, "10 min");

    fun next(): ScreensaverTimeoutOption = when (this) {
        OFF -> THREE_MIN
        THREE_MIN -> FIVE_MIN
        FIVE_MIN -> TEN_MIN
        TEN_MIN -> OFF
    }

    companion object {
        fun fromMinutes(minutes: Int): ScreensaverTimeoutOption =
            entries.firstOrNull { it.minutes == minutes } ?: FIVE_MIN
    }
}

object ScreensaverPrefsStore {
    private const val PREFS_NAME = "nuvio_screensaver_prefs"
    private const val KEY_TIMEOUT_MIN = "screensaver_timeout_minutes"

    @Volatile
    private var initialized = false
    private val _timeout = MutableStateFlow(ScreensaverTimeoutOption.FIVE_MIN)
    val timeout: StateFlow<ScreensaverTimeoutOption> = _timeout.asStateFlow()

    fun ensureLoaded(context: Context): ScreensaverTimeoutOption {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    _timeout.value = ScreensaverTimeoutOption.fromMinutes(prefs.getInt(KEY_TIMEOUT_MIN, 5))
                    initialized = true
                }
            }
        }
        return _timeout.value
    }

    fun setTimeout(context: Context, option: ScreensaverTimeoutOption) {
        initialized = true
        _timeout.value = option
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_TIMEOUT_MIN, option.minutes)
            .apply()
    }
}

object AppIdleTracker {
    private val _lastInteractionMs = MutableStateFlow(System.currentTimeMillis())
    val lastInteractionMs: StateFlow<Long> = _lastInteractionMs.asStateFlow()

    private val _isScreensaverActive = MutableStateFlow(false)
    val isScreensaverActive: StateFlow<Boolean> = _isScreensaverActive.asStateFlow()

    /** Records user activity and returns true if the screensaver was dismissed by this interaction. */
    fun touch(): Boolean {
        _lastInteractionMs.value = System.currentTimeMillis()
        val wasActive = _isScreensaverActive.value
        if (wasActive) {
            _isScreensaverActive.value = false
        }
        return wasActive
    }

    fun setActive(active: Boolean) {
        _isScreensaverActive.value = active
    }
}

@HiltViewModel
class LibraryScreensaverViewModel @Inject constructor(
    libraryRepository: LibraryRepository,
    private val mdbListRepository: MDBListRepository,
    private val metaRepository: MetaRepository
) : ViewModel() {
    private val _letterboxdRatings = MutableStateFlow<Map<String, Double>>(emptyMap())
    val letterboxdRatings: StateFlow<Map<String, Double>> = _letterboxdRatings.asStateFlow()
    private val inFlightLb = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    private val _descriptions = MutableStateFlow<Map<String, String>>(emptyMap())
    val descriptions: StateFlow<Map<String, String>> = _descriptions.asStateFlow()
    private val inFlightDesc = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    val movies: StateFlow<List<LibraryEntry>> = libraryRepository.libraryItems
        .map { entries ->
            entries.filter { entry ->
                entry.type.equals("movie", ignoreCase = true) &&
                    resolveLandscapeBackdropUrl(entry) != null
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun ensureLetterboxdRating(entry: LibraryEntry) {
        if (_letterboxdRatings.value.containsKey(entry.id) || !inFlightLb.add(entry.id)) return
        viewModelScope.launch {
            try {
                val rating = runCatching {
                    mdbListRepository.getLetterboxdRatingForItem(entry.id, entry.type)
                }.getOrNull()
                if (rating != null && rating > 0.0) {
                    _letterboxdRatings.value = _letterboxdRatings.value + (entry.id to rating)
                }
            } finally {
                inFlightLb.remove(entry.id)
            }
        }
    }

    /**
     * Fires concurrent rating lookups for a batch of screensaver movies so MdbListRatingsLoader
     * coalesces them into a single MDBList POST batch request instead of 1 call per slide.
     */
    fun prefetchLetterboxdRatings(entries: List<LibraryEntry>) {
        entries.take(20).forEach { entry ->
            ensureLetterboxdRating(entry)
        }
    }

    fun ensureDescription(entry: LibraryEntry) {
        if (!entry.description.isNullOrBlank()) return
        if (_descriptions.value.containsKey(entry.id)) return
        val cached = metaRepository.getCachedMeta(entry.type, entry.id)?.description?.trim()?.takeIf { it.isNotBlank() }
        if (cached != null) {
            _descriptions.value = _descriptions.value + (entry.id to cached)
            return
        }
        if (!inFlightDesc.add(entry.id)) return
        viewModelScope.launch {
            try {
                val result = runCatching {
                    metaRepository.getMetaFromAllAddons(
                        type = entry.type,
                        id = entry.id,
                        sourceAddonBaseUrl = entry.addonBaseUrl
                    ).firstOrNull { it is NetworkResult.Success }
                }.getOrNull()
                val desc = (result as? NetworkResult.Success)?.data?.description?.trim()?.takeIf { it.isNotBlank() }
                if (desc != null) {
                    _descriptions.value = _descriptions.value + (entry.id to desc)
                }
            } finally {
                inFlightDesc.remove(entry.id)
            }
        }
    }
}

private fun resolveLandscapeBackdropUrl(entry: LibraryEntry): String? {
    val override = CustomBackdropStore.getOverride(entry.id)?.takeIf { it.isNotBlank() }
    if (override != null) return override
    val bg = entry.background?.trim()?.takeIf {
        it.isNotBlank() && !it.contains("/poster/", ignoreCase = true)
    }
    if (bg != null) return bg
    val imdb = entry.imdbId?.takeIf { it.isNotBlank() }
        ?: Regex("(tt\\d{5,12})").find(entry.id)?.groupValues?.get(1)
    return imdb?.let { "https://images.metahub.space/background/large/$it/img" }
}

@Composable
fun LibraryScreensaverOverlay(
    isOnPlayerRoute: Boolean,
    viewModel: LibraryScreensaverViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    remember(context) { ScreensaverPrefsStore.ensureLoaded(context) }
    val timeoutOption by ScreensaverPrefsStore.timeout.collectAsState()
    val lastInteractionMs by AppIdleTracker.lastInteractionMs.collectAsState()
    val isActive by AppIdleTracker.isScreensaverActive.collectAsState()
    val libraryMovies by viewModel.movies.collectAsState()
    val letterboxdRatings by viewModel.letterboxdRatings.collectAsState()
    val descriptions by viewModel.descriptions.collectAsState()

    // Dismiss immediately if entering the player or if disabled
    LaunchedEffect(isOnPlayerRoute, timeoutOption, libraryMovies.isEmpty()) {
        if (isOnPlayerRoute || timeoutOption == ScreensaverTimeoutOption.OFF || libraryMovies.isEmpty()) {
            AppIdleTracker.setActive(false)
        }
    }

    // Idle countdown timer on all non-player screens
    LaunchedEffect(lastInteractionMs, timeoutOption, isOnPlayerRoute, libraryMovies.isEmpty()) {
        if (isOnPlayerRoute || timeoutOption == ScreensaverTimeoutOption.OFF || libraryMovies.isEmpty()) {
            return@LaunchedEffect
        }
        val waitMs = timeoutOption.minutes * 60_000L
        delay(waitMs)
        if (!isOnPlayerRoute && timeoutOption != ScreensaverTimeoutOption.OFF && libraryMovies.isNotEmpty()) {
            AppIdleTracker.setActive(true)
        }
    }

    val shuffled = remember(isActive) {
        if (isActive && libraryMovies.isNotEmpty()) libraryMovies.shuffled() else emptyList()
    }
    var currentIndex by remember(isActive) { mutableIntStateOf(0) }

    LaunchedEffect(isActive, shuffled) {
        if (isActive && shuffled.isNotEmpty()) {
            viewModel.prefetchLetterboxdRatings(shuffled)
        }
    }

    LaunchedEffect(isActive, shuffled.size) {
        if (!isActive || shuffled.size <= 1) return@LaunchedEffect
        while (true) {
            delay(18_000L)
            currentIndex = (currentIndex + 1) % shuffled.size
        }
    }

    AnimatedVisibility(
        visible = isActive && shuffled.isNotEmpty() && !isOnPlayerRoute,
        enter = fadeIn(animationSpec = tween(700)),
        exit = fadeOut(animationSpec = tween(300))
    ) {
        val currentMovie = shuffled.getOrNull(currentIndex % shuffled.size.coerceAtLeast(1))
        if (currentMovie != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                Crossfade(
                    targetState = currentMovie,
                    animationSpec = tween(900),
                    label = "screensaverBackdrop"
                ) { movie ->
                    var logoFailed by remember(movie.id) { mutableStateOf(false) }
                    val backdropUrl = remember(movie.id) { resolveLandscapeBackdropUrl(movie) }
                    LaunchedEffect(movie.id) {
                        viewModel.ensureLetterboxdRating(movie)
                        viewModel.ensureDescription(movie)
                        val nextMovie = shuffled.getOrNull((currentIndex + 1) % shuffled.size.coerceAtLeast(1))
                        if (nextMovie != null && nextMovie.id != movie.id) {
                            viewModel.ensureLetterboxdRating(nextMovie)
                            viewModel.ensureDescription(nextMovie)
                        }
                    }
                    val backdropReq = remember(context, backdropUrl) {
                        backdropUrl?.let { url ->
                            ImageRequest.Builder(context)
                                .data(url)
                                .size(1280, 720)
                                .allowRgb565(true)
                                .allowHardware(false)
                                .crossfade(false)
                                .build()
                        }
                    }
                    val imdbId = movie.imdbId?.takeIf { it.isNotBlank() }
                        ?: Regex("(tt\\d{5,12})").find(movie.id)?.groupValues?.get(1)
                    val resolvedLogo = movie.logo?.takeIf { it.isNotBlank() }
                        ?: imdbId?.let { "https://images.metahub.space/logo/medium/$it/img" }

                    Box(modifier = Modifier.fillMaxSize()) {
                        if (backdropReq != null) {
                            AsyncImage(
                                model = backdropReq,
                                contentDescription = movie.name,
                                contentScale = ContentScale.Crop,
                                onError = {
                                    if (shuffled.size > 1) {
                                        currentIndex = (currentIndex + 1) % shuffled.size
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Soft cinema bottom-left gradient for crisp logo & synopsis readability
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Transparent,
                                        0.48f to Color.Black.copy(alpha = 0.20f),
                                        0.78f to Color.Black.copy(alpha = 0.72f),
                                        1.0f to Color.Black.copy(alpha = 0.92f)
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth(0.62f)
                                .padding(start = 52.dp, bottom = 44.dp, end = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!resolvedLogo.isNullOrBlank() && !logoFailed) {
                                val logoReq = remember(context, resolvedLogo) {
                                    ImageRequest.Builder(context)
                                        .data(resolvedLogo)
                                        .size(520, 180)
                                        .allowHardware(false)
                                        .crossfade(false)
                                        .build()
                                }
                                AsyncImage(
                                    model = logoReq,
                                    contentDescription = movie.name,
                                    contentScale = ContentScale.Fit,
                                    alignment = Alignment.BottomStart,
                                    onError = { logoFailed = true },
                                    modifier = Modifier
                                        .widthIn(max = 360.dp)
                                        .heightIn(max = 92.dp)
                                )
                            } else {
                                Text(
                                    text = movie.name,
                                    color = Color.White,
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        shadow = Shadow(Color.Black.copy(alpha = 0.85f), blurRadius = 12f)
                                    )
                                )
                            }

                            val yearLine = movie.releaseInfo?.take(4)?.takeIf { it.isNotBlank() }
                            val lbScore = letterboxdRatings[movie.id]?.takeIf { it > 0.0 }
                            if (yearLine != null || lbScore != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (yearLine != null) {
                                        Text(
                                            text = yearLine,
                                            color = Color(0xFFCFDCE8).copy(alpha = 0.88f),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    if (yearLine != null && lbScore != null) {
                                        Text(
                                            text = "•",
                                            color = Color(0xFFCFDCE8).copy(alpha = 0.50f),
                                            fontSize = 13.sp
                                        )
                                    }
                                    if (lbScore != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            AsyncImage(
                                                model = remember(context) {
                                                    ImageRequest.Builder(context)
                                                        .data(R.raw.mdblist_letterboxd)
                                                        .build()
                                                },
                                                contentDescription = "Letterboxd",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = String.format(java.util.Locale.US, "%.1f", lbScore),
                                                color = Color.White.copy(alpha = 0.92f),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }

                            val resolvedDescription = movie.description?.takeIf { it.isNotBlank() }
                                ?: descriptions[movie.id]
                            resolvedDescription?.let { plot ->
                                Text(
                                    text = plot,
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        shadow = Shadow(Color.Black.copy(alpha = 0.85f), blurRadius = 8f)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
