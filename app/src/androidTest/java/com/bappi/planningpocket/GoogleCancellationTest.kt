package com.bappi.planningpocket

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bappi.planningpocket.data.auth.AuthError
import com.bappi.planningpocket.data.auth.AuthResult
import com.bappi.planningpocket.data.auth.FirebaseAuthRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GoogleCancellationTest {
    @Test
    fun cancelledAccountChooserPreservesExistingSession() = runBlocking {
        val firebase = com.google.firebase.FirebaseApp.initializeApp(InstrumentationRegistry.getInstrumentation().targetContext)
        val auth = FirebaseAuth.getInstance(checkNotNull(firebase))
        val originalUid = auth.currentUser?.uid
        val repository = FirebaseAuthRepository(auth) {
            throw GetCredentialCancellationException()
        }

        val result = repository.signInWithGoogle(InstrumentationRegistry.getInstrumentation().targetContext)

        assertEquals(AuthResult.Failure(AuthError.CANCELLED), result)
        assertEquals(originalUid, auth.currentUser?.uid)
    }
}
