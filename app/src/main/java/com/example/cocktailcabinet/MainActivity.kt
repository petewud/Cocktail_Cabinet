package com.example.cocktailcabinet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFFFFB74D), onPrimary = Color(0xFF2B1B00),
                    secondary = Color(0xFF4DB6AC), tertiary = Color(0xFFF06292),
                    background = Color(0xFF14111F), surface = Color(0xFF14111F),
                    surfaceVariant = Color(0xFF2A2540), onSurface = Color(0xFFEDE7F6),
                    primaryContainer = Color(0xFF4A1F6E), secondaryContainer = Color(0xFF0F4F4A),
                    error = Color(0xFFFF6E6E)
                )
            ) {
                val vm: AppVM = viewModel()
                App(vm)
            }
        }
    }
}
