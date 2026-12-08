package com.nuvio.tv.ui.screens.player

import android.content.Context
import android.util.AttributeSet
import android.view.SurfaceView
import com.nuvio.tv.data.local.MpvHardwareDecodeMode
import com.nuvio.tv.data.local.SubtitleStyleSettings

/**
 * Lightweight ExoPlayer-only stub for NuvioMpvSurfaceView.
 * The native mpv-android-lib engine (~25-30 MB of libmpv + ffmpeg .so binaries) has been
 * stripped for Fire TV Stick 3rd Gen storage & RAM efficiency. All playback routes through ExoPlayer.
 */
class NuvioMpvSurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : SurfaceView(context, attrs) {

    val mpv: MpvStubHandle = MpvStubHandle()

    fun ensureInitialized() = Unit

    fun setMedia(url: String, headers: Map<String, String>, startPositionMs: Long = 0L) = Unit

    fun setMediaUsingLoadfile(url: String, headers: Map<String, String>) = Unit

    fun setPaused(paused: Boolean) = Unit

    fun isPlayingNow(): Boolean = false

    fun isPausedForCacheNow(): Boolean = false

    fun demuxerCacheDurationSec(): Double = 0.0

    fun isCoreIdleNow(): Boolean = true

    fun markMediaRequested(url: String) = Unit

    fun isPositionFromRequestedMedia(): Boolean = false

    fun isEofReached(): Boolean = false

    fun seekToMs(positionMs: Long) = Unit

    fun currentPositionMs(): Long = 0L

    fun durationMs(): Long = 0L

    fun isLiveStreamNow(): Boolean = false

    fun hasVideoTrackSelectedNow(): Boolean = false

    fun setPlaybackSpeed(speed: Float) = Unit

    fun applyAudioAmplificationDb(db: Int) = Unit

    fun applyAudioLanguagePreferences(languages: List<String>) = Unit

    fun applyHardwareDecodeMode(mode: MpvHardwareDecodeMode) = Unit

    fun applyHi10pGnextSoftwareFallback(active: Boolean) = Unit

    fun setSubtitleDelayMs(delayMs: Int) = Unit

    fun setAudioDelayMs(delayMs: Int) = Unit

    fun applyBluetoothAudioRoute(isBluetooth: Boolean, reloadOutput: Boolean = false) = Unit

    fun applyAspectMode(mode: AspectMode) = Unit

    fun applySubtitleStyle(style: SubtitleStyleSettings) = Unit

    fun selectAudioTrackById(trackId: Int): Boolean = false

    fun selectSubtitleTrackById(trackId: Int): Boolean = false

    fun disableSubtitles(): Boolean = false

    fun addAndSelectExternalSubtitle(
        url: String,
        title: String? = null,
        language: String? = null
    ): Boolean = false

    fun applySubtitleLanguagePreferences(preferred: String, secondary: String?) = Unit

    fun readTrackSnapshot(): MpvTrackSnapshot = MpvTrackSnapshot(emptyList(), emptyList())

    fun releasePlayer() = Unit
}

data class MpvTrackSnapshot(
    val audioTracks: List<MpvTrack>,
    val subtitleTracks: List<MpvTrack>
)

data class MpvTrack(
    val id: Int,
    val type: String,
    val name: String,
    val language: String?,
    val codec: String?,
    val channelCount: Int?,
    val isSelected: Boolean,
    val isForced: Boolean,
    val isExternal: Boolean
)

internal fun mpvPathBaselineForRequest(
    url: String,
    requestedUrl: String?,
    pathAtRequest: String?,
    currentPath: String?
): String? {
    if (url != requestedUrl) return currentPath?.takeIf { it.isNotEmpty() }
    return if (isMpvPositionFromMediaRequest(url, pathAtRequest, currentPath)) null else pathAtRequest
}

internal fun isMpvPositionFromMediaRequest(
    requestedUrl: String?,
    pathAtRequest: String?,
    currentPath: String?
): Boolean {
    if (requestedUrl == null) return true
    if (currentPath.isNullOrEmpty()) return false
    return currentPath == requestedUrl || currentPath != pathAtRequest
}


class MpvStubHandle {
    fun getPropertyBoolean(property: String): Boolean? = null
    fun getPropertyInt(property: String): Int? = null
    fun getPropertyDouble(property: String): Double? = null
    fun getPropertyString(property: String): String? = null
}
