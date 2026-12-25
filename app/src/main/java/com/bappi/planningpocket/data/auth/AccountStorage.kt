package com.bappi.planningpocket.data.auth

import android.content.Context
import java.security.MessageDigest

/** Account files never reuse the legacy database or contain a raw user identifier. */
@ConsistentCopyVisibility
data class AccountStorage private constructor(val databaseName: String, val preferencesName: String) {
    companion object {
        val signedOut = AccountStorage("signed_out.db", "signed_out_settings")

        // Pin a single store on upgrade. Never guess ownership from a list of databases.
        fun local(context: Context): AccountStorage {
            val local = context.getSharedPreferences("local_store", Context.MODE_PRIVATE)
            local.getString("database", null)?.let { database ->
                if (database == signedOut.databaseName) return signedOut
                val key = database.removePrefix("account_").removeSuffix(".db")
                if (key.matches(Regex("[a-f0-9]{64}"))) return AccountStorage(database, "account_settings_" + key)
            }
            val auth = if (context.databaseList().any { it.startsWith("account_") && it.endsWith(".db") }) {
                com.google.firebase.FirebaseApp.initializeApp(context)?.let {
                    com.google.firebase.auth.FirebaseAuth.getInstance(it)
                }
            } else null
            val user = auth?.currentUser
            val session = context.getSharedPreferences("inbox_session", Context.MODE_PRIVATE)
            // Published v1.1 had no inbox gate. Later test builds also required local approval.
            val storage = upgradeStore(
                uid = user?.uid,
                verified = user?.isEmailVerified == true,
                hasAttempt = session.contains("attempt"),
                approvedUid = session.getString("uid", null)?.takeIf { session.getBoolean("approved", false) },
            )
            if (local.edit().putString("database", storage.databaseName).commit() && user != null) {
                auth?.signOut()
                session.edit().clear().apply()
            }
            return storage
        }

        internal fun upgradeStore(
            uid: String?,
            verified: Boolean,
            hasAttempt: Boolean,
            approvedUid: String?,
        ): AccountStorage {
            if (uid.isNullOrBlank() || !verified || (hasAttempt && approvedUid != uid)) return signedOut
            return forUser(uid)
        }

        fun forUser(uid: String): AccountStorage {
            require(uid.isNotBlank())
            val key = MessageDigest.getInstance("SHA-256")
                .digest(uid.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
            return AccountStorage("account_$key.db", "account_settings_$key")
        }
    }
}
