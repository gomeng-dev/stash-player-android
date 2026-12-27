package gomeng.dev.stashplayer.feature.management

import java.util.Locale

internal fun mergeEditorTags(tags: List<String>, pending: String): List<String> =
    (tags + pending.split(',')).map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase(Locale.ROOT) }

internal fun canSaveEditor(title: String, saving: Boolean): Boolean = !saving && title.isNotBlank()
