package com.example.dailyyoga

import android.app.Application
import com.example.dailyyoga.core.reminder.ReminderWorker
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class DailyYogaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ReminderWorker.createChannel(this)
    }
}
