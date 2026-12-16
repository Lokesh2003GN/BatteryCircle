package com.lokesh.batterycircle

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import kotlin.math.roundToInt

object BatteryUtils {

    fun getBatteryPercentage(context: Context): Int {
        val intentStatus: Intent? = context.applicationContext.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )

        if (intentStatus != null) {
            val level = intentStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intentStatus.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level >= 0 && scale > 0) {
                return ((level.toFloat() / scale.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
            }
        }

        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val prop = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 0
        return prop.coerceIn(0, 100)
    }
}