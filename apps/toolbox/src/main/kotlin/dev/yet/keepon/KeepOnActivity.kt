package dev.yet.keepon

import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.app.AppOpsManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.TransitionDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Process
import android.provider.Settings
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

/** 夜间阅览桌：规则是桌面上的活页，生效的那条被一盏台灯照着。 */
class KeepOnActivity : Activity() {

    private lateinit var store: RuleStore
    private var rules: MutableList<RuleStore.Rule> = mutableListOf()
    private var expandedPkg: String? = null
    private var lastActivePkg: String? = null
    private var lastLit = false
    private var pendingAdd = false
    private var actionHandled = false

    private lateinit var root: LinearLayout
    private lateinit var lamp: ImageView
    private lateinit var status: TextView
    private lateinit var lastView: TextView
    private lateinit var heroCard: LinearLayout
    private lateinit var heroIconFrame: FrameLayout
    private lateinit var heroIcon: ImageView
    private lateinit var heroTitle: TextView
    private lateinit var heroPkg: TextView
    private lateinit var heroNum: TextView
    private lateinit var listView: ListView
    private lateinit var emptyView: TextView
    private lateinit var baseView: TextView
    private lateinit var adapter: RuleAdapter

    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            if (!isFinishing) reloadStatus()
            handler.postDelayed(this, 1200L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Pigment.load(this)
        store = RuleStore(this)
        if (!store.hasBase()) {
            val current = Settings.System.getInt(
                contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 30000
            )
            store.baseTimeout = if (current > 0) current else 30000
        }
        setContentView(buildUi())
        applyInsets()
        Shortcuts.publish(this)
        handleAction()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        actionHandled = false
        handleAction()
    }

    override fun onResume() {
        super.onResume()
        reload()
        syncService()
        handler.removeCallbacks(ticker)
        handler.post(ticker)
        if (pendingAdd) {
            pendingAdd = false
            pickApp()
        }
    }

    override fun onPause() {
        handler.removeCallbacks(ticker)
        super.onPause()
    }

    private fun handleAction() {
        if (actionHandled) return
        val action = intent?.action ?: return
        actionHandled = true
        when (action) {
            ActionReceiver.ACTION_TOGGLE -> {
                ActionReceiver.toggle(this)
                finish()
            }
            ActionReceiver.ACTION_ADD -> pendingAdd = true
        }
    }

    // ---------- 外观基元 ----------

    private fun lightPool(active: Boolean): Drawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        gradientType = GradientDrawable.RADIAL_GRADIENT
        colors = if (active) {
            intArrayOf(color(R.color.brass).withAlpha(0x4D), color(R.color.brass).withAlpha(0x14), color(R.color.brass).withAlpha(0x00))
        } else {
            intArrayOf(color(R.color.brass).withAlpha(0x26), color(R.color.brass).withAlpha(0x0A), color(R.color.brass).withAlpha(0x00))
        }
        setGradientCenter(0.12f, 0.40f)
        gradientRadius = dp(300f).toFloat()
        cornerRadius = dp(Corner.panel).toFloat()
        setStroke(dp(Space.hair), if (active) color(R.color.brass).withAlpha(0x99) else color(R.color.brass).withAlpha(0x2B))
    }

    /** 主卡：灯束 + 光池叠在一起，比规则行多一层「主灯」的纵深。 */
    private fun heroSurface(active: Boolean): Drawable = LayerDrawable(
        arrayOf(LampConeDrawable(active), lightPool(active))
    )

    private fun brassButton(): Drawable = BrassButtonDrawable(dp(Corner.control).toFloat())

    private fun chipDrawable(selected: Boolean): Drawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(Corner.control).toFloat()
        if (selected) setColor(color(R.color.brass)) else {
            setColor(color(R.color.brass).withAlpha(0x12))
            setStroke(dp(Space.hair), color(R.color.brass).withAlpha(0x66))
        }
    }

    private fun switchThumbColors(): ColorStateList = ColorStateList(
        arrayOf(intArrayOf(android.R.attr.state_checked), IntArray(0)),
        intArrayOf(color(R.color.brass), color(R.color.muted))
    )

    private fun switchTrackColors(): ColorStateList = ColorStateList(
        arrayOf(intArrayOf(android.R.attr.state_checked), IntArray(0)),
        intArrayOf(color(R.color.brass), color(R.color.switch_off))
    )

    private fun formatMs(ms: Int): String = when {
        ms == Int.MAX_VALUE -> "∞"
        ms >= 60000 -> String.format(
            Locale.CHINA, "%02d:%02d", ms / 60000, (ms % 60000) / 1000
        )
        else -> String.format(Locale.CHINA, "00:%02d", ms / 1000)
    }

    private fun humanMs(ms: Int): String = when {
        ms == Int.MAX_VALUE -> "永不"
        ms >= 60_000 && ms % 60_000 == 0 -> "${ms / 60_000} 分钟"
        ms >= 60_000 -> "${ms / 60_000} 分 ${(ms % 60_000) / 1000} 秒"
        else -> "${(ms / 1000).coerceAtLeast(1)} 秒"
    }

    /** 灯光在两张光池之间交叉淡入；主卡额外带一层灯束。系统关闭动画时直接切换。 */
    private fun animateLight(view: View, wasLit: Boolean, isLit: Boolean, hero: Boolean = false) {
        fun surface(lit: Boolean): Drawable = if (hero) heroSurface(lit) else lightPool(lit)
        val target = surface(isLit)
        if (reduceMotion() || wasLit == isLit) {
            view.background = target
            return
        }
        val transition = TransitionDrawable(arrayOf(surface(wasLit), target))
        transition.isCrossFadeEnabled = true
        view.background = transition
        transition.startTransition(Motion.lamp.toInt())
    }

    private fun updateRowLighting(previousPkg: String) {
        for (i in 0 until listView.childCount) {
            val container = listView.getChildAt(i) as? LinearLayout ?: continue
            val row = container.getChildAt(0) ?: continue
            val pkg = row.tag as? String ?: continue
            val wasLit = !store.paused && pkg == previousPkg
            val isLit = !store.paused && pkg == store.activePkg
            if (wasLit != isLit) animateLight(row, wasLit, isLit)
        }
    }

    private fun serviceRunning(): Boolean {
        val manager = getSystemService(ActivityManager::class.java)
        return manager.getRunningServices(100).any {
            it.service.className == WatchService::class.java.name
        }
    }

    private fun brandLabel(): String {
        val maker = Build.MANUFACTURER
        val brand = Build.BRAND
        return when {
            maker.equals("Xiaomi", true) || maker.equals("Redmi", true) ||
                maker.equals("POCO", true) || brand.equals("Xiaomi", true) -> "小米 / 澎湃 OS"
            maker.equals("HUAWEI", true) -> "华为 / HarmonyOS"
            maker.equals("samsung", true) -> "三星 / One UI"
            else -> maker.replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString()
            }
        }
    }

    private fun applyInsets() {
        applyEdgeToEdge(root, horizontal = sideInset(20f), topDp = 8f, bottomDp = 16f)
    }

    // ---------- 首屏 ----------

    private fun buildUi(): View {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(color(R.color.felt))
            val side = sideInset(20f)
            setPadding(side, dp(8f), side, dp(16f))
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val back = text("← 工具箱", Type.small, color(R.color.brass), bold = true).apply {
            minimumHeight = dp(Space.touch)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(Space.x3), 0, dp(Space.x3 + 2f), 0)
            background = GradientDrawable().apply {
                cornerRadius = dp(Corner.pill).toFloat()
                setColor(color(R.color.brass).withAlpha(0x14))
                setStroke(dp(Space.hair), color(R.color.brass).withAlpha(0x3D))
            }
            contentDescription = "返回工具箱"
            asButton()
            pressFeedback(this, 0.94f)
            setOnClickListener { finish() }
        }
        topRow.addView(
            back,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(Space.touch)
            )
        )
        topRow.addView(
            View(this),
            LinearLayout.LayoutParams(0, 1, 1f)
        )
        topRow.addView(eyebrow("常亮规则", color(R.color.muted), Type.micro))
        root.addView(topRow)

        val title = text("正在留灯", Type.headline, color(R.color.paper), bold = true).apply {
            setPadding(0, dp(Space.x2 + 2f), 0, 0)
        }
        root.addView(title)
        enter(title, 0)

        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4f), 0, dp(2f))
        }
        lamp = ImageView(this).apply {
            setImageResource(R.drawable.dot_off)
            layoutParams = LinearLayout.LayoutParams(dp(12f), dp(12f))
            contentDescription = null
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        status = text("", 12f, color(R.color.muted)).apply {
            minimumHeight = dp(48f)
            gravity = Gravity.CENTER_VERTICAL
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            asButton()
            setOnClickListener {
                if (store.paused) resumeMonitoring() else showPermissions()
            }
        }
        statusRow.addView(lamp)
        statusRow.addView(
            status,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(8f)
            }
        )
        root.addView(statusRow)

        lastView = text("", 11f, color(R.color.last_action)).apply {
            setPadding(0, 0, 0, dp(14f))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        root.addView(lastView)

        heroCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = heroSurface(false)
            setPadding(dp(Space.x5), dp(Space.x5), dp(Space.x5), dp(Space.x5 + 2f))
        }
        val heroTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val heroMeta = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        heroTitle = text("等待应用", Type.title, color(R.color.paper), bold = true)
        heroPkg = text("离开规则应用后恢复默认", Type.caption, color(R.color.muted))
        heroMeta.addView(heroTitle)
        heroMeta.addView(
            heroPkg,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(Space.x1) }
        )
        heroTop.addView(
            heroMeta,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )

        heroIconFrame = FrameLayout(this).apply {
            background = GlassDomeDrawable(dp(Space.hair).toFloat())
            visibility = View.GONE
        }
        heroIcon = ImageView(this).apply {
            contentDescription = null
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        heroIconFrame.addView(
            heroIcon,
            FrameLayout.LayoutParams(dp(34f), dp(34f), Gravity.CENTER)
        )
        heroTop.addView(
            heroIconFrame,
            LinearLayout.LayoutParams(dp(64f), dp(64f)).apply {
                marginStart = dp(Space.x3)
            }
        )
        heroCard.addView(heroTop)

        heroNum = text("默认 30 秒", Type.title, color(R.color.paper))
        heroCard.addView(
            heroNum,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(Space.x4) }
        )
        root.addView(
            heroCard,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(Space.x1); bottomMargin = dp(Space.x3) }
        )
        enter(heroCard, 1)

        val rulesHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        rulesHeader.addView(eyebrow("规则", color(R.color.muted)))
        rulesHeader.addView(
            View(this).apply {
                background = GradientDrawable().apply {
                    setColor(color(R.color.brass).withAlpha(0x2E))
                }
            },
            LinearLayout.LayoutParams(0, dp(Space.hair), 1f).apply {
                marginStart = dp(Space.x2 + 2f)
            }
        )
        root.addView(rulesHeader)
        emptyView = text("还没有规则\n点下面的按钮，添加第一个应用", Type.body, color(R.color.muted)).apply {
            gravity = Gravity.CENTER
            visibility = View.GONE
        }
        root.addView(
            emptyView,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        )

        listView = ListView(this).apply {
            divider = ColorDrawable(color(R.color.brass).withAlpha(0x18))
            dividerHeight = dp(1f)
            cacheColorHint = Color.TRANSPARENT
            setSelector(android.R.color.transparent)
        }
        adapter = RuleAdapter()
        listView.adapter = adapter
        root.addView(
            listView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            ).apply { topMargin = dp(6f) }
        )

        root.addView(
            View(this).apply {
                setBackgroundColor(color(R.color.brass).withAlpha(0x40))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(1f)
                )
            }
        )

        baseView = text("", 13f, color(R.color.muted)).apply {
            minimumHeight = dp(48f)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8f), 0, dp(8f))
            setOnClickListener { showBaseTimeout() }
            asButton()
        }
        root.addView(baseView)

        val add = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = brassButton()
            minimumHeight = dp(52f)
            contentDescription = "添加应用"
            asButton()
            pressFeedback(this, 0.97f)
            setOnClickListener { pickApp() }
            addView(
                ImageView(this@KeepOnActivity).apply {
                    setImageResource(R.drawable.ic_add)
                    contentDescription = null
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                },
                LinearLayout.LayoutParams(dp(20f), dp(20f))
            )
            addView(
                text("添加应用", 15f, color(R.color.felt), bold = true),
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = dp(8f) }
            )
        }
        root.addView(
            add,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52f)
            ).apply { topMargin = dp(6f) }
        )

        return root
    }

    // ---------- 状态 ----------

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

    private fun baseText(): String =
        "离开后恢复 ${humanMs(store.baseTimeout)}   （点击修改）"

    private fun reloadStatus() {
        val rule = rules.firstOrNull { it.pkg == store.activePkg && it.enabled }
        val lit = store.widgetLit && !store.paused

        lamp.setImageResource(if (lit) R.drawable.dot_on else R.drawable.dot_off)
        val permissionMissing = !hasUsageAccess() ||
            !Settings.System.canWrite(this) ||
            !hasNotifPermission()
        status.text = when {
            store.paused -> "已暂停 · 点这里恢复监控"
            rules.isEmpty() -> "还没有规则 · 后台服务未运行"
            rules.none { it.enabled } -> "全部规则已关闭 · 后台服务已停止"
            permissionMissing -> "权限待处理 · 点这里检查"
            lit && rule != null -> "生效中 · ${rule.label} · ${rule.minutesText()}"
            !serviceRunning() -> "后台服务未运行 · 点这里查看设置"
            else -> "待命 · 后台服务运行中"
        }
        lastView.text = "最近：${store.last}"

        heroTitle.text = when {
            store.paused -> "常亮已暂停"
            lit && rule != null -> rule.label
            else -> "等待应用"
        }
        val activeRule = if (lit) rule else null
        heroIconFrame.visibility = if (activeRule != null) View.VISIBLE else View.GONE
        if (activeRule != null) heroIcon.setImageDrawable(iconFor(store.activePkg))
        heroPkg.typeface = if (activeRule != null) Typeface.MONOSPACE else Typeface.DEFAULT
        heroPkg.text = when {
            activeRule != null -> store.activePkg
            store.paused -> "监控已暂停，息屏恢复默认"
            else -> "离开规则应用后恢复默认"
        }
        if (activeRule != null) {
            val ms = if (activeRule.minutes == RuleStore.NEVER) Int.MAX_VALUE
            else activeRule.minutes * 60_000
            heroNum.textSize = 46f
            heroNum.setTextColor(color(R.color.brass))
            heroNum.typeface = Typeface.create("serif", Typeface.NORMAL)
            heroNum.text = formatMs(ms)
        } else {
            heroNum.textSize = 22f
            heroNum.setTextColor(color(R.color.paper))
            heroNum.typeface = Typeface.DEFAULT
            heroNum.text = "默认 ${humanMs(store.baseTimeout)}"
        }

        if (lit != lastLit) {
            animateLight(heroCard, lastLit, lit, hero = true)
            lastLit = lit
        }
        if (store.activePkg != lastActivePkg) {
            val previous = lastActivePkg ?: ""
            lastActivePkg = store.activePkg
            updateRowLighting(previous)
        }
    }

    private fun reload() {
        rules = store.rules().toMutableList()
        adapter.notifyDataSetChanged()
        baseView.text = baseText()
        val empty = rules.isEmpty()
        listView.visibility = if (empty) View.GONE else View.VISIBLE
        emptyView.visibility = if (empty) View.VISIBLE else View.GONE
        reloadStatus()
    }

    private fun resumeMonitoring() {
        store.paused = false
        ActionReceiver.resume(this, store)
        syncService()
        reloadStatus()
    }

    private fun syncService() {
        val intent = Intent(this, WatchService::class.java)
        val ready = !store.paused && store.hasActive() &&
            hasUsageAccess() && Settings.System.canWrite(this)
        if (ready) {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
        } else {
            stopService(intent)
        }
    }

    // ---------- 交互 ----------

    private fun showPermissions() {
        val items = arrayOf(
            "允许「使用情况访问」", "允许「修改系统设置」", "允许通知",
            "后台设置说明 · ${brandLabel()}"
        )
        AlertDialog.Builder(this)
            .setTitle("权限与后台")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    1 -> startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_WRITE_SETTINGS,
                            Uri.parse("package:$packageName")
                        )
                    )
                    2 -> if (Build.VERSION.SDK_INT >= 33) {
                        requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
                    } else {
                        startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                        )
                    }
                    else -> showXiaomiHint()
                }
            }
            .setNegativeButton("关闭", null)
            .show()
    }

    private fun showXiaomiHint() {
        val brand = brandLabel()
        val steps = if (brand.startsWith("小米")) {
            "$brand：设置 → 应用设置 → 应用管理 → 工具箱\n" +
                "· 省电策略 → 无限制\n· 自启动 → 允许"
        } else {
            "$brand：进入系统设置找到本应用，关闭省电限制，允许后台运行与自启动。"
        }
        AlertDialog.Builder(this)
            .setTitle("后台不被冻结 · $brand")
            .setMessage("$steps\n\n未加入白名单时，前台服务可能在数秒后被系统冻结。")
            .setPositiveButton("知道了", null)
            .show()
    }

    private fun showBaseTimeout() {
        val values = intArrayOf(15000, 30000, 60000, 120000, 300000)
        val labels = arrayOf("15 秒", "30 秒", "1 分钟", "2 分钟", "5 分钟")
        AlertDialog.Builder(this)
            .setTitle("离开规则应用后恢复为")
            .setItems(labels) { _, which ->
                store.baseTimeout = values[which]
                appliedReset()
                reload()
                syncService()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun appliedReset() {
        lastActivePkg = null
        // 让服务按新的基准值重新写一次
        ActionReceiver.refreshService(this)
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
            setPadding(dp(18f), dp(10f), dp(18f), dp(4f))
        }

        val search = EditText(this).apply {
            hint = "搜索应用"
            isSingleLine = true
            contentDescription = "搜索应用"
        }
        box.addView(
            search,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8f) }
        )

        val emptyHint = text("没有找到匹配的应用\n试试应用名或包名", 13f, color(R.color.muted)).apply {
            gravity = Gravity.CENTER
            visibility = View.GONE
        }
        val lv = ListView(this)
        val listBox = FrameLayout(this)
        listBox.addView(
            lv,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        listBox.addView(
            emptyHint,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )
        val listHeight = minOf(
            dp(360f),
            (resources.displayMetrics.heightPixels * 0.38f).toInt()
        ).coerceAtLeast(dp(150f))
        box.addView(
            listBox,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, listHeight)
        )

        val itemBackground = TypedValue()
        theme.resolveAttribute(android.R.attr.selectableItemBackground, itemBackground, true)
        val listAdapter = object : ArrayAdapter<AppEntry>(this, 0, filtered) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val entry = getItem(position) ?: return View(this@KeepOnActivity)
                val row = LinearLayout(this@KeepOnActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    minimumHeight = dp(52f)
                    setPadding(dp(8f), dp(8f), dp(8f), dp(8f))
                    setBackgroundResource(itemBackground.resourceId)
                }
                row.addView(
                    ImageView(this@KeepOnActivity).apply {
                        layoutParams = LinearLayout.LayoutParams(dp(32f), dp(32f))
                        setImageDrawable(iconFor(entry.pkg))
                        contentDescription = null
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    }
                )
                row.addView(
                    text(entry.label, 15f, color(R.color.paper), bold = true).apply {
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                    },
                    LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
                    ).apply { marginStart = dp(12f) }
                )
                return row
            }
        }
        lv.adapter = listAdapter

        val dialog = AlertDialog.Builder(this)
            .setTitle("选择要常亮的应用")
            .setView(box)
            .setNegativeButton("取消", null)
            .create()

        fun refreshEmpty() {
            val none = filtered.isEmpty()
            emptyHint.visibility = if (none) View.VISIBLE else View.GONE
            lv.visibility = if (none) View.GONE else View.VISIBLE
        }
        refreshEmpty()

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
                refreshEmpty()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        lv.setOnItemClickListener { _, _, position, _ ->
            addRule(filtered[position])
            dialog.dismiss()
        }
        dialog.window?.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN or
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        )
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

    private fun iconFor(pkg: String): Drawable = try {
        packageManager.getApplicationIcon(pkg)
    } catch (e: Exception) {
        resources.getDrawable(android.R.drawable.sym_def_app_icon, null)
    }

    private inner class RuleAdapter : BaseAdapter() {
        override fun getCount(): Int = rules.size
        override fun getItem(position: Int): Any = rules[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val rule = rules[position]
            val active = !store.paused && rule.enabled && rule.pkg == store.activePkg
            val container = LinearLayout(this@KeepOnActivity).apply {
                orientation = LinearLayout.VERTICAL
            }

            val row = LinearLayout(this@KeepOnActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = dp(58f)
                setPadding(dp(12f), dp(10f), dp(12f), dp(10f))
                background = lightPool(active)
                tag = rule.pkg
            }
            row.addView(
                FrameLayout(this@KeepOnActivity).apply {
                    background = GradientDrawable().apply {
                        cornerRadius = dp(Corner.plaque * 0.6f).toFloat()
                        setColor(color(R.color.felt_deep).withAlpha(0x99))
                        setStroke(dp(Space.hair), color(R.color.brass).withAlpha(0x33))
                    }
                    addView(
                        ImageView(this@KeepOnActivity).apply {
                            setImageDrawable(iconFor(rule.pkg))
                            contentDescription = null
                            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                        },
                        FrameLayout.LayoutParams(dp(28f), dp(28f), Gravity.CENTER)
                    )
                },
                LinearLayout.LayoutParams(dp(40f), dp(40f))
            )

            val meta = LinearLayout(this@KeepOnActivity).apply {
                orientation = LinearLayout.VERTICAL
            }
            row.addView(
                meta,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(Space.x3)
                }
            )
            meta.addView(text(rule.label, Type.plaque, if (active) color(R.color.paper) else color(R.color.muted), bold = true))
            meta.addView(
                text(rule.pkg, Type.micro, color(R.color.muted), mono = true).apply {
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                }
            )

            row.addView(text(rule.minutesText(), Type.numeric, if (active) color(R.color.brass) else color(R.color.paper)))
            row.addView(
                text(
                    if (expandedPkg == rule.pkg) "▴" else "▾",
                    Type.small, color(R.color.muted)
                ).apply {
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                },
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = dp(Space.x1) }
            )

            val toggle = Switch(this@KeepOnActivity).apply {
                isChecked = rule.enabled
                thumbTintList = switchThumbColors()
                trackTintList = switchTrackColors()
                minimumHeight = dp(48f)
                contentDescription = "「${rule.label}」常亮开关"
                setOnCheckedChangeListener { _, checked ->
                    rule.enabled = checked
                    store.save(rules)
                    syncService()
                    reloadStatus()
                }
            }
            row.addView(
                toggle,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = dp(8f) }
            )
            row.setOnClickListener {
                expandedPkg = if (expandedPkg == rule.pkg) null else rule.pkg
                notifyDataSetChanged()
            }
            row.asButton()
            container.addView(row)

            if (expandedPkg == rule.pkg) {
                val panel = LinearLayout(this@KeepOnActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(Space.x3), dp(Space.x2), dp(Space.x3), dp(Space.x3))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(Corner.control).toFloat()
                        setColor(color(R.color.felt_deep).withAlpha(0xCC))
                        setStroke(dp(Space.hair), color(R.color.brass).withAlpha(0x2B))
                    }
                }
                val rows = listOf(
                    LinearLayout(this@KeepOnActivity).apply { orientation = LinearLayout.HORIZONTAL },
                    LinearLayout(this@KeepOnActivity).apply { orientation = LinearLayout.HORIZONTAL }
                )

                fun chip(value: Int): TextView {
                    val chipLabel = if (value == RuleStore.NEVER) "永不" else "$value 分"
                    return text(
                        chipLabel, Type.small,
                        if (rule.minutes == value) color(R.color.felt) else color(R.color.paper),
                        bold = true
                    ).apply {
                        background = chipDrawable(rule.minutes == value)
                        gravity = Gravity.CENTER
                        minimumHeight = dp(Space.touch)
                        setPadding(dp(Space.x2), 0, dp(Space.x2), 0)
                        asButton()
                        pressFeedback(this, 0.94f)
                        setOnClickListener {
                            rule.minutes = value
                            expandedPkg = null
                            store.save(rules)
                            notifyDataSetChanged()
                            reloadStatus()
                            appliedReset()
                        }
                    }
                }

                listOf(5, 10, 15, 30).forEach { value ->
                    rows[0].addView(
                        chip(value),
                        LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, dp(48f)
                        ).apply { marginEnd = dp(6f) }
                    )
                }
                listOf(60, RuleStore.NEVER).forEach { value ->
                    rows[1].addView(
                        chip(value),
                        LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, dp(48f)
                        ).apply { marginEnd = dp(6f) }
                    )
                }
                val delete = text("删除", 12f, color(R.color.destructive), bold = true).apply {
                    gravity = Gravity.CENTER
                    minimumHeight = dp(48f)
                    setPadding(dp(8f), 0, dp(8f), 0)
                    asButton()
                    setOnClickListener {
                        AlertDialog.Builder(this@KeepOnActivity)
                            .setTitle("删除「${rule.label}」规则？")
                            .setMessage("删除后不再为该应用延长息屏时间。")
                            .setPositiveButton("删除") { _, _ ->
                                rules.removeAll { it.pkg == rule.pkg }
                                expandedPkg = null
                                store.save(rules)
                                reload()
                                syncService()
                            }
                            .setNegativeButton("取消", null)
                            .show()
                    }
                }
                rows[1].addView(
                    delete,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, dp(48f)
                    )
                )
                rows.forEach { panel.addView(it) }
                container.addView(
                    panel,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = dp(Space.x2) }
                )
            }

            return container
        }
    }
}
