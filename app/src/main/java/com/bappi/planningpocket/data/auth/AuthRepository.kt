package com.bappi.planningpocket.data.auth

import android.content.Context



enum class AuthError {
    CANCELLED,
    INVALID_CREDENTIALS,
    EMAIL_IN_USE,
    DISPOSABLE_EMAIL,
    EMAIL_NOT_VERIFIED,
    NETWORK,
    TOO_MANY_REQUESTS,
    WEAK_PASSWORD,
    UNKNOWN,
}

sealed interface AuthResult {
    data object Success : AuthResult
    data class Failure(val error: AuthError, val accountCreated: Boolean = false) : AuthResult
}

data class AuthUser(
    val name: String,
    val email: String,
    val isEmailVerified: Boolean,
    val uid: String = email,
)

interface AuthRepository {
    /** The signed-in user, or null. With Firebase this survives app restarts. */
    val currentUser: AuthUser?

    suspend fun signUp(name: String, email: String, password: String): AuthResult
    suspend fun logIn(email: String, password: String): AuthResult
    suspend fun signInWithGoogle(context: Context): AuthResult
    suspend fun sendPasswordReset(email: String): AuthResult
    suspend fun resendVerificationEmail(): AuthResult

    /** Re-checks with the server whether the user clicked the verification link. */
    /** True/false from the server, or null if the status could not be checked. */
    suspend fun refreshVerificationStatus(): Boolean?

    fun signOut()
}

object AuthProvider {
    val changes = kotlinx.coroutines.flow.MutableStateFlow(0L)
    val repository: AuthRepository by lazy { FirebaseAuthRepository() }
}
