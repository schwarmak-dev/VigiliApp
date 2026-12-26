package com.example.workers

import android.content.Context
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.UUID
import java.util.concurrent.TimeUnit

object MessageScheduler {
    const val KEY_SCHEDULED_ID = "scheduled_id"

    fun enqueue(
        context: Context,
        scheduledId: String,
        scheduledAtMillis: Long,
        requiresNetwork: Boolean
    ): String {
        val delayMs = (scheduledAtMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (requiresNetwork) NetworkType.CONNECTED else NetworkType.NOT_REQUIRED)
            .build()
        val request = OneTimeWorkRequestBuilder<ScheduledMessageWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .setInputData(Data.Builder().putString(KEY_SCHEDULED_ID, scheduledId).build())
            .addTag("scheduled_msg_$scheduledId")
            .build()
        WorkManager.getInstance(context.applicationContext).enqueue(request)
        return request.id.toString()
    }

    fun cancel(context: Context, workId: String?) {
        if (workId.isNullOrBlank()) return
        runCatching {
            val uuid = UUID.fromString(workId)
            WorkManager.getInstance(context.applicationContext).cancelWorkById(uuid)
        }
    }

    fun reschedule(
        context: Context,
        scheduledId: String,
        oldWorkId: String?,
        newScheduledAtMillis: Long,
        requiresNetwork: Boolean
    ): String {
        cancel(context, oldWorkId)
        return enqueue(context, scheduledId, newScheduledAtMillis, requiresNetwork)
    }
}
