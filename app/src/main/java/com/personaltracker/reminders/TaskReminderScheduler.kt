package com.personaltracker.reminders

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.personaltracker.data.TrackerTask
import java.util.Calendar
import java.util.concurrent.TimeUnit

object TaskReminderScheduler {
    fun schedule(context: Context, task: TrackerTask) {
        if (task.isDone || task.dueAt == null) {
            cancel(context, task.id)
            return
        }
        val reminderAt = Calendar.getInstance().apply {
            timeInMillis = task.dueAt
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val delay = reminderAt - System.currentTimeMillis()
        if (delay <= 0L) {
            cancel(context, task.id)
            return
        }
        val request = OneTimeWorkRequestBuilder<TaskReminderWorker>()
            .setInputData(
                Data.Builder()
                    .putLong(TaskReminderWorker.KEY_TASK_ID, task.id)
                    .putString(TaskReminderWorker.KEY_TITLE, task.title)
                    .build()
            )
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "liora-task-reminder-${task.id}",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancel(context: Context, taskId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork("liora-task-reminder-$taskId")
    }
}
