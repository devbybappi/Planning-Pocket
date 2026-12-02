package com.bappi.planningpocket.domain.auth



import android.util.Patterns

/** Which of the five password requirements are currently satisfied. */
data class PasswordRules(
    val hasMinLength: Boolean,
    val hasUppercase: Boolean,
    val hasLowercase: Boolean,
    val hasDigit: Boolean,
    val hasSpecial: Boolean,
) {
    val allMet: Boolean
        get() = hasMinLength && hasUppercase && hasLowercase && hasDigit && hasSpecial
}

object AuthValidator {

    const val MIN_PASSWORD_LENGTH = 8

    fun checkPassword(password: String): PasswordRules = PasswordRules(
        hasMinLength = password.length >= MIN_PASSWORD_LENGTH,
        hasUppercase = password.any { it.isUpperCase() },
        hasLowercase = password.any { it.isLowerCase() },
        hasDigit = password.any { it.isDigit() },
        hasSpecial = password.any { !it.isLetterOrDigit() && !it.isWhitespace() },
    )

    fun isValidEmail(email: String): Boolean =
        Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()

    /**
     * First line of defence against temp-mail services.
     *
     * This starter list is client-side guidance only and can be bypassed.
     * Server verification, rather than this list, controls account access.
     */
    fun isDisposableEmail(email: String): Boolean {
        val domain = email.trim().substringAfterLast('@', "").lowercase()
        return domain in DISPOSABLE_DOMAINS
    }

    private val DISPOSABLE_DOMAINS = setOf(
        "mailinator.com",
        "guerrillamail.com",
        "guerrillamail.net",
        "guerrillamail.org",
        "sharklasers.com",
        "10minutemail.com",
        "10minutemail.net",
        "20minutemail.com",
        "tempmail.com",
        "temp-mail.org",
        "temp-mail.io",
        "tempail.com",
        "tempinbox.com",
        "yopmail.com",
        "yopmail.net",
        "throwawaymail.com",
        "trashmail.com",
        "getnada.com",
        "nada.email",
        "dispostable.com",
        "maildrop.cc",
        "fakeinbox.com",
        "mailnesia.com",
        "mohmal.com",
        "emailondeck.com",
        "mintemail.com",
        "mytemp.email",
        "burnermail.io",
        "moakt.com",
        "spambox.us",
        "discard.email",
        "mailcatch.com",
        "inboxkitten.com",
        "tmpmail.org",
        "tmpmail.net",
        "emailfake.com",
        "fakemail.net",
        "mail.tm",
        "1secmail.com",
        "tempr.email",
    )
}
