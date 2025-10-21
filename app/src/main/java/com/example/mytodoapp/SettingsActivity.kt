package com.example.mytodoapp

import android.app.TimePickerDialog
import android.content.Context
import android.content.SharedPreferences
import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var switchShowCompleted: Switch
    private lateinit var switchNotifications: Switch
    private lateinit var spinnerTheme: Spinner
    private lateinit var buttonReminderTime: Button
    private lateinit var buttonExport: Button
    private lateinit var buttonImport: Button
    private lateinit var buttonClearData: Button
    private lateinit var buttonPrivacy: Button
    private lateinit var textVersion: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        // ✅ Preferencias compartidas simplificadas
        prefs = getSharedPreferences("app_settings", Context.MODE_PRIVATE)

        setupToolbar()
        initViews()
        loadSettings()
        setupListeners()
    }

    private fun setupToolbar() {
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Ajustes"
    }

    private fun initViews() {
        switchShowCompleted = findViewById(R.id.switch_show_completed)
        switchNotifications = findViewById(R.id.switch_notifications)
        spinnerTheme = findViewById(R.id.spinner_theme)
        buttonReminderTime = findViewById(R.id.button_reminder_time)
        buttonExport = findViewById(R.id.button_export)
        buttonImport = findViewById(R.id.button_import)
        buttonClearData = findViewById(R.id.button_clear_data)
        buttonPrivacy = findViewById(R.id.button_privacy)
        textVersion = findViewById(R.id.text_version)

        // Versión simplificada
        textVersion.text = "1.0.0"
    }

    private fun loadSettings() {
        // Cargar configuración existente con valores por defecto
        switchShowCompleted.isChecked = prefs.getBoolean("show_completed", true)
        switchNotifications.isChecked = prefs.getBoolean("notifications_enabled", true)

        val reminderTime = prefs.getString("reminder_time", "09:00") ?: "09:00"
        buttonReminderTime.text = reminderTime

        val themeIndex = prefs.getInt("theme_index", 0)
        if (themeIndex < spinnerTheme.count) {
            spinnerTheme.setSelection(themeIndex)
        }
    }

    private fun setupListeners() {
        switchShowCompleted.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("show_completed", isChecked).apply()
            showToast("Mostrar completadas: ${if (isChecked) "Sí" else "No"}")
        }

        switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("notifications_enabled", isChecked).apply()
            showToast("Notificaciones ${if (isChecked) "activadas" else "desactivadas"}")
        }

        spinnerTheme.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                prefs.edit().putInt("theme_index", position).apply()
                val themeName = parent?.getItemAtPosition(position) as? String ?: "Automático"
                showToast("Tema: $themeName")
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        buttonReminderTime.setOnClickListener {
            showTimePickerDialog()
        }

        buttonExport.setOnClickListener {
            showToast("📤 Exportar tareas - En desarrollo")
        }

        buttonImport.setOnClickListener {
            showToast("📥 Importar tareas - En desarrollo")
        }

        buttonClearData.setOnClickListener {
            showClearDataConfirmation()
        }

        buttonPrivacy.setOnClickListener {
            val intent = Intent(this, PrivacyPolicyActivity::class.java)
            startActivity(intent)
        }
    }

    private fun showTimePickerDialog() {
        val currentTime = buttonReminderTime.text.toString().split(":")
        val currentHour = currentTime[0].toIntOrNull() ?: 9
        val currentMinute = currentTime.getOrNull(1)?.toIntOrNull() ?: 0

        TimePickerDialog(
            this,
            { _, hourOfDay, minute ->
                val timeString = String.format("%02d:%02d", hourOfDay, minute)
                buttonReminderTime.text = timeString
                prefs.edit().putString("reminder_time", timeString).apply()
                showToast("⏰ Recordatorio a las $timeString")
            },
            currentHour,
            currentMinute,
            true
        ).show()
    }

    private fun showClearDataConfirmation() {
        AlertDialog.Builder(this)
            .setTitle("🗑️ Eliminar todas las tareas")
            .setMessage("¿Estás seguro de que quieres eliminar TODAS las tareas?\n\nEsta acción no se puede deshacer.")
            .setPositiveButton("Eliminar") { dialog, _ ->
                clearAllTasks()
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun clearAllTasks() {
        // Usamos corrutinas en lugar de Thread para mayor seguridad
        lifecycleScope.launch {
            try {
                val db = AppDatabase.getDatabase(this@SettingsActivity)
                db.taskDao().deleteAllTasks()
                showToast("✅ Todas las tareas eliminadas")
            } catch (e: Exception) {
                showToast("❌ Error al eliminar tareas")
            }
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}