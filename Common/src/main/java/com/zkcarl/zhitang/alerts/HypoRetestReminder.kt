package com.zkcarl.zhitang.alerts

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.zkcarl.zhitang.ExactAlarms
import com.zkcarl.zhitang.Log
import com.zkcarl.zhitang.MainActivity
import com.zkcarl.zhitang.PhoneNotificationStay
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.receivers.HypoRetestReminderReceiver

/**
 * After a hypo "Treated (15g)" action: wake in [DELAY_MS] and post a retest reminder
 * on the existing reminders channel (MedicationReminder).
 */
object HypoRetestReminder {
    const val DELAY_MS = 15L * 60_000L
    private const val LOG_ID = "HypoRetestReminder"
    private const val CHANNEL_ID = "MedicationReminder"
    private const val NOTIFICATION_ID = 81433
    private const val REQUEST_CODE = 81434

    fun schedule(context: Context, delayMs: Long = DELAY_MS) {
        val app = context.applicationContext
        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val pending = pendingIntent(app)
        if (alarmManager == null) {
            Log.e(LOG_ID, "no AlarmManager; cannot schedule retest")
            return
        }
        val at = System.currentTimeMillis() + delayMs.coerceAtLeast(1L)
        runCatching {
            ExactAlarms.scheduleWakeup(alarmManager, at, pending)
            Log.i(LOG_ID, "scheduled retest in ${delayMs}ms")
        }.onFailure {
            Log.stack(LOG_ID, "schedule", it)
        }
    }

    fun cancel(context: Context) {
        val app = context.applicationContext
        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        runCatching { alarmManager?.cancel(pendingIntent(app)) }
    }

    fun showNow(context: Context) {
        val app = context.applicationContext
        if (!canPost(app)) {
            Log.e(LOG_ID, "notification permission missing")
            return
        }
        val manager = app.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        ensureChannel(app, manager)
        val open = PendingIntent.getActivity(
            app,
            REQUEST_CODE + 1,
            Intent(app, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val text = app.getString(R.string.hypo_retest_reminder_text)
        val notification = NotificationCompat.Builder(app, CHANNEL_ID)
            .setSmallIcon(R.drawable.numalarm)
            .setContentTitle(app.getString(R.string.hypo_retest_reminder_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setLocalOnly(PhoneNotificationStay.staysOnPhone(app))
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, HypoRetestReminderReceiver::class.java).apply {
            action = HypoRetestReminderReceiver.ACTION_RETEST
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun ensureChannel(context: Context, manager: NotificationManager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        // Same id as Notify.NUMALARM — create a minimal channel if Notify has not run yet.
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.channel_reminders_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.numalarm_description)
                setShowBadge(true)
            },
        )
    }
}
