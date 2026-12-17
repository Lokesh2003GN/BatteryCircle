package com.lokesh.batterycircle

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var previewImage: ImageView
    private lateinit var moodStatusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        previewImage = findViewById(R.id.iv_live_preview)
        moodStatusText = findViewById(R.id.tv_mood_status)
        val btnPinWidget = findViewById<Button>(R.id.btn_pin_widget)

        showLiveState()

        findViewById<Button>(R.id.btn_preview_live).setOnClickListener { showLiveState() }
        findViewById<Button>(R.id.btn_preview_charging).setOnClickListener { showPreview(65, true) }
        findViewById<Button>(R.id.btn_preview_95).setOnClickListener { showPreview(95, false) }
        findViewById<Button>(R.id.btn_preview_80).setOnClickListener { showPreview(80, false) }
        findViewById<Button>(R.id.btn_preview_55).setOnClickListener { showPreview(55, false) }
        findViewById<Button>(R.id.btn_preview_30).setOnClickListener { showPreview(30, false) }
        findViewById<Button>(R.id.btn_preview_15).setOnClickListener { showPreview(15, false) }
        findViewById<Button>(R.id.btn_preview_5).setOnClickListener { showPreview(5, false) }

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
        showLiveState()
    }

    private fun showLiveState() {
        val state = BatteryUtils.getBatteryState(this)
        showPreview(state.percentage, state.isCharging)
        BatteryWidgetProvider.updateAllWidgets(this)
    }

    private fun showPreview(percentage: Int, isCharging: Boolean) {
        previewImage.setImageBitmap(BatteryRingRenderer.render(percentage, isCharging, 480, 480, 0))
        moodStatusText.text = BatteryRingRenderer.getMoodLabel(percentage, isCharging)
    }
}
