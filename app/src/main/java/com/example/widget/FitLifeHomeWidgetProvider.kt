package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

/**
 * Home Screen Widget Provider displaying Calories Left, Steps Ring count, and a 1-tap "+250 ml" Water Quick-Add action.
 */
class FitLifeHomeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val prefs = context.getSharedPreferences("fitlife_premium_prefs", Context.MODE_PRIVATE)
        val steps = prefs.getInt("widget_today_steps", 4250)
        val calLeft = prefs.getInt("widget_cal_left", 1420)
        val waterMl = prefs.getInt("widget_water_ml", 1250)

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.fitlife_home_widget)
            views.setTextViewText(R.id.widget_cal_left_value, "$calLeft kcal left")
            views.setTextViewText(R.id.widget_steps_value, "$steps steps")
            views.setTextViewText(R.id.widget_water_value, "$waterMl ml • +250 ml")

            val openAppIntent = Intent(context, MainActivity::class.java)
            val openPending = PendingIntent.getActivity(
                context,
                100,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root_container, openPending)

            val waterQuickAddIntent = Intent(context, MainActivity::class.java).apply {
                action = "com.fitlife.ACTION_QUICK_ADD_WATER"
                putExtra("shortcut_action", "add_water_250")
            }
            val waterPending = PendingIntent.getActivity(
                context,
                101,
                waterQuickAddIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_water_quick_add_btn, waterPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
