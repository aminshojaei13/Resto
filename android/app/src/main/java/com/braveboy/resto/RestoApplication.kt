package com.braveboy.resto

import android.app.Application
import com.braveboy.resto.di.AppContainer
import com.braveboy.resto.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class RestoApplication : Application() {

    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)

        startKoin {
            androidLogger()
            androidContext(this@RestoApplication)
            modules(appModule)
        }
    }
}
