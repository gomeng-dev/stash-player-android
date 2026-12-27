package gomeng.dev.stashplayer.feature.gallery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.core.network.localStorageScope
import gomeng.dev.stashplayer.core.network.stashSettingsDataStore
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Composable
internal fun galleryPreference(
    name: String,
    default: Int,
    allowed: Collection<Int> = listOf(2, 3, 4),
): Pair<Int, (Int) -> Unit> {
    val context = LocalContext.current.applicationContext
    val profile = LocalStashSession.current.saved
    val scope = rememberCoroutineScope()
    val key = remember(profile, name) { intPreferencesKey("gallery_${name}_${profile?.localStorageScope().orEmpty()}") }
    val values = remember(key, default, allowed) {
        context.stashSettingsDataStore.data
            .map { prefs -> prefs[key]?.takeIf { it in allowed } ?: default }
            .catch { if (it is IOException) emit(default) else throw it }
            .distinctUntilChanged()
    }
    val persisted by values.collectAsStateWithLifecycle(initialValue = default)
    // Reflow the grid in the same frame as its pinch anchor. A late disk result must
    // not move the grid back while another gesture is already waiting to be saved.
    var pending by remember(key) { mutableStateOf<Int?>(null) }
    var writing by remember(key) { mutableStateOf<Any?>(null) }
    LaunchedEffect(persisted, pending, writing) {
        if (writing == null && pending == persisted) pending = null
    }
    return (pending ?: persisted) to { value ->
        if (value in allowed && value != (pending ?: persisted)) {
            val request = Any()
            pending = value
            writing = request
            scope.launch {
                try {
                    context.stashSettingsDataStore.edit { it[key] = value }
                } catch (_: IOException) {
                    if (writing === request) pending = null
                } finally {
                    if (writing === request) writing = null
                }
            }
        }
    }
}
