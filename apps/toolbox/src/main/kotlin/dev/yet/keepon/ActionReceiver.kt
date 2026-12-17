package dev.yet.keepon

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 通知栏、桌面快捷方式与小组件共用的动作入口。 */
class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TOGGLE -> toggle(context)
            ACTION_ADD, ACTION_OPEN -> {
                val open = Intent(context, KeepOnActivity::class.java).apply {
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

        /** 暂停 = 恢复基准息屏并停掉服务，通知随之消失；恢复时重新拉起服务。 */
        fun toggle(context: Context) {
            val store = RuleStore(context)
            if (!store.paused) {
                store.paused = true
                pause(context, store)
                return
            }
            if (!store.hasActive()) {
                // 没有开启中的规则，恢复监控没有意义：直接打开应用让人先开启规则。
                context.startActivity(
                    Intent(context, KeepOnActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                )
                return
            }
            store.paused = false
            resume(context, store)
        }

        fun pause(context: Context, store: RuleStore) {
            restoreBase(context, store)
            context.stopService(Intent(context, WatchService::class.java))
            store.activePkg = ""
            store.widgetTitle = "已暂停"
            store.widgetSub = "点按恢复常亮"
            store.widgetLit = false
            store.last = "${time()}  已暂停，监控服务已停止"
            KeepOnWidget.update(context, store)
        }

        fun resume(context: Context, store: RuleStore) {
            store.last = "${time()}  已恢复监控"
            refreshService(context)
            KeepOnWidget.update(context, store)
        }

        private fun restoreBase(context: Context, store: RuleStore) {
            if (!Settings.System.canWrite(context)) return
            try {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_OFF_TIMEOUT,
                    store.baseTimeout
                )
            } catch (_: Exception) {
                // 写入失败时保持现状，界面上的「最近」会显示服务侧的真实结果
            }
        }

        fun refreshService(context: Context) {
            val store = RuleStore(context)
            if (store.paused || !store.hasActive()) {
                context.stopService(Intent(context, WatchService::class.java))
                return
            }
            val refresh = Intent(context, WatchService::class.java).setAction(WatchService.ACTION_REFRESH)
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(refresh)
            } else {
                context.startService(refresh)
            }
        }

        private fun time(): String =
            SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(Date())
    }
}
