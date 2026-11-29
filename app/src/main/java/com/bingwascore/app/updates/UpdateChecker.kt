package com.bingwascore.app.updates

import android.content.Context
import com.bingwascore.app.BuildConfig
import com.bingwascore.app.data.remote.RemoteConfig
import com.bingwascore.app.data.remote.RemoteHttpClient
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/** State machine for the update lifecycle (transcribed from Hybrid inspo). */
sealed interface UpdateState {
    /** Initial state before any check. */
    data object Idle : UpdateState

    /** Checking the remote manifest. */
    data object Checking : UpdateState

    /** Installed version matches or exceeds the remote versionCode. */
    data object UpToDate : UpdateState

    /** A newer version is available for download. */
    data class Available(
        val versionName: String,
        val versionCode: Int,
        val apkUrl: String,
        val changelog: List<String>
    ) : UpdateState

    /** APK is being downloaded; [progress] is 0-100. */
    data class Downloading(val progress: Int) : UpdateState

    /** Download complete, ready to install. */
    data object Downloaded : UpdateState

    /** Install intent has been launched. */
    data object Installing : UpdateState

    /** An error occurred; [reason] explains the cause. */
    data class Error(val reason: String) : UpdateState
}

/** Semver compare: "1.9.1" > "1.9.0", prefixes tolerated. */
fun parseSemver(tag: String): List<Int> =
    tag.removePrefix("v").trim().split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }

/** True when [latest] is strictly newer than [installed]. */
fun isNewer(installed: String, latest: String): Boolean {
    val a = parseSemver(installed); val b = parseSemver(latest)
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
        if (y != x) return y > x
    }
    return false
}

/** Manifest schema from update.json at repo root. */
data class UpdateManifest(
    val versionName: String,
    val versionCode: Int,
    val apkUrl: String,
    val minApi: Int = 24,
    val changelog: List<String> = emptyList()
)

fun parseUpdateManifest(json: String): UpdateManifest? {
    if (json.isBlank()) return null
    return try {
        val obj = org.json.JSONObject(json)
        val versionName = obj.optString("versionName", "").removePrefix("v").trim()
        if (versionName.isEmpty()) return null
        UpdateManifest(
            versionName = versionName,
            versionCode = obj.optInt("versionCode", 0),
            apkUrl = obj.optString("apkUrl", "").trim(),
            minApi = obj.optInt("minApi", 24),
            changelog = run {
                val arr = obj.optJSONArray("changelog")
                if (arr == null) {
                    val str = obj.optString("changelog", "").trim()
                    if (str.isNotEmpty()) listOf(str) else emptyList()
                } else {
                    List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
                }
            }
        )
    } catch (_: Throwable) {
        null
    }
}

/**
 * Stage U1 — updates repository: fetch manifest, stream download, hand off install.
 *
 * GATE: offer update ONLY if remote.versionCode > BuildConfig.VERSION_CODE
 * (equal => UpToDate, lower => ignore).
 */
@Singleton
class UpdatesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val remoteConfig: RemoteConfig
) {
    private val httpClient = OkHttpClient()
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    /** Fetch the manifest from the stable raw URL and decide whether an update is available. */
    suspend fun checkForUpdates(): UpdateState = withContext(Dispatchers.IO) {
        _state.value = UpdateState.Checking
        try {
            val manifestUrl = "https://raw.githubusercontent.com/petrsidann/bingwa-score-android/main/update.json"
            val request = Request.Builder().url(manifestUrl).build()
            val response = httpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                val error = UpdateState.Error("Server returned ${response.code}")
                _state.value = error
                return@withContext error
            }
            val json = response.body?.string() ?: run {
                val error = UpdateState.Error("Empty response body")
                _state.value = error
                return@withContext error
            }
            val manifest = parseUpdateManifest(json) ?: run {
                val error = UpdateState.Error("Could not parse manifest")
                _state.value = error
                return@withContext error
            }
            // GATE: versionCode comparison
            if (manifest.versionCode <= BuildConfig.VERSION_CODE) {
                _state.value = UpdateState.UpToDate
                return@withContext UpdateState.UpToDate
            }
            val available = UpdateState.Available(
                versionName = manifest.versionName,
                versionCode = manifest.versionCode,
                apkUrl = manifest.apkUrl,
                changelog = manifest.changelog
            )
            _state.value = available
            return@withContext available
        } catch (t: Throwable) {
            val error = UpdateState.Error("Network error: ${t.message}")
            _state.value = error
            return@withContext error
        }
    }

    /** Stream APK to cacheDir/update/app.apk with byte progress callbacks. */
    suspend fun downloadApk(apkUrl: String): Result<File> = withContext(Dispatchers.IO) {
        try {
            if (apkUrl.isBlank()) {
                return@withContext Result.failure(Exception("APK URL is blank"))
            }
            val updateDir = File(context.cacheDir, "update").apply { mkdirs() }
            val apkFile = File(updateDir, "app.apk")
            val request = Request.Builder().url(apkUrl).build()
            val response = httpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception("Download failed: ${response.code}"))
            }
            val body = response.body ?: return@withContext Result.failure(Exception("No response body"))
            val totalBytes = body.contentLength()
            var downloadedBytes = 0L
            val buffer = ByteArray(8192)
            FileOutputStream(apkFile).use { out ->
                body.byteStream().use { input ->
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        out.write(buffer, 0, bytesRead)
                        downloadedBytes += bytesRead
                        if (totalBytes > 0) {
                            val progress = ((downloadedBytes * 100) / totalBytes).toInt()
                            _state.value = UpdateState.Downloading(progress)
                        }
                    }
                }
            }
            if (apkFile.length() == 0L) {
                apkFile.delete()
                val error = UpdateState.Error("Download incomplete")
                _state.value = error
                return@withContext Result.failure(Exception("Download incomplete"))
            }
            _state.value = UpdateState.Downloaded
            return@withContext Result.success(apkFile)
        } catch (t: Throwable) {
            val error = UpdateState.Error("Download failed: ${t.message}")
            _state.value = error
            return@withContext Result.failure(t)
        }
    }

    /** Launch install intent via FileProvider URI; handles REQUEST_INSTALL_PACKAGES gate. */
    fun installApk(apkFile: File): Boolean {
        return try {
            val pm = context.packageManager
            if (!pm.canRequestPackageInstalls()) {
                // Caller must launch Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES and resume
                return false
            }
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                apkFile
            )
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            _state.value = UpdateState.Installing
            true
        } catch (t: Throwable) {
            val error = UpdateState.Error("Allow install from this source, then tap Install again")
            _state.value = error
            false
        }
    }

    /** Reset state back to Idle (e.g., after user dismisses error). */
    fun reset() {
        _state.value = UpdateState.Idle
    }
}
