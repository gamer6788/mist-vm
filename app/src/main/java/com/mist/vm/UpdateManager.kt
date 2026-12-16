package com.mist.vm

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val version: String,
    val apkUrl: String,
    val changelog: String
)

sealed class UpdateResult {
    data class Available(val info: UpdateInfo) : UpdateResult()
    object UpToDate : UpdateResult()
    data class Failed(val reason: String) : UpdateResult()
}

object UpdateManager {
    private const val REPO = "gamer6788/mist-vm"

    suspend fun check(): UpdateResult = withContext(Dispatchers.IO) {
        try {
            val url = URL("https://api.github.com/repos/$REPO/releases/latest")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "MistVM/${BuildConfig.VERSION_NAME}")
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            val code = conn.responseCode
            if (code == 404) return@withContext UpdateResult.Failed("No releases published yet")
            if (code != 200) return@withContext UpdateResult.Failed("GitHub returned HTTP $code")
            val json = conn.inputStream.bufferedReader().readText()
            val o = JSONObject(json)
            val tag = o.optString("tag_name").removePrefix("v")
            if (tag.isEmpty()) return@withContext UpdateResult.Failed("Release has no version tag")
            if (!isNewer(tag, BuildConfig.VERSION_NAME)) return@withContext UpdateResult.UpToDate

            val assets = o.optJSONArray("assets") ?: return@withContext UpdateResult.Failed("Release has no assets")
            var apkUrl: String? = null
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.optString("name").endsWith(".apk")) {
                    apkUrl = a.optString("browser_download_url")
                    break
                }
            }
            if (apkUrl.isNullOrEmpty()) return@withContext UpdateResult.Failed("No APK in latest release")

            UpdateResult.Available(
                UpdateInfo(
                    version = tag,
                    apkUrl = apkUrl,
                    changelog = o.optString("body", "Bug fixes and improvements.")
                )
            )
        } catch (e: Exception) {
            android.util.Log.e("MistUpdate", "check failed: ${e.message}")
            UpdateResult.Failed(e.message ?: "Network error")
        }
    }

    private fun isNewer(remote: String, local: String): Boolean {
        return try {
            val r = remote.split(".").map { it.toInt() }
            val l = local.split(".").map { it.toInt() }
            for (i in 0 until maxOf(r.size, l.size)) {
                val rv = r.getOrElse(i) { 0 }
                val lv = l.getOrElse(i) { 0 }
                if (rv > lv) return true
                if (rv < lv) return false
            }
            false
        } catch (_: Throwable) { false }
    }

    suspend fun downloadAndInstall(context: Context, info: UpdateInfo): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.cacheDir, "updates").apply { mkdirs() }
                val apk = File(dir, "mist-vm-${info.version}.apk")
                val conn = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000; readTimeout = 60_000
                    instanceFollowRedirects = true
                }
                conn.inputStream.use { input ->
                    apk.outputStream().use { output -> input.copyTo(output) }
                }
                val uri: Uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    apk
                )
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                true
            } catch (e: Exception) {
                android.util.Log.e("MistUpdate", "download failed: ${e.message}")
                false
            }
        }
}
