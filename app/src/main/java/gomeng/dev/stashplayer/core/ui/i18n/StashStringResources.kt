package gomeng.dev.stashplayer.core.ui.i18n

import android.content.Context
import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import gomeng.dev.stashplayer.R
import java.io.File
import java.util.Locale

@Volatile
private var stashResources: Resources? = null

private val fallbackStrings: Map<Int, String> by lazy { loadFallbackStrings() }
private val fallbackQuantities: Map<Int, String> by lazy { loadFallbackQuantities() }

fun updateStashStringContext(context: Context) {
    // Retain the localized resource table only. A wrapped Activity must be collectible.
    stashResources = context.resources
}

fun stashString(
    @StringRes id: Int,
    vararg formatArgs: Any?,
): String {
    val resources = stashResources
    val value = if (resources != null && formatArgs.isEmpty()) {
        resources.getString(id)
    } else if (resources != null) {
        resources.getString(id, *formatArgs)
    } else {
        fallbackStrings[id] ?: id.toString()
    }
    return if (resources == null) value.formatFallback(formatArgs) else value
}

/** Matches Resources.getQuantityString. Supply the count again when the text also formats it. */
fun stashQuantityString(
    @PluralsRes id: Int,
    quantity: Int,
    vararg formatArgs: Any?,
): String {
    val resources = stashResources
    return when {
        resources == null -> (fallbackQuantities[id] ?: id.toString()).formatFallback(formatArgs)
        formatArgs.isEmpty() -> resources.getQuantityString(id, quantity)
        else -> resources.getQuantityString(id, quantity, *formatArgs)
    }
}

private fun String.formatFallback(arguments: Array<out Any?>): String =
    if (arguments.isEmpty()) this
    else runCatching { String.format(Locale.ROOT, this, *arguments) }.getOrDefault(this)

private fun resourceIds(type: Class<*>): Map<String, Int> =
    type.fields
        .mapNotNull { field -> runCatching { field.name to field.getInt(null) }.getOrNull() }
        .toMap()

private fun fallbackDirectory(): File? = listOf(
    File("app/src/main/res/values"),
    File("src/main/res/values"),
).firstOrNull { it.isDirectory }

private fun loadFallbackStrings(): Map<Int, String> {
    val idsByName = resourceIds(R.string::class.java)
    val stringRegex = Regex(
        pattern = """<string\s+name="([^"]+)"[^>]*>(.*?)</string>""",
        options = setOf(RegexOption.DOT_MATCHES_ALL),
    )
    return buildMap {
        for (file in fallbackDirectory()?.listFiles().orEmpty()) {
            if (!file.isFile || file.extension != "xml") continue
            for (match in stringRegex.findAll(file.readText())) {
                val id = idsByName[match.groupValues[1]] ?: continue
                put(id, match.groupValues[2].decodeFallbackXmlString())
            }
        }
    }
}

/** JVM-only fallback. Default resources are Korean, which has a single quantity form. */
private fun loadFallbackQuantities(): Map<Int, String> {
    val idsByName = resourceIds(R.plurals::class.java)
    val groups = Regex("""<plurals\b[^>]*\bname="([^"]+)"[^>]*>(.*?)</plurals>""", RegexOption.DOT_MATCHES_ALL)
    val other = Regex("""<item\b[^>]*\bquantity="other"[^>]*>(.*?)</item>""", RegexOption.DOT_MATCHES_ALL)
    return buildMap {
        for (file in fallbackDirectory()?.listFiles().orEmpty()) {
            if (!file.isFile || file.extension != "xml") continue
            val xml = file.readText()
            if ("<plurals" !in xml) continue
            for (match in groups.findAll(xml)) {
                val id = idsByName[match.groupValues[1]] ?: continue
                val text = other.find(match.groupValues[2])?.groupValues?.get(1) ?: continue
                put(id, text.decodeFallbackXmlString())
            }
        }
    }
}

private fun String.decodeFallbackXmlString(): String = this
    .replace("&lt;", "<")
    .replace("&gt;", ">")
    .replace("&amp;", "&")
    .replace("\\'", "'")
