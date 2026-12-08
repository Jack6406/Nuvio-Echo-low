package com.nuvio.tv.ui.screens.player

/**
 * Lightweight ExoPlayer-only stub: native MPV event relay has been stripped along with mpv-android-lib.
 */
internal class MpvEventRelay(
    @Suppress("unused") private val controller: PlayerRuntimeController,
    @Suppress("unused") private val epoch: Long
)

internal fun PlayerRuntimeController.registerMpvEventRelay(view: NuvioMpvSurfaceView) {
    mpvEventRelay = null
}

internal fun PlayerRuntimeController.unregisterMpvEventRelay() {
    mpvEventRelay = null
}

internal fun PlayerRuntimeController.maybeRunMpvStartupWatchdog(view: NuvioMpvSurfaceView) = Unit

internal fun PlayerRuntimeController.resetMpvStartupWatchdog() = Unit

internal fun PlayerRuntimeController.scheduleMpvStableProgressReset() = Unit
