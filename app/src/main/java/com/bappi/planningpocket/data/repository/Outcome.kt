package com.bappi.planningpocket.data.repository

/**
 * What a repository write returns: either a value or a specific, translatable error.
 * Screens `when` over it, so a new error can't be forgotten.
 */
sealed interface Outcome<out T, out E> {
    data class Success<T>(val value: T) : Outcome<T, Nothing>
    data class Failure<E>(val error: E) : Outcome<Nothing, E>
}
