package dev.yet.keepon;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.AppOpsManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Process;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {

    private RuleStore store;
    private List<RuleStore.Rule> rules = new ArrayList<>();
    private ListView listView;
    private RuleAdapter adapter;
    private TextView statusView;
    private TextView baseView;
    private TextView lastView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new RuleStore(this);
        if (!store.hasBase()) {
            int current = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, 30000);
            store.setBaseTimeout(current > 0 ? current : 30000);
        }
        setContentView(buildUi());
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
        syncService();
    }

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private TextView text(String s, int sizeSp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sizeSp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#F3F4F8"));
        root.setPadding(dp(18), dp(30), dp(18), dp(16));

        root.addView(text("常亮规则", 24, Color.parseColor("#111318"), true));
        TextView sub = text("指定应用在前台时自动延长息屏时间，退出后恢复默认。", 13,
                Color.parseColor("#6B7280"), false);
        sub.setPadding(0, dp(6), 0, dp(14));
        root.addView(sub);

        statusView = text("", 13, Color.parseColor("#374151"), false);
        statusView.setBackgroundColor(Color.WHITE);
        statusView.setPadding(dp(14), dp(12), dp(14), dp(12));
        statusView.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showPermissions(); }
        });
        root.addView(statusView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        baseView = text("", 13, Color.parseColor("#374151"), false);
        baseView.setBackgroundColor(Color.WHITE);
        baseView.setPadding(dp(14), dp(12), dp(14), dp(12));
        baseView.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showBaseTimeout(); }
        });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(8);
        root.addView(baseView, blp);

        lastView = text("", 12, Color.parseColor("#8A8F98"), false);
        lastView.setPadding(dp(4), dp(10), dp(4), dp(10));
        root.addView(lastView);

        listView = new ListView(this);
        listView.setDivider(null);
        listView.setDividerHeight(0);
        listView.setSelector(android.R.color.transparent);
        adapter = new RuleAdapter();
        listView.setAdapter(adapter);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        llp.topMargin = dp(2);
        root.addView(listView, llp);

        Button add = new Button(this);
        add.setText("＋ 添加应用");
        add.setAllCaps(false);
        add.setTextSize(15);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
        alp.topMargin = dp(12);
        root.addView(add, alp);
        add.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickApp(); }
        });

        return root;
    }

    private boolean hasUsageAccess() {
        AppOpsManager aom = (AppOpsManager) getSystemService(APP_OPS_SERVICE);
        int mode = aom.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(), getPackageName());
        return mode == AppOpsManager.MODE_ALLOWED;
    }

    private boolean hasNotifPermission() {
        if (Build.VERSION.SDK_INT < 33) return true;
        return checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED;
    }

    private String statusText() {
        return "使用情况 " + (hasUsageAccess() ? "✓" : "✗")
                + "     修改设置 " + (Settings.System.canWrite(this) ? "✓" : "✗")
                + "     通知 " + (hasNotifPermission() ? "✓" : "✗")
                + "\n点击这里检查或修复权限";
    }

    private String baseText() {
        int ms = store.baseTimeout();
        String v = (ms % 60000 == 0) ? (ms / 60000) + " 分钟" : (ms / 1000) + " 秒";
        return "离开规则应用后恢复为：" + v + "   （点击修改）";
    }

    private void reload() {
        rules = store.rules();
        if (adapter != null) adapter.notifyDataSetChanged();
        statusView.setText(statusText());
        baseView.setText(baseText());
        lastView.setText("最近：" + store.last());
    }

    private void syncService() {
        Intent i = new Intent(this, WatchService.class);
        boolean ready = store.hasAny() && hasUsageAccess() && Settings.System.canWrite(this);
        if (ready) {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
            else startService(i);
        } else {
            stopService(i);
        }
    }

    private void showPermissions() {
        String[] items = {"允许「使用情况访问」", "允许「修改系统设置」", "允许通知"};
        new AlertDialog.Builder(this)
                .setTitle("权限")
                .setItems(items, (d, which) -> {
                    if (which == 0) {
                        startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
                    } else if (which == 1) {
                        startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                                Uri.parse("package:" + getPackageName())));
                    } else {
                        if (Build.VERSION.SDK_INT >= 33) {
                            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
                        } else {
                            Intent n = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                            startActivity(n);
                        }
                    }
                })
                .setNegativeButton("关闭", null)
                .show();
    }

    private void showBaseTimeout() {
        final int[] values = {15000, 30000, 60000, 120000, 300000};
        String[] labels = {"15 秒", "30 秒", "1 分钟", "2 分钟", "5 分钟"};
        new AlertDialog.Builder(this)
                .setTitle("离开后恢复为")
                .setItems(labels, (d, which) -> {
                    store.setBaseTimeout(values[which]);
                    reload();
                    syncService();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showDurationDialog(final RuleStore.Rule rule) {
        final int[] values = {5, 10, 15, 30, 60, RuleStore.NEVER};
        String[] labels = {"5 分钟", "10 分钟", "15 分钟", "30 分钟", "1 小时", "永不熄灭", "删除这条规则"};
        new AlertDialog.Builder(this)
                .setTitle(rule.label)
                .setItems(labels, (d, which) -> {
                    if (which == labels.length - 1) {
                        rules.remove(rule);
                    } else {
                        rule.minutes = values[which];
                    }
                    store.save(rules);
                    reload();
                    syncService();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private static class AppEntry {
        final String label;
        final String pkg;
        AppEntry(String label, String pkg) { this.label = label; this.pkg = pkg; }
        @Override public String toString() { return label; }
    }

    private List<AppEntry> loadApps() {
        PackageManager pm = getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN, null);
        i.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> list = pm.queryIntentActivities(i, 0);
        Map<String, AppEntry> map = new HashMap<>();
        for (ResolveInfo ri : list) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || map.containsKey(pkg)) continue;
            map.put(pkg, new AppEntry(ri.loadLabel(pm).toString(), pkg));
        }
        List<AppEntry> apps = new ArrayList<>(map.values());
        Collections.sort(apps, (a, b) -> a.label.compareToIgnoreCase(b.label));
        return apps;
    }

    private void pickApp() {
        final List<AppEntry> all = loadApps();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(10), dp(18), 0);

        final EditText search = new EditText(this);
        search.setHint("搜索应用");
        search.setSingleLine();
        box.addView(search);

        final ListView lv = new ListView(this);
        final List<AppEntry> filtered = new ArrayList<>(all);
        final ArrayAdapter<AppEntry> ad = new ArrayAdapter<>(
                this, android.R.layout.simple_list_item_1, filtered);
        lv.setAdapter(ad);
        box.addView(lv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(420)));

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("选择要常亮的应用")
                .setView(box)
                .setNegativeButton("取消", null)
                .create();

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                String q = s.toString().trim().toLowerCase();
                filtered.clear();
                for (AppEntry e : all) {
                    if (q.isEmpty() || e.label.toLowerCase().contains(q) || e.pkg.contains(q)) {
                        filtered.add(e);
                    }
                }
                ad.notifyDataSetChanged();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        lv.setOnItemClickListener((parent, view, position, id) -> {
            AppEntry e = filtered.get(position);
            addRule(e);
            dialog.dismiss();
        });

        dialog.show();
    }

    private void addRule(AppEntry e) {
        for (RuleStore.Rule r : rules) {
            if (r.pkg.equals(e.pkg)) {
                Toast.makeText(this, "已经有这条规则了", Toast.LENGTH_SHORT).show();
                return;
            }
        }
        rules.add(new RuleStore.Rule(e.pkg, e.label, 30));
        store.save(rules);
        reload();
        syncService();
    }

    private class RuleAdapter extends BaseAdapter {
        @Override public int getCount() { return rules.size(); }
        @Override public Object getItem(int i) { return rules.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int i, View convertView, ViewGroup parent) {
            final RuleStore.Rule rule = rules.get(i);

            LinearLayout row = new LinearLayout(MainActivity.this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(14), dp(12), dp(10), dp(12));
            row.setBackgroundColor(Color.WHITE);

            LinearLayout texts = new LinearLayout(MainActivity.this);
            texts.setOrientation(LinearLayout.VERTICAL);
            row.addView(texts, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            texts.addView(text(rule.label, 16, Color.parseColor("#111318"), true));
            TextView meta = text("常亮 " + rule.minutesText() + " · " + rule.pkg, 12,
                    Color.parseColor("#6B7280"), false);
            meta.setPadding(0, dp(3), 0, 0);
            texts.addView(meta);

            Switch sw = new Switch(MainActivity.this);
            sw.setChecked(rule.enabled);
            sw.setOnCheckedChangeListener((button, checked) -> {
                rule.enabled = checked;
                store.save(rules);
                syncService();
            });
            row.addView(sw);

            row.setOnClickListener(v -> showDurationDialog(rule));

            LinearLayout wrap = new LinearLayout(MainActivity.this);
            wrap.setPadding(0, 0, 0, dp(1));
            wrap.setBackgroundColor(Color.parseColor("#E5E7EB"));
            wrap.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return wrap;
        }
    }
}
