package gomeng.dev.stashplayer.app

import gomeng.dev.stashplayer.core.network.StashServerProfile
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.InetAddress

/** Handles literal addresses without a DNS lookup. Names with public suffixes can use split DNS. */
internal fun identifiesLocalDevice(endpoint: String): Boolean {
    val host = StashServerProfile(baseUrl = endpoint).normalizedBaseUrl()
        .toHttpUrlOrNull()?.host?.trimEnd('.')?.takeIf { it.isNotEmpty() } ?: return false
    if (host == "localhost" || host.endsWith(".localhost")) return false
    if (host.endsWith(".local") || host.endsWith(".home.arpa")) return true
    if (':' !in host && !host.all { it in '0'..'9' || it == '.' }) return '.' !in host
    val address = runCatching { InetAddress.getByName(host) }.getOrNull() ?: return false
    return address.needsLocalAccess()
}

internal fun InetAddress.needsLocalAccess(): Boolean {
    if (isLoopbackAddress || isAnyLocalAddress) return false
    val bytes = address
    val uniqueLocal = bytes.size == 16 && (bytes[0].toInt() and 0xfe) == 0xfc
    return uniqueLocal || isSiteLocalAddress || isLinkLocalAddress || isMulticastAddress
}

/** Resolve split-horizon names only when the app would otherwise contact this endpoint. */
internal suspend fun needsLocalNetworkPermission(
    endpoint: String,
    resolve: suspend (String) -> List<InetAddress>,
): Boolean {
    if (identifiesLocalDevice(endpoint)) return true
    val host = StashServerProfile(baseUrl = endpoint).normalizedBaseUrl()
        .toHttpUrlOrNull()?.host?.trimEnd('.') ?: return false
    if (host == "localhost" || host.endsWith(".localhost") ||
        ':' in host || host.all { it in '0'..'9' || it == '.' }
    ) return false
    return resolve(host).any { it.needsLocalAccess() }
}
