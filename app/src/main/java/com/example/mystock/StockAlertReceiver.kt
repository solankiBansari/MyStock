package com.example.mystock

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class StockAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val sessionManager = SessionManager(context)

        if (!sessionManager.isNotificationsEnabled() || !sessionManager.isLoggedIn()) {
            pendingResult.finish()
            return
        }

        val userId = sessionManager.getUserId()
        val db = AppDatabase.getDatabase(context)
        val notificationHelper = NotificationHelper(context)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val lowStockProducts = db.productDao().getLowStockProductsSync(userId)
                val currentTime = System.currentTimeMillis()

                // 1. Handle Low Stock Logic (Immediate -> 5 min -> 6 hours reminder)
                if (lowStockProducts.isNotEmpty()) {
                    val lastAlertTime = sessionManager.getLastLowStockAlertTime()
                    val phase = sessionManager.getLowStockAlertPhase()
                    val timeDiff = currentTime - lastAlertTime

                    var shouldNotify = false
                    var nextPhase = phase

                    when (phase) {
                        0 -> { // Phase 0: Immediate first alert
                            shouldNotify = true
                            nextPhase = 1
                        }
                        1 -> { // Phase 1: Second alert after exactly 5 minutes
                            if (timeDiff >= TimeUnit.MINUTES.toMillis(5)) {
                                shouldNotify = true
                                nextPhase = 2
                            }
                        }
                        2 -> { // Phase 2: Reminder every 6 hours thereafter
                            if (timeDiff >= TimeUnit.HOURS.toMillis(6)) {
                                shouldNotify = true
                                // Keep phase at 2 to repeat every 6 hours
                            }
                        }
                    }

                    if (shouldNotify) {
                        if (lowStockProducts.size == 1) {
                            notificationHelper.showLowStockNotification(
                                lowStockProducts[0].name, 
                                lowStockProducts[0].quantity, 
                                lowStockProducts[0].id
                            )
                        } else {
                            notificationHelper.showLowStockNotification(
                                "Multiple Items Low", 
                                lowStockProducts.size, 
                                999
                            )
                        }
                        // Track when we sent this notification to calculate the next interval
                        sessionManager.setLastLowStockAlertTime(currentTime)
                        sessionManager.setLowStockAlertPhase(nextPhase)
                    }
                } else {
                    // Reset phase logic if stock is back to normal
                    if (sessionManager.getLowStockAlertPhase() != 0) {
                        sessionManager.setLowStockAlertPhase(0)
                        sessionManager.setLastLowStockAlertTime(0L)
                    }
                }

                // 2. Handle Routine Status Check (Every 6 Hours regardless of stock)
                val lastRoutineTime = sessionManager.getLastRoutineCheckTime()
                if (currentTime - lastRoutineTime >= TimeUnit.HOURS.toMillis(6)) {
                    notificationHelper.showLowStockNotification(
                        "Routine Stock Check", 
                        -1, // Status update flag
                        888 
                    )
                    sessionManager.setLastRoutineCheckTime(currentTime)
                }

            } catch (e: Exception) {
                Log.e("StockAlertReceiver", "Background check failed: ${e.message}")
            } finally {
                scheduleNextAlarm(context)
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun scheduleNextAlarm(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, StockAlertReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context, 1002, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Heartbeat check every minute to ensure we catch the 5-min and 6-hour triggers accurately
            val triggerTime = System.currentTimeMillis() + 60000 

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
            }
        }
    }
}