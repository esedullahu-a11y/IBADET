package com.ibadet.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class PrayerBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        PrayerAlarmScheduler.schedule(context)
        PrayerWidgetProvider.scheduleMinuteRefresh(context)
        PrayerWidgetProvider.refreshAll(context)
    }
}
