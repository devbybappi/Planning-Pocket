package com.bappi.planningpocket

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bappi.planningpocket.data.auth.*
import com.bappi.planningpocket.ui.auth.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SignupRecoveryTest {
    private fun repository(created: Boolean) = object : AuthRepository by FakeAuthRepository() {
        override val currentUser = if (created) AuthUser("Test", "test@example.com", false) else null
        override suspend fun signUp(name: String, email: String, password: String) =
            AuthResult.Failure(AuthError.NETWORK, accountCreated = created)
        override suspend fun resendVerificationEmail() = AuthResult.Failure(AuthError.NETWORK)
    }

    private fun submit(repository: AuthRepository): AuthViewModel = AuthViewModel(repository).apply {
        onModeChange(AuthMode.SIGNUP)
        onNameChange("Test")
        onEmailChange("test@example.com")
        onPasswordChange("TestPassword1!")
        onConfirmPasswordChange("TestPassword1!")
        submit()
    }

    @Test fun createdAccountRecoversThroughVerification() = runBlocking {
        withContext(Dispatchers.Main) {
            val model = submit(repository(true))
            assertEquals(AuthEvent.GoVerifyEmail, withTimeout(3000) { model.events.first() })
            assertEquals("", model.state.value.password)
            assertFalse(model.state.value.isLoading)
        }
    }

    @Test fun failedCreationStaysOnFormAndFailedResendCanRetry() = runBlocking {
        withContext(Dispatchers.Main) {
            val model = submit(repository(false))
            assertEquals(AuthError.NETWORK, model.state.value.error)
            assertFalse(model.state.value.isLoading)
            val verification = VerifyEmailViewModel(repository(true))
            assertEquals(0, verification.state.value.resendSecondsLeft)
            verification.resend()
            assertEquals(AuthError.NETWORK, verification.state.value.resendError)
            assertFalse(verification.state.value.justResent)
            assertEquals(0, verification.state.value.resendSecondsLeft)
        }
    }
}
