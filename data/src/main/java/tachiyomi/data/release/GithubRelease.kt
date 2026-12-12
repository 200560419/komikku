package tachiyomi.data.release

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Contains information about the latest release from GitHub.
 */
@Serializable
data class GithubRelease(
    @SerialName("tag_name")
    val version: String,
    // KMK-ZAIMANHUA-SHELF -->
    @SerialName("body")
    private val rawInfo: String? = null,
    // KMK-ZAIMANHUA-SHELF <--
    @SerialName("html_url")
    val releaseLink: String,
    @SerialName("assets")
    val assets: List<GitHubAsset>,
    // KMK -->
    @SerialName("prerelease")
    val preRelease: Boolean = false,
    @SerialName("draft")
    val draft: Boolean = false,
    // KMK <--
) {
    // KMK-ZAIMANHUA-SHELF -->
    val info: String
        get() = rawInfo.orEmpty()
    // KMK-ZAIMANHUA-SHELF <--
}

/**
 * Asset class containing asset name and download url.
 */
@Serializable
data class GitHubAsset(
    val name: String,
    @SerialName("browser_download_url")
    val downloadLink: String,
)
