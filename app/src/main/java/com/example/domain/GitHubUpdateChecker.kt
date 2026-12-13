package com.example.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class GitHubReleaseEntry(
    val tagName: String,
    val releaseName: String,
    val publishedAt: String,
    val releaseNotes: String,
    val releasePageUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long?,
    val isCurrent: Boolean,
    val isNewer: Boolean
)

data class GitHubUpdateInfo(
    val repoSlug: String,
    val currentVersion: String,
    val latestTag: String,
    val releaseName: String,
    val publishedAt: String,
    val releaseNotes: String,
    val releasePageUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long?,
    val isUpdateAvailable: Boolean,
    val releases: List<GitHubReleaseEntry> = emptyList()
)

object GitHubUpdateChecker {

    fun normalizeRepoSlug(rawInput: String): String? {
        val trimmed = rawInput.trim().removeSuffix("/").removeSuffix(".git")
        if (trimmed.isEmpty()) return null

        val pathPart = when {
            trimmed.startsWith("https://github.com/", ignoreCase = true) ->
                trimmed.substringAfter("github.com/")
            trimmed.startsWith("http://github.com/", ignoreCase = true) ->
                trimmed.substringAfter("github.com/")
            trimmed.startsWith("github.com/", ignoreCase = true) ->
                trimmed.substringAfter("github.com/")
            else -> trimmed
        }

        val segments = pathPart.split("/").filter { it.isNotBlank() }
        if (segments.size < 2) return null
        return "${segments[0]}/${segments[1]}"
    }

    suspend fun fetchLatestRelease(
        rawRepoInput: String,
        currentVersionName: String
    ): Result<GitHubUpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val slug = normalizeRepoSlug(rawRepoInput)
                ?: throw IllegalArgumentException("Enter a valid GitHub repository (e.g. username/byahefare or https://github.com/username/byahefare).")

            val listResp = httpGet("https://api.github.com/repos/$slug/releases?per_page=15")
            val releaseEntries: List<GitHubReleaseEntry> = if (listResp.code == 200) {
                val arr = JSONArray(listResp.body)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        if (obj.optBoolean("draft", false)) continue
                        add(parseReleaseEntry(obj, slug, currentVersionName))
                    }
                }
            } else {
                emptyList()
            }

            val latestEntry: GitHubReleaseEntry = if (releaseEntries.isNotEmpty()) {
                val latestResp = httpGet("https://api.github.com/repos/$slug/releases/latest")
                if (latestResp.code == 200) {
                    parseReleaseEntry(JSONObject(latestResp.body), slug, currentVersionName)
                } else {
                    releaseEntries.first()
                }
            } else {
                val latestResp = httpGet("https://api.github.com/repos/$slug/releases/latest")
                when (latestResp.code) {
                    200 -> parseReleaseEntry(JSONObject(latestResp.body), slug, currentVersionName)
                    404 -> throw IllegalStateException("No GitHub Releases published yet for $slug. Run the Build Android APK action first.")
                    else -> throw IllegalStateException("GitHub API returned HTTP ${latestResp.code}.")
                }
            }

            val mergedReleases = if (releaseEntries.isEmpty()) {
                listOf(latestEntry)
            } else {
                releaseEntries
            }

            GitHubUpdateInfo(
                repoSlug = slug,
                currentVersion = currentVersionName,
                latestTag = latestEntry.tagName,
                releaseName = latestEntry.releaseName,
                publishedAt = latestEntry.publishedAt,
                releaseNotes = latestEntry.releaseNotes,
                releasePageUrl = latestEntry.releasePageUrl,
                apkDownloadUrl = latestEntry.apkDownloadUrl,
                apkFileName = latestEntry.apkFileName,
                apkSizeBytes = latestEntry.apkSizeBytes,
                isUpdateAvailable = latestEntry.isNewer,
                releases = mergedReleases
            )
        }
    }

    private fun parseReleaseEntry(
        releaseObj: JSONObject,
        slug: String,
        currentVersionName: String
    ): GitHubReleaseEntry {
        val tagName = releaseObj.optString("tag_name", "").ifBlank { "latest" }
        val releaseName = releaseObj.optString("name", tagName).ifBlank { tagName }
        val publishedAt = releaseObj.optString("published_at", "")
        val notes = releaseObj.optString("body", "").trim()
        val htmlUrl = releaseObj.optString("html_url", "https://github.com/$slug/releases")

        var apkUrl: String? = null
        var apkFileName: String? = null
        var apkSizeBytes: Long? = null
        val assets = releaseObj.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val assetName = asset.optString("name", "")
                if (assetName.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url", "").ifBlank { null }
                    apkFileName = assetName
                    val sz = asset.optLong("size", -1L)
                    if (sz > 0L) apkSizeBytes = sz
                    break
                }
            }
        }

        val cleanCurrent = currentVersionName.trim().removePrefix("v").removePrefix("V")
        val cleanTag = tagName.trim().removePrefix("v").removePrefix("V")
        val isCurrent = cleanTag.equals(cleanCurrent, ignoreCase = true)
        val isNewer = isRemoteNewer(currentVersionName, tagName) || (apkUrl != null && tagName == "latest-apk")

        return GitHubReleaseEntry(
            tagName = tagName,
            releaseName = releaseName,
            publishedAt = publishedAt,
            releaseNotes = notes,
            releasePageUrl = htmlUrl,
            apkDownloadUrl = apkUrl,
            apkFileName = apkFileName,
            apkSizeBytes = apkSizeBytes,
            isCurrent = isCurrent,
            isNewer = isNewer
        )
    }

    internal fun isRemoteNewer(current: String, remoteTag: String): Boolean {
        val cleanCurrent = current.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        val cleanRemote = remoteTag.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        val currentParts = cleanCurrent.split(".").mapNotNull { it.toIntOrNull() }
        val remoteParts = cleanRemote.split(".").mapNotNull { it.toIntOrNull() }
        if (currentParts.isEmpty() || remoteParts.isEmpty()) {
            return cleanRemote.isNotEmpty() && !cleanRemote.equals(cleanCurrent, ignoreCase = true)
        }
        val maxLen = maxOf(currentParts.size, remoteParts.size)
        for (i in 0 until maxLen) {
            val c = currentParts.getOrElse(i) { 0 }
            val r = remoteParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private data class HttpResponse(val code: Int, val body: String)

    private fun httpGet(urlString: String): HttpResponse {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "ByaheFare-Android")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            HttpResponse(code, text)
        } finally {
            conn.disconnect()
        }
    }
}
