package dev.yet.keepon

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

/** 通知栏、桌面快捷方式与小组件共用的动作入口。 */
class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TOGGLE -> {
                val store = RuleStore(context)
                store.paused = !store.paused
                refreshService(context)
                KeepOnWidget.update(context, store)
            }
            ACTION_ADD, ACTION_OPEN -> {
                val open = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    action = intent.action
                }
                context.startActivity(open)
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE = "dev.yet.keepon.TOGGLE"
        const val ACTION_ADD = "dev.yet.keepon.ADD"
        const val ACTION_OPEN = "dev.yet.keepon.OPEN"

        fun refreshService(context: Context) {
            val refresh = Intent(context, WatchService::class.java).setAction(WatchService.ACTION_REFRESH)
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(refresh)
            } else {
                context.startService(refresh)
            }
        }
    }
}
