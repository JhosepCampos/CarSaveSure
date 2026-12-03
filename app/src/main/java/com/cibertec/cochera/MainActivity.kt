package com.cibertec.cochera

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cibertec.cochera.navegacion.GrafoNavegacion
import com.cibertec.cochera.ui.theme.CocheraAppTheme
import com.google.firebase.FirebaseApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        try {
            FirebaseApp.initializeApp(this)
        } catch (_: Exception) {}

        enableEdgeToEdge()
        setContent {
            CocheraAppTheme {
                GrafoNavegacion()
            }
        }
    }
}

