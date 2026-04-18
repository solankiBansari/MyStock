package com.example.mystock

import android.content.Context
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.*
import java.util.concurrent.TimeUnit

class LowStockWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val sessionManager = SessionManager(applicationContext)
        
        // 1. Critical Check: Only run if user is logged in and wants notifications
        if (!sessionManager.isNotificationsEnabled() || !sessionManager.isLoggedIn()) {
            return Result.success()
        }

        try {
            val userId = sessionManager.getUserId()
            val db = AppDatabase.getDatabase(applicationContext)
            
            // 2. Perform the actual stock check from Database
            val lowStockProducts = db.productDao().getLowStockProductsSync(userId)

            if (lowStockProducts.isNotEmpty()) {
                val notificationHelper = NotificationHelper(applicationContext)
                
                if (lowStockProducts.size == 1) {
                    val product = lowStockProducts[0]
                    notificationHelper.showLowStockNotification(product.name, product.quantity, product.id)
                } else {
                    notificationHelper.showLowStockNotification("Multiple Items Low", lowStockProducts.size, 999)
                }
            }
        } catch (e: Exception) {
            Log.e("LowStockWorker", "Background check failed: ${e.message}")
        }

        // 3. The "Infinite Loop": Schedule the next check in 1 minute
        // We use REPLACE to ensure we don't have multiple workers running at once
        val nextWorkRequest = OneTimeWorkRequestBuilder<LowStockWorker>()
            .setInitialDelay(1, TimeUnit.MINUTES)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .setConstraints(Constraints.Builder()
                .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                .build())
            .build()
            
        WorkManager.getInstance(applicationContext).enqueueUniqueWork(
            "LowStockCheckChain",
            ExistingWorkPolicy.REPLACE,
            nextWorkRequest
        )
        
        return Result.success()
    }

    // Required for setExpedited - This tells the system this is a high-priority task
    override suspend fun getForegroundInfo(): ForegroundInfo {
        val notification = NotificationCompat.Builder(applicationContext, "low_stock_alerts")
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("MyStock active")
            .setContentText("Monitoring stock levels...")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
        
        return ForegroundInfo(1001, notification)
    }
}