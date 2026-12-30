package app.bouffetrack.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import app.bouffetrack.BuildConfig
import app.bouffetrack.domain.model.GitHubReleaseInfo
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
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

sealed interface ApkDownloadState {
    data object Idle : ApkDownloadState
    data class Downloading(
        val tagName: String,
        val progressPercent: Int,
        val downloadedMb: Float,
        val totalMb: Float
    ) : ApkDownloadState

    data class ReadyToInstall(
        val tagName: String,
        val apkFile: File,
        val needsUnknownSourcesPermission: Boolean = false
    ) : ApkDownloadState

    data class Error(val message: String) : ApkDownloadState
}

@Singleton
class ApkInAppUpdater @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val okHttp = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    private val _state = MutableStateFlow<ApkDownloadState>(ApkDownloadState.Idle)
    val state: StateFlow<ApkDownloadState> = _state.asStateFlow()

    suspend fun downloadAndTriggerInstall(release: GitHubReleaseInfo) {
        val url = release.apkDownloadUrl
        if (url.isNullOrBlank()) {
            _state.value = ApkDownloadState.Error("Aucun fichier APK trouvé dans la release ${release.tagName}.")
            return
        }
        if (_state.value is ApkDownloadState.Downloading) return

        _state.value = ApkDownloadState.Downloading(
            tagName = release.tagName,
            progressPercent = 0,
            downloadedMb = 0f,
            totalMb = 0f
        )

        val result = withContext(Dispatchers.IO) {
            runCatching {
                val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
                // Clean old cached APKs
                updatesDir.listFiles()?.forEach { it.delete() }

                val tempFile = File(updatesDir, "bouffetrack-${release.tagName}.apk.part")
                val finalFile = File(updatesDir, "bouffetrack-${release.tagName}.apk")

                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "BouffetrackAndroid/${BuildConfig.VERSION_NAME}")
                    .header("Accept", "application/octet-stream")
                    .build()

                okHttp.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("Téléchargement refusé par GitHub (HTTP ${response.code}).")
                    }
                    val body = response.body ?: error("Réponse vide lors du téléchargement.")
                    val totalBytes = body.contentLength().coerceAtLeast(0L)
                    val totalMb = totalBytes / (1024f * 1024f)

                    var downloaded = 0L
                    var lastReportedPct = -1

                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                val pct = if (totalBytes > 0) {
                                    ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                } else {
                                    0
                                }
                                if (pct != lastReportedPct) {
                                    lastReportedPct = pct
                                    _state.value = ApkDownloadState.Downloading(
                                        tagName = release.tagName,
                                        progressPercent = pct,
                                        downloadedMb = downloaded / (1024f * 1024f),
                                        totalMb = totalMb
                                    )
                                }
                            }
                            output.flush()
                        }
                    }
                }

                if (finalFile.exists()) finalFile.delete()
                check(tempFile.renameTo(finalFile)) { "Impossible de finaliser le fichier de mise à jour." }
                finalFile
            }
        }

        result.onSuccess { apkFile ->
            val canInstall = canRequestPackageInstalls()
            _state.value = ApkDownloadState.ReadyToInstall(
                tagName = release.tagName,
                apkFile = apkFile,
                needsUnknownSourcesPermission = !canInstall
            )
            if (canInstall) {
                launchSystemInstaller(apkFile)
            }
        }.onFailure { err ->
            _state.value = ApkDownloadState.Error(
                err.message ?: "Erreur pendant le téléchargement de la mise à jour."
            )
        }
    }

    fun canRequestPackageInstalls(): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun installDownloadedApk() {
        val current = _state.value as? ApkDownloadState.ReadyToInstall ?: return
        if (!canRequestPackageInstalls()) {
            _state.value = current.copy(needsUnknownSourcesPermission = true)
            openInstallPermissionSettings()
            return
        }
        _state.value = current.copy(needsUnknownSourcesPermission = false)
        launchSystemInstaller(current.apkFile)
    }

    fun reset() {
        _state.value = ApkDownloadState.Idle
    }

    private fun launchSystemInstaller(apkFile: File) {
        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }
}
