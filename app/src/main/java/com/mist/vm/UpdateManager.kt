package com.mist.vm

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
    private const val APK_NAME = "MistVM-release.apk"

    // Update check: follow github.com/<repo>/releases/latest WITHOUT following the
    // 302 redirect. The Location header contains "/releases/tag/vX.Y.Z".
    // This is NOT the REST API — no 60/hour rate limit.
    suspend fun check(): UpdateResult = withContext(Dispatchers.IO) {
        try {
            val url = URL("https://github.com/$REPO/releases/latest")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "MistVM/${BuildConfig.VERSION_NAME}")
                connectTimeout = 10_000
                readTimeout = 10_000
            }

            val code = conn.responseCode

            // GitHub returns 302 with Location: https://github.com/.../releases/tag/v1.0.5
            if (code !in 300..399) {
                return@withContext UpdateResult.Failed(
                    if (code == 404) "No releases published yet"
                    else "GitHub returned HTTP $code"
                )
            }

            val location = conn.getHeaderField("Location")
                ?: return@withContext UpdateResult.Failed("GitHub did not redirect to a tag")
            conn.disconnect()

            val tag = location.substringAfterLast("/releases/tag/", "")
            if (tag.isEmpty()) {
                return@withContext UpdateResult.Failed("Could not read version from redirect")
            }
            val version = tag.removePrefix("v")

            if (!isNewer(version, BuildConfig.VERSION_NAME)) {
                return@withContext UpdateResult.UpToDate
            }

            // Direct download permalink — always resolves to the latest release's asset.
            val apkUrl = "https://github.com/$REPO/releases/latest/download/$APK_NAME"

            UpdateResult.Available(
                UpdateInfo(
                    version = version,
                    apkUrl = apkUrl,
                    changelog = "Bug fixes and improvements."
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
                    connectTimeout = 15_000
                    readTimeout = 60_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "MistVM/${BuildConfig.VERSION_NAME}")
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
