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
import androidx.core.content.ContextCompat

class PhoneLauncherActivity : AppCompatActivity() {
    private lateinit var phone: Phone
    private lateinit var grid: GridLayout
    private lateinit var apkInstaller: ApkInstaller

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val phoneId = intent.getStringExtra("phoneId") ?: run { finish(); return }
        phone = PhoneManager(this).list().firstOrNull { it.id == phoneId } ?: run { finish(); return }

        // Register the launcher ONCE — before the activity is STARTED.
        apkInstaller = ApkInstaller(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_gradient)
            setPadding(24, 28, 24, 24)
        }

        root.addView(TextView(this).apply {
            text = phone.name
            textSize = 22f
            setTextColor(ContextCompat.getColor(context, R.color.text_primary))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        root.addView(TextView(this).apply {
            text = "${phone.identity.brand} ${phone.identity.model} · Android ${phone.identity.androidVersion}"
            textSize = 12f
            setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            setPadding(0, 4, 0, 20)
        })

        grid = GridLayout(this).apply { columnCount = 3 }
        val scroll = ScrollView(this).apply {
            addView(grid)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }
        root.addView(scroll)

        root.addView(Button(this).apply {
            text = "  Install APK"
            textSize = 14f
            setTextColor(ContextCompat.getColor(context, R.color.bg_top))
            setBackgroundResource(R.drawable.btn_primary)
            stateListAnimator = null
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (48 * resources.displayMetrics.density).toInt()
            )
            setOnClickListener {
                apkInstaller.pickAndInstall(phone) { refreshApps() }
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
