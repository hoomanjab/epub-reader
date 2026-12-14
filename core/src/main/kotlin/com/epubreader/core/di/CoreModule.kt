package com.epubreader.core.di

class ResultUtil {
    fun <T> success(value: T): Result<T> = Result.Success(value)
    fun <T> failure(exception: Throwable): Result<T> = Result.Failure(exception)
    fun <T> runCatching(block: () -> T): Result<T> {
        return try {
            Result.Success(block())
        } catch (e: Throwable) {
            Result.Failure(e)
        }
    }
}

// Simple singleton instance
object CoreModule {
    val resultUtil: ResultUtil = ResultUtil()
}