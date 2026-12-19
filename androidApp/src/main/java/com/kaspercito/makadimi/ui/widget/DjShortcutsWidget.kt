package com.kaspercito.makadimi.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.kaspercito.makadimi.R

class DjShortcutsWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = RemoteViews(context.packageName, R.layout.dj_shortcuts)
        for ((button, route) in listOf(R.id.widget_dj to "dj", R.id.widget_mix to "daily", R.id.widget_group to "together")) {
            val intent = context.openAppIntent("makadimi://" + route)
            views.setOnClickPendingIntent(button, PendingIntent.getActivity(context, button, intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        }
        manager.updateAppWidget(ids, views)
    }
}
