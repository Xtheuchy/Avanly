package com.theuchy.avanly

import android.app.Application
import com.theuchy.avanly.core.notifications.AvanlyNotificationHelper
import com.theuchy.avanly.core.notifications.ReminderRescheduleWorker
import com.theuchy.avanly.di.AvanlyAppContainer
import com.theuchy.avanly.di.DefaultAvanlyAppContainer

class AvanlyApplication : Application() {
    lateinit var container: AvanlyAppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAvanlyAppContainer(this)
        AvanlyNotificationHelper.ensureNotificationChannel(this)
        ReminderRescheduleWorker.enqueue(this)
    }
}
