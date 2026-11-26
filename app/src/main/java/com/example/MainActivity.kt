package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.ArenaApp
import com.example.ui.ArenaViewModel
import com.example.ui.ArenaViewModelFactory
import com.example.ui.theme.FFArenaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FFArenaTheme {
                val viewModel: ArenaViewModel = viewModel(
                    factory = ArenaViewModelFactory(application)
                )
                ArenaApp(viewModel = viewModel)
            }
        }
    }
}
