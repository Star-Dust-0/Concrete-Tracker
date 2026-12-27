package com.stardust.mixtracker.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.stardust.mixtracker.MainActivity
import com.stardust.mixtracker.R
import com.stardust.mixtracker.data.ConcreteBatch
import com.stardust.mixtracker.util.DateUtils
import java.time.LocalDate

object NotificationHelper {

    const val CHANNEL_ID = "concrete_crushing_reminders"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return

            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
                enableVibration(true)
                enableLights(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showCrushingNotification(
        context: Context,
        batch: ConcreteBatch,
        stageDays: Int,
        isDayBefore: Boolean
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val mixLabel = batch.elementName.ifBlank {
            batch.projectName.ifBlank { context.getString(R.string.unnamed_batch) }
        }
        val projectLabel = batch.projectName.ifBlank { context.getString(R.string.no_project_label) }
        val pouringDate = LocalDate.ofEpochDay(batch.castingDateEpochDay)
        val crushingDate = pouringDate.plusDays(stageDays.toLong())
        val formattedDate = DateUtils.formatShortDate(crushingDate)

        val title = if (isDayBefore) {
            context.getString(R.string.notif_title_day_before, stageDays)
        } else {
            context.getString(R.string.notif_title_same_day, stageDays)
        }

        val summary = if (isDayBefore) {
            context.getString(R.string.notif_body_day_before, mixLabel, stageDays, formattedDate)
        } else {
            context.getString(R.string.notif_body_same_day, mixLabel, stageDays)
        }

        val bigText = buildString {
            append(summary)
            append("\n")
            append(context.getString(R.string.notif_details_line, projectLabel, batch.concreteGrade, batch.cubeCount))
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_HIGHLIGHT_BATCH_ID, batch.id)
        }
        val notifId = ((batch.id * 1000) + (stageDays * 10) + if (isDayBefore) 1 else 2).toInt()
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_cube)
            .setContentTitle(title)
            .setContentText(summary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notifId, notification)
    }
}
