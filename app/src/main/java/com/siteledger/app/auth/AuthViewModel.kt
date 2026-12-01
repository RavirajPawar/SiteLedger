package com.siteledger.app.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val isAuthenticated: Boolean = false,
    val isUnlocked: Boolean = false,
    val userEmail: String? = null,
    val errorMessage: String? = null,
    val statusMessage: String? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.currentUser.collect { user ->
                _uiState.update { currentState ->
                    if (user != null) {
                        currentState.copy(
                            isAuthenticated = true,
                            userEmail = user.email
                        )
                    } else {
                        currentState.copy(
                            isAuthenticated = false,
                            isUnlocked = false,
                            userEmail = null
                        )
                    }
                }
            }
        }
    }

    fun signIn(email: String, password: String) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
        viewModelScope.launch {
            val result = authRepository.signIn(email, password)
            _uiState.update { currentState ->
                if (result.isSuccess) {
                    currentState.copy(
                        isLoading = false,
                        isAuthenticated = true,
                        isUnlocked = true,
                        userEmail = result.getOrNull()?.email,
                        errorMessage = null
                    )
                } else {
                    currentState.copy(
                        isLoading = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "Sign-in failed"
                    )
                }
            }
        }
    }

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        onSuccess: () -> Unit = {}
    ) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
        viewModelScope.launch {
            val result = authRepository.changePassword(currentPassword, newPassword)
            _uiState.update { currentState ->
                if (result.isSuccess) {
                    onSuccess()
                    currentState.copy(
                        isLoading = false,
                        statusMessage = "Password updated successfully.",
                        errorMessage = null
                    )
                } else {
                    currentState.copy(
                        isLoading = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "Failed to change password"
                    )
                }
            }
        }
    }

    fun sendPasswordReset(email: String) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
        viewModelScope.launch {
            val result = authRepository.sendPasswordReset(email)
            _uiState.update { currentState ->
                if (result.isSuccess) {
                    currentState.copy(
                        isLoading = false,
                        statusMessage = "Password reset email sent to $email. Please check your inbox.",
                        errorMessage = null
                    )
                } else {
                    currentState.copy(
                        isLoading = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "Failed to send reset email"
                    )
                }
            }
        }
    }

    fun onBiometricUnlocked() {
        _uiState.update { it.copy(isUnlocked = true) }
    }

    fun signOut() {
        authRepository.signOut()
        _uiState.update {
            AuthUiState(
                isLoading = false,
                isAuthenticated = false,
                isUnlocked = false,
                userEmail = null
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
    }

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
                return AuthViewModel(authRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
