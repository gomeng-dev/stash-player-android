package gomeng.dev.stashplayer.core.network

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.Types
import gomeng.dev.stashplayer.core.security.CredentialsLost
import gomeng.dev.stashplayer.core.security.ServerCredentialCipher
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import okio.Buffer

enum class ServerCredentialIssue { ReauthenticationRequired, StorageUnavailable }

data class SavedServerState(val profile: StashServerProfile?, val issue: ServerCredentialIssue? = null)

private const val CREDENTIAL_FORMAT = 1

private object ServerKeys {
    val Name = stringPreferencesKey("server_name")
    val BaseUrl = stringPreferencesKey("server_base_url")
    val FallbackBaseUrl = stringPreferencesKey("server_fallback_base_url")
    val AuthMode = stringPreferencesKey("server_auth_mode")
    val AllowInsecureLocalApiKey = booleanPreferencesKey("server_allow_insecure_local_api_key")
    val Format = intPreferencesKey("server_credentials_format")
    val Credentials = stringPreferencesKey("server_credentials")

    // Read-only upgrade input. No write path populates these keys.
    val ApiKey = stringPreferencesKey("server_api_key")
    val SessionCookie = stringPreferencesKey("server_session_cookie")
    val Username = stringPreferencesKey("server_username")
    val Password = stringPreferencesKey("server_password")
    val legacy = listOf(ApiKey, SessionCookie, Username, Password)
}

private val fields = stashMoshi.adapter<Map<String, String>>(
    Types.newParameterizedType(Map::class.java, String::class.java, String::class.java),
)

// Match the entire connection policy. In particular, changing the fallback or enabling insecure
// transport must not make a stored credential usable under that different policy.
private fun StashServerProfile.binding(): ByteArray = fields.toJson(
    mapOf(
        "record" to "stash_settings.server.v1",
        "base" to baseUrl,
        "fallback" to fallbackBaseUrl,
        "auth" to authMode.persistedValue,
        "insecure" to allowInsecureLocalApiKey.toString(),
        "name" to name,
    ),
).encodeToByteArray()

private fun StashServerProfile.seal(cipher: ServerCredentialCipher): String {
    val buffer = Buffer()
    fields.toJson(
        buffer,
        mapOf("key" to apiKey, "cookie" to sessionCookie, "username" to username, "password" to password),
    )
    val bytes = buffer.readByteArray()
    return try {
        cipher.seal(bytes, binding())
    } finally {
        bytes.fill(0)
    }
}

private fun StashServerProfile.open(cipher: ServerCredentialCipher, record: String): StashServerProfile {
    val bytes = cipher.open(record, binding())
    val values = try {
        fields.fromJson(Buffer().write(bytes)) ?: throw CredentialsLost()
    } catch (_: JsonDataException) {
        throw CredentialsLost()
    } catch (_: IOException) {
        throw CredentialsLost()
    } finally {
        bytes.fill(0)
    }
    return copy(
        apiKey = values["key"] ?: throw CredentialsLost(),
        sessionCookie = values["cookie"] ?: throw CredentialsLost(),
        username = values["username"] ?: throw CredentialsLost(),
        password = values["password"] ?: throw CredentialsLost(),
    )
}

private fun Preferences.connection(): StashServerProfile? {
    val base = this[ServerKeys.BaseUrl]?.takeIf(String::isNotBlank) ?: return null
    return StashServerProfile(
        name = this[ServerKeys.Name].orEmpty().ifBlank { "Home" },
        baseUrl = base,
        fallbackBaseUrl = this[ServerKeys.FallbackBaseUrl].orEmpty(),
        authMode = stashServerAuthModeFromPersistedValue(this[ServerKeys.AuthMode]),
        allowInsecureLocalApiKey = this[ServerKeys.AllowInsecureLocalApiKey] ?: false,
    )
}

private fun Preferences.hasLegacyFields() = ServerKeys.legacy.any { contains(it) }

internal fun Preferences.savedServerProfile(cipher: ServerCredentialCipher): StashServerProfile? {
    val profile = connection() ?: return null
    val record = this[ServerKeys.Credentials]
    val format = this[ServerKeys.Format]
    if (format == null && record == null) {
        // Preserve the released identity exactly, including cookie-only and implicit API key profiles.
        return profile.copy(
            apiKey = this[ServerKeys.ApiKey].orEmpty(),
            sessionCookie = this[ServerKeys.SessionCookie].orEmpty(),
            username = this[ServerKeys.Username].orEmpty(),
            password = this[ServerKeys.Password].orEmpty(),
        )
    }
    if (format != CREDENTIAL_FORMAT) throw CredentialsLost()
    if (record != null) return profile.open(cipher, record)
    if (profile.authMode != StashServerAuthMode.None) throw CredentialsLost()
    return profile
}

private fun MutablePreferences.writeProfile(profile: StashServerProfile, cipher: ServerCredentialCipher) {
    // Finish encryption before touching even the transaction-local copy.
    val record = if (profile.authMode == StashServerAuthMode.None) null else profile.seal(cipher)
    if (record != null) {
        // Reopen through the persisted alias before committing. A device can report successful
        // generation but fail the subsequent Keystore lookup. Keep the old record in that case.
        val restored = try {
            profile.open(cipher, record)
        } catch (_: CredentialsLost) {
            throw IOException("New credentials could not be verified")
        }
        if (restored != profile) throw IOException("New credentials could not be verified")
    }
    this[ServerKeys.Name] = profile.name
    this[ServerKeys.BaseUrl] = profile.baseUrl
    this[ServerKeys.FallbackBaseUrl] = profile.fallbackBaseUrl
    this[ServerKeys.AuthMode] = persistStashServerAuthMode(profile.authMode)
    this[ServerKeys.AllowInsecureLocalApiKey] = profile.allowInsecureLocalApiKey
    this[ServerKeys.Format] = CREDENTIAL_FORMAT
    if (record != null) this[ServerKeys.Credentials] = record else remove(ServerKeys.Credentials)
    ServerKeys.legacy.forEach { remove(it) }
}

internal fun MutablePreferences.saveServerProfile(profile: StashServerProfile, cipher: ServerCredentialCipher) {
    val session = profile.authMode == StashServerAuthMode.SessionCookie
    val primary = profile.primaryProfile()
    writeProfile(
        primary.copy(
            name = profile.name.ifBlank { "Home" },
            baseUrl = primary.normalizedBaseUrl(),
            fallbackBaseUrl = profile.normalizedFallbackBaseUrl(),
            apiKey = if (profile.authMode == StashServerAuthMode.ApiKey) profile.apiKey.trim() else "",
            sessionCookie = if (session) profile.sessionCookie.trim() else "",
            username = if (session) profile.username.trim() else "",
            password = if (session) profile.password else "",
        ),
        cipher,
    )
}

internal fun MutablePreferences.clearServerProfile() {
    remove(ServerKeys.Name)
    remove(ServerKeys.BaseUrl)
    remove(ServerKeys.FallbackBaseUrl)
    remove(ServerKeys.AuthMode)
    remove(ServerKeys.AllowInsecureLocalApiKey)
    remove(ServerKeys.Format)
    remove(ServerKeys.Credentials)
    ServerKeys.legacy.forEach { remove(it) }
}

// A completed login must not replace a newer session or recreate a signed-out profile.
internal fun MutablePreferences.updateSessionCookieIfCurrent(
    expected: StashServerProfile,
    sessionCookie: String,
    cipher: ServerCredentialCipher,
): Boolean {
    if (!expected.hasPasswordSessionCredentials() || sessionCookie.isBlank() || savedServerProfile(cipher) != expected) {
        return false
    }
    writeProfile(expected.copy(sessionCookie = sessionCookie.trim()), cipher)
    return true
}

private fun MutablePreferences.upgradeCredentials(cipher: ServerCredentialCipher) {
    // Re-read inside edit. A competing login, logout or another migration wins.
    if (!hasLegacyFields()) return
    if (contains(ServerKeys.Format) || contains(ServerKeys.Credentials)) {
        ServerKeys.legacy.forEach { remove(it) }
        return
    }
    val profile = savedServerProfile(cipher)
    if (profile != null) writeProfile(profile, cipher) else clearServerProfile()
}

private suspend fun DataStore<Preferences>.readServerState(
    prefs: Preferences,
    cipher: ServerCredentialCipher,
): SavedServerState = try {
    val current = if (prefs.hasLegacyFields()) edit { it.upgradeCredentials(cipher) } else prefs
    SavedServerState(current.savedServerProfile(cipher))
} catch (_: CredentialsLost) {
    SavedServerState(null, ServerCredentialIssue.ReauthenticationRequired)
} catch (_: IOException) {
    // A failed edit leaves the legacy data intact. Keep observing for a later explicit login.
    SavedServerState(null, ServerCredentialIssue.StorageUnavailable)
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
internal fun DataStore<Preferences>.serverStates(
    cipher: ServerCredentialCipher,
    retries: Flow<Int>,
): Flow<SavedServerState> = retries.flatMapLatest {
    data
        // Avoid a Keystore operation on every unrelated UI preference change.
        .distinctUntilChangedBy {
            listOf(it.connection(), it[ServerKeys.Format], it[ServerKeys.Credentials], it.hasLegacyFields())
        }
        .map { prefs -> readServerState(prefs, cipher) }
        .catch { failure ->
            // DataStore terminates the stream on a read failure. A retry subscribes again.
            if (failure !is IOException) throw failure
            emit(SavedServerState(null, ServerCredentialIssue.StorageUnavailable))
        }
}.distinctUntilChanged().flowOn(Dispatchers.IO)
