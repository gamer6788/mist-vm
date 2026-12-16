package com.mist.vm

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class ApkInstaller(private val activity: AppCompatActivity) {
    private var phone: Phone? = null
    private var onDone: (() -> Unit)? = null

    private val launcher: ActivityResultLauncher<Intent> =
        activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == android.app.Activity.RESULT_OK) {
                result.data?.data?.let { uri ->
                    val apk = copyApk(uri)
                    val p = phone
                    if (apk != null && p != null) {
                        val ok = ContainerEngine.installApk(apk.absolutePath, p.userId)
                        if (ok) onDone?.invoke()
                        else Toast.makeText(activity, "Container not wired yet — install skipped", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }

    fun pickAndInstall(p: Phone, done: () -> Unit) {
        phone = p
        onDone = done
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/vnd.android.package-archive"
        }
        launcher.launch(intent)
    }

    private fun copyApk(uri: Uri): File? {
        return try {
            val name = queryName(uri) ?: "app_${System.currentTimeMillis()}.apk"
            val dest = File(activity.filesDir, "apks/$name")
            dest.parentFile?.mkdirs()
            activity.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
            dest
        } catch (e: Exception) {
            null
        }
    }

    private fun queryName(uri: Uri): String? {
        return activity.contentResolver.query(uri, null, null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) c.getString(idx) else null
            } else null
        }
    }
}
