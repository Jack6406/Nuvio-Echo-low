package com.nuvio.tv.core.player

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

enum class UiAccentColor(val id: String, val label: String, val colorArgb: Long) {
    PURE_WHITE("pure_white", "Pure White (Apple TV)", 0xFFFFFFFFL),
    NETFLIX_RED("netflix_red", "Netflix Red", 0xFFE50914L),
    MX_BLUE("mx_blue", "MX Player Blue", 0xFF1E88E5L),
    EMBY_GREEN("emby_green", "Emby Green", 0xFF52B54BL),
    PRIME_CYAN("prime_cyan", "Prime Cyan", 0xFF00A8E1L),
    PLEX_GOLD("plex_gold", "Plex Gold", 0xFFE5A00DL),
    CRUNCHYROLL_ORANGE("crunchyroll_orange", "Crunchyroll Orange", 0xFFF47521L),
    APPLE_SILVER("apple_silver", "Apple Silver", 0xFFD6DCE5L);

    fun next(): UiAccentColor {
        val list = entries
        return list[(list.indexOf(this) + 1) % list.size]
    }

    companion object {
        fun fromId(raw: String?): UiAccentColor =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: PURE_WHITE
    }
}

enum class AnimationStyle(val id: String, val label: String, val description: String) {
    APPLE_TV_FLUID(
        id = "apple_tv_fluid",
        label = "Apple TV Fluid",
        description = "Critically damped springs, backdrop parallax, and subtle glass sheen"
    ),
    SNAPPY(
        id = "snappy",
        label = "Snappy",
        description = "Faster, tighter motion with reduced travel distance"
    ),
    OFF(
        id = "off",
        label = "Off",
        description = "Instant transitions with motion effects disabled"
    );

    fun next(): AnimationStyle = when (this) {
        APPLE_TV_FLUID -> SNAPPY
        SNAPPY -> OFF
        OFF -> APPLE_TV_FLUID
    }

    companion object {
        fun fromId(raw: String?): AnimationStyle =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: APPLE_TV_FLUID
    }
}

enum class StreamSelectionProfile(val id: String, val label: String, val description: String) {
    BEST_4K_HDR10(
        id = "best_4k_hdr10",
        label = "4K HDR10 Best",
        description = "4K Blu-ray Encode & WEB-DL HDR10 first, then 4K Remux & 1080p"
    ),
    DATA_SAVER_4K(
        id = "data_saver_4k",
        label = "Data Saver 4K (<= 25 GB)",
        description = "4K HDR10 encodes capped at 25 GB to protect monthly FUP"
    ),
    BEST_1080P(
        id = "best_1080p",
        label = "1080p Best",
        description = "Best 1080p Blu-ray / WEB-DL streams for fastest start & low data"
    );

    fun next(): StreamSelectionProfile = when (this) {
        BEST_4K_HDR10 -> DATA_SAVER_4K
        DATA_SAVER_4K -> BEST_1080P
        BEST_1080P -> BEST_4K_HDR10
    }

    companion object {
        fun fromId(raw: String?): StreamSelectionProfile =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: BEST_4K_HDR10
    }
}

/**
 * Lightweight persistent store for Jio STB + XGIMI Elfin Flip projector preferences
 * (Stream Brain profile, FUP Guard size cap, Projector Color-Calm UI, Minimal Stats Pill,
 * Dark-Scene Gamma Lift, Dead-Link Session Blacklist, Animation Style).
 */
object JioStbPreferences {
    private const val PREFS_NAME = "nuvio_jio_stb_prefs"
    private const val KEY_STREAM_PROFILE = "stream_selection_profile"
    private const val KEY_MAX_SIZE_GB = "max_autoplay_file_size_gb"
    private const val KEY_PROJECTOR_COLOR_CALM = "projector_ui_color_calm"
    private const val KEY_MINIMAL_STATS_PILL = "minimal_stats_pill_enabled"
    private const val KEY_DARK_SCENE_LIFT = "dark_scene_gamma_lift"
    private const val KEY_DEAD_LINK_AUTO_SKIP = "dead_link_auto_skip"
    private const val KEY_ANIMATION_STYLE = "ui_animation_style"
    private const val KEY_UI_ACCENT_COLOR = "ui_accent_color"

    /** Allowed FUP Guard presets in GB (0 = No Limit). */
    val FUP_CAP_OPTIONS_GB: List<Int> = listOf(0, 35, 25, 15)

    @Volatile
    private var initialized = false

    private val _streamProfile = MutableStateFlow(StreamSelectionProfile.BEST_4K_HDR10)
    val streamProfile: StateFlow<StreamSelectionProfile> = _streamProfile.asStateFlow()

    private val _maxAutoPlayFileSizeGb = MutableStateFlow(0)
    val maxAutoPlayFileSizeGb: StateFlow<Int> = _maxAutoPlayFileSizeGb.asStateFlow()

    private val _projectorColorCalmEnabled = MutableStateFlow(false)
    val projectorColorCalmEnabled: StateFlow<Boolean> = _projectorColorCalmEnabled.asStateFlow()

    private val _minimalStatsPillEnabled = MutableStateFlow(true)
    val minimalStatsPillEnabled: StateFlow<Boolean> = _minimalStatsPillEnabled.asStateFlow()

    private val _darkSceneLiftEnabled = MutableStateFlow(false)
    val darkSceneLiftEnabled: StateFlow<Boolean> = _darkSceneLiftEnabled.asStateFlow()

    private val _deadLinkAutoSkipEnabled = MutableStateFlow(true)
    val deadLinkAutoSkipEnabled: StateFlow<Boolean> = _deadLinkAutoSkipEnabled.asStateFlow()

    private val _animationStyle = MutableStateFlow(AnimationStyle.APPLE_TV_FLUID)
    val animationStyle: StateFlow<AnimationStyle> = _animationStyle.asStateFlow()

    private val _uiAccentColor = MutableStateFlow(UiAccentColor.PURE_WHITE)
    val uiAccentColor: StateFlow<UiAccentColor> = _uiAccentColor.asStateFlow()

    /** Session-scoped blacklist of dead/failed stream URLs or hashes so auto-skip never retries them. */
    private val sessionBlacklistedUrls = ConcurrentHashMap.newKeySet<String>()

    fun ensureLoaded(context: Context) {
        if (initialized) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _streamProfile.value = StreamSelectionProfile.fromId(prefs.getString(KEY_STREAM_PROFILE, null))
        _maxAutoPlayFileSizeGb.value = prefs.getInt(KEY_MAX_SIZE_GB, 0).coerceAtLeast(0)
        _projectorColorCalmEnabled.value = prefs.getBoolean(KEY_PROJECTOR_COLOR_CALM, false)
        _minimalStatsPillEnabled.value = prefs.getBoolean(KEY_MINIMAL_STATS_PILL, true)
        _darkSceneLiftEnabled.value = prefs.getBoolean(KEY_DARK_SCENE_LIFT, false)
        _deadLinkAutoSkipEnabled.value = prefs.getBoolean(KEY_DEAD_LINK_AUTO_SKIP, true)
        _animationStyle.value = AnimationStyle.fromId(prefs.getString(KEY_ANIMATION_STYLE, null))
        _uiAccentColor.value = UiAccentColor.fromId(prefs.getString(KEY_UI_ACCENT_COLOR, null))
        initialized = true
    }

    fun setAnimationStyle(context: Context, style: AnimationStyle) {
        initialized = true
        _animationStyle.value = style
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ANIMATION_STYLE, style.id)
            .apply()
    }

    fun cycleAnimationStyle(context: Context) {
        setAnimationStyle(context, _animationStyle.value.next())
    }

    fun setUiAccentColor(context: Context, accent: UiAccentColor) {
        initialized = true
        _uiAccentColor.value = accent
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_UI_ACCENT_COLOR, accent.id)
            .apply()
    }

    fun cycleUiAccentColor(context: Context) {
        setUiAccentColor(context, _uiAccentColor.value.next())
    }

    fun setStreamProfile(context: Context, profile: StreamSelectionProfile) {
        initialized = true
        _streamProfile.value = profile
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_STREAM_PROFILE, profile.id)
            .apply()
    }

    fun setMaxAutoPlayFileSizeGb(context: Context, maxGb: Int) {
        initialized = true
        val clamped = maxGb.coerceAtLeast(0)
        _maxAutoPlayFileSizeGb.value = clamped
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_MAX_SIZE_GB, clamped)
            .apply()
    }

    fun cycleMaxAutoPlayFileSizeGb(context: Context) {
        val current = _maxAutoPlayFileSizeGb.value
        val idx = FUP_CAP_OPTIONS_GB.indexOf(current)
        val next = FUP_CAP_OPTIONS_GB[(idx + 1) % FUP_CAP_OPTIONS_GB.size]
        setMaxAutoPlayFileSizeGb(context, next)
    }

    fun formatFupCapLabel(maxGb: Int): String = if (maxGb <= 0) "No Limit" else "$maxGb GB"

    /** Effective file-size cap in GB taking both explicit FUP Guard and Data Saver 4K profile into account. */
    fun effectiveMaxFileSizeGb(): Int {
        val explicit = _maxAutoPlayFileSizeGb.value
        val profileCap = if (_streamProfile.value == StreamSelectionProfile.DATA_SAVER_4K) 25 else 0
        return when {
            explicit > 0 && profileCap > 0 -> minOf(explicit, profileCap)
            explicit > 0 -> explicit
            else -> profileCap
        }
    }

    fun setProjectorColorCalmEnabled(context: Context, enabled: Boolean) {
        initialized = true
        _projectorColorCalmEnabled.value = enabled
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PROJECTOR_COLOR_CALM, enabled)
            .apply()
    }

    fun setMinimalStatsPillEnabled(context: Context, enabled: Boolean) {
        initialized = true
        _minimalStatsPillEnabled.value = enabled
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_MINIMAL_STATS_PILL, enabled)
            .apply()
    }

    fun setDarkSceneLiftEnabled(context: Context, enabled: Boolean) {
        initialized = true
        _darkSceneLiftEnabled.value = enabled
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK_SCENE_LIFT, enabled)
            .apply()
    }

    fun setDeadLinkAutoSkipEnabled(context: Context, enabled: Boolean) {
        initialized = true
        _deadLinkAutoSkipEnabled.value = enabled
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DEAD_LINK_AUTO_SKIP, enabled)
            .apply()
    }

    fun blacklistStreamForSession(urlOrHash: String?) {
        val key = urlOrHash?.trim()?.takeIf { it.isNotBlank() } ?: return
        sessionBlacklistedUrls.add(key)
    }

    fun isBlacklistedForSession(urlOrHash: String?): Boolean {
        val key = urlOrHash?.trim()?.takeIf { it.isNotBlank() } ?: return false
        return sessionBlacklistedUrls.contains(key)
    }

    fun clearSessionBlacklist() {
        sessionBlacklistedUrls.clear()
    }
}
