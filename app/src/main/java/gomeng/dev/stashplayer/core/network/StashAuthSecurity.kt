package gomeng.dev.stashplayer.core.network

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

enum class StashCredentialTransportDecision {
    Secure,
    InsecureLocalAllowed,
    Blocked,
}

fun resolveStashCredentialTransportDecision(
    baseUrl: String,
    authMode: StashServerAuthMode,
    allowInsecureLocalApiKey: Boolean,
): StashCredentialTransportDecision {
    val uri = parseStashAuthUri(baseUrl) ?: return StashCredentialTransportDecision.Blocked
    if (authMode == StashServerAuthMode.None) {
        return if (
            uri.scheme.equals("https", ignoreCase = true) ||
            uri.scheme.equals("http", ignoreCase = true)
        ) {
            StashCredentialTransportDecision.Secure
        } else {
            StashCredentialTransportDecision.Blocked
        }
    }
    if (uri.scheme.equals("https", ignoreCase = true)) return StashCredentialTransportDecision.Secure
    if (uri.scheme.equals("http", ignoreCase = true)) return StashCredentialTransportDecision.InsecureLocalAllowed
    return StashCredentialTransportDecision.Blocked
}

fun canAttemptStashCredentialTransport(
    baseUrl: String,
    authMode: StashServerAuthMode,
    allowInsecureLocalApiKey: Boolean,
): Boolean = when (
    resolveStashCredentialTransportDecision(
        baseUrl = baseUrl,
        authMode = authMode,
        allowInsecureLocalApiKey = allowInsecureLocalApiKey,
    )
) {
    StashCredentialTransportDecision.Secure,
    StashCredentialTransportDecision.InsecureLocalAllowed -> true
    StashCredentialTransportDecision.Blocked -> false
}

private fun parseStashAuthUri(baseUrl: String): HttpUrl? {
    val normalized = StashServerProfile(baseUrl = baseUrl).normalizedBaseUrl()
    if (normalized.contains('\\') || normalized.contains(":///")) return null
    return normalized.toHttpUrlOrNull()?.takeIf {
        it.username.isEmpty() && it.password.isEmpty() && it.query == null && it.fragment == null
    }
}

private val credentialFields = Regex(
    """(?i)(\b(?:api[_-]?key|(?:access_|refresh_)?token|password|passwd|secret|session)\s*[=:]\s*)[^\s&;,#]+""",
)
private val sensitiveHeaders = Regex(
    """(?i)(\b(?:authorization|(?:set-)?cookie)[ \t]*:[ \t]*)[^\r\n]+""",
)
private val urlUserInfo = Regex("""(?i)(https?://)[^\s/@]+@""")
private val inlineAuthorization = Regex("""(?i)(\bauthorization[ \t]+)(?:(?:basic|bearer)[ \t]+)?[^\s,;]+""")

fun redactStashCredentialText(message: String?): String = message.orEmpty()
    .replace(sensitiveHeaders) { it.groupValues[1] + "[REDACTED]" }
    .replace(inlineAuthorization) { it.groupValues[1] + "[REDACTED]" }
    .replace(credentialFields) { it.groupValues[1] + "[REDACTED]" }
    .replace(urlUserInfo) { it.groupValues[1] + "[REDACTED]@" }
