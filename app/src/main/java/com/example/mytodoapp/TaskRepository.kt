package com.example.mytodoapp

import kotlinx.coroutines.flow.Flow
import java.lang.Exception

// Repository simplificado - solo para operaciones que necesitan manejo de errores
class TaskRepository(private val taskDao: TaskDao) {

    suspend fun insertTask(task: Task): Result<Long> {
        return try {
            val id = taskDao.insert(task)
            Result.Success(id)
        } catch (e: Exception) {
            Result.Error("Error al crear la tarea", e)
        }
    }

    suspend fun updateTask(task: Task): Result<Unit> {
        return try {
            taskDao.update(task)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error("Error al actualizar la tarea", e)
        }
    }

    suspend fun deleteTask(task: Task): Result<Unit> {
        return try {
            taskDao.delete(task)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error("Error al eliminar la tarea", e)
        }
    }
}