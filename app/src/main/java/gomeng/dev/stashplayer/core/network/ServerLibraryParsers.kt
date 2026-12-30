package gomeng.dev.stashplayer.core.network

import java.util.Locale

data class StashServerLibrarySettings(
    val createGalleriesFromFolders: Boolean,
    val libraryPaths: List<String> = emptyList(),
    val scanOptions: StashScanOptions = StashScanOptions(),
)

enum class StashJobStatus {
    Ready,
    Running,
    Stopping,
    Finished,
    Failed,
    Cancelled,
    Missing;

    val active: Boolean get() = this == Ready || this == Running || this == Stopping
}

data class StashJob(
    val id: String,
    val status: StashJobStatus,
    val description: String,
    val progress: Float?,
    val subTasks: List<String>,
    val error: String?,
)

fun parseJobQueueResponse(json: String): List<StashJob> {
    val envelope = parseJson<JobQueueEnvelope>(json)
    envelope.throwIfErrors()
    // Stash can return an explicit null for an idle queue. Missing data cannot establish that it is idle.
    val data = envelope.data
    check(data != null && "jobQueue" in data) { "Stash jobQueue returned no queue" }
    val jobs = data["jobQueue"].orEmpty()
    val parsed = jobs.mapNotNull { it.toDomainOrNull() }
    // An unidentifiable entry cannot prove the queue is idle. Keep usable active jobs visible.
    check(parsed.size == jobs.size || parsed.any { it.status.active }) { "Stash jobQueue contained invalid jobs" }
    return parsed
}

fun parseVersionResponse(json: String): String {
    val envelope = parseJson<VersionEnvelope>(json)
    envelope.throwIfErrors()
    return envelope.data?.version?.version ?: "unknown"
}

fun parseServerLibrarySettingsResponse(json: String): StashServerLibrarySettings {
    val envelope = parseJson<ConfigurationEnvelope>(json)
    envelope.throwIfErrors()
    return envelope.data?.configuration?.toServerLibrarySettings()
        ?: error("Stash configuration returned no settings")
}

fun parseConfigureGeneralResponse(json: String): StashServerLibrarySettings {
    val envelope = parseJson<ConfigureGeneralEnvelope>(json)
    envelope.throwIfErrors()
    return envelope.data?.configureGeneral?.toServerLibrarySettings()
        ?: error("Stash configureGeneral returned no general settings")
}

fun parseMetadataScanResponse(json: String): String {
    val envelope = parseJson<MetadataScanEnvelope>(json)
    envelope.throwIfErrors()
    return envelope.data?.metadataScan?.trim()?.takeIf { it.isNotBlank() }
        ?: error("Stash metadataScan returned no job ID")
}

fun parseConfigureUiSettingResponse(json: String) {
    val envelope = parseJson<ConfigureUiSettingEnvelope>(json)
    envelope.throwIfErrors()
    if (envelope.data?.configureUISetting == null) error("Stash configureUISetting returned no settings")
}

fun parseDirectoryResponse(json: String): StashServerDirectory {
    val envelope = parseJson<DirectoryEnvelope>(json)
    envelope.throwIfErrors()
    val directory = envelope.data?.directory ?: error("Stash directory returned no result")
    return StashServerDirectory(
        path = directory.path?.takeIf(String::isNotEmpty) ?: error("Stash directory returned an empty path"),
        parent = directory.parent?.takeIf(String::isNotEmpty),
        directories = directory.directories.orEmpty().filter(String::isNotEmpty),
    )
}

fun parseMetadataGenerateResponse(json: String): String {
    val envelope = parseJson<MetadataGenerateEnvelope>(json)
    envelope.throwIfErrors()
    return envelope.data?.metadataGenerate?.trim()?.takeIf { it.isNotBlank() }
        ?: error("Stash metadataGenerate returned no job ID")
}

fun parseFindJobResponse(json: String, expectedJobId: String? = null): StashJobStatus {
    val envelope = parseJson<FindJobEnvelope>(json)
    envelope.throwIfErrors()
    // Only an explicit null confirms disappearance. Missing fields or an unrelated ID
    // cannot clear the pending job and enable another scan.
    val data = envelope.data
    check(data != null && "findJob" in data) { "Stash findJob returned no result" }
    val job = data["findJob"] ?: return StashJobStatus.Missing
    val id = job.id?.trim()
    check(!id.isNullOrEmpty() && (expectedJobId == null || id == expectedJobId.trim())) { "Unexpected Stash job ID" }
    return job.status?.takeIf { it.isNotBlank() }?.toStashJobStatus() ?: error("Missing Stash job status")
}

private fun String.toStashJobStatus(): StashJobStatus = when (trim().uppercase(Locale.ROOT)) {
        "READY" -> StashJobStatus.Ready
        "FINISHED" -> StashJobStatus.Finished
        "STOPPING" -> StashJobStatus.Stopping
        "FAILED" -> StashJobStatus.Failed
        "CANCELLED", "CANCELED" -> StashJobStatus.Cancelled
        else -> StashJobStatus.Running
}

private data class VersionEnvelope(
    val data: VersionData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class VersionData(val version: VersionPayload? = null)
private data class VersionPayload(val version: String? = null)

private data class ConfigurationEnvelope(
    val data: ConfigurationData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class ConfigurationData(val configuration: ApiConfiguration? = null)
private data class ApiConfiguration(
    val general: ApiConfigGeneral? = null,
    val defaults: ApiConfigDefaults? = null,
    val ui: Map<String, Any?>? = null,
) {
    fun toServerLibrarySettings(): StashServerLibrarySettings {
        val defaultOptions = defaults?.scan?.toDomain() ?: StashScanOptions()
        return StashServerLibrarySettings(
            createGalleriesFromFolders = general?.createGalleriesFromFolders == true,
            libraryPaths = general?.stashes.orEmpty().mapNotNull { it.path?.takeIf(String::isNotEmpty) },
            scanOptions = ui.scanOptionsOrNull(defaultOptions) ?: defaultOptions,
        )
    }
}

private data class ConfigureGeneralEnvelope(
    val data: ConfigureGeneralData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class ConfigureGeneralData(val configureGeneral: ApiConfigGeneral? = null)

private data class MetadataScanEnvelope(
    val data: MetadataScanData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class MetadataScanData(val metadataScan: String? = null)

private data class ConfigureUiSettingEnvelope(
    val data: ConfigureUiSettingData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class ConfigureUiSettingData(val configureUISetting: Map<String, Any?>? = null)

private data class DirectoryEnvelope(
    val data: DirectoryData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class DirectoryData(val directory: ApiDirectory? = null)
private data class ApiDirectory(
    val path: String? = null,
    val parent: String? = null,
    val directories: List<String>? = null,
)

private data class MetadataGenerateEnvelope(
    val data: MetadataGenerateData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class MetadataGenerateData(val metadataGenerate: String? = null)

private data class FindJobEnvelope(
    val data: Map<String, ApiJob?>? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class JobQueueEnvelope(
    val data: Map<String, List<ApiJob>?>? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class ApiJob(
    val id: String? = null,
    val status: String? = null,
    val description: String? = null,
    val progress: Float? = null,
    val subTasks: List<String>? = null,
    val error: String? = null,
) {
    fun toDomainOrNull(): StashJob? {
        val normalizedId = id?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return StashJob(
            id = normalizedId,
            status = status?.toStashJobStatus() ?: StashJobStatus.Running,
            description = description?.trim().orEmpty(),
            progress = progress?.coerceIn(0f, 1f),
            subTasks = subTasks.orEmpty().mapNotNull { it.trim().takeIf(String::isNotEmpty) },
            error = error?.trim()?.takeIf(String::isNotEmpty),
        )
    }
}

private data class ApiConfigGeneral(
    val createGalleriesFromFolders: Boolean? = null,
    val stashes: List<ApiStashConfig>? = null,
) {
    fun toServerLibrarySettings(): StashServerLibrarySettings = StashServerLibrarySettings(
        createGalleriesFromFolders = createGalleriesFromFolders == true,
    )
}

private data class ApiStashConfig(val path: String? = null)
private data class ApiConfigDefaults(val scan: ApiScanOptions? = null)
private data class ApiScanOptions(
    val scanGenerateCovers: Boolean? = null,
    val scanGeneratePreviews: Boolean? = null,
    val scanGenerateImagePreviews: Boolean? = null,
    val scanGenerateSprites: Boolean? = null,
    val scanGeneratePhashes: Boolean? = null,
    val scanGenerateThumbnails: Boolean? = null,
    val scanGenerateImagePhashes: Boolean? = null,
    val scanGenerateClipPreviews: Boolean? = null,
    val rescan: Boolean? = null,
) {
    fun toDomain(base: StashScanOptions = StashScanOptions()): StashScanOptions = StashScanOptions(
        scanGenerateCovers = scanGenerateCovers ?: base.scanGenerateCovers,
        scanGeneratePreviews = scanGeneratePreviews ?: base.scanGeneratePreviews,
        scanGenerateImagePreviews = scanGenerateImagePreviews ?: base.scanGenerateImagePreviews,
        scanGenerateSprites = scanGenerateSprites ?: base.scanGenerateSprites,
        scanGeneratePhashes = scanGeneratePhashes ?: base.scanGeneratePhashes,
        scanGenerateThumbnails = scanGenerateThumbnails ?: base.scanGenerateThumbnails,
        scanGenerateImagePhashes = scanGenerateImagePhashes ?: base.scanGenerateImagePhashes,
        scanGenerateClipPreviews = scanGenerateClipPreviews ?: base.scanGenerateClipPreviews,
        rescan = rescan ?: base.rescan,
    )
}

private fun Map<String, Any?>?.scanOptionsOrNull(base: StashScanOptions): StashScanOptions? {
    val taskDefaults = this?.get("taskDefaults") as? Map<*, *> ?: return null
    val scan = taskDefaults["scan"] as? Map<*, *> ?: return null
    fun flag(name: String): Boolean? = scan[name] as? Boolean
    return ApiScanOptions(
        scanGenerateCovers = flag("scanGenerateCovers"),
        scanGeneratePreviews = flag("scanGeneratePreviews"),
        scanGenerateImagePreviews = flag("scanGenerateImagePreviews"),
        scanGenerateSprites = flag("scanGenerateSprites"),
        scanGeneratePhashes = flag("scanGeneratePhashes"),
        scanGenerateThumbnails = flag("scanGenerateThumbnails"),
        scanGenerateImagePhashes = flag("scanGenerateImagePhashes"),
        scanGenerateClipPreviews = flag("scanGenerateClipPreviews"),
        rescan = flag("rescan"),
    ).toDomain(base)
}
