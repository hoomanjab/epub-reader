package com.epubreader.core.di

class ResultUtil {
    fun <T> success(value: T): Result<T> = Result.success(value)
    fun <T> failure(exception: Throwable): Result<T> = Result.failure(exception)
    fun <T> runCatching(block: () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }
}

// Simple singleton instance
object CoreModule {
    val resultUtil: ResultUtil = ResultUtil()
}