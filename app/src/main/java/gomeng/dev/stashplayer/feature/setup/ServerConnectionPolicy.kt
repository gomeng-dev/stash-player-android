package gomeng.dev.stashplayer.feature.setup

import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.network.StashServerAuthMode
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.canAttemptStashCredentialTransport

internal fun StashServerProfile.selectedCredentials(mode: SetupAuthMode): StashServerProfile = copy(
    name = name.trim().ifEmpty { "Home" },
    baseUrl = baseUrl.trim(),
    fallbackBaseUrl = fallbackBaseUrl.trim(),
    apiKey = if (mode == SetupAuthMode.ApiKey) apiKey.trim() else "",
    username = if (mode == SetupAuthMode.Password) username.trim() else "",
    password = if (mode == SetupAuthMode.Password) password else "",
    sessionCookie = "",
    authMode = when (mode) {
        SetupAuthMode.LinkOnly -> StashServerAuthMode.None
        SetupAuthMode.ApiKey -> StashServerAuthMode.ApiKey
        SetupAuthMode.Password -> StashServerAuthMode.SessionCookie
    },
)

internal fun StashServerProfile.connectionError(): Int? = when {
    baseUrl.isBlank() -> R.string.auto_kr_0532
    !canAttemptStashCredentialTransport(baseUrl, authMode, allowInsecureLocalApiKey) ->
        R.string.connection_primary_invalid
    fallbackBaseUrl.isNotBlank() && !canAttemptStashCredentialTransport(fallbackBaseUrl, authMode, allowInsecureLocalApiKey) ->
        R.string.connection_fallback_invalid
    authMode == StashServerAuthMode.ApiKey && apiKey.isBlank() -> R.string.connection_no_key
    authMode == StashServerAuthMode.SessionCookie && (username.isBlank() || password.isBlank()) ->
        R.string.setup_username_password_required
    else -> null
}

/** A changed host, port or scheme can send a prefilled secret to a different recipient. */
internal fun StashServerProfile.newCredentialDestinations(
    saved: StashServerProfile?,
    includeBackup: Boolean,
): List<String> {
    if (saved == null || authMode != saved.authMode) return emptyList()
    val reused = when (authMode) {
        // Legacy profiles preserve the original key. Compare it as submitted by selectedCredentials.
        StashServerAuthMode.ApiKey -> apiKey.isNotEmpty() && apiKey == saved.apiKey.trim()
        StashServerAuthMode.SessionCookie -> password.isNotEmpty() && password == saved.password
        StashServerAuthMode.None -> false
    }
    if (!reused) return emptyList()
    val backup = saved.normalizedFallbackBaseUrl().takeIf(String::isNotBlank)
        ?.let { saved.copy(baseUrl = it) }
    return listOfNotNull(normalizedBaseUrl(), normalizedFallbackBaseUrl().takeIf { includeBackup && it.isNotBlank() })
        .filterNot { saved.isSameOrigin(it) || backup?.isSameOrigin(it) == true }
        .distinct()
}
