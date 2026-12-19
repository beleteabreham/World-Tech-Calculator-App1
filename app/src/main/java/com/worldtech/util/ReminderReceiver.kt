package com.worldtech.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (NotificationHelper.isDailyReminderEnabled(context)) {
            NotificationHelper.showDailyReminderNotification(context)
        }
    }
}
