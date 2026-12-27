package gomeng.dev.stashplayer.core.network

import okio.ByteString.Companion.encodeUtf8
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.URLEncoder

private const val DEFAULT_SCHEME = "http://"

enum class StashServerAuthMode(val persistedValue: String) {
    None("none"),
    ApiKey("api_key"),
    SessionCookie("session_cookie");

    companion object {
        val default: StashServerAuthMode = ApiKey

        fun fromPersistedValue(value: String?): StashServerAuthMode =
            entries.firstOrNull { it.persistedValue == value?.trim()?.lowercase() } ?: default
    }
}

data class StashServerProfile(
    val name: String = "Home",
    val baseUrl: String = "",
    val fallbackBaseUrl: String = "",
    val apiKey: String = "",
    val authMode: StashServerAuthMode = StashServerAuthMode.ApiKey,
    val sessionCookie: String = "",
    val username: String = "",
    val password: String = "",
    val allowInsecureLocalApiKey: Boolean = false,
    // Runtime only. Requests and origin checks use baseUrl, storage belongs to the saved server.
    @Transient private val primaryWhenOnFallback: String? = null,
) {
    fun isConfigured(): Boolean = baseUrl.isNotBlank()

    fun normalizedBaseUrl(): String = normalizeStashServerBaseUrl(baseUrl)

    fun graphQlUrl(): String = normalizedBaseUrl() + "/graphql"

    fun normalizedFallbackBaseUrl(): String = normalizeStashServerBaseUrl(fallbackBaseUrl)

    internal fun primaryProfile(): StashServerProfile {
        val primary = primaryWhenOnFallback ?: return this
        return copy(
            baseUrl = if (normalizedBaseUrl() == normalizedFallbackBaseUrl()) primary else baseUrl,
            primaryWhenOnFallback = null,
        )
    }

    internal fun fallbackProfile(): StashServerProfile =
        copy(baseUrl = normalizedFallbackBaseUrl(), primaryWhenOnFallback = primaryProfile().baseUrl)

    fun absoluteUrl(url: String): String {
        val value = url.trim()
        if (value.startsWith("http://", true) || value.startsWith("https://", true)) return value
        val base = normalizedBaseUrl()
        if (value.startsWith("//")) return base.substringBefore(':') + ":" + value
        return if (value.startsWith("/")) base + value else "$base/$value"
    }

    fun isSameOrigin(url: String): Boolean {
        val target = absoluteUrl(url).toHttpUrlOrNull() ?: return false
        val base = normalizedBaseUrl().toHttpUrlOrNull() ?: return false
        return target.hasSameOriginAs(base)
    }

    fun authHeadersFor(url: String): Map<String, String> {
        if (!isSameOrigin(url)) return emptyMap()
        return when (authMode) {
            StashServerAuthMode.None -> emptyMap()
            StashServerAuthMode.ApiKey -> if (apiKey.isNotBlank()) mapOf("ApiKey" to apiKey) else emptyMap()
            StashServerAuthMode.SessionCookie -> if (sessionCookie.isNotBlank()) mapOf("Cookie" to sessionCookie) else emptyMap()
        }
    }

    fun hasPasswordSessionCredentials(): Boolean =
        authMode == StashServerAuthMode.SessionCookie && username.isNotBlank() && password.isNotBlank()

    fun authenticatedUrl(url: String): String {
        val absolute = absoluteUrl(url)
        if (authMode != StashServerAuthMode.ApiKey || apiKey.isBlank() || !isSameOrigin(absolute)) return absolute
        if (absolute.toHttpUrlOrNull()?.queryParameterNames?.any { it.equals("apikey", true) } == true) return absolute
        val encoded = URLEncoder.encode(apiKey, Charsets.UTF_8.name())
        val fragmentStart = absolute.indexOf('#')
        val main = if (fragmentStart >= 0) absolute.substring(0, fragmentStart) else absolute
        val fragment = if (fragmentStart >= 0) absolute.substring(fragmentStart) else ""
        val separator = if (main.contains('?')) "&" else "?"
        return "$main${separator}apikey=$encoded$fragment"
    }

    override fun toString(): String =
        "StashServerProfile(" +
            "name=$name, " +
            "baseUrl=${redactStashCredentialText(baseUrl)}, " +
            "apiKey=${apiKey.redactedCredentialLabel()}, " +
            "authMode=$authMode, " +
            "sessionCookie=${sessionCookie.redactedCredentialLabel()}, " +
            "username=${username.redactedCredentialLabel()}, " +
            "password=${password.redactedCredentialLabel()}, " +
            "allowInsecureLocalApiKey=$allowInsecureLocalApiKey" +
            ")"

    private fun String.redactedCredentialLabel(): String = if (isBlank()) "" else "[REDACTED]"
}

// Use the saved primary profile, not a temporarily reachable fallback endpoint.
internal fun StashServerProfile.localStorageScope(): String {
    val identity = when (authMode) {
        StashServerAuthMode.None -> ""
        StashServerAuthMode.ApiKey -> apiKey
        StashServerAuthMode.SessionCookie -> username.ifBlank { sessionCookie }
    }
    return listOf(primaryProfile().normalizedBaseUrl(), authMode.persistedValue, identity)
        .joinToString { "${it.length}:$it" }.encodeUtf8().sha256().hex()
}

fun persistStashServerAuthMode(mode: StashServerAuthMode): String = mode.persistedValue

suspend fun resolveReachableStashServerProfile(
    profile: StashServerProfile,
    canConnect: suspend (StashServerProfile) -> Boolean,
): StashServerProfile {
    val primary = profile.primaryProfile()
    if (primary.normalizedFallbackBaseUrl().isBlank() || canConnect(primary)) return primary
    return primary.fallbackProfile()
}

private fun normalizeStashServerBaseUrl(value: String): String {
    val trimmed = value.trim().trimEnd('/')
    if (trimmed.isBlank()) return ""
    // Keep explicit non-HTTP schemes intact so validation can reject them.
    if (!trimmed.contains("://")) return DEFAULT_SCHEME + trimmed
    return trimmed.substringBefore("://").lowercase() + "://" + trimmed.substringAfter("://")
}

fun stashServerAuthModeFromPersistedValue(value: String?): StashServerAuthMode =
    StashServerAuthMode.fromPersistedValue(value)

fun shouldRefreshPasswordSessionOnStartup(profile: StashServerProfile?): Boolean =
    profile?.hasPasswordSessionCredentials() == true

fun passwordSessionStartupRefreshKey(profile: StashServerProfile): String =
    listOf(profile.normalizedBaseUrl(), profile.username.trim(), profile.password).joinToString(separator = "\u001F")
