package com.example.mytodoapp

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.*

class TaskAdapter(context: Context, private val tasks: MutableList<Task>) :
    ArrayAdapter<Task>(context, 0, tasks) {

    var onTaskStatusChanged: ((Task, Boolean) -> Unit)? = null
    var onEditTask: ((Task) -> Unit)? = null
    var onDeleteTask: ((Task) -> Unit)? = null
    var onSetReminder: ((Task) -> Unit)? = null

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.item_task, parent, false)

        val task = getItem(position) ?: return view

        val checkBoxDone = view.findViewById<CheckBox>(R.id.checkBoxDone)
        val textViewTitle = view.findViewById<TextView>(R.id.textViewTitle)
        val textViewDueDate = view.findViewById<TextView>(R.id.textViewDueDate)
        val textViewPriority = view.findViewById<TextView>(R.id.textViewPriority)
        val buttonEdit = view.findViewById<ImageButton>(R.id.buttonEdit)

        //Remover listener previo para evitar loops infinitos
        checkBoxDone.setOnCheckedChangeListener(null)

        // Configurar los datos
        checkBoxDone.isChecked = task.isDone
        textViewTitle.text = task.title

        // Tachar el texto si está completado
        if (task.isDone) {
            textViewTitle.paintFlags = textViewTitle.paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
        } else {
            textViewTitle.paintFlags = textViewTitle.paintFlags and android.graphics.Paint.STRIKE_THRU_TEXT_FLAG.inv()
        }

        // Fecha de vencimiento
        task.dueDate?.let {
            val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            textViewDueDate.text = "Vence: ${dateFormat.format(Date(it))}"
            textViewDueDate.visibility = View.VISIBLE
        } ?: run {
            textViewDueDate.visibility = View.GONE
        }

        val buttonReminder = view.findViewById<ImageButton>(R.id.buttonReminder)
        buttonReminder.setOnClickListener {
            onSetReminder?.invoke(task)
        }

        // Prioridad
        val priorityText = when (task.priority) {
            3 -> "ALTA"
            2 -> "MEDIA"
            else -> "BAJA"
        }
        textViewPriority.text = priorityText

        // Cambiar color según prioridad
        val priorityDrawable = when (task.priority) {
            3 -> R.drawable.priority_high
            2 -> R.drawable.priority_medium
            else -> R.drawable.priority_low
        }
        textViewPriority.setBackgroundResource(priorityDrawable)

        // Configurar listener DESPUES de setear el estado inicial
        checkBoxDone.setOnCheckedChangeListener { _, isChecked ->
            // Solo actualizar si realmente cambió
            if (task.isDone != isChecked){
                onTaskStatusChanged?.invoke(task, isChecked)
            }
        }

        buttonEdit.setOnClickListener {
            onEditTask?.invoke(task)
        }

        return view
    }

    fun updateTasks(newTasks: List<Task>) {
        tasks.clear()
        tasks.addAll(newTasks)
        notifyDataSetChanged()
    }
}

