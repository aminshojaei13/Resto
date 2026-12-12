package com.braveboy.resto

import android.app.Application
import com.braveboy.resto.di.AppContainer
import com.braveboy.resto.di.appModule
import com.braveboy.resto.util.DueReminderNotifier
import com.braveboy.resto.util.DueReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class RestoApplication : Application() {

    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
        DueReminderNotifier.ensureChannel(this)
        CoroutineScope(Dispatchers.IO).launch {
            if (appContainer.tenantPreferences.dueRemindersEnabled.first()) {
                val hour = appContainer.tenantPreferences.dueReminderHour.first()
                DueReminderScheduler.scheduleDaily(this@RestoApplication, hour)
            }
        }

        startKoin {
            androidLogger()
            androidContext(this@RestoApplication)
            modules(appModule)
        }
    }
}
