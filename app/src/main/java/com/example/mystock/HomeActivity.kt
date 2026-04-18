package com.example.mystock

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.work.WorkManager

class HomeActivity : AppCompatActivity() {

    private var doubleBackToExitPressedOnce = false

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            startStockCheckingSystem()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        checkNotificationPermission()
        requestIgnoreBatteryOptimizations()
        checkExactAlarmPermission()

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.homeFragmentContainer, HomeFragment())
                .commit()
        }

        // Implementation of Smart Back Navigation
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val fragment = supportFragmentManager.findFragmentById(R.id.homeFragmentContainer)
                if (fragment is HomeFragment) {
                    val currentBottomFragment = fragment.childFragmentManager.findFragmentById(R.id.homeContent)
                    
                    // 1. If not on Dashboard, single back redirects to Dashboard
                    if (currentBottomFragment !is DashboardFragment) {
                        findViewById<View>(R.id.nav_home)?.performClick()
                        return
                    }
                }

                // 2. If already on Dashboard, handle Double Tap Exit with Permission
                if (doubleBackToExitPressedOnce) {
                    showExitConfirmationDialog()
                    return
                }

                doubleBackToExitPressedOnce = true
                Toast.makeText(this@HomeActivity, "Press back again to exit", Toast.LENGTH_SHORT).show()

                Handler(Looper.getMainLooper()).postDelayed({
                    doubleBackToExitPressedOnce = false
                }, 2000) // Reset after 2 seconds
            }
        })
    }

    private fun showExitConfirmationDialog() {
        AlertDialog.Builder(this)
            .setTitle("Exit Application")
            .setMessage("Are you sure you want to close MyStock?")
            .setPositiveButton("Exit") { _, _ ->
                finishAffinity() // Closes all activities and exits app
            }
            .setNegativeButton("Stay", null)
            .show()
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                startStockCheckingSystem()
            }
        } else {
            startStockCheckingSystem()
        }
    }

    private fun requestIgnoreBatteryOptimizations() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val packageName = packageName
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (!pm.isIgnoringBatteryOptimizations(packageName)) {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                intent.data = Uri.parse("package:$packageName")
                startActivity(intent)
            }
        }
    }

    private fun checkExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                startActivity(intent)
            }
        }
    }

    private fun startStockCheckingSystem() {
        WorkManager.getInstance(this).cancelUniqueWork("LowStockCheckChain")
        StockAlertReceiver.scheduleNextAlarm(this)
    }
}
