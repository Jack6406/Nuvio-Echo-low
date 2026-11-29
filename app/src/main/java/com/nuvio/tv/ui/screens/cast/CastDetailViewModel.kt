package com.nuvio.tv.ui.screens.cast

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.R
import com.nuvio.tv.core.poster.withCustomPosterUrls
import com.nuvio.tv.core.tmdb.TmdbMetadataService
import com.nuvio.tv.data.local.TmdbSettingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CastDetailViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tmdbMetadataService: TmdbMetadataService,
    private val tmdbSettingsDataStore: TmdbSettingsDataStore,
    private val watchProgressRepository: com.nuvio.tv.domain.repository.WatchProgressRepository,
    private val watchedSeriesStateHolder: com.nuvio.tv.data.local.WatchedSeriesStateHolder,
    private val layoutPreferenceDataStore: com.nuvio.tv.data.local.LayoutPreferenceDataStore,
    val posterOptions: com.nuvio.tv.ui.components.posteroptions.PosterOptionsController,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val personId: Int = savedStateHandle.get<String>("personId")?.toIntOrNull() ?: 0
    val personName: String = (savedStateHandle.get<String>("personName") ?: "").let { raw ->
        runCatching { java.net.URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
    }
    private val preferCrew: Boolean = savedStateHandle.get<Boolean>("preferCrew") ?: false

    private val _uiState = MutableStateFlow<CastDetailUiState>(CastDetailUiState.Loading)
    val uiState: StateFlow<CastDetailUiState> = _uiState.asStateFlow()

    private val _watchedMovieIds = MutableStateFlow<Set<String>>(emptySet())
    val watchedMovieIds: StateFlow<Set<String>> = _watchedMovieIds.asStateFlow()
    val watchedSeriesIds: StateFlow<Set<String>> = watchedSeriesStateHolder.fullyWatchedSeriesIds
    private val _watchedDates = MutableStateFlow<Map<String, Long>>(emptyMap())
    val watchedDates: StateFlow<Map<String, Long>> = _watchedDates.asStateFlow()
    private val _watchedTitleKeys = MutableStateFlow<Set<String>>(emptySet())
    val watchedTitleKeys: StateFlow<Set<String>> = _watchedTitleKeys.asStateFlow()

    private val _posterCardCornerRadiusDp = MutableStateFlow(12)
    val posterCardCornerRadiusDp: StateFlow<Int> = _posterCardCornerRadiusDp.asStateFlow()

    init {
        posterOptions.bind(viewModelScope)
        loadPersonDetail()
        observeWatchedStatus()
        viewModelScope.launch {
            layoutPreferenceDataStore.posterCardCornerRadiusDp
                .collect { _posterCardCornerRadiusDp.value = it }
        }
    }

    private fun observeWatchedStatus() {
        viewModelScope.launch {
            watchProgressRepository.observeWatchedMovieIds()
                .collect { ids -> _watchedMovieIds.value = ids }
        }
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(
                watchProgressRepository.allProgress,
                watchProgressRepository.watchedItems
            ) { progressList, watchedList ->
                val map = HashMap<String, Long>()
                val titleKeys = HashSet<String>()
                progressList.forEach { p ->
                    val titleKey = "${p.name.trim().lowercase()}|${p.contentType.trim().lowercase()}"
                    if (p.lastWatched > 0L) {
                        map[p.contentId] = maxOf(map[p.contentId] ?: 0L, p.lastWatched)
                        if (p.name.isNotBlank()) {
                            map[titleKey] = maxOf(map[titleKey] ?: 0L, p.lastWatched)
                        }
                    }
                    if (p.isCompleted()) {
                        titleKeys.add(p.contentId.trim().lowercase())
                        if (p.name.isNotBlank()) titleKeys.add(titleKey)
                    }
                }
                watchedList.forEach { w ->
                    val titleKey = "${w.title.trim().lowercase()}|${w.contentType.trim().lowercase()}"
                    titleKeys.add(w.contentId.trim().lowercase())
                    if (w.title.isNotBlank()) titleKeys.add(titleKey)
                    if (w.watchedAt > 0L) {
                        map[w.contentId] = maxOf(map[w.contentId] ?: 0L, w.watchedAt)
                        if (w.title.isNotBlank()) {
                            map[titleKey] = maxOf(map[titleKey] ?: 0L, w.watchedAt)
                        }
                    }
                }
                map to titleKeys
            }.collect { (datesMap, titleKeys) ->
                _watchedDates.value = datesMap
                _watchedTitleKeys.value = titleKeys
            }
        }
    }

    fun retry() {
        _uiState.value = CastDetailUiState.Loading
        loadPersonDetail()
    }

    private fun loadPersonDetail() {
        viewModelScope.launch {
            try {
                val detail = tmdbMetadataService.fetchPersonDetail(
                    personId = personId,
                    preferCrewCredits = preferCrew,
                    language = tmdbSettingsDataStore.settings.first().language
                )
                if (detail != null) {
                    // Always use TMDB native vertical portrait posters on actor/director filmography rows
                    _uiState.value = CastDetailUiState.Success(detail)
                } else {
                    _uiState.value = CastDetailUiState.Error(
                        context.getString(R.string.cast_error_load_details_for, personName)
                    )
                }
            } catch (e: Exception) {
                _uiState.value = CastDetailUiState.Error(
                    e.message ?: context.getString(R.string.error_unknown)
                )
            }
        }
    }
}
