package com.example.mytodoapp

import android.app.DatePickerDialog
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var taskInput: EditText
    private lateinit var addButton: Button
    private lateinit var taskList: ListView
    private lateinit var buttonAll: Button
    private lateinit var buttonPending: Button
    private lateinit var buttonCompleted: Button
    private lateinit var editTextSearch: EditText
    private lateinit var buttonSort: ImageButton

    private lateinit var db: AppDatabase
    private lateinit var taskDao: TaskDao
    private lateinit var adapter: TaskAdapter
    private val tasks = mutableListOf<Task>()

    private lateinit var notificationHelper: NotificationHelper
    private lateinit var errorHandler: ErrorHandler
    private var currentFilterType: FilterType = AllFilter
    private var currentSort: String = "priority"
    private var searchQuery: String = ""
    private var selectedDate: Long? = null
    private val dateFormatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        db = AppDatabase.getDatabase(this)
        taskDao = db.taskDao()
        notificationHelper = NotificationHelper(this)
        errorHandler = ErrorHandler(this)

        taskInput = findViewById(R.id.editTextTask)
        addButton = findViewById(R.id.buttonAdd)
        taskList = findViewById(R.id.listViewTasks)
        buttonAll = findViewById(R.id.buttonAll)
        buttonPending = findViewById(R.id.buttonPending)
        buttonCompleted = findViewById(R.id.buttonCompleted)
        editTextSearch = findViewById(R.id.editTextSearch)
        buttonSort = findViewById(R.id.buttonSort)

        adapter = TaskAdapter(this, tasks).apply {
            onTaskStatusChanged = { task, isDone ->
                lifecycleScope.launch {
                    try {
                        taskDao.updateTaskStatus(task.id, isDone)
                        if (isDone) {
                            notificationHelper.cancelTaskReminder(task.id)
                            showToast("Tarea completada: ${task.title}")
                        } else if (task.dueDate != null) {
                            notificationHelper.scheduleTaskReminder(task)
                        }
                        updateWidget()
                    } catch (e: Exception) {
                        errorHandler.handleError(Result.Error("Error al actualizar tarea", e))
                    }
                }
            }
            onEditTask = { task ->
                showEditTaskDialog(task)
            }
            onSetReminder = { task ->
                showQuickReminderDialog(task)
            }
        }
        taskList.adapter = adapter

        setupFilters()
        setupSearch()
        setupSorting()
        observeTasks()
        setupToolbar()

        addButton.setOnClickListener {
            val taskTitle = taskInput.text.toString().trim()
            if (taskTitle.isNotEmpty()) {
                val newTask = Task(title = taskTitle)
                saveTaskWithReminder(newTask)
                taskInput.text.clear()

                // Ocultar teclado
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.hideSoftInputFromWindow(taskInput.windowToken, 0)
            } else {
                showToast("Escribe una tarea")
            }
        }

        taskList.setOnItemLongClickListener { _, _, position, _ ->
            if (position < tasks.size) {
                val taskToDelete = tasks[position]
                showDeleteConfirmation(taskToDelete)
                true
            } else {
                false
            }
        }

        if (intent?.action == "ADD_NEW_TASK") {
            taskInput.requestFocus()
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showSoftInput(taskInput, InputMethodManager.SHOW_IMPLICIT)
        }

        requestNotificationPermission()
    }

    private fun setupToolbar() {
        // Si no tienes toolbar en tu layout, puedes agregarlo
        // o usar la ActionBar por defecto
        supportActionBar?.title = "Mi Lista de Tareas"
        supportActionBar?.setDisplayHomeAsUpEnabled(false)
    }

    override fun onCreateOptionsMenu(menu: android.view.Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menu_settings -> {
                showSettings()
                true
            }
            R.id.menu_privacy -> {
                showPrivacyPolicy()
                true
            }
            R.id.menu_about -> {
                showAboutDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showSettings() {
        val intent = android.content.Intent(this, SettingsActivity::class.java)
        startActivity(intent)
    }

    private fun showPrivacyPolicy() {
        val intent = android.content.Intent(this, PrivacyPolicyActivity::class.java)
        startActivity(intent)
    }

    private fun showAboutDialog() {
        AlertDialog.Builder(this)
            .setTitle("Acerca de")
            .setMessage("Mi Lista de Tareas v1.0\n\nUna aplicación simple para organizar tus tareas diarias.\n\nDesarrollado con ❤️ usando Kotlin y Android Studio")
            .setPositiveButton("Aceptar", null)
            .show()
    }

    private fun saveTaskWithReminder(task: Task) {
        lifecycleScope.launch {
            showLoading(true)

            try {
                if (task.id == 0) {
                    // Nueva tarea
                    val newId = taskDao.insert(task)
                    val savedTask = task.copy(id = newId.toInt())

                    if (savedTask.dueDate != null) {
                        notificationHelper.scheduleTaskReminder(savedTask)
                    }

                    showToast("✓ Tarea creada correctamente")
                } else {
                    // Tarea existente
                    taskDao.update(task)

                    if (task.dueDate != null) {
                        notificationHelper.scheduleTaskReminder(task)
                    } else {
                        notificationHelper.cancelTaskReminder(task.id)
                    }

                    showToast("✓ Tarea actualizada correctamente")
                }

                updateWidget()

            } catch (e: Exception) {
                errorHandler.handleError(Result.Error("Error al guardar la tarea", e))
                errorHandler.showErrorDialog(
                    "Error al guardar",
                    "No se pudo guardar la tarea. Por favor, intenta nuevamente."
                )
            } finally {
                showLoading(false)
            }
        }
    }

    private fun deleteTaskSafe(task: Task) {
        lifecycleScope.launch {
            showLoading(true)

            try {
                taskDao.delete(task)
                notificationHelper.cancelTaskReminder(task.id)
                updateWidget()
                showToast("✓ Tarea eliminada correctamente")

            } catch (e: Exception) {
                errorHandler.handleError(Result.Error("Error al eliminar la tarea", e))
                errorHandler.showErrorDialog(
                    "Error al eliminar",
                    "No se pudo eliminar la tarea. Por favor, intenta nuevamente."
                )
            } finally {
                showLoading(false)
            }
        }
    }

    private fun updateWidget() {
        TodoWidget.updateAllWidgets(this)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                    arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                    100
                )
            }
        }
    }

    private fun setupFilters() {
        buttonAll.setOnClickListener {
            currentFilterType = AllFilter
            observeTasks()
            updateButtonColors(buttonAll)
        }

        buttonPending.setOnClickListener {
            currentFilterType = PendingFilter
            observeTasks()
            updateButtonColors(buttonPending)
        }

        buttonCompleted.setOnClickListener {
            currentFilterType = CompletedFilter
            observeTasks()
            updateButtonColors(buttonCompleted)
        }
        updateButtonColors(buttonAll)
    }

    private fun setupSearch() {
        editTextSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                searchQuery = s.toString()
                observeTasks()
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun setupSorting() {
        buttonSort.setOnClickListener {
            showSortDialog()
        }
    }

    private fun observeTasks() {
        lifecycleScope.launch {
            try {
                getCurrentFlow().collect { tasksFromDb ->
                    adapter.updateTasks(tasksFromDb)

                    if (tasksFromDb.isEmpty()) {
                        showEmptyState(true)
                    } else {
                        showEmptyState(false)
                    }
                }
            } catch (e: Exception) {
                errorHandler.handleError(Result.Error("Error al cargar tareas", e))
                showEmptyState(true, "Error al cargar tareas")
            }
        }
    }

    private fun getCurrentFlow(): Flow<List<Task>> {
        return when {
            searchQuery.isNotEmpty() -> {
                when (currentFilterType) {
                    is PendingFilter -> taskDao.searchPendingTasks(searchQuery)
                    is CompletedFilter -> taskDao.searchCompletedTasks(searchQuery)
                    else -> taskDao.searchTasks(searchQuery)
                }
            }
            else -> {
                when (currentFilterType) {
                    is PendingFilter -> taskDao.getPendingTasks()
                    is CompletedFilter -> taskDao.getCompletedTasks()
                    else -> taskDao.getAllTasks()
                }
            }
        }
    }

    private fun showSortDialog() {
        val sorts = arrayOf("Por prioridad", "Por fecha creación", "Por título", "Por fecha vencimiento")
        AlertDialog.Builder(this)
            .setTitle("Ordenar por")
            .setItems(sorts) { _, which ->
                currentSort = when (which) {
                    0 -> "priority"
                    1 -> "date"
                    2 -> "title"
                    3 -> "dueDate"
                    else -> "priority"
                }
                showToast("Ordenamiento: ${sorts[which]}")
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun updateButtonColors(selectedButton: Button) {
        val buttons = listOf(buttonAll, buttonPending, buttonCompleted)
        buttons.forEach { button ->
            if (button == selectedButton) {
                button.setBackgroundColor(ContextCompat.getColor(this, android.R.color.holo_blue_light))
                button.setTextColor(ContextCompat.getColor(this, android.R.color.white))
            } else {
                button.setBackgroundColor(ContextCompat.getColor(this, android.R.color.darker_gray))
                button.setTextColor(ContextCompat.getColor(this, android.R.color.black))
            }
        }
    }

    private fun showLoading(isLoading: Boolean) {
        addButton.isEnabled = !isLoading
        addButton.text = if (isLoading) "Guardando..." else "Agregar"
    }

    private fun showEmptyState(isEmpty: Boolean, message: String? = null) {
        // Aquí puedes implementar una vista de estado vacío si quieres
        if (isEmpty) {
            val emptyMessage = message ?: "No hay tareas para mostrar"
            // Por ahora solo mostramos un log
            errorHandler.logInfo(emptyMessage)
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
    private fun showEditTaskDialog(task: Task) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_edit_task, null)
        val editTextTitle = dialogView.findViewById<EditText>(R.id.editTextTaskTitle)
        val radioGroupPriority = dialogView.findViewById<RadioGroup>(R.id.radioGroupPriority)
        val radioLow = dialogView.findViewById<RadioButton>(R.id.radioLow)
        val radioMedium = dialogView.findViewById<RadioButton>(R.id.radioMedium)
        val radioHigh = dialogView.findViewById<RadioButton>(R.id.radioHigh)
        val buttonDate = dialogView.findViewById<Button>(R.id.buttonDate)
        val buttonClearDate = dialogView.findViewById<Button>(R.id.buttonClearDate)
        val textViewSelectedDate = dialogView.findViewById<TextView>(R.id.textViewSelectedDate)

        editTextTitle.setText(task.title)

        when (task.priority) {
            3 -> radioHigh.isChecked = true
            2 -> radioMedium.isChecked = true
            else -> radioLow.isChecked = true
        }

        selectedDate = task.dueDate
        selectedDate?.let {
            textViewSelectedDate.text = "Fecha seleccionada: ${dateFormatter.format(Date(it))}"
            textViewSelectedDate.visibility = View.VISIBLE
            buttonClearDate.visibility = View.VISIBLE
        }

        buttonDate.setOnClickListener {
            showDatePickerDialog(textViewSelectedDate, buttonClearDate)
        }

        buttonClearDate.setOnClickListener {
            selectedDate = null
            textViewSelectedDate.visibility = View.GONE
            buttonClearDate.visibility = View.GONE
        }

        AlertDialog.Builder(this)
            .setTitle("Editar tarea")
            .setView(dialogView)
            .setPositiveButton("Guardar") { _, _ ->
                val newTitle = editTextTitle.text.toString()
                if (newTitle.isNotEmpty()) {
                    val priority = when (radioGroupPriority.checkedRadioButtonId) {
                        R.id.radioHigh -> 3
                        R.id.radioMedium -> 2
                        else -> 1
                    }
                    val updatedTask = task.copy(
                        title = newTitle,
                        priority = priority,
                        dueDate = selectedDate
                    )
                    saveTaskWithReminder(updatedTask)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun showDatePickerDialog(textView: TextView, clearButton: Button) {
        val calendar = Calendar.getInstance()
        selectedDate?.let { calendar.time = Date(it) }

        DatePickerDialog(
            this,
            { _, year, month, day ->
                calendar.set(year, month, day)
                selectedDate = calendar.timeInMillis
                textView.text = "Fecha seleccionada: ${dateFormatter.format(Date(selectedDate!!))}"
                textView.visibility = View.VISIBLE
                clearButton.visibility = View.VISIBLE
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun showQuickReminderDialog(task: Task) {
        val times = arrayOf("15 minutos", "1 hora", "3 horas", "Mañana a las 9:00 AM")
        AlertDialog.Builder(this)
            .setTitle("Recordar en:")
            .setItems(times) { _, which ->
                val calendar = Calendar.getInstance()
                when (which) {
                    0 -> calendar.add(Calendar.MINUTE, 15)
                    1 -> calendar.add(Calendar.HOUR, 1)
                    2 -> calendar.add(Calendar.HOUR, 3)
                    3 -> {
                        calendar.add(Calendar.DAY_OF_YEAR, 1)
                        calendar.set(Calendar.HOUR_OF_DAY, 9)
                        calendar.set(Calendar.MINUTE, 0)
                    }
                }
                val reminderTask = task.copy(dueDate = calendar.timeInMillis)
                saveTaskWithReminder(reminderTask)
                Toast.makeText(this, "Recordatorio programado", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun showDeleteConfirmation(task: Task) {
        AlertDialog.Builder(this)
            .setTitle("Eliminar tarea")
            .setMessage("¿Seguro que quieres eliminar \"${task.title}\"?")
            .setPositiveButton("Sí") { dialog, _ ->
                deleteTaskSafe(task)
                dialog.dismiss()
            }
            .setNegativeButton("No") { dialog, _ ->
                dialog.dismiss()
            }
            .setNeutralButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    fun showPrivacyPolicy(view: View) {}
}