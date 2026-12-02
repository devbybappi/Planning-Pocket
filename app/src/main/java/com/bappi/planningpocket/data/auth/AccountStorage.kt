package com.bappi.planningpocket.data.auth

import java.security.MessageDigest

/** Account files never reuse the legacy database or contain a raw user identifier. */
@ConsistentCopyVisibility
data class AccountStorage private constructor(val databaseName: String, val preferencesName: String) {
    companion object {
        val signedOut = AccountStorage("signed_out.db", "signed_out_settings")
        fun forUser(uid: String): AccountStorage {
            require(uid.isNotBlank())
            val key = MessageDigest.getInstance("SHA-256")
                .digest(uid.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
            return AccountStorage("account_$key.db", "account_settings_$key")
        }
    }
}
