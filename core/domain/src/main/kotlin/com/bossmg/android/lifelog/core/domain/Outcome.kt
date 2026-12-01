/*
 * Copyright 2026 MinGyu
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.bossmg.android.lifelog.core.domain

/**
 * Marker for every expected failure in the app.
 *
 * It bounds the error side of [Outcome], so a failure is always a closed, typed value
 * (an enum or a small sealed hierarchy) and never a raw exception or a server message.
 */
interface RootError

/**
 * The result of an operation that can fail in a way the caller must handle.
 *
 * Named `Outcome` rather than `Result` so it never competes with the default-imported
 * `kotlin.Result` and its extension functions.
 */
sealed interface Outcome<out D, out E : RootError> {
    data class Success<out D>(val data: D) : Outcome<D, Nothing>

    data class Failure<out E : RootError>(val error: E) : Outcome<Nothing, E>
}

/** An [Outcome] whose success carries no value. */
typealias EmptyOutcome<E> = Outcome<Unit, E>

inline fun <T, E : RootError, R> Outcome<T, E>.map(transform: (T) -> R): Outcome<R, E> =
    when (this) {
        is Outcome.Success -> Outcome.Success(transform(data))
        is Outcome.Failure -> this
    }

inline fun <T, E : RootError, R> Outcome<T, E>.flatMap(transform: (T) -> Outcome<R, E>): Outcome<R, E> =
    when (this) {
        is Outcome.Success -> transform(data)
        is Outcome.Failure -> this
    }

inline fun <T, E : RootError, F : RootError> Outcome<T, E>.mapError(transform: (E) -> F): Outcome<T, F> =
    when (this) {
        is Outcome.Success -> this
        is Outcome.Failure -> Outcome.Failure(transform(error))
    }

inline fun <T, E : RootError, R> Outcome<T, E>.fold(onSuccess: (T) -> R, onFailure: (E) -> R): R =
    when (this) {
        is Outcome.Success -> onSuccess(data)
        is Outcome.Failure -> onFailure(error)
    }

fun <T, E : RootError> Outcome<T, E>.getOrNull(): T? =
    when (this) {
        is Outcome.Success -> data
        is Outcome.Failure -> null
    }

inline fun <T, E : RootError> Outcome<T, E>.onSuccess(action: (T) -> Unit): Outcome<T, E> {
    if (this is Outcome.Success) action(data)
    return this
}

inline fun <T, E : RootError> Outcome<T, E>.onFailure(action: (E) -> Unit): Outcome<T, E> {
    if (this is Outcome.Failure) action(error)
    return this
}

fun <T, E : RootError> Outcome<T, E>.asEmptyOutcome(): EmptyOutcome<E> = map { }
