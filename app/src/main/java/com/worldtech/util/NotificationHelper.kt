package com.worldtech.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.worldtech.MainActivity
import com.worldtech.R
import java.util.Calendar

object NotificationHelper {
    const val CHANNEL_REMINDERS = "world_tech_calc_reminders"
    const val CHANNEL_AI_ALERTS = "world_tech_calc_ai_alerts"

    private const val PREFS_NAME = "world_tech_calc_prefs"
    private const val KEY_DAILY_REMINDER = "daily_reminder_enabled"
    private const val REMINDER_REQUEST_CODE = 4201
    private const val TEST_NOTIFICATION_ID = 4202
    private const val REMINDER_NOTIFICATION_ID = 4203
    private const val AI_NOTIFICATION_ID = 4204

    private fun localizedRes(context: Context): Resources {
        val lang = LanguageManager.getSavedLanguageCode(context)
        return LanguageManager.createLocalizedResources(context.applicationContext, lang).first
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val appContext = context.applicationContext
            val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val res = localizedRes(appContext)
            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                res.getString(R.string.notifications_channel_reminders_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = res.getString(R.string.notifications_channel_reminders_desc)
            }
            val aiChannel = NotificationChannel(
                CHANNEL_AI_ALERTS,
                res.getString(R.string.notifications_channel_ai_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = res.getString(R.string.notifications_channel_ai_desc)
            }
            manager.createNotificationChannel(reminderChannel)
            manager.createNotificationChannel(aiChannel)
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

    fun areSystemNotificationsEnabled(context: Context): Boolean {
        return hasNotificationPermission(context) &&
            NotificationManagerCompat.from(context.applicationContext).areNotificationsEnabled()
    }

    fun openAppNotificationSettings(context: Context) {
        runCatching {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
            } else {
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                )
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun isDailyReminderEnabled(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_DAILY_REMINDER, false)
    }

    fun setDailyReminderEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        ensureChannels(appContext)
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DAILY_REMINDER, enabled)
            .apply()

        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(appContext, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            REMINDER_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (enabled) {
            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
        } else {
            alarmManager.cancel(pendingIntent)
        }
    }

    @SuppressLint("MissingPermission")
    fun showNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String
    ): Boolean {
        val appContext = context.applicationContext
        ensureChannels(appContext)
        if (!areSystemNotificationsEnabled(appContext)) return false

        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            appContext,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(appContext).notify(notificationId, notification)
            true
        }.getOrDefault(false)
    }

    fun showTestNotification(context: Context): Boolean {
        val res = localizedRes(context)
        return showNotification(
            context = context,
            channelId = CHANNEL_AI_ALERTS,
            notificationId = TEST_NOTIFICATION_ID,
            title = res.getString(R.string.app_name),
            body = res.getString(R.string.notifications_test_body)
        )
    }

    fun showDailyReminderNotification(context: Context): Boolean {
        val res = localizedRes(context)
        return showNotification(
            context = context,
            channelId = CHANNEL_REMINDERS,
            notificationId = REMINDER_NOTIFICATION_ID,
            title = res.getString(R.string.app_name),
            body = res.getString(R.string.notifications_daily_body)
        )
    }

    fun showAiReadyNotification(context: Context, summary: String): Boolean {
        val res = localizedRes(context)
        return showNotification(
            context = context,
            channelId = CHANNEL_AI_ALERTS,
            notificationId = AI_NOTIFICATION_ID,
            title = "${res.getString(R.string.app_name)} • ${res.getString(R.string.nav_ai_short)}",
            body = summary.take(140)
        )
    }
}
