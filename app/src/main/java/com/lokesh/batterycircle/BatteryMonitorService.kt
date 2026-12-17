package com.lokesh.batterycircle

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat

class BatteryMonitorService : Service() {

    private var lastState: BatteryState? = null
    private var animFrame = 0
    private val handler = Handler(Looper.getMainLooper())

    private val chargingAnimator = object : Runnable {
        override fun run() {
            val state = BatteryUtils.getBatteryState(this@BatteryMonitorService)
            if (state.isCharging) {
                animFrame = (animFrame + 1) % 2
                BatteryWidgetProvider.updateAllWidgets(this@BatteryMonitorService, animFrame)
                handler.postDelayed(this, 1500L)
            }
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_BATTERY_CHANGED) {
                val state = BatteryUtils.getBatteryState(context)
                if (state != lastState) {
                    lastState = state
                    BatteryWidgetProvider.updateAllWidgets(context, animFrame)
                    handler.removeCallbacks(chargingAnimator)
                    if (state.isCharging) {
                        handler.postDelayed(chargingAnimator, 1500L)
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = AppWidgetManager.getInstance(this)
        val ids = manager.getAppWidgetIds(ComponentName(this, BatteryWidgetProvider::class.java))
        if (ids.isEmpty()) {
            stopSelf()
            return START_NOT_STICKY
        }
        val state = BatteryUtils.getBatteryState(this)
        lastState = state
        BatteryWidgetProvider.updateAllWidgets(this, animFrame)
        handler.removeCallbacks(chargingAnimator)
        if (state.isCharging) {
            handler.postDelayed(chargingAnimator, 1500L)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(chargingAnimator)
        try {
            unregisterReceiver(batteryReceiver)
        } catch (_: IllegalArgumentException) {
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundNotification() {
        val channelId = "battery_circle_monitor"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                setShowBadge(false)
                description = getString(R.string.notification_channel_desc)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notification_text))
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .setSilent(true)
            .build()

        startForeground(1001, notification)
    }
}
