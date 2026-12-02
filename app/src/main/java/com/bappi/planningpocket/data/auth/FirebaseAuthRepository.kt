package com.bappi.planningpocket.data.auth

import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Real Firebase operations. The Google UI supplies an ID token through [googleIdToken]. */
class FirebaseAuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val googleIdToken: suspend (android.content.Context) -> String = GoogleSignIn::token,
) : AuthRepository {
    override val currentUser: AuthUser?
        get() = auth.currentUser?.let {
            AuthUser(it.displayName.orEmpty(), it.email.orEmpty(), it.isEmailVerified, it.uid)
        }

    override suspend fun signUp(name: String, email: String, password: String): AuthResult {
        var accountCreated = false
        val result = operation {
            val user = requireNotNull(auth.createUserWithEmailAndPassword(email.trim(), password).awaitResult().user)
            accountCreated = true
            user.sendEmailVerification().awaitResult()
            user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build()).awaitResult()
        }
        // Account creation cannot be rolled back by a later profile/email failure.
        // Let the UI recover through verification instead of attempting duplicate signup.
        return if (result is AuthResult.Failure) result.copy(accountCreated = accountCreated) else result
    }

    override suspend fun logIn(email: String, password: String): AuthResult = operation {
        auth.signInWithEmailAndPassword(email.trim(), password).awaitResult()
    }

    override suspend fun signInWithGoogle(context: android.content.Context): AuthResult = operation {
        val token = googleIdToken(context)
        require(token.isNotBlank())
        auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).awaitResult()
    }

    override suspend fun sendPasswordReset(email: String): AuthResult = operation {
        auth.sendPasswordResetEmail(email.trim()).awaitResult()
    }

    override suspend fun resendVerificationEmail(): AuthResult = operation {
        requireNotNull(auth.currentUser).sendEmailVerification().awaitResult()
    }

    override suspend fun refreshVerificationStatus(): Boolean? {
        val user = auth.currentUser ?: return false
        return when (operation {
            user.reload().awaitResult()
            if (user.isEmailVerified) user.getIdToken(true).awaitResult()
        }) {
            AuthResult.Success -> auth.currentUser?.let { it.uid == user.uid && it.isEmailVerified } == true
            is AuthResult.Failure -> null
        }
    }

    override fun signOut() {
        auth.signOut()
        AuthProvider.changes.value += 1
    }

    private suspend fun operation(block: suspend () -> Unit): AuthResult = try {
        block()
        AuthResult.Success
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        AuthResult.Failure(when (error) {
            is androidx.credentials.exceptions.GetCredentialCancellationException -> AuthError.CANCELLED
            is com.google.firebase.FirebaseTooManyRequestsException -> AuthError.TOO_MANY_REQUESTS
            is com.google.firebase.auth.FirebaseAuthWeakPasswordException -> AuthError.WEAK_PASSWORD
            is FirebaseNetworkException -> AuthError.NETWORK
            is FirebaseAuthUserCollisionException -> AuthError.EMAIL_IN_USE
            is FirebaseAuthInvalidCredentialsException, is FirebaseAuthInvalidUserException -> AuthError.INVALID_CREDENTIALS
            else -> AuthError.UNKNOWN
        })
    } finally {
        AuthProvider.changes.value += 1
    }
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        if (continuation.isActive) {
            if (task.isSuccessful) continuation.resume(task.result)
            else if (task.isCanceled) continuation.cancel()
            else continuation.resumeWithException(task.exception ?: IllegalStateException("Firebase task failed"))
        }
    }
}
