package com.example.mytodoapp

import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar

class PrivacyPolicyActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_privacy_policy)

        // Configurar toolbar
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Política de Privacidad"

        // Configurar WebView
        val webView = findViewById<WebView>(R.id.webView)
        webView.webViewClient = WebViewClient()

        // Habilitar JavaScript (opcional)
        webView.settings.javaScriptEnabled = true

        // Cargar política de privacidad desde raw resources
        webView.loadUrl("file:///android_res/raw/privacy_policy.html")
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}