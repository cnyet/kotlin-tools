package dev.yet.keepon

import android.app.Activity
import android.app.AppOpsManager
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** 工具箱首页：每个类别是一层书架，工具立在黄铜搁板上。 */
class ToolboxActivity : Activity() {

    private lateinit var store: RuleStore
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private val statusViews = mutableMapOf<String, TextView>()
    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            if (!isFinishing) updateStatuses()
            handler.postDelayed(this, 1500L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = RuleStore(this)
        setContentView(buildRoot())
        applyEdgeToEdge()
        Shortcuts.publish(this)
        updateStatuses()
    }

    override fun onResume() {
        super.onResume()
        ensureService()
        updateStatuses()
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }

    /** 从工具箱打开时补拉一次监控服务（暂停中则不拉起）。 */
    private fun ensureService() {
        if (store.paused || !store.hasAny()) return
        if (!hasUsageAccess() || !Settings.System.canWrite(this)) return
        val intent = Intent(this, WatchService::class.java)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
    }

    private fun hasUsageAccess(): Boolean {
        val aom = getSystemService(AppOpsManager::class.java)
        return aom.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            packageName
        ) == AppOpsManager.MODE_ALLOWED
    }

    override fun onPause() {
        handler.removeCallbacks(ticker)
        super.onPause()
    }

    // ---------- 书架 ----------

    private fun buildRoot(): View {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(FELT)
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20f), dp(18f), dp(20f), dp(28f))
        }
        scroll.addView(
            content,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        content.addView(text("工具箱", 28f, PAPER, bold = true))
        content.addView(
            text("书架上的工具，按类别摆放", 12f, MUTED).apply {
                setPadding(0, dp(6f), 0, dp(20f))
            }
        )

        val groups = ToolCatalog.grouped()
        if (groups.isEmpty()) {
            content.addView(
                text("书架还是空的", 14f, MUTED).apply {
                    gravity = Gravity.CENTER
                    setPadding(0, dp(80f), 0, dp(80f))
                },
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        } else {
            groups.forEach { (category, tools) -> addShelf(category, tools) }
        }

        content.addView(
            text("工具按类别上架 · 新工具会出现在这里", 11f, 0xFF9DB2A3.toInt()).apply {
                setPadding(0, dp(8f), 0, 0)
            }
        )
        return root
    }

    private fun addShelf(category: ToolCategory, tools: List<Tool>) {
        val labelRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        labelRow.addView(
            text(category.label, 11f, MUTED, bold = true).apply { letterSpacing = 0.12f }
        )
        labelRow.addView(
            View(this).apply {
                setBackgroundColor(0x33F2B45C.toInt())
                layoutParams = LinearLayout.LayoutParams(0, dp(1f), 1f).apply {
                    marginStart = dp(10f)
                }
            }
        )
        content.addView(
            labelRow,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(8f)
                bottomMargin = dp(10f)
            }
        )

        val columnWidth = ((resources.displayMetrics.widthPixels - dp(40f) - dp(12f)) / 2)
            .coerceAtLeast(dp(96f))
        var index = 0
        while (index < tools.size) {
            val rowTools = tools.subList(index, minOf(index + 2, tools.size))
            val tiles = rowTools.map { toolTile(it) }
            val widthSpec = View.MeasureSpec.makeMeasureSpec(columnWidth, View.MeasureSpec.EXACTLY)
            tiles.forEach { tile ->
                tile.measure(widthSpec, View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
            }
            val rowHeight = tiles.maxOf { it.measuredHeight }.coerceAtLeast(dp(124f))
            tiles.forEach { tile ->
                val gap = tile.tag as? View ?: return@forEach
                gap.layoutParams = LinearLayout.LayoutParams(1, rowHeight - tile.measuredHeight)
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                isBaselineAligned = false
            }
            row.addView(
                tiles[0],
                LinearLayout.LayoutParams(0, rowHeight, 1f)
            )
            row.addView(View(this), LinearLayout.LayoutParams(dp(12f), 1))
            row.addView(
                tiles.getOrNull(1) ?: View(this),
                LinearLayout.LayoutParams(0, rowHeight, 1f)
            )
            content.addView(
                row,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    rowHeight
                )
            )
            index += 2
        }

        content.addView(
            View(this).apply { background = getDrawable(R.drawable.shelf_plank) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(8f))
        )
        content.addView(View(this), LinearLayout.LayoutParams(1, dp(22f)))
    }

    private fun toolTile(tool: Tool): View {
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            minimumHeight = dp(124f)
            setPadding(dp(14f), dp(14f), dp(14f), dp(14f))
            background = tileBackground()
            elevation = dp(2f).toFloat()
            isClickable = true
            isFocusable = true
            asButton()
            setOnClickListener { startActivity(tool.launch(this@ToolboxActivity)) }
        }
        tile.addView(
            ImageView(this).apply {
                setImageResource(tool.iconRes)
                layoutParams = LinearLayout.LayoutParams(dp(34f), dp(34f))
                contentDescription = null
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
        )
        tile.addView(
            text(tool.title, 16f, PAPER, bold = true).apply {
                setPadding(0, dp(10f), 0, 0)
            }
        )
        tile.addView(
            text(tool.summary, 11f, MUTED).apply {
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setPadding(0, dp(4f), 0, 0)
            }
        )
        val gap = View(this)
        tile.addView(gap, LinearLayout.LayoutParams(1, 0))
        tile.tag = gap
        val status = text("", 10f, MUTED).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, dp(8f), 0, 0)
            visibility = View.GONE
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        tile.addView(status)
        statusViews[tool.id] = status
        return tile
    }

    private fun updateStatuses() {
        ToolCatalog.tools.forEach { tool ->
            val view = statusViews[tool.id] ?: return@forEach
            val value = tool.status?.invoke(store) ?: ""
            view.text = value
            view.visibility = if (value.isEmpty()) View.GONE else View.VISIBLE
            view.setTextColor(if (tool.lit?.invoke(store) == true) BRASS else MUTED)
        }
    }

    // ---------- 外观基元 ----------

    private fun dp(value: Float): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics
        ).toInt()

    private fun text(
        value: String,
        sizeSp: Float,
        color: Int,
        serif: Boolean = false,
        bold: Boolean = false
    ): TextView = TextView(this).apply {
        text = value
        textSize = sizeSp
        setTextColor(color)
        typeface = when {
            serif -> Typeface.create("serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
            bold -> Typeface.DEFAULT_BOLD
            else -> Typeface.DEFAULT
        }
    }

    private fun tileBackground(): RippleDrawable {
        val shape = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(TILE)
            cornerRadius = dp(6f).toFloat()
            setStroke(dp(1f), 0x40F2B45C.toInt())
        }
        return RippleDrawable(
            ColorStateList.valueOf(0x33F2B45C.toInt()), shape, null
        )
    }

    private fun applyEdgeToEdge() {
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        }
        root.setOnApplyWindowInsetsListener { v, insets ->
            v.setPadding(
                insets.systemWindowInsetLeft,
                insets.systemWindowInsetTop,
                insets.systemWindowInsetRight,
                insets.systemWindowInsetBottom
            )
            @Suppress("DEPRECATION")
            insets.consumeSystemWindowInsets()
        }
    }

    companion object {
        private const val FELT = 0xFF1E3A32.toInt()
        private const val TILE = 0xFF223D34.toInt()
        private const val PAPER = 0xFFF6F0E3.toInt()
        private const val BRASS = 0xFFF2B45C.toInt()
        private const val MUTED = 0xFFB7C3B8.toInt()
    }
}
