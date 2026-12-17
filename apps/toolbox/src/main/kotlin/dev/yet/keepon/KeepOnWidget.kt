package dev.yet.keepon

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/** 桌面状态小组件：当前是否亮灯、哪个应用、一键暂停/恢复。 */
class KeepOnWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val store = RuleStore(context)
        appWidgetIds.forEach { update(context, appWidgetManager, it, store) }
    }

    companion object {
        fun update(context: Context, store: RuleStore = RuleStore(context)) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, KeepOnWidget::class.java))
            ids.forEach { update(context, manager, it, store) }
        }

        private fun update(
            context: Context,
            manager: AppWidgetManager,
            id: Int,
            store: RuleStore
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_keepon)
            views.setTextViewText(R.id.widget_title, store.widgetTitle)
            views.setTextViewText(R.id.widget_sub, store.widgetSub)
            val lit = store.widgetLit && !store.paused
            views.setTextViewText(
                R.id.widget_toggle,
                if (store.paused) "恢复" else "暂停"
            )
            views.setContentDescription(
                R.id.widget_toggle,
                if (store.paused) "恢复常亮监控" else "暂停常亮监控"
            )
            views.setImageViewResource(
                R.id.widget_lamp,
                if (lit) R.drawable.dot_on else R.drawable.dot_off
            )
            views.setContentDescription(
                R.id.widget_lamp,
                when {
                    store.paused -> "常亮已暂停"
                    lit -> "常亮中"
                    else -> "未常亮"
                }
            )

            val open = PendingIntent.getBroadcast(
                context, 0,
                Intent(context, ActionReceiver::class.java).setAction(ActionReceiver.ACTION_OPEN),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val toggle = PendingIntent.getBroadcast(
                context, 1,
                Intent(context, ActionReceiver::class.java).setAction(ActionReceiver.ACTION_TOGGLE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_title, open)
            views.setOnClickPendingIntent(R.id.widget_toggle, toggle)
            manager.updateAppWidget(id, views)
        }
    }
}
