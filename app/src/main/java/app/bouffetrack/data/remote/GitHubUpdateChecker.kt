package app.bouffetrack.data.remote

import app.bouffetrack.BuildConfig
import app.bouffetrack.domain.model.GitHubReleaseInfo
import app.bouffetrack.domain.util.SemVerComparator
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String,
    val name: String? = null,
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String,
    val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
private data class GitHubAssetDto(
    val name: String,
    @SerialName("browser_download_url") val browserDownloadUrl: String
)

@Singleton
class GitHubUpdateChecker @Inject constructor(
    private val httpClient: HttpClient
) {
    suspend fun checkLatestRelease(
        ownerAndRepo: String,
        currentVersion: String = BuildConfig.VERSION_NAME
    ): Result<GitHubReleaseInfo> = runCatching {
        val repo = ownerAndRepo.trim()
        require(repo.contains("/")) {
            "Configure le dépôt GitHub au format utilisateur/depot dans les réglages."
        }
        val response = httpClient.get("https://api.github.com/repos/$repo/releases/latest") {
            header(HttpHeaders.Accept, "application/vnd.github+json")
            header(HttpHeaders.UserAgent, "BouffetrackAndroid/$currentVersion")
        }
        if (!response.status.isSuccess()) {
            throw IllegalStateException("Impossible de lire les releases GitHub (HTTP ${response.status.value}).")
        }
        val dto = response.body<GitHubReleaseDto>()
        val apkAsset = dto.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
        GitHubReleaseInfo(
            tagName = dto.tagName,
            title = dto.name?.takeIf { it.isNotBlank() } ?: dto.tagName,
            releaseNotes = dto.body.orEmpty(),
            apkDownloadUrl = apkAsset?.browserDownloadUrl,
            htmlUrl = dto.htmlUrl,
            isNewerThanCurrent = SemVerComparator.isNewer(dto.tagName, currentVersion)
        )
    }
}
