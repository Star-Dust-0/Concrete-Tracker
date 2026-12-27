package com.stardust.mixtracker.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.stardust.mixtracker.data.AppDatabase
import com.stardust.mixtracker.data.AppPreferences

class CrushingNotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val batchId = inputData.getLong(KEY_BATCH_ID, -1L)
        val stageDays = inputData.getInt(KEY_STAGE_DAYS, 0)
        val isDayBefore = inputData.getBoolean(KEY_IS_DAY_BEFORE, false)

        if (batchId <= 0L || stageDays <= 0) return Result.success()

        val prefs = AppPreferences(applicationContext)
        if (!prefs.areNotificationsEnabled) return Result.success()
        if (stageDays == 56 && !prefs.is56DayEnabled) return Result.success()
        if (isDayBefore && !prefs.isNotifyDayBeforeEnabled) return Result.success()
        if (!isDayBefore && !prefs.isNotifySameDayEnabled) return Result.success()

        val batch = AppDatabase.getDatabase(applicationContext)
            .concreteBatchDao()
            .getBatchById(batchId)
            ?: return Result.success()

        NotificationHelper.showCrushingNotification(
            context = applicationContext,
            batch = batch,
            stageDays = stageDays,
            isDayBefore = isDayBefore
        )
        return Result.success()
    }

    companion object {
        const val KEY_BATCH_ID = "batch_id"
        const val KEY_STAGE_DAYS = "stage_days"
        const val KEY_IS_DAY_BEFORE = "is_day_before"
    }
}
