package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.core.configureAppCheck
import com.example.ui.PulseTapApp
import com.example.viewmodel.PulseTapViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: PulseTapViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or creating ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        handleIncomingAutomationIntent(intent)

        setContent {
            PulseTapApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingAutomationIntent(intent)
    }

    private fun handleIncomingAutomationIntent(intent: Intent?) {
        if (intent?.action == "com.aistudio.pulsetap.ACTION_RUN_COMMAND") {
            val command = intent.getStringExtra("command")?.trim()
            if (!command.isNullOrEmpty()) {
                viewModel.submitCommand(command)
            }
        }
    }
}
