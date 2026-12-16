package com.mist.vm

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var manager: PhoneManager
    private lateinit var adapter: PhoneAdapter
    private lateinit var emptyView: TextView

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        manager = PhoneManager(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_gradient)
            setPadding(dp(20), dp(28), dp(20), dp(20))
        }

        // Header row: icon + title + version pill
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_phone)
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
        })
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleCol.addView(TextView(this).apply {
            text = "Mist VM"
            textSize = 24f
            setTextColor(ContextCompat.getColor(context, R.color.text_primary))
            setTypeface(typeface, Typeface.BOLD)
        })
        titleCol.addView(TextView(this).apply {
            text = "Virtual phone container"
            textSize = 12f
            setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
        })
        header.addView(titleCol)

        val versionPill = TextView(this).apply {
            text = "v${BuildConfig.VERSION_NAME}"
            textSize = 11f
            setTextColor(ContextCompat.getColor(context, R.color.accent))
            setBackgroundResource(R.drawable.pill_bg)
            setPadding(dp(10), dp(4), dp(10), dp(4))
        }
        header.addView(versionPill)

        root.addView(header)
        root.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(1, dp(20))
        })

        // Recycler
        val recycler = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
            clipToPadding = false
        }
        root.addView(recycler)

        // Empty state
        emptyView = TextView(this).apply {
            text = "No phones yet.\nTap below to create your first virtual phone."
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            setPadding(dp(16), dp(40), dp(16), dp(40))
        }
        root.addView(emptyView)

        // Buttons
        val newBtn = Button(this).apply {
            text = "  +  New Phone"
            textSize = 15f
            setTextColor(ContextCompat.getColor(context, R.color.bg_top))
            setTypeface(typeface, Typeface.BOLD)
            setBackgroundResource(R.drawable.btn_primary)
            stateListAnimator = null
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52)
            ).apply { topMargin = dp(12) }
            setOnClickListener { showNewPhoneDialog() }
        }
        root.addView(newBtn)

        val updateBtn = Button(this).apply {
            text = "Check for updates"
            textSize = 13f
            setTextColor(ContextCompat.getColor(context, R.color.accent))
            setBackgroundResource(R.drawable.btn_ghost)
            stateListAnimator = null
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(44)
            ).apply { topMargin = dp(10) }
            setOnClickListener {
                lifecycleScope.launch { checkForUpdates(silent = false) }
            }
        }
        root.addView(updateBtn)

        setContentView(root)
        adapter = PhoneAdapter(manager, this::refresh)
        recycler.adapter = adapter
        refresh()

        lifecycleScope.launch { checkForUpdates(silent = true) }
    }

    private suspend fun checkForUpdates(silent: Boolean) {
        when (val result = UpdateManager.check()) {
            is UpdateResult.UpToDate -> {
                if (!silent) Toast.makeText(this, "v${BuildConfig.VERSION_NAME} is the latest", Toast.LENGTH_SHORT).show()
            }
            is UpdateResult.Failed -> {
                if (!silent) Toast.makeText(this, "Update check failed: ${result.reason}", Toast.LENGTH_LONG).show()
            }
            is UpdateResult.Available -> {
                val info = result.info
                AlertDialog.Builder(this)
                    .setTitle("Update available: v${info.version}")
                    .setMessage("You have v${BuildConfig.VERSION_NAME}\n\n${info.changelog}")
                    .setPositiveButton("Install") { _, _ ->
                        lifecycleScope.launch {
                            val ok = UpdateManager.downloadAndInstall(this@MainActivity, info)
                            if (!ok) Toast.makeText(this@MainActivity, "Download failed", Toast.LENGTH_LONG).show()
                        }
                    }
                    .setNegativeButton("Later", null)
                    .show()
            }
        }
    }

    private fun refresh() {
        val list = manager.list()
        adapter.setPhones(list)
        emptyView.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showNewPhoneDialog() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(16), dp(24), 0)
        }
        val name = EditText(this).apply { hint = "Phone name" }
        val brand = EditText(this).apply { hint = "Brand (Xiaomi)" }
        val model = EditText(this).apply { hint = "Model (22101316G)" }
        val version = EditText(this).apply { hint = "Android version (13)" }
        listOf(name, brand, model, version).forEach { box.addView(it) }

        AlertDialog.Builder(this)
            .setTitle("Create Virtual Phone")
            .setView(box)
            .setPositiveButton("Create") { _, _ ->
                val identity = DeviceIdentity(
                    brand = brand.text.toString().ifBlank { "Xiaomi" },
                    model = model.text.toString().ifBlank { "22101316G" },
                    manufacturer = brand.text.toString().ifBlank { "Xiaomi" },
                    androidVersion = version.text.toString().ifBlank { "13" },
                    sdk = version.text.toString().toIntOrNull()?.let { it + 20 } ?: 33
                )
                manager.create(name.text.toString().ifBlank { "Phone" }, identity)
                refresh()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}

class PhoneAdapter(
    private val manager: PhoneManager,
    private val onChanged: () -> Unit
) : RecyclerView.Adapter<PhoneAdapter.VH>() {

    private var phones: List<Phone> = emptyList()
    private val density by lazy { 1f }

    fun setPhones(list: List<Phone>) { phones = list; notifyDataSetChanged() }

    private fun dp(ctx: android.content.Context, v: Int): Int =
        (v * ctx.resources.displayMetrics.density).toInt()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val ctx = parent.context
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.card_bg)
            setPadding(dp(ctx, 20), dp(ctx, 18), dp(ctx, 20), dp(ctx, 18))
            layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(ctx, 14) }
        }
        return VH(card)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val phone = phones[position]
        holder.bind(phone)
    }

    override fun getItemCount() = phones.size

    inner class VH(itemView: LinearLayout) : RecyclerView.ViewHolder(itemView) {
        val ctx = itemView.context
        val name = TextView(ctx).apply {
            textSize = 17f
            setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
            setTypeface(typeface, Typeface.BOLD)
        }
        val brandPill = TextView(ctx).apply {
            textSize = 11f
            setTextColor(ContextCompat.getColor(ctx, R.color.accent))
            setBackgroundResource(R.drawable.pill_bg)
            setPadding(dp(ctx, 10), dp(ctx, 3), dp(ctx, 10), dp(ctx, 3))
        }
        val versionPill = TextView(ctx).apply {
            textSize = 11f
            setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
            setBackgroundResource(R.drawable.pill_bg)
            setPadding(dp(ctx, 10), dp(ctx, 3), dp(ctx, 10), dp(ctx, 3))
        }
        val open = Button(ctx).apply {
            text = "Open"
            textSize = 13f
            setTextColor(ContextCompat.getColor(ctx, R.color.bg_top))
            setBackgroundResource(R.drawable.btn_primary)
            stateListAnimator = null
        }
        val edit = Button(ctx).apply {
            text = "Edit"
            textSize = 13f
            setTextColor(ContextCompat.getColor(ctx, R.color.accent))
            setBackgroundResource(R.drawable.btn_ghost)
            stateListAnimator = null
        }
        val clone = Button(ctx).apply {
            text = "Clone"
            textSize = 13f
            setTextColor(ContextCompat.getColor(ctx, R.color.accent))
            setBackgroundResource(R.drawable.btn_ghost)
            stateListAnimator = null
        }
        val delete = Button(ctx).apply {
            text = "Delete"
            textSize = 13f
            setTextColor(ContextCompat.getColor(ctx, R.color.danger))
            setBackgroundResource(R.drawable.btn_ghost)
            stateListAnimator = null
        }

        init {
            itemView.addView(name)

            val pillsRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(ctx, 8), 0, dp(ctx, 12))
            }
            pillsRow.addView(brandPill)
            pillsRow.addView(View(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(dp(ctx, 6), 1)
            })
            pillsRow.addView(versionPill)
            itemView.addView(pillsRow)

            val btnRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            val buttons = listOf(open, edit, clone, delete)
            buttons.forEachIndexed { idx, b ->
                btnRow.addView(b.apply {
                    layoutParams = LinearLayout.LayoutParams(0, dp(ctx, 42), 1f).apply {
                        if (idx > 0) marginStart = dp(ctx, 6)
                    }
                })
            }
            itemView.addView(btnRow)
        }

        fun bind(phone: Phone) {
            name.text = phone.name
            brandPill.text = "${phone.identity.brand} ${phone.identity.model}".trim()
            versionPill.text = "Android ${phone.identity.androidVersion}"

            open.setOnClickListener {
                val i = Intent(ctx, PhoneLauncherActivity::class.java)
                i.putExtra("phoneId", phone.id)
                ctx.startActivity(i)
            }
            edit.setOnClickListener {
                val box = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(ctx, 24), dp(ctx, 16), dp(ctx, 24), 0)
                }
                val brand = EditText(ctx).apply { setText(phone.identity.brand) }
                val model = EditText(ctx).apply { setText(phone.identity.model) }
                val ver = EditText(ctx).apply { setText(phone.identity.androidVersion) }
                box.addView(EditText(ctx).apply { setText(phone.name) })
                box.addView(brand); box.addView(model); box.addView(ver)
                AlertDialog.Builder(ctx).setTitle("Edit ${phone.name}").setView(box)
                    .setPositiveButton("Save") { _, _ ->
                        phone.identity.brand = brand.text.toString()
                        phone.identity.model = model.text.toString()
                        phone.identity.androidVersion = ver.text.toString()
                        manager.update(phone)
                        onChanged()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            clone.setOnClickListener {
                manager.clone(phone); onChanged()
            }
            delete.setOnClickListener {
                AlertDialog.Builder(ctx)
                    .setTitle("Delete ${phone.name}?")
                    .setMessage("This removes the virtual phone and all its apps.")
                    .setPositiveButton("Delete") { _, _ -> manager.delete(phone); onChanged() }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        }

        private fun dp(ctx: android.content.Context, v: Int): Int =
            (v * ctx.resources.displayMetrics.density).toInt()
    }
}
