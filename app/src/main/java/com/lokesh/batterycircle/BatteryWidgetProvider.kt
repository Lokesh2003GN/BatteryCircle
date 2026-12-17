package com.lokesh.batterycircle

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews

class BatteryWidgetProvider : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        startMonitorServiceIfNeeded(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        context.stopService(Intent(context, BatteryMonitorService::class.java))
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        startMonitorServiceIfNeeded(context)
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId, 0)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateAppWidget(context, appWidgetManager, appWidgetId, 0)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED,
            Intent.ACTION_POWER_DISCONNECTED,
            Intent.ACTION_BATTERY_LOW,
            Intent.ACTION_BATTERY_OKAY,
            Intent.ACTION_BOOT_COMPLETED -> {
                updateAllWidgets(context, 0)
            }
        }
    }

    companion object {
        fun updateAllWidgets(context: Context, animFrame: Int = 0) {
            val manager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, BatteryWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(componentName)
            if (ids.isNotEmpty()) {
                startMonitorServiceIfNeeded(context)
                for (id in ids) {
                    updateAppWidget(context, manager, id, animFrame)
                }
            }
        }

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            animFrame: Int = 0
        ) {
            val state = BatteryUtils.getBatteryState(context)

            val moodRes = when {
                state.isCharging -> R.drawable.mood_charging
                state.percentage > 90 -> R.drawable.mood_very_happy
                state.percentage > 70 -> R.drawable.mood_happy
                state.percentage > 40 -> R.drawable.mood_normal
                state.percentage > 20 -> R.drawable.mood_tired
                state.percentage > 10 -> R.drawable.mood_very_sad
                else -> R.drawable.mood_dead
            }

            val textColor = when {
                state.isCharging -> 0xFF00E5FF.toInt()
                state.percentage > 90 -> 0xFF00E676.toInt()
                state.percentage > 70 -> 0xFF69F0AE.toInt()
                state.percentage > 40 -> 0xFFFFD600.toInt()
                state.percentage > 20 -> 0xFFFF9100.toInt()
                state.percentage > 10 -> 0xFFFF1744.toInt()
                else -> 0xFFD50000.toInt()
            }

            val views = RemoteViews(context.packageName, R.layout.widget_battery_circle)
            views.setImageViewResource(R.id.iv_battery_ring, moodRes)

            val label = if (state.isCharging) "⚡ ${state.percentage}%" else "${state.percentage}%"
            views.setTextViewText(R.id.tv_widget_percentage, label)
            views.setTextColor(R.id.tv_widget_percentage, textColor)

            val launchIntent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun startMonitorServiceIfNeeded(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, BatteryWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return

            val serviceIntent = Intent(context, BatteryMonitorService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
            } catch (_: Exception) {
            }
        }
    }
}
