package com.example.mytodoapp

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class WelcomeActivity : AppCompatActivity() {

    private var isButtonClicked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_welcome)

        val btnStart = findViewById<Button>(R.id.btn_start)

        btnStart.setOnClickListener {
            if (!isButtonClicked) {
                isButtonClicked = true

                // Pequeña animación de escala
                btnStart.animate()
                    .scaleX(0.9f)
                    .scaleY(0.9f)
                    .setDuration(100)
                    .withEndAction {
                        btnStart.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(100)
                            .withEndAction {
                                startMainActivity()
                            }
                    }
                    .start()
            }
        }
    }

    private fun startMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }

    fun showPrivacyPolicy(view: android.view.View) {
        val intent = android.content.Intent(this, PrivacyPolicyActivity::class.java)
        startActivity(intent)
    }

    override fun onBackPressed() {
        // Prevenir que el usuario regrese con el botón back
        moveTaskToBack(true)
    }
}