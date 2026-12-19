package com.example

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/** Home screen widget button that opens Launch's Control Panel overlay. */
class LaunchPanelWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context?, appWidgetManager: AppWidgetManager?, appWidgetIds: IntArray?) {
        val ctx = context ?: return
        val mgr = appWidgetManager ?: return
        val ids = appWidgetIds ?: return
        ids.forEach { appWidgetId ->
            runCatching {
                val views = RemoteViews(ctx.packageName, R.layout.widget_launch_panel)
                val intent = Intent(ctx, OpenPanelTrampolineActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                }
                val pi = PendingIntent.getActivity(
                    ctx,
                    appWidgetId,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_launch_panel_root, pi)
                mgr.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
