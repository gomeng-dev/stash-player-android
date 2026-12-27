package gomeng.dev.stashplayer.core.network

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.StatFs
import android.provider.Settings
import android.system.ErrnoException
import android.system.OsConstants
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.ZipFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

internal class AppUpdateStorageException : IOException("Insufficient space for the update")

internal fun Throwable.isUpdateStorageFailure(): Boolean = generateSequence(this) { it.cause }.any {
    it is AppUpdateStorageException || (it is ErrnoException && it.errno == OsConstants.ENOSPC)
}

class AppUpdateInstaller(
    private val client: OkHttpClient = OkHttpClient(),
    // Use space available to this app now. Do not rely on eviction of other cached media.
    private val availableBytes: (File) -> Long = { StatFs(it.absolutePath).availableBytes },
) {
    suspend fun downloadApk(
        context: Context,
        asset: AppUpdateApkAsset,
        onProgress: (Int?) -> Unit = {},
    ): File = downloadToCache(context.cacheDir, asset, onProgress)

    internal suspend fun downloadToCache(
        cacheDir: File,
        asset: AppUpdateApkAsset,
        onProgress: (Int?) -> Unit = {},
    ): File = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(asset.downloadUrl)
            .header("User-Agent", "Stash-Android-Player")
            .build()
        fun checkSpace(bytes: Long) {
            if (bytes > availableBytes(cacheDir)) throw AppUpdateStorageException()
        }
        // A full device may not even be able to create the first updates directory.
        checkSpace((asset.sizeBytes ?: 1L).coerceAtLeast(1L))
        val updateDir = File(cacheDir, "updates")
        if (!updateDir.isDirectory && !updateDir.mkdirs() && !updateDir.isDirectory) {
            throw IOException("Could not create the update directory")
        }
        val apkFile = File(updateDir, asset.name.sanitizeApkFileName())
        val pending = File.createTempFile("download-", ".part", updateDir)
        try {
            val context = currentCoroutineContext()
            client.newCall(request).download { response ->
                // We never request a range. A 206 length describes only the returned fragment.
                if (response.code != 200 || response.header("Content-Range") != null) {
                    throw IOException("Update transfer failed (HTTP ${response.code})")
                }
                val body = response.body
                val expected = asset.sizeBytes ?: body.contentLength().takeIf { it > 0L }?.also(::checkSpace)
                var transferred = 0L
                var last = 0
                onProgress(if (expected == null) null else 0)
                pending.outputStream().buffered().use { output ->
                    body.byteStream().use { input ->
                        val buffer = ByteArray(32 * 1024)
                        while (true) {
                            context.ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            transferred += count
                            if (expected != null) {
                                if (transferred > expected) throw IOException("Unexpected update size")
                                val percent = (100.0 * transferred / expected).toInt().coerceIn(0, 99)
                                if (percent > last) {
                                    last = percent
                                    onProgress(percent)
                                }
                            }
                        }
                    }
                }
                if (transferred == 0L || (expected != null && transferred != expected)) {
                    throw IOException("Incomplete update")
                }
                // The server can report the size of an already truncated file. Require the
                // archive directory and manifest before replacing the previous complete download.
                ZipFile(pending).use { archive ->
                    val manifest = archive.getEntry("AndroidManifest.xml")
                    if (manifest == null || manifest.size <= 0L) throw IOException("Incomplete update")
                }
            }
            currentCoroutineContext().ensureActive()
            Files.move(pending.toPath(), apkFile.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            onProgress(100)
            apkFile
        } finally {
            pending.delete()
        }
    }

    // Already on Dispatchers.IO. Close the socket on cancellation even when waiting for headers
    // or blocked in read(), and finish closing the response before removing the pending file.
    private suspend fun Call.download(write: (Response) -> Unit): Unit = suspendCancellableCoroutine { pending ->
        pending.invokeOnCancellation { cancel() }
        pending.resumeWith(runCatching { execute().use(write) })
    }

    fun canRequestPackageInstalls(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    fun openUnknownAppSourcesSettings(context: Context) {
        context.startActivity(
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.fromParts("package", context.packageName, null),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun launchInstaller(context: Context, apkFile: File) {
        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(apkUri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(intent)
    }
}

private fun String.sanitizeApkFileName(): String {
    val sanitized = replace(Regex("[^A-Za-z0-9._-]"), "_")
        .takeIf { it.isNotBlank() }
        ?: "stash-player-update.apk"
    return if (sanitized.endsWith(".apk", ignoreCase = true)) {
        sanitized
    } else {
        "$sanitized.apk"
    }
}
