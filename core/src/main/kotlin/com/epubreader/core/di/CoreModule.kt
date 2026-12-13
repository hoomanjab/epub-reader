package com.epubreader.core.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CoreModule {
    @Provides
    @Singleton
    fun provideResultUtil(): ResultUtil = ResultUtil()
}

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