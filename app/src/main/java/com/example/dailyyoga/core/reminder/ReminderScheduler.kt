package com.example.dailyyoga.core.reminder

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.dailyyoga.core.domain.ReminderTimeCalculator
import com.example.dailyyoga.core.model.ReminderSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.DayOfWeek
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject

interface ReminderScheduler {
    /** Schedules the next reminder for [settings], or cancels reminders when disabled. */
    fun apply(settings: ReminderSettings)
}

class WorkManagerReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : ReminderScheduler {
    override fun apply(settings: ReminderSettings) = schedule(context, settings)

    companion object {
        private const val WORK_NAME = "daily_yoga_reminder"
        internal const val KEY_HOUR = "hour"
        internal const val KEY_MINUTE = "minute"
        internal const val KEY_DAYS = "days"

        fun schedule(context: Context, settings: ReminderSettings) {
            val workManager = WorkManager.getInstance(context)
            val now = ZonedDateTime.now()
            val next = if (settings.enabled) {
                ReminderTimeCalculator.nextTrigger(now, settings.hour, settings.minute, settings.days)
            } else {
                null
            }
            if (next == null) {
                workManager.cancelUniqueWork(WORK_NAME)
                return
            }
            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS)
                .setInputData(
                    workDataOf(
                        KEY_HOUR to settings.hour,
                        KEY_MINUTE to settings.minute,
                        KEY_DAYS to settings.days.map(DayOfWeek::name).toTypedArray(),
                    ),
                )
                .build()
            workManager.enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
        }
    }
}
