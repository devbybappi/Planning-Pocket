package com.bappi.planningpocket

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bappi.planningpocket.data.auth.AuthError
import com.bappi.planningpocket.data.auth.AuthResult
import com.bappi.planningpocket.data.auth.FirebaseAuthRepository
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.net.URL
import java.util.UUID

/** Runs only against `firebase emulators:start --only auth --project demo-planning-pocket`. */
@RunWith(AndroidJUnit4::class)
class FirebaseEmailAuthEmulatorTest {
    @Test fun registrationVerificationLoginAndResetUseRealFirebaseAuthSdk() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val options = FirebaseOptions.Builder()
            .setApplicationId("1:1234567890:android:localtest")
            .setApiKey("local-emulator-only")
            .setProjectId("demo-planning-pocket")
            .build()
        val app = FirebaseApp.initializeApp(context, options, "auth-test-${UUID.randomUUID()}")
        val auth = FirebaseAuth.getInstance(app)
        // `adb reverse tcp:9099 tcp:9099` connects device localhost to the host emulator.
        auth.useEmulator("127.0.0.1", 9099)
        val repository = FirebaseAuthRepository(auth) { error("Google UI is outside this test") }
        val email = "planningpocket-${UUID.randomUUID()}@example.test"
        val password = "TestPassword1!"
        fun verificationCodes(): List<String> {
            val response = URL("http://127.0.0.1:9099/emulator/v1/projects/demo-planning-pocket/oobCodes").readText()
            val codes = JSONObject(response).getJSONArray("oobCodes")
            return (0 until codes.length()).map { codes.getJSONObject(it) }
                .filter { it.getString("email") == email && it.getString("requestType") == "VERIFY_EMAIL" }
                .map { it.getString("oobCode") }
        }
        try {
            assertEquals(AuthResult.Failure(AuthError.WEAK_PASSWORD), repository.signUp("Local Test", email, "123"))
            assertEquals(AuthResult.Success, repository.signUp("Local Test", email, password))
            val signupLink = verificationCodes().single()
            assertEquals(false, repository.currentUser?.isEmailVerified)
            assertEquals(false, repository.refreshVerificationStatus())
            assertEquals(AuthResult.Failure(AuthError.EMAIL_IN_USE), repository.signUp("Again", email, password))
            repository.signOut()
            assertEquals(AuthResult.Success, repository.logIn(email, password))
            assertEquals(false, repository.refreshVerificationStatus())
            assertEquals(AuthResult.Success, repository.resendVerificationEmail())
            val code = verificationCodes().last()
            assertNotEquals(signupLink, code)
            Tasks.await(auth.applyActionCode(code))
            assertEquals(true, repository.refreshVerificationStatus())
            assertEquals(true, Tasks.await(auth.currentUser!!.getIdToken(false)).claims["email_verified"])
            repository.signOut()
            assertNull(repository.currentUser)
            assertEquals(AuthResult.Failure(AuthError.INVALID_CREDENTIALS), repository.logIn(email, "wrong"))
            assertEquals(AuthResult.Success, repository.logIn(email, password))
            assertEquals(true, repository.currentUser?.isEmailVerified)
            assertEquals(AuthResult.Success, repository.sendPasswordReset(email))
        } finally {
            repository.signOut()
            app.delete()
        }
    }
}
