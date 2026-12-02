package com.bappi.planningpocket.data.auth
import kotlinx.coroutines.delay
class FakeAuthRepository : AuthRepository {

    private data class Account(
        val name: String,
        val password: String,
        var isVerified: Boolean,
    )

    private val accounts = mutableMapOf<String, Account>()
    private var verificationChecks = 0

    override var currentUser: AuthUser? = null
        private set

    override suspend fun signUp(name: String, email: String, password: String): AuthResult {
        delay(NETWORK_DELAY_MS)
        val key = email.lowercase()
        if (accounts.containsKey(key)) return AuthResult.Failure(AuthError.EMAIL_IN_USE)
        accounts[key] = Account(name = name, password = password, isVerified = false)
        verificationChecks = 0
        currentUser = AuthUser(name = name, email = key, isEmailVerified = false)
        return AuthResult.Success
    }

    override suspend fun logIn(email: String, password: String): AuthResult {
        delay(NETWORK_DELAY_MS)
        val key = email.lowercase()
        val account = accounts[key]
        if (account == null || account.password != password) {
            return AuthResult.Failure(AuthError.INVALID_CREDENTIALS)
        }
        verificationChecks = 0
        currentUser = AuthUser(name = account.name, email = key, isEmailVerified = account.isVerified)
        return AuthResult.Success
    }

    override suspend fun signInWithGoogle(context: android.content.Context): AuthResult {
        delay(NETWORK_DELAY_MS)
        currentUser = AuthUser(
            name = "Google User",
            email = "google.user@gmail.com",
            isEmailVerified = true, // Google accounts come pre-verified
        )
        return AuthResult.Success
    }

    override suspend fun sendPasswordReset(email: String): AuthResult {
        delay(NETWORK_DELAY_MS)
        return AuthResult.Success
    }

    override suspend fun resendVerificationEmail(): AuthResult {
        delay(NETWORK_DELAY_MS / 2)
        return if (currentUser == null) AuthResult.Failure(AuthError.UNKNOWN) else AuthResult.Success
    }

    override suspend fun refreshVerificationStatus(): Boolean {
        delay(NETWORK_DELAY_MS)
        val user = currentUser ?: return false
        val account = accounts[user.email]
        verificationChecks++
        val verified = account?.isVerified == true || verificationChecks >= 2
        if (verified) {
            account?.isVerified = true
            currentUser = user.copy(isEmailVerified = true)
        }
        return verified
    }

    override fun signOut() {
        currentUser = null
        verificationChecks = 0
    }

    private companion object {
        const val NETWORK_DELAY_MS = 700L
    }
}


