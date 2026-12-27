package gomeng.dev.stashplayer.core.network

import gomeng.dev.stashplayer.core.model.SceneCardTagChip
import java.util.Locale

/** The original read belongs to one connection. File and studio data are read-only. */
class StashSceneEditor internal constructor(
    val id: String,
    val title: String,
    val details: String,
    val tags: List<SceneCardTagChip>,
    val fileName: String?,
    val path: String?,
    val code: String?,
    val date: String?,
    val studioName: String?,
    val width: Int?,
    val height: Int?,
    val durationSeconds: Double?,
    internal val ownerScope: String,
)

class StashSceneEditConflictException : IllegalStateException("Scene changed while editing")

private const val editorFields = """
    id title details code date
    studio { name }
    tags { id name }
    files { ... on VideoFile { basename path width height duration } }
"""

private val findEditorQuery = """
    query FindSceneEditor(${'$'}id: ID!) {
        findScene(id: ${'$'}id) { $editorFields }
    }
"""

private val updateEditorMutation = """
    mutation UpdateSceneEditor(${'$'}input: SceneUpdateInput!) {
        sceneUpdate(input: ${'$'}input) { $editorFields }
    }
"""

private const val editorTagsQuery = """
    query FindEditorTags {
        findTags(filter: { per_page: -1 }) {
            count
            tags { id name aliases }
        }
    }
"""

internal class SceneEditorRequests(
    private val profile: StashServerProfile,
    private val transport: StashHttpTransport,
) {
    suspend fun read(sceneId: String): StashSceneEditor {
        require(sceneId.isNotBlank())
        val body = transport.execute(findEditorQuery, mapOf("id" to sceneId))
        return parseEditorData(body).findScene.toEditor(sceneId, profile.localStorageScope())
    }

    suspend fun save(
        original: StashSceneEditor,
        title: String,
        details: String,
        tagNames: List<String>,
    ): StashSceneEditor {
        require(profile.localStorageScope() == original.ownerScope) { "Scene belongs to a different session" }
        require(title.isNotBlank())
        val names = tagNames.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.tagKey() }
        require(tagNames.isEmpty() || names.isNotEmpty()) { "Missing tag names" }
        val changeTitle = title.trim() != original.title.trim()
        val changeDetails = details.trim() != original.details.trim()
        val changeTags = names.map { it.tagKey() }.toSet() != original.tags.map { it.label.tagKey() }.toSet()
        if (!changeTitle && !changeDetails && !changeTags) return original

        // SceneUpdateInput is a partial update without a version condition. Recheck
        // only fields that will be written, and leave unrelated server edits intact.
        val current = read(original.id)
        if ((changeTitle && original.title != current.title) ||
            (changeDetails && original.details != current.details) ||
            (changeTags && original.tags.toSet() != current.tags.toSet())
        ) {
            throw StashSceneEditConflictException()
        }
        val input = linkedMapOf<String, Any?>("id" to original.id)
        if (changeTitle) input["title"] = title.trim()
        if (changeDetails) input["details"] = details.trim()
        val ids = if (changeTags) resolveTagIds(current.tags, names) else null
        if (ids != null && ids.toSet() != current.tags.map { it.id }.toSet()) input["tag_ids"] = ids
        if (input.size == 1) return current
        val body = transport.execute(updateEditorMutation, mapOf("input" to input))
        val saved = parseEditorData(body).sceneUpdate.toEditor(original.id, original.ownerScope)
        check(!changeTitle || saved.title == title.trim())
        check(!changeDetails || saved.details == details.trim())
        check(ids == null || saved.tags.map { it.id }.toSet() == ids.toSet())
        return saved
    }

    private suspend fun resolveTagIds(current: List<SceneCardTagChip>, names: List<String>): List<String> {
        val existing = current.associate { it.label.tagKey() to it.id }
        if (names.all { it.tagKey() in existing }) return names.map { existing.getValue(it.tagKey()) }.distinct()
        val body = transport.execute(editorTagsQuery, emptyMap())
        val catalog = checkNotNull(parseEditorData(body).findTags)
        check(catalog.count == catalog.tags.size && catalog.tags.all { it.id.isNotBlank() && it.name.isNotBlank() })
        val byName = catalog.tags.groupBy { it.name.tagKey() }
        val byAlias = catalog.tags.flatMap { tag -> tag.aliases.map { it.tagKey() to tag } }
            .groupBy({ it.first }, { it.second })
        val resolved = names.map { name ->
            val key = name.tagKey()
            val matches = (byName[key] ?: byAlias[key]).orEmpty().distinctBy { it.id }
            check(matches.size <= 1) { "Ambiguous tag name" }
            name to (existing[key] ?: matches.singleOrNull()?.id)
        }
        // Creating a tag is reserved for a missing name in an explicit save.
        return resolved.map { (name, knownId) ->
            knownId ?: parseTagCreateResponse(
                transport.execute(TAG_CREATE_MUTATION, buildTagCreateVariables(name)),
            ).id.also { check(it.isNotBlank()) }
        }.distinct()
    }
}

private fun String.tagKey() = trim().lowercase(Locale.ROOT)

private fun parseEditorData(body: String): EditorData {
    val response = parseJson<EditorEnvelope>(body)
    response.throwIfErrors()
    return checkNotNull(response.data) { "Missing scene editor response" }
}

private data class EditorEnvelope(
    val data: EditorData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class EditorData(
    val findScene: EditorScene? = null,
    val sceneUpdate: EditorScene? = null,
    val findTags: EditorTags? = null,
)

private data class EditorTags(val count: Int, val tags: List<EditorKnownTag>)
private data class EditorKnownTag(val id: String, val name: String, val aliases: List<String>)
private data class EditorTag(val id: String, val name: String)

private data class EditorScene(
    val id: String,
    val title: String? = null,
    val details: String? = null,
    // A missing tag field is a failed read, never an instruction to remove everything.
    val tags: List<EditorTag>,
    val files: List<ApiVideoFile> = emptyList(),
    val code: String? = null,
    val date: String? = null,
    val studio: ApiStudio? = null,
)

private fun EditorScene?.toEditor(expectedId: String, ownerScope: String): StashSceneEditor {
    checkNotNull(this) { "Scene was not returned" }
    check(id == expectedId && tags.all { it.id.isNotBlank() && it.name.isNotBlank() })
    val file = files.firstOrNull()
    return StashSceneEditor(
        id = id,
        title = title.orEmpty(),
        details = details.orEmpty(),
        tags = tags.map { SceneCardTagChip(it.id, it.name) },
        fileName = file?.displayFileNameOrNull(),
        path = file?.path,
        code = code,
        date = date,
        studioName = studio?.name,
        width = file?.width,
        height = file?.height,
        durationSeconds = file?.duration,
        ownerScope = ownerScope,
    )
}
