package com.lokesh.batterycircle

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Movie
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
        private var cachedResId = -1
        private var cachedFrames: List<Bitmap> = emptyList()

        private fun getGifFrames(context: Context, resId: Int): List<Bitmap> {
            if (cachedResId == resId && cachedFrames.isNotEmpty()) return cachedFrames
            val frames = mutableListOf<Bitmap>()
            try {
                context.resources.openRawResource(resId).use { stream ->
                    @Suppress("DEPRECATION")
                    val movie = Movie.decodeStream(stream) ?: return emptyList()
                    val w = movie.width().coerceAtLeast(1)
                    val h = movie.height().coerceAtLeast(1)
                    val duration = movie.duration().coerceAtLeast(1000)

                    // Scale down to keep RemoteViews memory light & smooth
                    val scale = 280f / maxOf(w, h).toFloat()
                    val outW = (w * scale).toInt().coerceAtLeast(100)
                    val outH = (h * scale).toInt().coerceAtLeast(100)

                    // Extract up to 8 evenly spaced frames for smooth looping
                    val count = 8
                    for (i in 0 until count) {
                        val timeMs = (i * duration) / count
                        movie.setTime(timeMs)
                        val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bmp)
                        canvas.scale(outW.toFloat() / w, outH.toFloat() / h)
                        movie.draw(canvas, 0f, 0f)
                        frames.add(bmp)
                    }
                }
                cachedResId = resId
                cachedFrames = frames
            } catch (_: Exception) {
                return emptyList()
            }
            return frames
        }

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

            val frames = getGifFrames(context, moodRes)
            if (frames.isNotEmpty()) {
                val bmp = frames[animFrame % frames.size]
                views.setImageViewBitmap(R.id.iv_battery_ring, bmp)
            } else {
                views.setImageViewResource(R.id.iv_battery_ring, moodRes)
            }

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
