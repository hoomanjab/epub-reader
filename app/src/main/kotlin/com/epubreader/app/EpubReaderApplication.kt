package com.epubreader.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class EpubReaderApplication : Application() {
    override fun onCreate() {
        super.onCreate()
    }
}