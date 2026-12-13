package com.example.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class GitHubUpdateInfo(
    val repoSlug: String,
    val currentVersion: String,
    val latestTag: String,
    val releaseName: String,
    val publishedAt: String,
    val releaseNotes: String,
    val releasePageUrl: String,
    val apkDownloadUrl: String?,
    val isUpdateAvailable: Boolean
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

            val latestUrl = "https://api.github.com/repos/$slug/releases/latest"
            val response = httpGet(latestUrl)

            val releaseObj: JSONObject = if (response.code == 200) {
                JSONObject(response.body)
            } else if (response.code == 404) {
                // Fall back to releases list (covers pre-releases / non-latest tags)
                val listResp = httpGet("https://api.github.com/repos/$slug/releases?per_page=1")
                if (listResp.code == 200) {
                    val arr = JSONArray(listResp.body)
                    if (arr.length() > 0) {
                        arr.getJSONObject(0)
                    } else {
                        throw IllegalStateException("No GitHub Releases published yet for $slug. Run the Build Android APK action first.")
                    }
                } else {
                    throw IllegalStateException("Repository \"$slug\" not found or has no public releases (HTTP ${listResp.code}).")
                }
            } else {
                throw IllegalStateException("GitHub API returned HTTP ${response.code}.")
            }

            val tagName = releaseObj.optString("tag_name", "").ifBlank { "latest" }
            val releaseName = releaseObj.optString("name", tagName).ifBlank { tagName }
            val publishedAt = releaseObj.optString("published_at", "")
            val notes = releaseObj.optString("body", "").trim()
            val htmlUrl = releaseObj.optString("html_url", "https://github.com/$slug/releases")

            var apkUrl: String? = null
            val assets = releaseObj.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val assetName = asset.optString("name", "")
                    if (assetName.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url", "").ifBlank { null }
                        break
                    }
                }
            }

            val isNewer = isRemoteNewer(currentVersionName, tagName) || apkUrl != null && tagName == "latest-apk"

            GitHubUpdateInfo(
                repoSlug = slug,
                currentVersion = currentVersionName,
                latestTag = tagName,
                releaseName = releaseName,
                publishedAt = publishedAt,
                releaseNotes = notes,
                releasePageUrl = htmlUrl,
                apkDownloadUrl = apkUrl,
                isUpdateAvailable = isNewer
            )
        }
    }

    internal fun isRemoteNewer(current: String, remoteTag: String): Boolean {
        val cleanCurrent = current.trim().removePrefix("v").removePrefix("V")
        val cleanRemote = remoteTag.trim().removePrefix("v").removePrefix("V")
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
