package com.nuvio.tv.core.diagnostics

import android.app.Application
import com.nuvio.tv.data.local.SentrySettingsDataStore

/**
 * Lightweight no-op stub: Sentry crash telemetry has been stripped for Fire TV Stick 3rd Gen
 * memory & APK size optimization.
 */
object SentryInitializer {
    fun start(application: Application, settings: SentrySettingsDataStore) {
        // Intentionally no-op: Sentry SDK stripped.
    }
}
