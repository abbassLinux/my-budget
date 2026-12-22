package org.openbudget.domain

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import org.openbudget.MainActivity
import org.openbudget.R

object Reminder {
    private const val CHANNEL_ID = "daily_entry"
    private const val REQUEST_CODE = 47

    fun scheduleDaily(context: Context, enabled: Boolean, hour: Int = 20) {
        require(hour in 0..23)
        val alarm = context.getSystemService(AlarmManager::class.java)
        val pending = reminderPendingIntent(context)
        if (!enabled) {
            alarm.cancel(pending)
            return
        }
        val firstTime = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, hour)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(java.util.Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        alarm.setInexactRepeating(
            AlarmManager.RTC_WAKEUP, firstTime, AlarmManager.INTERVAL_DAY, pending
        )
    }

    fun showDailyReminder(context: Context) {
        val manager = context.getSystemService(android.app.NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                android.app.NotificationChannel(
                    CHANNEL_ID, context.getString(R.string.daily_reminder), android.app.NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(context.getString(R.string.daily_reminder))
            .setContentIntent(
                PendingIntent.getActivity(
                    context, 0, Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .setAutoCancel(true)
            .build()
        if (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            NotificationManagerCompat.from(context).notify(REQUEST_CODE, notification)
        }
    }

    private fun reminderPendingIntent(context: Context) = PendingIntent.getBroadcast(
        context, REQUEST_CODE, Intent(context, DailyReminderReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}
