package com.example.mystock

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate

class SessionManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)

    fun saveUser(user: User) {
        val editor = prefs.edit()
        editor.putInt("user_id", user.id)
        editor.putString("user_name", user.name)
        editor.putString("user_email", user.email)
        editor.putString("user_image", user.profileImageUri)
        editor.putBoolean("is_logged_in", true)
        editor.apply()
    }

    fun isLoggedIn(): Boolean = prefs.getBoolean("is_logged_in", false)

    fun getUserId(): Int = prefs.getInt("user_id", -1)
    fun getUserName(): String? = prefs.getString("user_name", "Admin User")
    fun getUserEmail(): String? = prefs.getString("user_email", "admin@mystock.com")
    fun getUserImage(): String? = prefs.getString("user_image", null)

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("notifications_enabled", enabled).apply()
    }

    fun isNotificationsEnabled(): Boolean = prefs.getBoolean("notifications_enabled", true)

    // Notification State Tracking
    fun getLastLowStockAlertTime(): Long = prefs.getLong("last_low_stock_alert_time", 0L)
    fun setLastLowStockAlertTime(time: Long) = prefs.edit().putLong("last_low_stock_alert_time", time).apply()

    fun getLowStockAlertPhase(): Int = prefs.getInt("low_stock_alert_phase", 0)
    fun setLowStockAlertPhase(phase: Int) = prefs.edit().putInt("low_stock_alert_phase", phase).apply()

    fun getLastRoutineCheckTime(): Long = prefs.getLong("last_routine_check_time", 0L)
    fun setLastRoutineCheckTime(time: Long) = prefs.edit().putLong("last_routine_check_time", time).apply()

    // Theme Management
    fun setThemeMode(themeMode: Int) {
        prefs.edit().putInt("theme_mode", themeMode).apply()
    }

    fun getThemeMode(): Int = prefs.getInt("theme_mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)

    fun logout() {
        val editor = prefs.edit()
        editor.clear()
        editor.apply()
    }
}