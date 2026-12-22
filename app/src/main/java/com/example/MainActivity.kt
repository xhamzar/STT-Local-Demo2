package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.stt.SttViewModel
import com.example.ui.SttLokalScreen
import com.example.ui.theme.SttLokalTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SttLokalTheme {
                val sttViewModel: SttViewModel = viewModel()
                SttLokalScreen(viewModel = sttViewModel)
            }
        }
    }
}
