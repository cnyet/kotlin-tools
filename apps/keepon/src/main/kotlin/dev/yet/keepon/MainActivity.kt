package dev.yet.keepon

import android.app.Activity
import android.app.AlertDialog
import android.app.AppOpsManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var store: RuleStore
    private var rules: MutableList<RuleStore.Rule> = mutableListOf()
    private lateinit var listView: ListView
    private lateinit var adapter: RuleAdapter
    private lateinit var statusView: TextView
    private lateinit var baseView: TextView
    private lateinit var lastView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = RuleStore(this)
        if (!store.hasBase()) {
            val current = Settings.System.getInt(
                contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 30000
            )
            store.baseTimeout = if (current > 0) current else 30000
        }
        setContentView(buildUi())
    }

    override fun onResume() {
        super.onResume()
        reload()
        syncService()
    }

    private fun dp(value: Float): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics
        ).toInt()

    private fun label(text: String, sizeSp: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            this.text = text
            textSize = sizeSp
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun buildUi(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F3F4F8"))
            setPadding(dp(18f), dp(30f), dp(18f), dp(16f))
        }

        root.addView(label("常亮规则", 24f, Color.parseColor("#111318"), true))
        root.addView(
            label("指定应用在前台时自动延长息屏时间，退出后恢复默认。", 13f, Color.parseColor("#6B7280"))
                .apply { setPadding(0, dp(6f), 0, dp(14f)) }
        )

        statusView = label("", 13f, Color.parseColor("#374151")).apply {
            setBackgroundColor(Color.WHITE)
            setPadding(dp(14f), dp(12f), dp(14f), dp(12f))
            setOnClickListener { showPermissions() }
        }
        root.addView(
            statusView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        baseView = label("", 13f, Color.parseColor("#374151")).apply {
            setBackgroundColor(Color.WHITE)
            setPadding(dp(14f), dp(12f), dp(14f), dp(12f))
            setOnClickListener { showBaseTimeout() }
        }
        root.addView(
            baseView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8f) }
        )

        lastView = label("", 12f, Color.parseColor("#8A8F98")).apply {
            setPadding(dp(4f), dp(10f), dp(4f), dp(10f))
        }
        root.addView(lastView)

        listView = ListView(this).apply {
            divider = null
            dividerHeight = 0
            setSelector(android.R.color.transparent)
        }
        adapter = RuleAdapter()
        listView.adapter = adapter
        root.addView(
            listView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            ).apply { topMargin = dp(2f) }
        )

        val add = Button(this).apply {
            text = "＋ 添加应用"
            isAllCaps = false
            textSize = 15f
            setOnClickListener { pickApp() }
        }
        root.addView(
            add,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50f))
                .apply { topMargin = dp(12f) }
        )

        return root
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

    private fun hasNotifPermission(): Boolean {
        if (Build.VERSION.SDK_INT < 33) return true
        return checkSelfPermission("android.permission.POST_NOTIFICATIONS") ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun statusText(): String =
        "使用情况 ${if (hasUsageAccess()) "✓" else "✗"}" +
            "     修改设置 ${if (Settings.System.canWrite(this)) "✓" else "✗"}" +
            "     通知 ${if (hasNotifPermission()) "✓" else "✗"}\n" +
            "点击这里检查或修复权限"

    private fun baseText(): String {
        val ms = store.baseTimeout
        val value = if (ms % 60000 == 0) "${ms / 60000} 分钟" else "${ms / 1000} 秒"
        return "离开规则应用后恢复为：$value   （点击修改）"
    }

    private fun reload() {
        rules = store.rules().toMutableList()
        adapter.notifyDataSetChanged()
        statusView.text = statusText()
        baseView.text = baseText()
        lastView.text = "最近：${store.last}"
    }

    private fun syncService() {
        val intent = Intent(this, WatchService::class.java)
        val ready = store.hasAny() && hasUsageAccess() && Settings.System.canWrite(this)
        if (ready) {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
        } else {
            stopService(intent)
        }
    }

    private fun showPermissions() {
        val items = arrayOf("允许「使用情况访问」", "允许「修改系统设置」", "允许通知")
        AlertDialog.Builder(this)
            .setTitle("权限")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    1 -> startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_WRITE_SETTINGS,
                            Uri.parse("package:$packageName")
                        )
                    )
                    else -> {
                        if (Build.VERSION.SDK_INT >= 33) {
                            requestPermissions(
                                arrayOf("android.permission.POST_NOTIFICATIONS"), 1
                            )
                        } else {
                            startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                            )
                        }
                    }
                }
            }
            .setNegativeButton("关闭", null)
            .show()
    }

    private fun showBaseTimeout() {
        val values = intArrayOf(15000, 30000, 60000, 120000, 300000)
        val labels = arrayOf("15 秒", "30 秒", "1 分钟", "2 分钟", "5 分钟")
        AlertDialog.Builder(this)
            .setTitle("离开后恢复为")
            .setItems(labels) { _, which ->
                store.baseTimeout = values[which]
                reload()
                syncService()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showDurationDialog(rule: RuleStore.Rule) {
        val values = intArrayOf(5, 10, 15, 30, 60, RuleStore.NEVER)
        val labels = arrayOf("5 分钟", "10 分钟", "15 分钟", "30 分钟", "1 小时", "永不熄灭", "删除这条规则")
        AlertDialog.Builder(this)
            .setTitle(rule.label)
            .setItems(labels) { _, which ->
                if (which == labels.size - 1) {
                    rules.removeAll { it.pkg == rule.pkg }
                } else {
                    rule.minutes = values[which]
                }
                store.save(rules)
                reload()
                syncService()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private data class AppEntry(val label: String, val pkg: String) {
        override fun toString(): String = label
    }

    private fun loadApps(): List<AppEntry> {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(intent, 0)
        val map = LinkedHashMap<String, AppEntry>()
        resolved.forEach { info ->
            val activityInfo = info.activityInfo ?: return@forEach
            val pkg = activityInfo.packageName
            if (pkg == packageName || map.containsKey(pkg)) return@forEach
            map[pkg] = AppEntry(info.loadLabel(pm).toString(), pkg)
        }
        return map.values.sortedBy { it.label.lowercase(Locale.ROOT) }
    }

    private fun pickApp() {
        val all = loadApps()
        val filtered = ArrayList(all)

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18f), dp(10f), dp(18f), 0)
        }

        val search = EditText(this).apply {
            hint = "搜索应用"
            isSingleLine = true
        }
        box.addView(search)

        val listAdapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, filtered)
        val lv = ListView(this).apply { adapter = listAdapter }
        box.addView(
            lv,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(420f))
        )

        val dialog = AlertDialog.Builder(this)
            .setTitle("选择要常亮的应用")
            .setView(box)
            .setNegativeButton("取消", null)
            .create()

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString()?.trim()?.lowercase(Locale.ROOT) ?: ""
                filtered.clear()
                all.filterTo(filtered) {
                    query.isEmpty() ||
                        it.label.lowercase(Locale.ROOT).contains(query) ||
                        it.pkg.contains(query)
                }
                listAdapter.notifyDataSetChanged()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        lv.setOnItemClickListener { _, _, position, _ ->
            addRule(filtered[position])
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun addRule(entry: AppEntry) {
        if (rules.any { it.pkg == entry.pkg }) {
            Toast.makeText(this, "已经有这条规则了", Toast.LENGTH_SHORT).show()
            return
        }
        rules.add(RuleStore.Rule(pkg = entry.pkg, label = entry.label, minutes = 30))
        store.save(rules)
        reload()
        syncService()
    }

    private inner class RuleAdapter : BaseAdapter() {
        override fun getCount(): Int = rules.size
        override fun getItem(position: Int): Any = rules[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val rule = rules[position]

            val row = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14f), dp(12f), dp(10f), dp(12f))
                setBackgroundColor(Color.WHITE)
            }

            val texts = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
            }
            row.addView(
                texts,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )
            texts.addView(label(rule.label, 16f, Color.parseColor("#111318"), true))
            texts.addView(
                label(
                    "常亮 ${rule.minutesText()} · ${rule.pkg}",
                    12f,
                    Color.parseColor("#6B7280")
                ).apply { setPadding(0, dp(3f), 0, 0) }
            )

            val toggle = Switch(this@MainActivity).apply {
                isChecked = rule.enabled
                setOnCheckedChangeListener { _, checked ->
                    rule.enabled = checked
                    store.save(rules)
                    syncService()
                }
            }
            row.addView(toggle)

            row.setOnClickListener { showDurationDialog(rule) }

            return LinearLayout(this@MainActivity).apply {
                setPadding(0, 0, 0, dp(1f))
                setBackgroundColor(Color.parseColor("#E5E7EB"))
                addView(
                    row,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                )
            }
        }
    }
}
