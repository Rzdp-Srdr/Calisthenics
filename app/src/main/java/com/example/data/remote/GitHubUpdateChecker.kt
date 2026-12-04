package com.example.data.remote

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed class UpdateCheckOutcome {
    data class UpToDate(val currentVersion: String) : UpdateCheckOutcome()
    data class UpdateAvailable(
        val latestVersion: String,
        val apkDownloadUrl: String,
        val releaseNotes: String,
        val releasePageUrl: String
    ) : UpdateCheckOutcome()
    data class NoReleasesYet(val currentVersion: String) : UpdateCheckOutcome()
    data class Error(val message: String) : UpdateCheckOutcome()
}

object GitHubUpdateChecker {
    const val DEFAULT_REPO_SLUG = "Rzdp-Srdr/Calisthenics"

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    suspend fun checkLatestRelease(repoSlug: String = DEFAULT_REPO_SLUG): UpdateCheckOutcome =
        withContext(Dispatchers.IO) {
            val cleanSlug = repoSlug.trim().removePrefix("https://github.com/").trim('/')
                .ifBlank { DEFAULT_REPO_SLUG }
            val currentVersion = BuildConfig.VERSION_NAME.trim().ifBlank { "1.0" }
            try {
                val latestReq = Request.Builder()
                    .url("https://api.github.com/repos/$cleanSlug/releases/latest")
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "AICalisthenicsTutor/${currentVersion}")
                    .build()

                client.newCall(latestReq).execute().use { resp ->
                    if (resp.code == 404) {
                        // Fallback check /releases?per_page=1 in case only pre-releases exist
                        return@withContext checkReleasesFallback(cleanSlug, currentVersion)
                    }
                    if (!resp.isSuccessful) {
                        return@withContext UpdateCheckOutcome.Error("GitHub check returned HTTP ${resp.code}")
                    }
                    val body = resp.body?.string().orEmpty()
                    if (body.isBlank()) return@withContext UpdateCheckOutcome.NoReleasesYet(currentVersion)
                    return@withContext parseReleaseJson(JSONObject(body), currentVersion, cleanSlug)
                }
            } catch (e: Exception) {
                UpdateCheckOutcome.Error(e.localizedMessage ?: "Unable to reach GitHub right now")
            }
        }

    private fun checkReleasesFallback(cleanSlug: String, currentVersion: String): UpdateCheckOutcome {
        val listReq = Request.Builder()
            .url("https://api.github.com/repos/$cleanSlug/releases?per_page=1")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "AICalisthenicsTutor/${currentVersion}")
            .build()
        return client.newCall(listReq).execute().use { resp ->
            if (!resp.isSuccessful) {
                return@use UpdateCheckOutcome.NoReleasesYet(currentVersion)
            }
            val body = resp.body?.string().orEmpty()
            val arr = try { JSONArray(body) } catch (_: Exception) { JSONArray() }
            if (arr.length() == 0) {
                UpdateCheckOutcome.NoReleasesYet(currentVersion)
            } else {
                parseReleaseJson(arr.getJSONObject(0), currentVersion, cleanSlug)
            }
        }
    }

    private fun parseReleaseJson(
        obj: JSONObject,
        currentVersion: String,
        cleanSlug: String
    ): UpdateCheckOutcome {
        val rawTag = obj.optString("tag_name", "").ifBlank { obj.optString("name", "") }
        val latestClean = normalizeVersion(rawTag)
        if (latestClean.isBlank()) {
            return UpdateCheckOutcome.NoReleasesYet(currentVersion)
        }
        if (compareSemver(latestClean, normalizeVersion(currentVersion)) <= 0) {
            return UpdateCheckOutcome.UpToDate(currentVersion)
        }
        val htmlUrl = obj.optString("html_url", "https://github.com/$cleanSlug/releases")
        var apkUrl = ""
        val assets = obj.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val assetName = asset.optString("name", "")
                val dlUrl = asset.optString("browser_download_url", "")
                if (assetName.endsWith(".apk", ignoreCase = true) && dlUrl.startsWith("https://")) {
                    apkUrl = dlUrl
                    break
                }
            }
        }
        val finalUrl = apkUrl.ifBlank { htmlUrl }
        val notes = obj.optString("body", "New APK update available on GitHub Releases.")
            .trim()
            .take(500)
            .ifBlank { "New APK update available on GitHub Releases." }
        return UpdateCheckOutcome.UpdateAvailable(
            latestVersion = rawTag.ifBlank { latestClean },
            apkDownloadUrl = finalUrl,
            releaseNotes = notes,
            releasePageUrl = htmlUrl
        )
    }

    fun normalizeVersion(raw: String): String {
        return raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .replace(Regex("[^0-9.]"), "")
            .trim('.')
    }

    fun compareSemver(a: String, b: String): Int {
        val aParts = a.split(".").map { it.toIntOrNull() ?: 0 }
        val bParts = b.split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(aParts.size, bParts.size)
        for (i in 0 until maxLen) {
            val av = aParts.getOrElse(i) { 0 }
            val bv = bParts.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }
}
