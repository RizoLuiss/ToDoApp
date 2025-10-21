package com.example.mytodoapp

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val isDone: Boolean = false,
    val priority: Int = 1, // 1: baja, 2:media, 3:alta
    val dueDate: Long? = null, //timestamp
    val createdAt: Long = System.currentTimeMillis()
)