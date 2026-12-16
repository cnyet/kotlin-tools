package dev.yet.keepon;

import android.app.AppOpsManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 前台服务：轮询当前前台应用，按规则切换系统息屏时间。
 * 规则命中的 App 在前台时 -> 设为规则时长；否则 -> 恢复基准时长。
 */
public class WatchService extends Service {

    private static final String TAG = "KeepOn";
    private static final String CHANNEL_ID = "keepon";
    private static final int NOTIF_ID = 1;
    private static final long POLL_MS = 1200;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private RuleStore store;
    private String appliedSig = "";
    private String lastResumed = "";
    private long lastPoll = 0;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            try {
                evaluate();
            } catch (Throwable t) {
                Log.w(TAG, "tick failed", t);
            }
            handler.postDelayed(this, POLL_MS);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        store = new RuleStore(this);
        createChannel();
        Notification n = buildNotification("正在监控前台应用，按规则切换息屏时间");
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIF_ID, n);
        }
        lastPoll = System.currentTimeMillis();
        handler.post(tick);
        Log.d(TAG, "service started");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(tick);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createChannel() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "常亮规则", NotificationManager.IMPORTANCE_LOW);
        ch.setShowBadge(false);
        ch.setDescription("按应用切换息屏时间时使用");
        nm.createNotificationChannel(ch);
    }

    private Notification buildNotification(String text) {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("常亮规则运行中")
                .setContentText(text)
                .setSmallIcon(R.drawable.ic_stat)
                .setOngoing(true)
                .setContentIntent(pi)
                .build();
    }

    private boolean hasUsageAccess() {
        AppOpsManager aom = (AppOpsManager) getSystemService(APP_OPS_SERVICE);
        int mode = aom.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(), getPackageName());
        return mode == AppOpsManager.MODE_ALLOWED;
    }

    /** 返回当前前台包名；屏幕熄灭时返回空串；未知时沿用上次结果。 */
    private String foregroundPkg() {
        if (!hasUsageAccess()) return lastResumed == null ? "" : lastResumed;

        long now = System.currentTimeMillis();
        long begin = lastPoll - 5000;
        if (begin < 0 || begin > now) begin = now - 5000;

        UsageStatsManager usm = (UsageStatsManager) getSystemService(USAGE_STATS_SERVICE);
        UsageEvents events = usm.queryEvents(begin, now);
        if (events != null) {
            UsageEvents.Event e = new UsageEvents.Event();
            while (events.hasNextEvent()) {
                events.getNextEvent(e);
                int type = e.getEventType();
                if (type == UsageEvents.Event.ACTIVITY_RESUMED
                        || type == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                    lastResumed = e.getPackageName();
                } else if (type == UsageEvents.Event.SCREEN_NON_INTERACTIVE) {
                    lastResumed = "";
                }
            }
        }
        lastPoll = now;
        return lastResumed == null ? "" : lastResumed;
    }

    private void evaluate() {
        String fg = foregroundPkg();
        RuleStore.Rule rule = store.find(fg);

        int want;
        if (rule != null) {
            want = rule.minutes == RuleStore.NEVER ? Integer.MAX_VALUE : rule.minutes * 60000;
        } else {
            want = store.baseTimeout();
        }

        String sig = fg + "|" + want + "|" + (rule != null ? rule.label : "");
        if (sig.equals(appliedSig)) return;

        Log.d(TAG, "apply fg=" + fg + " want=" + want + " previous=" + appliedSig);

        if (!Settings.System.canWrite(this)) {
            store.setLast("缺少「修改系统设置」权限，无法切换");
            return;
        }

        int current = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, -1);
        if (current != want) {
            try {
                Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, want);
            } catch (Exception e) {
                store.setLast("写入失败：" + e.getMessage());
                return;
            }
        }
        appliedSig = sig;

        String time = new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date());
        String action;
        if (rule != null) {
            action = "开启常亮：" + rule.label + "（" + rule.minutesText() + "）";
        } else if (fg.isEmpty()) {
            action = "恢复默认：" + (store.baseTimeout() / 1000) + " 秒";
        } else {
            action = "恢复默认：" + (store.baseTimeout() / 1000) + " 秒（当前 " + fg + "）";
        }
        store.setLast(time + "  " + action);
    }
}
