package gomeng.dev.stashplayer.core.network

import java.io.IOException
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

// Network interceptors run for each redirect hop. A media playlist can also start
// new calls to other hosts, so playback supplies a fixed trusted origin.
internal fun OkHttpClient.withStashOriginGuard(
    origin: HttpUrl? = null,
    headers: Map<String, String> = emptyMap(),
): OkHttpClient = newBuilder()
    .followSslRedirects(false)
    .addNetworkInterceptor { chain ->
        val trusted = origin ?: chain.call().request().url
        val request = chain.request()
        if (request.body != null && !request.url.hasSameOriginAs(trusted)) {
            throw IOException("Stash refused a cross-origin request body redirect")
        }
        chain.proceed(request.forStashOrigin(trusted, headers))
    }
    .build()

internal fun HttpUrl.hasSameOriginAs(other: HttpUrl): Boolean =
    scheme == other.scheme && host == other.host && port == other.port

internal fun Request.forStashOrigin(origin: HttpUrl, headers: Map<String, String>): Request {
    return newBuilder().apply {
        if (this@forStashOrigin.url.hasSameOriginAs(origin)) {
            headers.forEach { (name, value) -> header(name, value) }
        } else {
            // A redirect may copy the entire source query. Strip only the Stash
            // key echoed into the destination, leaving independent CDN keys alone.
            val trustedKeys = origin.stashQueryKeys() + headers.filterKeys { it.equals("ApiKey", true) }.values
            val target = this@forStashOrigin.url
            val reflected = target.queryParameterNames.filter { name ->
                name.equals("apikey", true) && target.queryParameterValues(name).any { it in trustedKeys }
            }
            if (reflected.isNotEmpty()) {
                url(target.newBuilder().apply { reflected.forEach(::removeAllQueryParameters) }.build())
            }
            removeHeader("Cookie")
            removeHeader("ApiKey")
            removeHeader("Authorization")
            headers.keys.forEach { removeHeader(it) }
        }
    }.build()
}


private fun HttpUrl.stashQueryKeys() = queryParameterNames
    .filter { it.equals("apikey", true) }
    .flatMap { queryParameterValues(it).filterNotNull() }
