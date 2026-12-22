package gomeng.dev.stashplayer.core.network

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
        chain.proceed(chain.request().forStashOrigin(trusted, headers))
    }
    .build()

internal fun Request.forStashOrigin(origin: HttpUrl, headers: Map<String, String>): Request {
    val sameOrigin = url.scheme == origin.scheme && url.host == origin.host && url.port == origin.port
    return newBuilder().apply {
        if (sameOrigin) {
            headers.forEach { (name, value) -> header(name, value) }
        } else {
            removeHeader("Cookie")
            removeHeader("ApiKey")
            removeHeader("Authorization")
            headers.keys.forEach { removeHeader(it) }
        }
    }.build()
}
