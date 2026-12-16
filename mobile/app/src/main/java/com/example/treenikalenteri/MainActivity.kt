package com.example.treenikalenteri

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.treenikalenteri.ui.TreeniNavigation
import com.example.treenikalenteri.ui.theme.TreenikalenteriTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            TreenikalenteriTheme {
                TreeniNavigation()
            }
        }
    }
}
