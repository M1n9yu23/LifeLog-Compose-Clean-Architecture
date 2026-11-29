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

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import org.junit.jupiter.api.Test

class OutcomeTest {
    private val success: Outcome<Int, DataError.Local> = Outcome.Success(2)
    private val failure: Outcome<Int, DataError.Local> = Outcome.Failure(DataError.Local.DISK_FULL)

    @Test
    fun map_success_transformsValue() {
        assertThat(success.map { it * 10 }).isEqualTo(Outcome.Success(20))
    }

    @Test
    fun map_failure_keepsError() {
        assertThat(failure.map { it * 10 }).isEqualTo(Outcome.Failure(DataError.Local.DISK_FULL))
    }

    @Test
    fun flatMap_successThenFailure_returnsSecondFailure() {
        val result = success.flatMap { Outcome.Failure(DataError.Local.UNKNOWN) }

        assertThat(result).isEqualTo(Outcome.Failure(DataError.Local.UNKNOWN))
    }

    @Test
    fun flatMap_failure_skipsTransform() {
        var called = false

        val result =
            failure.flatMap {
                called = true
                Outcome.Success(it)
            }

        assertThat(called).isFalse()
        assertThat(result).isEqualTo(failure)
    }

    @Test
    fun mapError_failure_translatesError() {
        val result = failure.mapError { DataError.Network.UNKNOWN }

        assertThat(result).isEqualTo(Outcome.Failure(DataError.Network.UNKNOWN))
    }

    @Test
    fun mapError_success_keepsValue() {
        assertThat(success.mapError { DataError.Network.UNKNOWN }).isEqualTo(Outcome.Success(2))
    }

    @Test
    fun fold_eachBranch_collapsesToValue() {
        assertThat(success.fold(onSuccess = { "ok $it" }, onFailure = { "fail $it" })).isEqualTo("ok 2")
        assertThat(failure.fold(onSuccess = { "ok $it" }, onFailure = { "fail $it" })).isEqualTo("fail DISK_FULL")
    }

    @Test
    fun getOrNull_eachBranch_returnsValueOrNull() {
        assertThat(success.getOrNull()).isEqualTo(2)
        assertThat(failure.getOrNull()).isNull()
    }

    @Test
    fun onSuccess_onFailure_runOnlyMatchingSideEffect() {
        var successCalls = 0
        var failureCalls = 0

        success.onSuccess { successCalls++ }.onFailure { failureCalls++ }
        failure.onSuccess { successCalls++ }.onFailure { failureCalls++ }

        assertThat(successCalls).isEqualTo(1)
        assertThat(failureCalls).isEqualTo(1)
    }

    @Test
    fun asEmptyOutcome_success_dropsValue() {
        val result = success.asEmptyOutcome()

        assertThat(result is Outcome.Success && result.data == Unit).isTrue()
    }
}
