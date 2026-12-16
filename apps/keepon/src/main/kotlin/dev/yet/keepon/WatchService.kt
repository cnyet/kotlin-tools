package dev.yet.keepon

import android.app.AppOpsManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Process
import android.provider.Settings
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 前台服务：轮询当前前台应用，按规则切换系统息屏时间。
 * 规则命中的 App 在前台时 -> 设为规则时长；否则 -> 恢复基准时长。
 */
class WatchService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var store: RuleStore
    private var appliedSig = ""
    private var lastResumed = ""
    private var lastPoll = 0L

    private val tick = object : Runnable {
        override fun run() {
            try {
                evaluate()
            } catch (t: Throwable) {
                Log.w(TAG, "tick failed", t)
            }
            handler.postDelayed(this, POLL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        store = RuleStore(this)
        createChannel()
        val notification = buildNotification("正在监控前台应用，按规则切换息屏时间")
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
        lastPoll = System.currentTimeMillis()
        handler.post(tick)
        Log.d(TAG, "service started")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "常亮规则",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            setShowBadge(false)
            description = "按应用切换息屏时间时使用"
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(text: String): Notification {
        val open = Intent(this, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            this, 0, open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("常亮规则运行中")
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_stat)
            .setOngoing(true)
            .setContentIntent(pending)
            .build()
    }

    private fun hasUsageAccess(): Boolean {
        val aom = getSystemService(AppOpsManager::class.java)
        val mode = aom.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** 返回当前前台包名；屏幕熄灭时返回空串；未知时沿用上次结果。 */
    private fun foregroundPkg(): String {
        if (!hasUsageAccess()) return lastResumed

        val now = System.currentTimeMillis()
        var begin = lastPoll - 5000
        if (begin < 0 || begin > now) begin = now - 5000

        val usm = getSystemService(UsageStatsManager::class.java)
        usm.queryEvents(begin, now)?.let { events ->
            val event = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED,
                    UsageEvents.Event.MOVE_TO_FOREGROUND -> lastResumed = event.packageName ?: ""
                    UsageEvents.Event.SCREEN_NON_INTERACTIVE -> lastResumed = ""
                }
            }
        }
        lastPoll = now
        return lastResumed
    }

    private fun evaluate() {
        val fg = foregroundPkg()
        val rule = store.find(fg)

        val want = if (rule != null) {
            if (rule.minutes == RuleStore.NEVER) Int.MAX_VALUE else rule.minutes * 60_000
        } else {
            store.baseTimeout
        }

        val sig = "$fg|$want|${rule?.label ?: ""}"
        if (sig == appliedSig) return

        Log.d(TAG, "apply fg=$fg want=$want previous=$appliedSig")

        if (!Settings.System.canWrite(this)) {
            store.last = "缺少「修改系统设置」权限，无法切换"
            return
        }

        val current = Settings.System.getInt(
            contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, -1
        )
        if (current != want) {
            try {
                Settings.System.putInt(
                    contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, want
                )
            } catch (e: Exception) {
                store.last = "写入失败：${e.message}"
                return
            }
        }
        appliedSig = sig

        val time = SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(Date())
        val action = when {
            rule != null -> "开启常亮：${rule.label}（${rule.minutesText()}）"
            fg.isEmpty() -> "恢复默认：${store.baseTimeout / 1000} 秒"
            else -> "恢复默认：${store.baseTimeout / 1000} 秒（当前 $fg）"
        }
        store.last = "$time  $action"
    }

    companion object {
        private const val TAG = "KeepOn"
        private const val CHANNEL_ID = "keepon"
        private const val NOTIF_ID = 1
        private const val POLL_MS = 1200L
    }
}
