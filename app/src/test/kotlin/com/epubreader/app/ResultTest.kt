package com.epubreader.app

import com.epubreader.core.util.Result
import org.junit.Assert.*
import org.junit.Test

class ResultTest {

    @Test
    fun `Result.Success creation and value access`() {
        val result = Result.success("test value")

        assertTrue(result.isSuccess())
        assertFalse(result.isFailure())
        assertEquals("test value", result.getOrNull())
        assertEquals("test value", result.getOrThrow())
        assertEquals("test value", result.getOrElse("default"))
    }

    @Test
    fun `Result.Failure creation and exception access`() {
        val exception = IllegalArgumentException("test error")
        val result = Result.failure<String>(exception)

        assertFalse(result.isSuccess())
        assertTrue(result.isFailure())
        assertNull(result.getOrNull())
        assertEquals(exception, assertThrows(IllegalArgumentException::class.java) { result.getOrThrow() })
        assertEquals("default", result.getOrElse("default"))
    }

    @Test
    fun `Result.Success map transforms value`() {
        val result = Result.success(5)
        val mapped = result.map { it * 2 }

        assertTrue(mapped.isSuccess())
        assertEquals(10, mapped.getOrThrow())
    }

    @Test
    fun `Result.Failure map preserves failure`() {
        val exception = IllegalArgumentException("test error")
        val result = Result.failure<Int>(exception)
        val mapped = result.map { it * 2 }

        assertTrue(mapped.isFailure())
        assertEquals(exception, mapped.getOrNull()?.let { throw AssertionError() } ?: mapped.fold({ throw AssertionError() }, { it }))
    }

    @Test
    fun `Result.Success flatMap chains successfully`() {
        val result = Result.success(5)
        val flatMapped = result.flatMap { value ->
            if (value > 0) Result.success(value * 10) else Result.failure(IllegalArgumentException("Not positive"))
        }

        assertTrue(flatMapped.isSuccess())
        assertEquals(50, flatMapped.getOrThrow())
    }

    @Test
    fun `Result.Success flatMap chains to failure`() {
        val result = Result.success(-5)
        val flatMapped = result.flatMap { value ->
            if (value > 0) Result.success(value * 10) else Result.failure(IllegalArgumentException("Not positive"))
        }

        assertTrue(flatMapped.isFailure())
        val exception = flatMapped.fold({ throw AssertionError() }, { it })
        assertEquals("Not positive", exception.message)
    }

    @Test
    fun `Result.Failure flatMap preserves failure`() {
        val exception = IllegalArgumentException("original error")
        val result = Result.failure<Int>(exception)
        val flatMapped = result.flatMap { Result.success(it * 10) }

        assertTrue(flatMapped.isFailure())
        val caughtException = flatMapped.fold({ throw AssertionError() }, { it })
        assertEquals(exception, caughtException)
    }

    @Test
    fun `Result.Success onSuccess executes action`() {
        var capturedValue: String? = null
        val result = Result.success("test")
        val returned = result.onSuccess { capturedValue = it }

        assertEquals("test", capturedValue)
        assertSame(result, returned) // Should return same instance
    }

    @Test
    fun `Result.Failure onSuccess does not execute action`() {
        var capturedValue: String? = null
        val exception = IllegalArgumentException("error")
        val result = Result.failure<String>(exception)
        val returned = result.onSuccess { capturedValue = it }

        assertNull(capturedValue)
        assertSame(result, returned)
    }

    @Test
    fun `Result.Failure onFailure executes action`() {
        var capturedException: Throwable? = null
        val exception = IllegalArgumentException("error")
        val result = Result.failure<String>(exception)
        val returned = result.onFailure { capturedException = it }

        assertEquals(exception, capturedException)
        assertSame(result, returned)
    }

    @Test
    fun `Result.Success onFailure does not execute action`() {
        var capturedException: Throwable? = null
        val result = Result.success("test")
        val returned = result.onFailure { capturedException = it }

        assertNull(capturedException)
        assertSame(result, returned)
    }

    @Test
    fun `Result.Success fold returns success value`() {
        val result = Result.success(42)
        val folded = result.fold(
            onSuccess = { it * 2 },
            onFailure = { 0 }
        )

        assertEquals(84, folded)
    }

    @Test
    fun `Result.Failure fold returns failure value`() {
        val result = Result.failure<Int>(IllegalArgumentException("error"))
        val folded = result.fold(
            onSuccess = { it * 2 },
            onFailure = { it.message?.length ?: 0 }
        )

        assertEquals("error".length, folded)
    }

    @Test
    fun `Result orElse returns value or default`() {
        val success = Result.success("value")
        val failure = Result.failure<String>(IllegalArgumentException("error"))

        assertEquals("value", success.orElse("default"))
        assertEquals("default", failure.orElse("default"))
    }

    @Test
    fun `Result orElseThrow throws on failure`() {
        val success = Result.success("value")
        val failure = Result.failure<String>(IllegalArgumentException("error"))

        assertEquals("value", success.orElseThrow())
        assertThrows(IllegalArgumentException::class.java) { failure.orElseThrow() }
    }

    @Test
    fun `Result extension functions work`() {
        val success = Result.success(10)
        val failure = Result.failure<Int>(IllegalArgumentException("error"))

        assertEquals(10, success.orElse(0))
        assertEquals(0, failure.orElse(0))

        assertEquals(10, success.orElseThrow())
        assertThrows(IllegalArgumentException::class.java) { failure.orElseThrow() }
    }

    @Test
    fun `Result companion object factory methods`() {
        val success = Result.success("test")
        val failure = Result.failure<String>(IllegalArgumentException("test"))

        assertTrue(success.isSuccess())
        assertTrue(failure.isFailure())
    }

    @Test
    fun `Complex chaining scenario`() {
        // Simulate a parsing pipeline: parse -> validate -> transform
        fun parseInput(input: String): Result<Int> =
            try {
                Result.success(input.toInt())
            } catch (e: NumberFormatException) {
                Result.failure(e)
            }

        fun validatePositive(value: Int): Result<Int> =
            if (value > 0) Result.success(value) else Result.failure(IllegalArgumentException("Must be positive"))

        fun double(value: Int): Result<Int> = Result.success(value * 2)

        // Success case
        val result1 = parseInput("5")
            .flatMap { validatePositive(it) }
            .flatMap { double(it) }

        assertTrue(result1.isSuccess())
        assertEquals(10, result1.getOrThrow())

        // Failure at parse
        val result2 = parseInput("abc")
            .flatMap { validatePositive(it) }
            .flatMap { double(it) }

        assertTrue(result2.isFailure())

        // Failure at validation
        val result3 = parseInput("-5")
            .flatMap { validatePositive(it) }
            .flatMap { double(it) }

        assertTrue(result3.isFailure())
    }

    @Test
    fun `Result with nullable values`() {
        val successWithNull: Result<String?> = Result.success(null)
        val failure: Result<String?> = Result.failure(IllegalArgumentException("error"))

        assertTrue(successWithNull.isSuccess())
        assertNull(successWithNull.getOrNull())
        assertNull(successWithNull.getOrElse("default"))

        assertTrue(failure.isFailure())
        assertNull(failure.getOrNull())
        assertEquals("default", failure.getOrElse("default"))
    }
}