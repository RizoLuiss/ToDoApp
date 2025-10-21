package com.example.mytodoapp

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class TodoWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        // Actualizar todos los widgets
        appWidgetIds.forEach { appWidgetId ->
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_todo)

            // Configurar intent para abrir la app
            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            // Intent para agregar nueva tarea
            val addIntent = Intent(context, MainActivity::class.java).apply {
                action = "ADD_NEW_TASK"
            }
            val addPendingIntent = PendingIntent.getActivity(
                context,
                1,
                addIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_add_button, addPendingIntent)

            // Cargar datos de forma simple (sin corrutinas complejas)
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = AppDatabase.getDatabase(context)
                    val taskDao = db.taskDao()

                    val pendingTasks = taskDao.getPendingTasks().first().size
                    val nextTask = taskDao.getPendingTasks().first().firstOrNull()?.title ?:
                    "No hay tareas"

                    // Actualizar la UI
                    views.setTextViewText(
                        R.id.widget_pending_count,
                        "$pendingTasks pendientes"
                    )
                    views.setTextViewText(R.id.widget_next_task, nextTask)

                    // Actualizar el widget
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                } catch (e: Exception) {
                    // Manejar errores
                    views.setTextViewText(R.id.widget_pending_count, "Error")
                    views.setTextViewText(R.id.widget_next_task, "Cargando...")
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            }

            // Configurar valores iniciales
            views.setTextViewText(R.id.widget_pending_count, "Cargando...")
            views.setTextViewText(R.id.widget_next_task, "Espere")
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(
                android.content.ComponentName(context, TodoWidget::class.java)
            )
            appWidgetIds.forEach { appWidgetId ->
                updateAppWidget(context, appWidgetManager, appWidgetId)
            }
        }
    }
}