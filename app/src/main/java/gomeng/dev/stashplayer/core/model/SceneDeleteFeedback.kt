package gomeng.dev.stashplayer.core.model

import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.ui.i18n.stashString

val SceneBulkDeleteResult.localizedSummary: String
    get() = buildList {
        if (deletedSceneIds.isNotEmpty()) add(stashString(R.string.auto_kr_0019, deletedSceneIds.size))
        if (failedSceneIds.isNotEmpty()) add(stashString(R.string.auto_kr_0020, failedSceneIds.size))
        if (isEmpty()) add(stashString(R.string.auto_kr_0021))
    }.joinToString(" · ")
