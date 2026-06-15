package com.codex.llmdashboard.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class AppSettings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "llm_dashboard_settings",
        Context.MODE_PRIVATE,
    )

    val balanceWarningThreshold: Flow<Double> = callbackFlow {
        trySend(getBalanceWarningThreshold())
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY_BALANCE_WARNING_THRESHOLD) {
                trySend(getBalanceWarningThreshold())
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    fun setBalanceWarningThreshold(value: Double) {
        if (value >= 0.0) {
            prefs.edit().putFloat(KEY_BALANCE_WARNING_THRESHOLD, value.toFloat()).apply()
        }
    }

    private fun getBalanceWarningThreshold(): Double =
        prefs.getFloat(KEY_BALANCE_WARNING_THRESHOLD, 3.0f).toDouble()

    private companion object {
        const val KEY_BALANCE_WARNING_THRESHOLD = "balance_warning_threshold"
    }
}
