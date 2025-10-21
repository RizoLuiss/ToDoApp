package com.example.mytodoapp

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AlertDialog

class ErrorHandler(private val context: Context) {

    companion object {
        private const val TAG = "ErrorHandler"
    }

    fun handleError(error: Result.Error, showToast: Boolean = true) {
        val userMessage = when {
            error.exception is java.net.UnknownHostException -> "No hay conexión a internet"
            error.exception is java.io.IOException -> "Error de lectura/escritura"
            error.exception is android.database.sqlite.SQLiteException -> "Error en la base de datos"
            error.exception is java.lang.IllegalStateException -> "Error interno de la aplicación"
            else -> error.message ?: "Ha ocurrido un error inesperado"
        }

        // Log para desarrolladores
        Log.e(TAG, "Error: ${error.message}", error.exception)

        // Mensaje para el usuario
        if (showToast) {
            showToast(userMessage)
        }
    }

    fun showErrorDialog(title: String, message: String, onDismiss: (() -> Unit)? = null) {
        AlertDialog.Builder(context)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Aceptar") { dialog, _ ->
                dialog.dismiss()
                onDismiss?.invoke()
            }
            .setCancelable(false)
            .show()
    }

    private fun showToast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    fun logInfo(message: String) {
        Log.i(TAG, message)
    }
}