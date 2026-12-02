package com.bappi.planningpocket.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bappi.planningpocket.R
import com.bappi.planningpocket.data.auth.AuthProvider
import com.bappi.planningpocket.data.auth.AuthRepository
import com.bappi.planningpocket.data.auth.AuthResult
import com.bappi.planningpocket.ui.theme.PlanningPocketTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val RESEND_COOLDOWN_SECONDS = 30

data class VerifyEmailUiState(
    val email: String = "",
    val isChecking: Boolean = false,
    /** True after the user tapped "I've verified" but the server says not yet. */
    val showNotVerified: Boolean = false,
    val checkFailed: Boolean = false,
    val resendSecondsLeft: Int = 0,
    val justResent: Boolean = false,
    val isResending: Boolean = false,
    val resendError: com.bappi.planningpocket.data.auth.AuthError? = null,
)

class VerifyEmailViewModel(
    private val repository: AuthRepository = AuthProvider.repository,
) : ViewModel() {

    private val _state = MutableStateFlow(
        VerifyEmailUiState(email = repository.currentUser?.email.orEmpty())
    )
    val state: StateFlow<VerifyEmailUiState> = _state.asStateFlow()

    private val _verified = Channel<Unit>(Channel.BUFFERED)
    val verified = _verified.receiveAsFlow()

    private var cooldownJob: Job? = null

    private fun startCooldown() {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            for (secondsLeft in RESEND_COOLDOWN_SECONDS downTo 0) {
                _state.update { it.copy(resendSecondsLeft = secondsLeft) }
                if (secondsLeft > 0) delay(1000)
            }
        }
    }

    fun checkVerified(manual: Boolean = true) {
        if (_state.value.isChecking) return
        viewModelScope.launch {
            _state.update { it.copy(isChecking = true, showNotVerified = false, checkFailed = false, justResent = false) }
            val isVerified = repository.refreshVerificationStatus()
            _state.update { it.copy(isChecking = false, showNotVerified = manual && isVerified == false, checkFailed = isVerified == null) }
            if (isVerified == true) _verified.send(Unit)
        }
    }

    fun resend() {
        if (_state.value.resendSecondsLeft > 0 || _state.value.isResending) return
        viewModelScope.launch {
            _state.update { it.copy(isResending = true, justResent = false, resendError = null, checkFailed = false) }
            val result = repository.resendVerificationEmail()
            val sent = result is AuthResult.Success
            _state.update {
                it.copy(isResending = false, justResent = sent, resendError = (result as? AuthResult.Failure)?.error, showNotVerified = false)
            }
            if (sent) startCooldown()
        }
    }

    fun signOut() = repository.signOut()
}

@Composable
fun VerifyEmailScreen(
    onVerified: () -> Unit,
    onUseDifferentEmail: () -> Unit,
    viewModel: VerifyEmailViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()

    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(owner, viewModel) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) viewModel.checkVerified(manual = false)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        viewModel.verified.collect { onVerified() }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(32.dp))
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Email,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.auth_verify_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.auth_verify_body, state.email),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))

            if (state.showNotVerified) {
                ErrorBanner(message = R.string.auth_error_not_verified)
                Spacer(Modifier.height(16.dp))
            }
            if (state.checkFailed) {
                ErrorBanner(message = R.string.auth_error_network)
                Spacer(Modifier.height(16.dp))
            }
            state.resendError?.let { error ->
                ErrorBanner(message = error.messageRes())
                Spacer(Modifier.height(16.dp))
            }
            if (state.justResent) {
                Text(
                    text = stringResource(R.string.auth_verify_sent),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
            }

            Button(
                onClick = { viewModel.checkVerified() },
                enabled = !state.isChecking,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = PlanningPocketTheme.extendedShapes.pill,
            ) {
                if (state.isChecking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.auth_verify_done),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            TextButton(
                onClick = viewModel::resend,
                enabled = state.resendSecondsLeft == 0 && !state.isResending,
            ) {
                Text(
                    text = if (state.resendSecondsLeft > 0) {
                        stringResource(R.string.auth_verify_resend_in, state.resendSecondsLeft)
                    } else {
                        stringResource(R.string.auth_verify_resend)
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            TextButton(
                onClick = {
                    viewModel.signOut()
                    onUseDifferentEmail()
                },
            ) {
                Text(
                    text = stringResource(R.string.auth_use_different_email),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
