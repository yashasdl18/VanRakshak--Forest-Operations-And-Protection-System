package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.app.DefaultAppContainer
import com.example.app.VanRakshakApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = DefaultAppContainer(applicationContext)
        setContent {
            VanRakshakApp(container = container)
        }
    }
}
