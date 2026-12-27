package gomeng.dev.stashplayer.feature.settings

/** The search corpus contains resource labels and static aliases, never current setting values. */
internal data class SearchableSetting(
    val id: Int,
    val section: String,
    val title: String,
    val aliases: String = "",
)

private fun String.searchKey() = lowercase().filter { it.isLetterOrDigit() }

internal fun List<SearchableSetting>.searchSettings(query: String): List<SearchableSetting> {
    val key = query.searchKey()
    if (key.isEmpty()) return emptyList()
    val words = query.trim().split(Regex("\\s+")).map { it.searchKey() }.filter { it.isNotEmpty() }
    return mapNotNull { row ->
        val name = row.title.searchKey()
        val synonyms = row.aliases.split(' ').map { it.searchKey() }
        val tags = (row.title + " " + row.aliases + " " + row.section).searchKey()
        val score = when {
            name == key -> 0
            key in synonyms -> 1
            name.startsWith(key) -> 2
            name.contains(key) -> 3
            row.aliases.searchKey().contains(key) -> 4
            words.all { it in tags } -> 5
            else -> return@mapNotNull null
        }
        score to row
    }.sortedBy { it.first }.map { it.second }
}
