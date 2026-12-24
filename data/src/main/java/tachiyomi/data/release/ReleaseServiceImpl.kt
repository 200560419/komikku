package tachiyomi.data.release

import android.os.Build
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.await
import eu.kanade.tachiyomi.network.parseAs
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.CacheControl
import okhttp3.Headers
import okhttp3.Response
import tachiyomi.domain.release.interactor.GetApplicationRelease
import tachiyomi.domain.release.model.Release
import tachiyomi.domain.release.service.ReleaseService
import java.io.IOException

class ReleaseServiceImpl(
    private val networkService: NetworkHelper,
    private val json: Json,
) : ReleaseService {

    override suspend fun latest(arguments: GetApplicationRelease.Arguments): Release? {
        // KMK-ZAIMANHUA-SHELF -->
        val release = if (!arguments.isPreview) {
            fetchStaticManifest(arguments.repository)
        } else {
            null
        } ?: fetchLatestFromApi(arguments.repository)
        // KMK-ZAIMANHUA-SHELF <--

        val downloadLink = getDownloadLink(release = release, isFoss = arguments.isFoss) ?: return null

        return Release(
            version = release.version,
            info = release.info.substringBeforeLast("<!-->").replace(gitHubUsernameMentionRegex) { mention ->
                "[${mention.value}](https://github.com/${mention.value.substring(1)})"
            },
            releaseLink = release.releaseLink,
            downloadLink = downloadLink,
        )
    }

    // KMK -->
    override suspend fun releaseNotes(arguments: GetApplicationRelease.Arguments): List<Release> {
        // KMK-ZAIMANHUA-SHELF -->
        val releases = if (!arguments.isPreview) {
            fetchStaticManifest(arguments.repository)?.let(::listOf)
        } else {
            null
        } ?: fetchReleasesFromApi(arguments.repository)
        // KMK-ZAIMANHUA-SHELF <--

        return releases.mapNotNull { release ->
            val downloadLink = getDownloadLink(release = release, isFoss = arguments.isFoss) ?: return@mapNotNull null

            Release(
                version = release.version,
                info = release.info.replace(gitHubUsernameMentionRegex) { mention ->
                    "[${mention.value}](https://github.com/${mention.value.substring(1)})"
                }
                    .substringBeforeLast("<!-->")
                    // KMK -->
                    .replace(getHubDownloadBadgeRegex, "")
                    .replace(gitHubCommitsCompareRegex) { matchResult ->
                        val owner = matchResult.groups["owner"]!!.value
                        val repo = matchResult.groups["repo"]!!.value
                        val from = matchResult.groups["from"]!!.value
                        val to = matchResult.groups["to"]!!.value
                        "[$owner/$repo@$from...$to](https://github.com/$owner/$repo/compare/$from...$to)"
                    },
                // KMK <--
                releaseLink = release.releaseLink,
                downloadLink = downloadLink,
                // KMK -->
                preRelease = release.preRelease,
                draft = release.draft,
                // KMK <--
            )
        }
    }
    // KMK <--

    // KMK-ZAIMANHUA-SHELF -->
    private suspend fun fetchStaticManifest(repository: String): GithubRelease? {
        val request = GET(
            url = "https://github.com/$repository/releases/latest/download/update.json",
            headers = STATIC_MANIFEST_HEADERS,
            cache = CacheControl.FORCE_NETWORK,
        )
        return networkService.client.newCall(request).await().use { response ->
            when {
                response.isSuccessful -> with(json) { response.parseAs<GithubRelease>() }
                response.code == 404 -> null
                else -> throw IOException("HTTP error ${response.code} while fetching update.json")
            }
        }
    }

    private suspend fun fetchLatestFromApi(repository: String): GithubRelease {
        val request = GET(
            url = "https://api.github.com/repos/$repository/releases/latest",
            headers = GITHUB_API_HEADERS,
            cache = CacheControl.FORCE_NETWORK,
        )
        return networkService.client.newCall(request).await().use { response ->
            if (!response.isSuccessful) throw apiError(response)
            with(json) { response.parseAs<GithubRelease>() }
        }
    }

    private suspend fun fetchReleasesFromApi(repository: String): List<GithubRelease> {
        val request = GET(
            url = "https://api.github.com/repos/$repository/releases",
            headers = GITHUB_API_HEADERS,
            cache = CacheControl.FORCE_NETWORK,
        )
        return networkService.client.newCall(request).await().use { response ->
            if (!response.isSuccessful) throw apiError(response)
            with(json) { response.parseAs<List<GithubRelease>>() }
        }
    }

    private fun apiError(response: Response): IOException {
        val code = response.code
        val remaining = response.header("X-RateLimit-Remaining")
        val resetEpochSeconds = response.header("X-RateLimit-Reset")
        val errorMessage = runCatching {
            val body = response.body.string()
            if (body.isBlank()) {
                null
            } else {
                json.parseToJsonElement(body).jsonObject["message"]?.jsonPrimitive?.contentOrNull
            }
        }.getOrNull()

        val isRateLimited = code == 403 && (
            remaining == "0" ||
                errorMessage?.contains("rate limit", ignoreCase = true) == true
            )

        val message = when {
            isRateLimited -> {
                val resetSuffix = resetEpochSeconds?.toLongOrNull()?.let { " (reset at epoch $it)" }.orEmpty()
                "HTTP error 403 (GitHub API Rate Limit exceeded$resetSuffix)"
            }
            !errorMessage.isNullOrBlank() -> "HTTP error $code ($errorMessage)"
            else -> "HTTP error $code"
        }
        return IOException(message)
    }
    // KMK-ZAIMANHUA-SHELF <--

    private fun getDownloadLink(release: GithubRelease, isFoss: Boolean): String? {
        val map = release.assets.associate { asset ->
            BUILD_TYPES.find { "-$it" in asset.name } to asset.downloadLink
        }

        return if (!isFoss) {
            map[Build.SUPPORTED_ABIS[0]] ?: map[null]
        } else {
            map[FOSS]
        }
    }

    companion object {
        private const val FOSS = "foss"
        private val BUILD_TYPES = listOf(FOSS, "arm64-v8a", "armeabi-v7a", "x86_64", "x86")

        // KMK-ZAIMANHUA-SHELF -->
        private const val UPDATER_USER_AGENT = "Komikku-Updater"

        private val STATIC_MANIFEST_HEADERS = Headers.Builder()
            .add("Accept", "application/json")
            .add("User-Agent", UPDATER_USER_AGENT)
            .build()

        private val GITHUB_API_HEADERS = Headers.Builder()
            .add("Accept", "application/vnd.github+json")
            .add("X-GitHub-Api-Version", "2022-11-28")
            .add("User-Agent", UPDATER_USER_AGENT)
            .build()
        // KMK-ZAIMANHUA-SHELF <--

        /**
         * Regular expression that matches a mention to a valid GitHub username, like it's
         * done in GitHub Flavored Markdown. It follows these constraints:
         *
         * - Alphanumeric with single hyphens (no consecutive hyphens)
         * - Cannot begin or end with a hyphen
         * - Max length of 39 characters
         *
         * Convert '(@cuong-tran)' to '([@cuong-tran](https://github.com/cuong-tran))'
         *
         * Reference: https://stackoverflow.com/a/30281147
         */
        private val gitHubUsernameMentionRegex = """\B@([a-z0-9](?:-(?=[a-z0-9])|[a-z0-9]){0,38}(?<=[a-z0-9]))"""
            .toRegex(RegexOption.IGNORE_CASE)

        // KMK -->
        private val getHubDownloadBadgeRegex = """\[!\[GitHub downloads]\(.*\)]\(.*\)"""
            .toRegex(RegexOption.IGNORE_CASE)

        /**
         * Convert from: https://github.com/komikku-app/komikku/compare/23d862d17...48fb4a2e6
         * to: [komikku-app/komikku@23d862d17...48fb4a2e6](https://github.com/komikku-app/komikku/compare/23d862d17...48fb4a2e6)
         */
        private val gitHubCommitsCompareRegex = """(\[[^]]+]\()?https://github\.com/(?<owner>[^/]+)/(?<repo>[^/]+)/compare/(?<from>[0-9a-f.rv]+)\.\.\.(?<to>[0-9a-f.rv]+)\)?"""
            .toRegex(RegexOption.IGNORE_CASE)
        // KMK <--
    }
}
