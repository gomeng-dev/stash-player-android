package gomeng.dev.stashplayer.core.network

import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request

class StashLoginClient(
    okHttpClient: OkHttpClient = OkHttpClient(),
) {
    // Stash can set its session on the redirect itself. Never replay the password
    // form at a redirect target or accept a cookie from another server.
    private val loginClient = okHttpClient.newBuilder().followRedirects(false).retryOnConnectionFailure(false).build()

    suspend fun loginWithPassword(
        baseUrl: String,
        username: String,
        password: String,
    ): StashPasswordLoginResult = withContext(Dispatchers.IO) {
        val profile = StashServerProfile(baseUrl = baseUrl, authMode = StashServerAuthMode.SessionCookie)
        val request = buildStashPasswordLoginRequest(profile, username, password)
        val login = request.newBuilder().post(SingleSendBody(requireNotNull(request.body))).build()
        loginClient.newCall(login).execute().use { response ->
            val sameOriginRedirect = response.isRedirect && response.header("Location")
                ?.let(request.url::resolve)?.hasSameOriginAs(request.url) == true
            if (!response.isSuccessful && !sameOriginRedirect) {
                throw IOException("Stash login HTTP ${response.code}")
            }
            val cookie = extractStashSessionCookie(response.headers.values("Set-Cookie"))
            if (cookie.isBlank()) throw IOException("Stash login did not return a session cookie")
            StashPasswordLoginResult(sessionCookie = cookie)
        }
    }
}

data class StashPasswordLoginResult(
    val sessionCookie: String,
) {
    override fun toString() = "StashPasswordLoginResult(sessionCookie=[REDACTED])"
}

internal fun buildStashPasswordLoginRequest(
    profile: StashServerProfile,
    username: String,
    password: String,
): Request {
    val body = FormBody.Builder()
        .add("username", username)
        .add("password", password)
        .build()
    return Request.Builder()
        .url(profile.absoluteUrl("/login"))
        .post(body)
        .build()
}

internal fun extractStashSessionCookie(setCookieHeaders: List<String>): String {
    return setCookieHeaders
        .mapNotNull { header -> header.substringBefore(';').trim().takeIf { it.contains('=') } }
        .joinToString("; ")
}
