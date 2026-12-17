package dev.yet.keepon

import android.app.Activity
import android.app.AppOpsManager
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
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
        applyInsets()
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
            val side = sideInset(18f)
            setPadding(side, dp(16f), side, dp(30f))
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

        content.addView(text("工具箱", 30f, color(R.color.paper), bold = true))
        content.addView(
            text("阅览室工具架 · 三列玻璃展柜", 11f, color(R.color.muted)).apply {
                letterSpacing = 0.06f
                setPadding(0, dp(6f), 0, 0)
            }
        )
        content.addView(
            View(this).apply {
                background = GradientDrawable().apply { setColor(color(R.color.brass).withAlpha(0x38)) }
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
                text("书架还是空的", 14f, color(R.color.muted)).apply {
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
            text("工具按类别上架 · 新工具会出现在这里", 11f, color(R.color.last_action)).apply {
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
            text(category.label, 10f, color(R.color.brass), bold = true).apply {
                letterSpacing = 0.14f
                setPadding(dp(8f), dp(4f), dp(8f), dp(4f))
                background = GradientDrawable().apply {
                    cornerRadius = dp(2f).toFloat()
                    setColor(0x1F0C1814)
                    setStroke(dp(1f), color(R.color.brass).withAlpha(0x66))
                }
            }
        )
        labelRow.addView(
            View(this).apply {
                background = GradientDrawable().apply { setColor(color(R.color.brass).withAlpha(0x2E)) }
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
            (resources.displayMetrics.widthPixels - sideInset(18f) * 2 - dp(24f)) / 3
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
            text("待上架", 10f, color(R.color.muted).withAlpha(0xCC)).apply {
                letterSpacing = 0.12f
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            },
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
                ColorStateList.valueOf(color(R.color.brass).withAlpha(0x30)),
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
                if (!reduceMotion()) {
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN ->
                            view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(70L).start()
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                            view.animate().scaleX(1f).scaleY(1f).setDuration(120L).start()
                    }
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
            text(tool.title, 15f, color(R.color.paper), bold = true).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(9f), 0, 0)
            }
        )
        tile.addView(
            text(tool.summary, 11f, color(R.color.muted)).apply {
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
                background = GradientDrawable().apply { setColor(color(R.color.brass).withAlpha(0x30)) }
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
            background = dotDrawable(color(R.color.lamp_off).withAlpha(0x66))
            visibility = View.GONE
        }
        statusRow.addView(
            dot,
            LinearLayout.LayoutParams(dp(5f), dp(5f)).apply {
                marginEnd = dp(5f)
                gravity = Gravity.CENTER_VERTICAL
            }
        )
        val status = text("", 11f, color(R.color.muted)).apply {
            maxLines = 2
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
            view.setTextColor(if (lit) color(R.color.brass) else color(R.color.muted))
            dot?.visibility = if (value.isEmpty()) View.GONE else View.VISIBLE
            dot?.background = dotDrawable(
                if (lit) color(R.color.brass) else color(R.color.lamp_off).withAlpha(0x66)
            )
        }
    }

    private fun applyInsets() {
        applyEdgeToEdge(root, horizontal = 0, topDp = 0f, bottomDp = 0f)
    }
}
