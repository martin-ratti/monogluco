package com.monogluco.app

import android.app.Application
import com.monogluco.app.di.AppContainer

class MonoGlucoApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
