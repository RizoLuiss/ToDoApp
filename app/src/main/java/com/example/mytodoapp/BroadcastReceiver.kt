package com.example.mytodoapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskTitle = intent.getStringExtra("task_title") ?: "Tarea pendiente"

        NotificationHelper(context).showNotification(taskTitle)
    }
}