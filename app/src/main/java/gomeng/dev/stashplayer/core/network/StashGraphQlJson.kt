package gomeng.dev.stashplayer.core.network

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

internal val stashMoshi: Moshi = Moshi.Builder()
    .add(KotlinJsonAdapterFactory())
    .build()

internal inline fun <reified T> parseJson(json: String): T {
    return stashMoshi.adapter(T::class.java).fromJson(json)
        ?: error("Empty GraphQL response")
}

internal fun GraphQlEnvelope.throwIfErrors() {
    val firstError = errors?.firstOrNull() ?: return
    error(redactStashCredentialText("GraphQL error: ${firstError.message.orEmpty()}"))
}

internal interface GraphQlEnvelope {
    val errors: List<GraphQlError>?
}

internal data class GraphQlError(val message: String? = null)

internal data class MutationRow(val id: String? = null)
internal data class MutationCount(val count: Int? = null)
internal data class MutationData(
    val scenesDestroy: Boolean? = null,
    val sceneUpdate: MutationRow? = null,
    val imageUpdate: MutationRow? = null,
    val sceneAddO: MutationCount? = null,
    val imageIncrementO: Int? = null,
    val imageDecrementO: Int? = null,
    val imageResetO: Int? = null,
)

private data class MutationEnvelope(
    val data: MutationData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

internal fun parseMutationData(json: String): MutationData? {
    val response = parseJson<MutationEnvelope>(json)
    response.errors?.firstOrNull()?.let {
        error(redactStashCredentialText(it.message).ifBlank { "GraphQL mutation failed" })
    }
    return response.data
}
