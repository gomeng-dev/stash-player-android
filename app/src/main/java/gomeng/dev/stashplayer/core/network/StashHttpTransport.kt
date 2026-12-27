package gomeng.dev.stashplayer.core.network

import com.squareup.moshi.Types
import java.io.IOException
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.BufferedSink

private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

// A null rating clears it, and some Stash operations distinguish omitted fields
// from explicit nulls. Use the same Moshi configuration for requests and responses.
private val requestJson = stashMoshi.adapter<Map<String, Any?>>(
    Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java),
).serializeNulls()

internal class StashHttpTransport(
    private val profile: StashServerProfile,
    client: OkHttpClient,
) {
    private val http = client.withStashOriginGuard()
    private val writes = http.newBuilder()
        .retryOnConnectionFailure(false)
        .followRedirects(false)
        .build()

    suspend fun execute(query: String, variables: Map<String, Any?>): String = withContext(Dispatchers.IO) {
        require(profile.isConfigured()) { "Stash server is not configured" }
        val json = requestJson.toJson(mapOf("query" to query, "variables" to variables))
        val body = json.toRequestBody(jsonMediaType)
        val mutation = query.trimStart().startsWith("mutation ")
        val request = authenticatedRequest(profile.graphQlUrl())
            .post(if (mutation) SingleSendBody(body) else body)
            .build()
        val client = if (mutation) writes else http
        client.newCall(request).execute().use { it.checkedBody("Stash GraphQL") }
    }

    suspend fun fetchSpriteFrames(vttUrl: String): List<StashSpriteFrame> = withContext(Dispatchers.IO) {
        val request = authenticatedRequest(profile.authenticatedUrl(vttUrl)).build()
        http.newCall(request).execute().use { response ->
            parseStashSpriteVtt(response.request.url.toString(), response.checkedBody("Stash VTT"))
        }
    }

    suspend fun fetchDataUrl(url: String, fallbackMimeType: String): String = withContext(Dispatchers.IO) {
        val request = authenticatedRequest(profile.authenticatedUrl(url)).build()
        http.newCall(request).execute().use { response ->
            if (response.code == 404) throw StashTagMissingGeneratedResourceException("Stash asset HTTP 404")
            response.checkStatus("Stash asset")
            val type = response.header("Content-Type")?.substringBefore(';')?.trim()
                ?.takeIf { it.isNotBlank() } ?: fallbackMimeType
            "data:$type;base64,${Base64.getEncoder().encodeToString(response.body.bytes())}"
        }
    }

    suspend fun postStashTagPredict(tagApiUrl: String, payload: String): String = withContext(Dispatchers.IO) {
        // The prediction service has its own origin, even when it shares the Stash host.
        val request = Request.Builder()
            .url(tagApiUrl)
            .post(SingleSendBody(payload.toRequestBody(jsonMediaType)))
            .build()
        writes.newCall(request).execute().use { it.checkedBody("StashTag API") }
    }

    private fun authenticatedRequest(url: String) = Request.Builder().url(url).apply {
        profile.authHeadersFor(url).forEach { (name, value) -> header(name, value) }
    }

    private fun Response.checkedBody(operation: String): String {
        checkStatus(operation)
        return body.string()
    }

    private fun Response.checkStatus(operation: String) {
        if (isSuccessful) return
        val detail = redactStashCredentialText(peekBody(1024).string()).take(240)
        throw IOException("$operation HTTP $code: $detail")
    }
}

// OkHttp can retry a 503 with Retry-After: 0 even when connection retries are
// disabled. Stash mutations, notably deletions and counters, must run only once.
internal class SingleSendBody(private val delegate: RequestBody) : RequestBody() {
    override fun isOneShot() = true
    override fun contentType() = delegate.contentType()
    override fun contentLength() = delegate.contentLength()
    override fun writeTo(sink: BufferedSink) = delegate.writeTo(sink)
}
