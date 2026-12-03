package com.theuchy.avanly.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.theuchy.avanly.AvanlyApplication
import com.theuchy.avanly.domain.model.ReminderRepeatMode
import kotlinx.coroutines.flow.first

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val validActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
        if (intent?.action in validActions) {
            ReminderRescheduleWorker.enqueue(context)
        }
    }
}

class ReminderRescheduleWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? AvanlyApplication ?: return Result.success()
        val container = app.container
        val prefs = container.userPreferencesRepository.preferencesFlow.first()
        val enabledReminders = container.reminderRepository.getEnabledRemindersSnapshot()
        val now = System.currentTimeMillis()

        if (!prefs.notificationsEnabled) {
            container.reminderScheduler.cancelAll(enabledReminders.map { it.id })
            return Result.success()
        }

        enabledReminders.forEach { reminder ->
            if (reminder.reminderDateTime > now) {
                container.reminderScheduler.schedule(reminder)
            } else if (reminder.repeatMode != ReminderRepeatMode.ONCE) {
                val advanced = reminder.advanceAfterTrigger(now)
                container.reminderRepository.saveReminder(advanced)
                if (advanced.isEnabled) {
                    container.reminderScheduler.schedule(advanced)
                }
            } else {
                container.reminderRepository.setReminderEnabled(reminder.id, false)
            }
        }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "avanly_reschedule_reminders_work"

        fun enqueue(context: Context) {
            val request = OneTimeWorkRequestBuilder<ReminderRescheduleWorker>().build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
