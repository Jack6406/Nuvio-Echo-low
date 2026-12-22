package com.nuvio.tv.core.player

import android.content.Context
import com.nuvio.tv.core.runtime.DeviceMemoryTier
import com.nuvio.tv.data.local.BetaPerformanceSettings
import com.nuvio.tv.data.local.BetaPerformanceSettingsDataStore
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface BetaPerformanceSettingsEntryPoint {
    fun betaPerformanceSettings(): BetaPerformanceSettingsDataStore
}

/**
 * Beta speed-up switches for code that is built deep inside PlayerRuntimeController, where the
 * settings store isn't injected. Falls back to the defaults if Hilt isn't reachable.
 */
object BetaFeatures {
    fun settings(context: Context): BetaPerformanceSettings = runCatching {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            BetaPerformanceSettingsEntryPoint::class.java
        ).betaPerformanceSettings().current.value
    }.getOrDefault(BetaPerformanceSettings())
}

/**
 * "Fast playback start" (Sub-2-Second Pipeline):
 * Begins playing once 500 ms of media is buffered on 2 GB+ devices (or 1,000 ms on 1 GB sticks)
 * instead of the player's usual 2.5–5s, while preserving full 75 MB target buffer & 20s back-buffer.
 */
object FastPlaybackStart {
    const val START_BUFFER_MS = 500
    const val START_BUFFER_LOW_RAM_MS = 1_000

    fun isEnabled(context: Context): Boolean = BetaFeatures.settings(context).fastPlaybackStart

    fun effectiveStartBufferMs(): Int =
        if (DeviceMemoryTier.isFireStick1GbMode) START_BUFFER_LOW_RAM_MS else START_BUFFER_MS

    fun startBufferMs(context: Context?, configuredMs: Int): Int =
        if (context != null && isEnabled(context)) {
            configuredMs.coerceAtMost(effectiveStartBufferMs())
        } else {
            configuredMs
        }
}
