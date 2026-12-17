package com.lokesh.batterycircle

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import kotlin.math.roundToInt

data class BatteryState(
    val percentage: Int,
    val isCharging: Boolean
)

object BatteryUtils {

    fun getBatteryState(context: Context): BatteryState {
        val intentStatus: Intent? = context.applicationContext.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )

        var percentage = 0
        var isCharging = false

        if (intentStatus != null) {
            val level = intentStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intentStatus.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level >= 0 && scale > 0) {
                percentage = ((level.toFloat() / scale.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
            }
            val status = intentStatus.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val plugged = intentStatus.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
            isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL ||
                plugged != 0
        } else {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            percentage = (bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 0).coerceIn(0, 100)
        }

        return BatteryState(percentage, isCharging)
    }

    fun getBatteryPercentage(context: Context): Int = getBatteryState(context).percentage
}
