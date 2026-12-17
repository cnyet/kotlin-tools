package dev.yet.keepon

import android.app.Activity
import android.app.AppOpsManager
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Outline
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
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** 工具箱首页：三列玻璃展柜，工具按类别立在黄铜层板上。 */
class ToolboxActivity : Activity() {

    private lateinit var store: RuleStore
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private val statusViews = mutableMapOf<String, TextView>()
    private val statusDots = mutableMapOf<String, View>()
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
            background = ReadingRoomBackdropDrawable()
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18f), dp(16f), dp(18f), dp(30f))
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

        content.addView(text("工具箱", 30f, PAPER, bold = true))
        content.addView(
            text("阅览室工具架 · 三列玻璃展柜", 11f, MUTED).apply {
                letterSpacing = 0.06f
                setPadding(0, dp(6f), 0, 0)
            }
        )
        content.addView(
            View(this).apply {
                background = GradientDrawable().apply { setColor(0x38F2B45C) }
            },
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1f)
            ).apply {
                topMargin = dp(16f)
                bottomMargin = dp(4f)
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
            text("工具按类别上架 · 新工具会出现在这里", 10f, 0xFF9DB2A3.toInt()).apply {
                gravity = Gravity.CENTER
                letterSpacing = 0.04f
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
            text(category.label, 10f, BRASS, bold = true).apply {
                letterSpacing = 0.14f
                setPadding(dp(8f), dp(4f), dp(8f), dp(4f))
                background = GradientDrawable().apply {
                    cornerRadius = dp(2f).toFloat()
                    setColor(0x1F0C1814)
                    setStroke(dp(1f), 0x66F2B45C)
                }
            }
        )
        labelRow.addView(
            View(this).apply {
                background = GradientDrawable().apply { setColor(0x2EF2B45C) }
            },
            LinearLayout.LayoutParams(0, dp(1f), 1f).apply {
                marginStart = dp(10f)
            }
        )
        content.addView(
            labelRow,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(14f)
                bottomMargin = dp(8f)
            }
        )

        val columnWidth = (
            (resources.displayMetrics.widthPixels - dp(36f) - dp(24f)) / 3
        ).coerceAtLeast(dp(72f))
        var index = 0
        while (index < tools.size) {
            val rowTools = tools.subList(index, minOf(index + 3, tools.size))
            val tiles = rowTools.map { toolTile(it) }
            val widthSpec = View.MeasureSpec.makeMeasureSpec(columnWidth, View.MeasureSpec.EXACTLY)
            tiles.forEach { tile ->
                tile.measure(widthSpec, View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
            }
            val rowHeight = tiles.maxOf { it.measuredHeight }.coerceAtLeast(dp(146f))
            tiles.forEach { tile ->
                val gap = tile.tag as? View ?: return@forEach
                gap.layoutParams = LinearLayout.LayoutParams(1, rowHeight - tile.measuredHeight)
            }

            val slots = mutableListOf<View>()
            if (rowTools.size == 1) {
                slots.add(emptySlot())
                slots.add(tiles[0])
                slots.add(emptySlot())
            } else {
                slots.addAll(tiles)
                while (slots.size < 3) slots.add(emptySlot())
            }

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                isBaselineAligned = false
            }
            slots.forEachIndexed { column, slot ->
                if (column > 0) {
                    row.addView(View(this), LinearLayout.LayoutParams(dp(12f), 1))
                }
                row.addView(slot, LinearLayout.LayoutParams(0, rowHeight, 1f))
            }
            content.addView(
                row,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    rowHeight
                )
            )
            content.addView(
                View(this).apply { background = ShelfPlankDrawable(dp(2f).toFloat()) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(18f))
            )
            content.addView(View(this), LinearLayout.LayoutParams(1, dp(12f)))
            index += 3
        }
    }

    private fun emptySlot(): View {
        val slot = FrameLayout(this).apply {
            background = GlassPlaqueDrawable(dp(8f).toFloat(), false, dp(1f).toFloat())
            elevation = dp(1f).toFloat()
            outlineProvider = roundedOutline(dp(8f))
        }
        slot.addView(
            text("待上架", 9f, 0x66B7C3B8.toInt()).apply { letterSpacing = 0.12f },
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )
        return slot
    }

    private fun toolTile(tool: Tool): View {
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            minimumHeight = dp(146f)
            setPadding(dp(10f), dp(10f), dp(10f), dp(10f))
            background = GlassPlaqueDrawable(dp(8f).toFloat(), true, dp(1f).toFloat())
            foreground = RippleDrawable(
                ColorStateList.valueOf(0x30F2B45C),
                null,
                roundedMask(dp(8f))
            )
            elevation = dp(5f).toFloat()
            outlineProvider = roundedOutline(dp(8f))
            isClickable = true
            isFocusable = true
            asButton()
            setOnClickListener { startActivity(tool.launch(this@ToolboxActivity)) }
            setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN ->
                        view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(70L).start()
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                        view.animate().scaleX(1f).scaleY(1f).setDuration(120L).start()
                }
                false
            }
        }

        val dome = FrameLayout(this).apply {
            background = GlassDomeDrawable(dp(1f).toFloat())
            addView(
                ImageView(this@ToolboxActivity).apply {
                    setImageResource(tool.iconRes)
                    contentDescription = null
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                },
                FrameLayout.LayoutParams(dp(32f), dp(32f), Gravity.CENTER)
            )
        }
        tile.addView(
            dome,
            LinearLayout.LayoutParams(dp(48f), dp(48f)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
            }
        )
        tile.addView(
            text(tool.title, 15f, PAPER, bold = true).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(9f), 0, 0)
            }
        )
        tile.addView(
            text(tool.summary, 9.5f, MUTED).apply {
                gravity = Gravity.CENTER
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setPadding(0, dp(3f), 0, 0)
            }
        )

        val gap = View(this)
        tile.addView(gap, LinearLayout.LayoutParams(1, 0))
        tile.tag = gap

        tile.addView(
            View(this).apply {
                background = GradientDrawable().apply { setColor(0x30F2B45C) }
            },
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1f)
            ).apply { topMargin = dp(10f) }
        )

        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val dot = View(this).apply {
            background = dotDrawable(0x665C6E62.toInt())
            visibility = View.GONE
        }
        statusRow.addView(
            dot,
            LinearLayout.LayoutParams(dp(5f), dp(5f)).apply {
                marginEnd = dp(5f)
                gravity = Gravity.CENTER_VERTICAL
            }
        )
        val status = text("", 9f, MUTED).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            visibility = View.GONE
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        statusRow.addView(status)
        tile.addView(
            statusRow,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8f) }
        )
        statusViews[tool.id] = status
        statusDots[tool.id] = dot
        return tile
    }

    private fun updateStatuses() {
        ToolCatalog.tools.forEach { tool ->
            val view = statusViews[tool.id] ?: return@forEach
            val dot = statusDots[tool.id]
            val value = tool.status?.invoke(store) ?: ""
            val lit = tool.lit?.invoke(store) == true
            view.text = value
            view.visibility = if (value.isEmpty()) View.GONE else View.VISIBLE
            view.setTextColor(if (lit) BRASS else MUTED)
            dot?.visibility = if (value.isEmpty()) View.GONE else View.VISIBLE
            dot?.background = dotDrawable(if (lit) BRASS else 0x665C6E62.toInt())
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

    private fun dotDrawable(color: Int): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
    }

    private fun roundedMask(radius: Int): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radius.toFloat()
        setColor(0xFFFFFFFF.toInt())
    }

    private fun roundedOutline(radius: Int): ViewOutlineProvider =
        object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, radius.toFloat())
            }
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
        private const val PAPER = 0xFFF6F0E3.toInt()
        private const val BRASS = 0xFFF2B45C.toInt()
        private const val MUTED = 0xFFB7C3B8.toInt()
    }
}
