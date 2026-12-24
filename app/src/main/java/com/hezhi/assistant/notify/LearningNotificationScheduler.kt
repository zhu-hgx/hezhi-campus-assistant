package com.hezhi.assistant.notify

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.hezhi.assistant.data.LocalStore
import com.hezhi.assistant.learning.LearningNotificationPrefs
import com.hezhi.assistant.learning.SessionStore
import java.io.File
import java.time.Duration
import java.util.concurrent.TimeUnit

object LearningNotificationScheduler {
    private const val WORK_NAME = "learning_todo_check"

    fun ensure(context: Context) {
        val app = context.applicationContext
        val store = LocalStore(File(app.filesDir, "store"))
        val active = LearningNotificationPrefs.enabled(store) &&
            SessionStore.mode() == SessionStore.MODE_REAL &&
            SessionStore.hasCookies()
        if (!active) {
            cancel(app)
            return
        }
        val request = PeriodicWorkRequestBuilder<LearningNotificationWorker>(Duration.ofMinutes(30))
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .build()
        runCatching {
            WorkManager.getInstance(app).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }
    }

    fun cancel(context: Context) {
        runCatching { WorkManager.getInstance(context.applicationContext).cancelUniqueWork(WORK_NAME) }
    }
}
