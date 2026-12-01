package com.heyassistant.ai.presentation

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.heyassistant.ai.HeyAssistantApp
import com.heyassistant.ai.presentation.auth.AuthViewModel
import com.heyassistant.ai.presentation.auth.LoginScreen
import com.heyassistant.ai.presentation.auth.RegisterScreen
import com.heyassistant.ai.presentation.navigation.HeyAssistantNavHost
import com.heyassistant.ai.presentation.theme.HeyAssistantTheme

class MainActivity : ComponentActivity() {

    private var listenTriggerNonce by mutableLongStateOf(0L)
    private var triggeredFromWakeWord by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleTriggerIntent(intent)

        val container =
            (application as HeyAssistantApp).container

        val factory = object : ViewModelProvider.Factory {

            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(
                modelClass: Class<T>
            ): T {
                return AuthViewModel(container.authClient) as T
            }
        }

        val authViewModel = ViewModelProvider(
            this,
            factory
        )[AuthViewModel::class.java]

        setContent {

            HeyAssistantTheme {

                val state by authViewModel.state.collectAsState()

                var showRegister by remember {
                    mutableStateOf(false)
                }

                when {

                    state.session != null -> {

                        HeyAssistantNavHost(
                            listenTriggerNonce =
                                listenTriggerNonce,
                            triggeredFromWakeWord =
                                triggeredFromWakeWord
                        )
                    }

                    state.loading && !showRegister -> {

                        // Login screen also handles loading.
                        LoginScreen(
                            viewModel = authViewModel,
                            onRegister = {
                                showRegister = true
                            }
                        )
                    }

                    showRegister -> {

                        RegisterScreen(
                            viewModel = authViewModel,
                            onLogin = {
                                showRegister = false
                            }
                        )
                    }

                    else -> {

                        LoginScreen(
                            viewModel = authViewModel,
                            onRegister = {
                                showRegister = true
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {

        super.onNewIntent(intent)
        setIntent(intent)
        handleTriggerIntent(intent)
    }

    private fun handleTriggerIntent(intent: Intent?) {

        if (
            getSystemService(
                android.app.KeyguardManager::class.java
            ).isDeviceLocked
        ) return

        if (
            intent?.getBooleanExtra(
                EXTRA_START_LISTENING,
                false
            ) == true
        ) {

            triggeredFromWakeWord =
                intent.getBooleanExtra(
                    EXTRA_FROM_WAKE_WORD,
                    false
                )

            listenTriggerNonce = System.nanoTime()

            intent.removeExtra(EXTRA_START_LISTENING)
        }
    }

    companion object {

        const val EXTRA_START_LISTENING =
            "extra_start_listening"

        const val EXTRA_FROM_WAKE_WORD =
            "extra_from_wake_word"

        fun createListenIntent(
            context: Context,
            fromWakeWord: Boolean
        ): Intent {

            return Intent(
                context,
                MainActivity::class.java
            ).apply {

                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP

                putExtra(EXTRA_START_LISTENING, true)

                putExtra(
                    EXTRA_FROM_WAKE_WORD,
                    fromWakeWord
                )
            }
        }
    }
}