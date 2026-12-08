package com.nuvio.tv.core.diagnostics

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Lightweight pass-through interceptor: Sentry network breadcrumbs have been stripped.
 */
class SentryNetworkBreadcrumbInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response = chain.proceed(chain.request())
}
