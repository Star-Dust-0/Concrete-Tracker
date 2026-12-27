package com.stardust.mixtracker.notification

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.stardust.mixtracker.data.AppDatabase
import com.stardust.mixtracker.data.AppPreferences
import com.stardust.mixtracker.data.ConcreteBatch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

object NotificationScheduler {

    private val ALL_STAGES = listOf(7, 28, 56)

    fun scheduleForBatch(context: Context, batch: ConcreteBatch) {
        val prefs = AppPreferences(context)
        val workManager = WorkManager.getInstance(context.applicationContext)

        if (!prefs.areNotificationsEnabled) {
            cancelForBatch(context, batch.id)
            return
        }

        val pouringDate = LocalDate.ofEpochDay(batch.castingDateEpochDay)
        val notifyTime = LocalTime.of(prefs.notificationHour, prefs.notificationMinute)
        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)

        for (stage in ALL_STAGES) {
            val isStageActive = (stage != 56) || prefs.is56DayEnabled
            val crushingDate = pouringDate.plusDays(stage.toLong())

            // 1. Reminder 1 day before crushing
            val beforeWorkName = uniqueWorkName(batch.id, stage, isDayBefore = true)
            if (isStageActive && prefs.isNotifyDayBeforeEnabled) {
                val targetDateTime = ZonedDateTime.of(crushingDate.minusDays(1), notifyTime, zone)
                enqueueIfFuture(workManager, beforeWorkName, batch.id, stage, isDayBefore = true, now, targetDateTime)
            } else {
                workManager.cancelUniqueWork(beforeWorkName)
            }

            // 2. Notification on crushing day itself
            val sameDayWorkName = uniqueWorkName(batch.id, stage, isDayBefore = false)
            if (isStageActive && prefs.isNotifySameDayEnabled) {
                val targetDateTime = ZonedDateTime.of(crushingDate, notifyTime, zone)
                enqueueIfFuture(workManager, sameDayWorkName, batch.id, stage, isDayBefore = false, now, targetDateTime)
            } else {
                workManager.cancelUniqueWork(sameDayWorkName)
            }
        }
    }

    fun cancelForBatch(context: Context, batchId: Long) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        for (stage in ALL_STAGES) {
            workManager.cancelUniqueWork(uniqueWorkName(batchId, stage, isDayBefore = true))
            workManager.cancelUniqueWork(uniqueWorkName(batchId, stage, isDayBefore = false))
        }
    }

    suspend fun rescheduleAll(context: Context) {
        val batches = AppDatabase.getDatabase(context.applicationContext)
            .concreteBatchDao()
            .getAllBatchesSnapshot()
        for (batch in batches) {
            scheduleForBatch(context, batch)
        }
    }

    private fun enqueueIfFuture(
        workManager: WorkManager,
        workName: String,
        batchId: Long,
        stageDays: Int,
        isDayBefore: Boolean,
        now: ZonedDateTime,
        targetDateTime: ZonedDateTime
    ) {
        val delayMillis = Duration.between(now, targetDateTime).toMillis()
        if (delayMillis <= 0L) {
            workManager.cancelUniqueWork(workName)
            return
        }

        val inputData = Data.Builder()
            .putLong(CrushingNotificationWorker.KEY_BATCH_ID, batchId)
            .putInt(CrushingNotificationWorker.KEY_STAGE_DAYS, stageDays)
            .putBoolean(CrushingNotificationWorker.KEY_IS_DAY_BEFORE, isDayBefore)
            .build()

        val request = OneTimeWorkRequestBuilder<CrushingNotificationWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(inputData)
            .addTag("batch_$batchId")
            .build()

        workManager.enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, request)
    }

    private fun uniqueWorkName(batchId: Long, stageDays: Int, isDayBefore: Boolean): String {
        val suffix = if (isDayBefore) "before" else "day"
        return "concrete_notif_${batchId}_${stageDays}_$suffix"
    }
}
