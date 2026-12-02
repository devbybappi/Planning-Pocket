package com.bappi.planningpocket.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bappi.planningpocket.data.auth.AuthError
import com.bappi.planningpocket.data.auth.AuthProvider
import com.bappi.planningpocket.data.auth.AuthRepository
import com.bappi.planningpocket.data.auth.AuthResult
import com.bappi.planningpocket.domain.auth.AuthValidator
import com.bappi.planningpocket.domain.auth.PasswordRules
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode { LOGIN, SIGNUP }

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isPasswordVisible: Boolean = false,
    val isConfirmVisible: Boolean = false,
    val isLoading: Boolean = false,
    /** Becomes true after the first submit attempt, so errors don't shout while typing. */
    val showErrors: Boolean = false,
    val error: AuthError? = null,
) {
    val isEmailValid: Boolean get() = AuthValidator.isValidEmail(email)
    val isEmailDisposable: Boolean
        get() = mode == AuthMode.SIGNUP && AuthValidator.isDisposableEmail(email)
    val passwordRules: PasswordRules get() = AuthValidator.checkPassword(password)
    val passwordsMatch: Boolean get() = password == confirmPassword
}

/** One-shot navigation events. */
sealed interface AuthEvent {
    data object GoHome : AuthEvent
    data object GoVerifyEmail : AuthEvent
}

class AuthViewModel(
    private val repository: AuthRepository = AuthProvider.repository,
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    private val _events = Channel<AuthEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onModeChange(mode: AuthMode) = _state.update {
        it.copy(
            mode = mode,
            password = "",
            confirmPassword = "",
            isPasswordVisible = false,
            isConfirmVisible = false,
            showErrors = false,
            error = null,
        )
    }

    fun onNameChange(value: String) = _state.update { it.copy(name = value, error = null) }
    fun onEmailChange(value: String) = _state.update { it.copy(email = value, error = null) }
    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, error = null) }
    fun onConfirmPasswordChange(value: String) =
        _state.update { it.copy(confirmPassword = value, error = null) }

    fun togglePasswordVisibility() =
        _state.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }

    fun toggleConfirmVisibility() =
        _state.update { it.copy(isConfirmVisible = !it.isConfirmVisible) }

    fun submit() {
        val s = _state.value
        if (s.isLoading) return
        _state.update { it.copy(showErrors = true, error = null) }

        val formIsValid = when (s.mode) {
            AuthMode.LOGIN -> s.isEmailValid && s.password.isNotEmpty()
            AuthMode.SIGNUP ->
                s.name.isNotBlank() &&
                        s.isEmailValid &&
                        !s.isEmailDisposable &&
                        s.passwordRules.allMet &&
                        s.passwordsMatch
        }
        if (!formIsValid) return

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val result = when (s.mode) {
                AuthMode.LOGIN -> repository.logIn(s.email.trim(), s.password)
                AuthMode.SIGNUP -> repository.signUp(s.name.trim(), s.email.trim(), s.password)
            }
            handleResult(result)
        }
    }

    fun signInWithGoogle(context: android.content.Context) {
        if (_state.value.isLoading) return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try { handleResult(repository.signInWithGoogle(context)) }
            finally { _state.update { it.copy(isLoading = false) } }
        }
    }

    private suspend fun handleResult(result: AuthResult) {
        when (result) {
            is AuthResult.Success -> {
                _state.update { it.copy(isLoading = false) }
                val verified = repository.currentUser?.isEmailVerified == true
                _events.send(if (verified) AuthEvent.GoHome else AuthEvent.GoVerifyEmail)
            }
            is AuthResult.Failure -> {
                if (result.accountCreated && repository.currentUser != null) {
                    _state.update { it.copy(isLoading = false, password = "", confirmPassword = "", error = null) }
                    _events.send(AuthEvent.GoVerifyEmail)
                    return
                }
                _state.update { it.copy(isLoading = false, error = result.error.takeUnless { error -> error == AuthError.CANCELLED }) }
            }
        }
    }
}
