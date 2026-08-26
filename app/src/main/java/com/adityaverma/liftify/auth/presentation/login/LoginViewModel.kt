package com.adityaverma.liftify.auth.presentation.login

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adityaverma.liftify.auth.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState = _uiState.asStateFlow()

    fun onEmailChange(email: String) {
        _uiState.update { it.copy(email = email, emailError = null) }
    }

    fun onPasswordChange(password: String) {
        _uiState.update { it.copy(password = password, passwordError = null) }
    }

    fun onLoginClick() {
        if (!validateInputs()) return

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val result = authRepository.login(_uiState.value.email, _uiState.value.password)
            _uiState.update { it.copy(isLoading = false) }
            result.onSuccess {
                _uiState.update { it.copy(isLoggedIn = true) }
            }.onFailure { error ->
                _uiState.update { it.copy(errorMessage = error.message ?: "Login failed") }
            }
        }
    }

    fun onTestLoginClick(onSuccess: () -> Unit) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val result = authRepository.loginWithTestUser()
            _uiState.update { it.copy(isLoading = false) }
            result.onSuccess {
                _uiState.update { it.copy(isLoggedIn = true) }
                onSuccess()
            }.onFailure { error ->
                _uiState.update { it.copy(errorMessage = error.message ?: "Test login failed") }
            }
        }
    }

    fun onGoogleSignInResult(idToken: String?) {
        if (idToken == null) {
            Log.e("LoginViewModel", "Google Sign-In failed: No ID Token received")
            _uiState.update { it.copy(errorMessage = "Google Sign-In failed: No ID Token") }
            return
        }

        Log.d("LoginViewModel", "Received Google ID Token, starting authentication")
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val result = authRepository.loginWithGoogle(idToken)
            _uiState.update { it.copy(isLoading = false) }
            result.onSuccess {
                Log.d("LoginViewModel", "Google Sign-In successful, user logged in")
                _uiState.update { it.copy(isLoggedIn = true) }
            }.onFailure { error ->
                Log.e("LoginViewModel", "Google Sign-In failed in ViewModel: ${error.message}")
                _uiState.update { it.copy(errorMessage = error.message ?: "Google Sign-In failed") }
            }
        }
    }

    fun onGoogleSignInError(error: String) {
        Log.e("LoginViewModel", "Google Sign-In error received: $error")
        _uiState.update { it.copy(errorMessage = error) }
    }

    private fun validateInputs(): Boolean {
        var isValid = true
        if (_uiState.value.email.isBlank()) {
            _uiState.update { it.copy(emailError = "Email cannot be empty") }
            isValid = false
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(_uiState.value.email).matches()) {
            _uiState.update { it.copy(emailError = "Invalid email address") }
            isValid = false
        }
        if (_uiState.value.password.length < 6) {
            _uiState.update { it.copy(passwordError = "Password must be at least 6 characters") }
            isValid = false
        }
        return isValid
    }

    fun resetState() {
        _uiState.value = LoginUiState()
    }
}

data class LoginUiState(
    val email: String = "",
    val emailError: String? = null,
    val password: String = "",
    val passwordError: String? = null,
    val isLoading: Boolean = false,
    val isLoggedIn: Boolean = false,
    val errorMessage: String? = null
)
