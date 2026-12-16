package com.mist.vm

import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var manager: PhoneManager
    private lateinit var adapter: PhoneAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        manager = PhoneManager(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }
        root.addView(TextView(this).apply {
            text = "Mist VM v${BuildConfig.VERSION_NAME}"
            textSize = 22f
        })

        val recycler = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        root.addView(recycler)

        root.addView(Button(this).apply {
            text = "+ New Phone"
            setOnClickListener { showNewPhoneDialog() }
        })

        root.addView(Button(this).apply {
            text = "Check for updates"
            setOnClickListener {
                lifecycleScope.launch { checkForUpdates(silent = false) }
            }
        })

        setContentView(root)
        adapter = PhoneAdapter(manager) { refresh() }
        recycler.adapter = adapter
        refresh()

        // Auto-check on launch
        lifecycleScope.launch { checkForUpdates(silent = true) }
    }

    private suspend fun checkForUpdates(silent: Boolean) {
        val info = UpdateManager.check()
        if (info == null) {
            if (!silent) Toast.makeText(this, "You're on the latest version", Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Update available: v${info.version}")
            .setMessage(info.changelog)
            .setPositiveButton("Install") { _, _ ->
                lifecycleScope.launch {
                    val ok = UpdateManager.downloadAndInstall(this@MainActivity, info)
                    if (!ok) Toast.makeText(this@MainActivity, "Download failed", Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("Later", null)
            .show()
    }

    private fun refresh() = adapter.setPhones(manager.list())

    private fun showNewPhoneDialog() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 24, 24, 24) }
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
    fun setPhones(list: List<Phone>) { phones = list; notifyDataSetChanged() }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val layout = LinearLayout(parent.context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        return VH(layout)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val phone = phones[position]
        holder.name.text = phone.name
        holder.info.text = "${phone.identity.brand} ${phone.identity.model} · Android ${phone.identity.androidVersion}"

        holder.open.setOnClickListener {
            val i = Intent(holder.itemView.context, PhoneLauncherActivity::class.java)
            i.putExtra("phoneId", phone.id)
            holder.itemView.context.startActivity(i)
        }
        holder.edit.setOnClickListener {
            val ctx = holder.itemView.context
            val box = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 24, 24, 24) }
            val brand = EditText(ctx).apply { setText(phone.identity.brand) }
            val model = EditText(ctx).apply { setText(phone.identity.model) }
            box.addView(brand); box.addView(model)
            AlertDialog.Builder(ctx).setTitle("Edit ${phone.name}").setView(box)
                .setPositiveButton("Save") { _, _ ->
                    phone.identity.brand = brand.text.toString()
                    phone.identity.model = model.text.toString()
                    manager.update(phone)
                    onChanged()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
        holder.clone.setOnClickListener { manager.clone(phone); onChanged() }
        holder.delete.setOnClickListener { manager.delete(phone); onChanged() }
    }

    override fun getItemCount() = phones.size

    class VH(view: LinearLayout) : RecyclerView.ViewHolder(view) {
        val name = TextView(view.context)
        val info = TextView(view.context)
        val open = Button(view.context).apply { text = "Open" }
        val edit = Button(view.context).apply { text = "Edit" }
        val clone = Button(view.context).apply { text = "Clone" }
        val delete = Button(view.context).apply { text = "Delete" }

        init {
            view.addView(name); view.addView(info)
            val row = LinearLayout(view.context).apply { orientation = LinearLayout.HORIZONTAL }
            listOf(open, edit, clone, delete).forEach { row.addView(it) }
            view.addView(row)
        }
    }
}
