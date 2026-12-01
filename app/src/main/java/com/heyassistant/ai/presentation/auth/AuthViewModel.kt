package com.heyassistant.ai.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.heyassistant.ai.data.auth.AuthSession
import com.heyassistant.ai.data.auth.SupabaseAuthClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val session: AuthSession? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val message: String? = null
)

class AuthViewModel(
    private val authClient: SupabaseAuthClient
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state = _state.asStateFlow()

    init {
        restoreSession()
    }

    fun restoreSession() {
        execute {
            val session = authClient.restoreSession()
            _state.update { it.copy(session = session) }
        }
    }

    fun login(email: String, password: String) {

        if (email.isBlank() || password.isBlank()) {
            _state.update {
                it.copy(error = "Enter your email and password.")
            }
            return
        }

        execute {
            val session = authClient.login(email, password)

            _state.update {
                it.copy(session = session)
            }
        }
    }

    fun register(email: String, password: String) {

        if (email.isBlank() || password.length < 8) {
            _state.update {
                it.copy(
                    error = "Enter an email and a password of at least 8 characters."
                )
            }
            return
        }

        execute {
            val session = authClient.register(email, password)

            _state.update {
                it.copy(
                    session = session,
                    message = if (session == null)
                        "Check your email to verify your account."
                    else
                        "Account created successfully."
                )
            }
        }
    }

    fun logout() {
        execute {
            try {
                authClient.logout()
            } finally {
                _state.update {
                    it.copy(session = null)
                }
            }
        }
    }

    fun clearMessages() {
        _state.update {
            it.copy(error = null, message = null)
        }
    }

    private fun execute(
        action: suspend () -> Unit
    ) {
        viewModelScope.launch {

            _state.update {
                it.copy(
                    loading = true,
                    error = null,
                    message = null
                )
            }

            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        error = e.message ?: "Authentication failed."
                    )
                }
            } finally {
                _state.update {
                    it.copy(loading = false)
                }
            }
        }
    }
}