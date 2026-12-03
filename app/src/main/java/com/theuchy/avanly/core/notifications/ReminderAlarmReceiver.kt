package com.theuchy.avanly.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.theuchy.avanly.AvanlyApplication
import com.theuchy.avanly.domain.model.TaskStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        if (reminderId <= 0L) return

        val pendingResult = goAsync()
        val app = context.applicationContext as? AvanlyApplication
        if (app == null) {
            pendingResult.finish()
            return
        }
        val container = app.container

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val preferences = container.userPreferencesRepository.preferencesFlow.first()
                val nowMillis = System.currentTimeMillis()
                when (action) {
                    ACTION_TRIGGER_REMINDER -> {
                        val reminder = container.reminderRepository.getReminderById(reminderId)
                        if (reminder != null && reminder.isEnabled) {
                            if (preferences.notificationsEnabled) {
                                AvanlyNotificationHelper.showReminderNotification(
                                    context = context,
                                    reminder = reminder,
                                    snoozeMinutes = preferences.defaultSnoozeMinutes
                                )
                            }
                            val nextState = reminder.advanceAfterTrigger(nowMillis)
                            container.reminderRepository.saveReminder(nextState)
                            if (nextState.isEnabled && preferences.notificationsEnabled) {
                                container.reminderScheduler.schedule(nextState)
                            } else {
                                container.reminderScheduler.cancel(reminder.id)
                            }
                        }
                    }

                    ACTION_SNOOZE_REMINDER -> {
                        NotificationManagerCompat.from(context)
                            .cancel(AndroidReminderScheduler.reminderRequestCode(reminderId))
                        val current = container.reminderRepository.getReminderById(reminderId)
                        if (current != null) {
                            val snoozeMillis = current.computeSnoozedDateTime(
                                nowMillis = nowMillis,
                                snoozeMinutes = preferences.defaultSnoozeMinutes
                            )
                            container.reminderRepository.snoozeReminder(reminderId, snoozeMillis)
                            val updated = container.reminderRepository.getReminderById(reminderId)
                            if (updated != null && preferences.notificationsEnabled) {
                                container.reminderScheduler.schedule(updated)
                            }
                        }
                    }

                    ACTION_COMPLETE_REMINDER -> {
                        NotificationManagerCompat.from(context)
                            .cancel(AndroidReminderScheduler.reminderRequestCode(reminderId))
                        val reminder = container.reminderRepository.getReminderById(reminderId)
                        container.reminderRepository.setReminderEnabled(reminderId, false)
                        container.reminderScheduler.cancel(reminderId)
                        val linkedTaskId = reminder?.taskId
                        if (linkedTaskId != null) {
                            container.taskRepository.updateTaskStatus(linkedTaskId, TaskStatus.COMPLETED)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_REMINDER = "com.theuchy.avanly.action.TRIGGER_REMINDER"
        const val ACTION_SNOOZE_REMINDER = "com.theuchy.avanly.action.SNOOZE_REMINDER"
        const val ACTION_COMPLETE_REMINDER = "com.theuchy.avanly.action.COMPLETE_REMINDER"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
    }
}
