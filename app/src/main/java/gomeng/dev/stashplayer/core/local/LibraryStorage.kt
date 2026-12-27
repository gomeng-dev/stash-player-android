package gomeng.dev.stashplayer.core.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.localStorageScope

private const val LOCAL_DATABASE_NAME = "stash-local-library.db"

internal val Context.stashLocalFilterDataStore by preferencesDataStore(name = "stash_local_filter_state")

private val legacyOwnerKey = stringPreferencesKey("legacy_library_owner")

internal data class LibraryStorage(val id: String, val legacy: Boolean) {
    val databaseName = if (legacy) LOCAL_DATABASE_NAME else "stash-local-library-$id.db"
    val prefix = if (legacy) "" else "${id}_"
}

// Pin the old unscoped files before showing setup or allowing profile edits.
// A signed-out upgrade has no safe owner. Never assign it on a later login.
internal suspend fun Context.libraryStorage(profile: StashServerProfile?): LibraryStorage =
    applicationContext.stashLocalFilterDataStore.resolveLibraryStorage(profile)

internal suspend fun DataStore<Preferences>.resolveLibraryStorage(profile: StashServerProfile?): LibraryStorage {
    val id = profile?.localStorageScope()
    val prefs = edit { it.pinLegacyLibrary(id) }
    return LibraryStorage(id ?: "offline", legacy = prefs.ownsLegacyLibrary(id))
}

internal fun MutablePreferences.pinLegacyLibrary(id: String?) {
    if (this[legacyOwnerKey] == null) this[legacyOwnerKey] = id ?: "unassigned"
}

internal fun Preferences.ownsLegacyLibrary(id: String?): Boolean =
    id != null && id == this[legacyOwnerKey]
