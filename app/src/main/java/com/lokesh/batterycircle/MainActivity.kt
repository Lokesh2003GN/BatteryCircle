package com.lokesh.batterycircle

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val previewImage = findViewById<ImageView>(R.id.iv_live_preview)
        val btnPinWidget = findViewById<Button>(R.id.btn_pin_widget)

        val currentBattery = BatteryUtils.getBatteryPercentage(this)
        previewImage.setImageBitmap(BatteryRingRenderer.render(currentBattery, 420, 420))

        BatteryWidgetProvider.updateAllWidgets(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val appWidgetManager = AppWidgetManager.getInstance(this)
            if (appWidgetManager.isRequestPinAppWidgetSupported) {
                btnPinWidget.visibility = View.VISIBLE
                btnPinWidget.setOnClickListener {
                    val provider = ComponentName(this, BatteryWidgetProvider::class.java)
                    appWidgetManager.requestPinAppWidget(provider, null, null)
                }
            } else {
                btnPinWidget.visibility = View.GONE
            }
        } else {
            btnPinWidget.visibility = View.GONE
        }
    }

    override fun onResume() {
        super.onResume()
        val previewImage = findViewById<ImageView>(R.id.iv_live_preview)
        val currentBattery = BatteryUtils.getBatteryPercentage(this)
        previewImage.setImageBitmap(BatteryRingRenderer.render(currentBattery, 420, 420))
        BatteryWidgetProvider.updateAllWidgets(this)
    }
}