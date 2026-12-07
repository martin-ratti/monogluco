package com.monogluco.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.monogluco.app.presentation.navigation.MonoGlucoApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as MonoGlucoApplication).container
        setContent {
            MonoGlucoApp(container = container)
        }
    }
}
