package com.mist.vm

import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class PhoneLauncherActivity : AppCompatActivity() {
    private lateinit var phone: Phone
    private lateinit var grid: GridLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val phoneId = intent.getStringExtra("phoneId") ?: run { finish(); return }
        phone = PhoneManager(this).list().firstOrNull { it.id == phoneId } ?: run { finish(); return }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }
        root.addView(TextView(this).apply {
            text = "${phone.name}\n${phone.identity.brand} ${phone.identity.model} · Android ${phone.identity.androidVersion}"
            textSize = 16f
        })

        grid = GridLayout(this).apply { columnCount = 3 }
        val scroll = ScrollView(this).apply {
            addView(grid)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        root.addView(scroll)

        root.addView(Button(this).apply {
            text = "Install APK"
            setOnClickListener {
                ApkInstaller(this@PhoneLauncherActivity).pickAndInstall(phone) { refreshApps() }
            }
        })

        setContentView(root)
        refreshApps()
    }

    private fun refreshApps() {
        grid.removeAllViews()
        val apps: List<String> = try { ContainerEngine.getInstalledApps(phone.userId) }
        catch (_: Throwable) { emptyList() }
        apps.forEach { pkg ->
            grid.addView(Button(this).apply {
                text = pkg
                setOnClickListener {
                    try {
                        ContainerEngine.applyIdentity(phone.identity, phone.userId)
                        val ok = ContainerEngine.launchApp(pkg, phone.userId)
                        if (!ok) Toast.makeText(this@PhoneLauncherActivity, "Container not wired yet", Toast.LENGTH_LONG).show()
                    } catch (e: Throwable) {
                        Toast.makeText(this@PhoneLauncherActivity, "Launch failed: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            })
        }
    }
}
