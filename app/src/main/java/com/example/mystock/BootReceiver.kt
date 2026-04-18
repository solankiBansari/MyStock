package com.example.mystock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            // When the phone restarts, automatically start the high-reliability Alarm chain
            StockAlertReceiver.scheduleNextAlarm(context)
        }
    }
}