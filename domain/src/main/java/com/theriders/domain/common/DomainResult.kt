package com.theriders.domain.common

/**
 * Result type returned by every repository / use case.
 * Failures carry a typed [E] so the presentation layer can branch without parsing strings.
 */
sealed interface DomainResult<out T, out E> {
    data class Success<out T>(val data: T) : DomainResult<T, Nothing>
    data class Failure<out E>(val error: E) : DomainResult<Nothing, E>
}

inline fun <T, E, R> DomainResult<T, E>.map(transform: (T) -> R): DomainResult<R, E> = when (this) {
    is DomainResult.Success -> DomainResult.Success(transform(data))
    is DomainResult.Failure -> this
}

inline fun <T, E> DomainResult<T, E>.onSuccess(block: (T) -> Unit): DomainResult<T, E> {
    if (this is DomainResult.Success) block(data)
    return this
}
