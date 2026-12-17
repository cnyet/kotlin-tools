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
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale

/**
 * 工具箱首页：毡面阅览室里的一座三列玻璃展柜。
 * 眉题 → 主标题 → 在架状态 → 分类黄铜牌 → 展牌与层板 → 铜线页脚。
 */
class ToolboxActivity : Activity() {

    private lateinit var store: RuleStore
    private lateinit var root: FrameLayout
    private lateinit var content: LinearLayout
    private var headerStatus: TextView? = null
    private var headerDot: View? = null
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
        Pigment.load(this)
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

    override fun onPause() {
        handler.removeCallbacks(ticker)
        super.onPause()
    }

    /** 从工具箱打开时补拉一次监控服务；暂停或全部规则关闭时确保服务停止。 */
    private fun ensureService() {
        val intent = Intent(this, WatchService::class.java)
        val ready = !store.paused && store.hasActive() &&
            hasUsageAccess() && Settings.System.canWrite(this)
        if (!ready) {
            stopService(intent)
            return
        }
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

    // ---------- 展柜 ----------

    private fun buildRoot(): View {
        root = FrameLayout(this).apply {
            background = ReadingRoomBackdropDrawable(dp(3f).toFloat())
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val side = sideInset(Space.x5)
            setPadding(side, dp(Space.x6), side, dp(Space.x8))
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
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        val masthead = buildMasthead()
        content.addView(masthead)
        enter(masthead, 0)

        val groups = ToolCatalog.grouped()
        if (groups.isEmpty()) {
            content.addView(
                text("书架还是空的", Type.body, color(R.color.muted)).apply {
                    gravity = Gravity.CENTER
                    setPadding(0, dp(80f), 0, dp(80f))
                },
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        } else {
            groups.forEachIndexed { index, (category, tools) ->
                addShelf(index, category, tools)
            }
        }

        val footer = buildFooter()
        content.addView(footer)
        enter(footer, 6)
        return root
    }

    private fun buildMasthead(): View {
        val block = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        block.addView(eyebrow("READING ROOM", color(R.color.brass).withAlpha(0xC0)))

        block.addView(
            text("工具箱", Type.masthead, color(R.color.paper), bold = true).apply {
                setPadding(0, dp(Space.x1), 0, 0)
            }
        )
        block.addView(
            text("三列玻璃展柜 · 工具按类别上架", Type.small, color(R.color.muted)).apply {
                setPadding(0, dp(Space.x1 + 2f), 0, 0)
            }
        )

        val pill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(Corner.pill).toFloat()
                setColor(color(R.color.brass).withAlpha(0x14))
                setStroke(dp(Space.hair), color(R.color.brass).withAlpha(0x3D))
            }
            setPadding(dp(Space.x3), dp(7f), dp(Space.x3 + 2f), dp(7f))
        }
        val dot = View(this).apply {
            background = dotDrawable(color(R.color.lamp_off))
        }
        pill.addView(
            dot,
            LinearLayout.LayoutParams(dp(7f), dp(7f)).apply {
                marginEnd = dp(Space.x2)
                gravity = Gravity.CENTER_VERTICAL
            }
        )
        val pillText = text("", Type.caption, color(R.color.muted)).apply {
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        pill.addView(pillText)
        headerDot = dot
        headerStatus = pillText
        block.addView(
            pill,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(Space.x4) }
        )

        block.addView(
            buildBrassRule(),
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(Space.x1)
            ).apply { topMargin = dp(Space.x5) }
        )
        return block
    }

    /** 铜线：左端一枚铜点，右侧一条渐隐发丝线。 */
    private fun buildBrassRule(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(
            View(this).apply { background = dotDrawable(color(R.color.brass)) },
            LinearLayout.LayoutParams(dp(5f), dp(5f))
        )
        row.addView(
            View(this).apply {
                background = GradientDrawable().apply {
                    setColor(color(R.color.brass).withAlpha(0x55))
                }
            },
            LinearLayout.LayoutParams(0, dp(Space.hair), 1f).apply {
                marginStart = dp(Space.x2)
            }
        )
        return row
    }

    private fun addShelf(index: Int, category: ToolCategory, tools: List<Tool>) {
        val labelRow = buildSectionHeader(index, category, tools.size)
        content.addView(
            labelRow,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(if (index == 0) Space.x6 else Space.x6 + Space.x1)
                bottomMargin = dp(Space.x3)
            }
        )
        enter(labelRow, index + 1)

        val columnWidth = (
            resources.displayMetrics.widthPixels - sideInset(Space.x5) * 2 - dp(Space.x6)
        ) / 3
        val gutter = dp(Space.x3)
        val widthSpec = View.MeasureSpec.makeMeasureSpec(columnWidth, View.MeasureSpec.EXACTLY)

        var cursor = 0
        var rowIndex = 0
        while (cursor < tools.size) {
            val rowTools = tools.subList(cursor, minOf(cursor + 3, tools.size))
            val tiles = rowTools.map { toolTile(it) }
            tiles.forEach { tile ->
                tile.measure(widthSpec, View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
            }
            val rowHeight = tiles.maxOf { it.measuredHeight }.coerceAtLeast(dp(178f))
            tiles.forEach { tile ->
                val gap = tile.tag as? View ?: return@forEach
                gap.layoutParams = LinearLayout.LayoutParams(1, rowHeight - tile.measuredHeight)
            }

            val slots = mutableListOf<View>()
            if (rowTools.size == 1) {
                slots.add(emptySlot(rowHeight))
                slots.add(tiles[0])
                slots.add(emptySlot(rowHeight))
            } else {
                slots.addAll(tiles)
                while (slots.size < 3) slots.add(emptySlot(rowHeight))
            }

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                isBaselineAligned = false
            }
            slots.forEachIndexed { column, slot ->
                if (column > 0) {
                    row.addView(View(this), LinearLayout.LayoutParams(gutter, 1))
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
            enter(row, index + 2 + rowIndex)

            content.addView(
                View(this).apply { background = ShelfPlankDrawable(dp(2f).toFloat()) },
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(24f)
                ).apply { topMargin = dp(2f) }
            )
            content.addView(View(this), LinearLayout.LayoutParams(1, dp(Space.x3)))

            cursor += 3
            rowIndex++
        }
    }

    private fun buildSectionHeader(index: Int, category: ToolCategory, count: Int): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(
            text(
                String.format(Locale.US, "%02d", index + 1),
                Type.micro, color(R.color.brass).withAlpha(0x99), mono = true
            ),
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(Space.x2 + 2f) }
        )
        row.addView(
            text(category.label, Type.micro, color(R.color.brass), bold = true, tracking = 0.16f).apply {
                background = engravedPlaque()
                setPadding(dp(Space.x2), dp(4f), dp(Space.x2), dp(4f))
            }
        )
        row.addView(
            View(this).apply {
                background = GradientDrawable().apply {
                    setColor(color(R.color.brass).withAlpha(0x2E))
                }
            },
            LinearLayout.LayoutParams(0, dp(Space.hair), 1f).apply {
                marginStart = dp(Space.x2 + 2f)
            }
        )
        row.addView(
            text(
                String.format(Locale.US, "%02d", count),
                Type.micro, color(R.color.muted), mono = true
            ),
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(Space.x2 + 2f) }
        )
        return row
    }

    /** 嵌在毡面里的黄铜小铭牌：深底、铜边、内阴影感。 */
    private fun engravedPlaque(): GradientDrawable = GradientDrawable().apply {
        cornerRadius = dp(Corner.control).toFloat()
        setColor(color(R.color.felt_deep).withAlpha(0xCC))
        setStroke(dp(Space.hair), color(R.color.brass).withAlpha(0x4D))
    }

    private fun emptySlot(rowHeight: Int): View {
        val slot = FrameLayout(this).apply {
            background = GhostPlaqueDrawable(dp(Corner.plaque).toFloat(), dp(Space.hair).toFloat())
            outlineProvider = roundedOutline(dp(Corner.plaque))
        }
        val hint = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        hint.addView(
            text("＋", 16f, color(R.color.brass).withAlpha(0x66)).apply {
                gravity = Gravity.CENTER
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
        )
        hint.addView(
            text("待上架", Type.micro, color(R.color.muted).withAlpha(0xCC)).apply {
                letterSpacing = 0.12f
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                setPadding(0, dp(Space.x1), 0, 0)
            }
        )
        slot.addView(
            hint,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )
        slot.minimumHeight = rowHeight
        return slot
    }

    private fun toolTile(tool: Tool): View {
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            minimumHeight = dp(178f)
            setPadding(dp(Space.x2 + 2f), dp(Space.x3), dp(Space.x2 + 2f), dp(Space.x3))
            background = GlassPlaqueDrawable(dp(Corner.plaque).toFloat(), true, dp(Space.hair).toFloat())
            foreground = RippleDrawable(
                ColorStateList.valueOf(color(R.color.brass).withAlpha(0x2E)),
                null,
                roundedMask(dp(Corner.plaque))
            )
            elevation = dp(6f).toFloat()
            outlineProvider = roundedOutline(dp(Corner.plaque))
            isClickable = true
            isFocusable = true
            asButton()
            setOnClickListener { startActivity(tool.launch(this@ToolboxActivity)) }
            pressFeedback(this)
        }

        val dome = FrameLayout(this).apply {
            background = GlassDomeDrawable(dp(Space.hair).toFloat())
            addView(
                ImageView(this@ToolboxActivity).apply {
                    setImageResource(tool.iconRes)
                    contentDescription = null
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                },
                FrameLayout.LayoutParams(dp(30f), dp(30f), Gravity.CENTER)
            )
        }
        tile.addView(
            dome,
            LinearLayout.LayoutParams(dp(52f), dp(52f)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
            }
        )
        tile.addView(
            text(tool.title, Type.plaque, color(R.color.paper), bold = true).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(Space.x2 + 2f), 0, 0)
            }
        )
        tile.addView(
            text(tool.summary, Type.caption, color(R.color.muted)).apply {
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
                background = GradientDrawable().apply {
                    setColor(color(R.color.brass).withAlpha(0x33))
                }
            },
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(Space.hair)
            ).apply { topMargin = dp(Space.x2) }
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
        val status = text("", Type.caption, color(R.color.muted)).apply {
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
            ).apply { topMargin = dp(Space.x2) }
        )
        statusViews[tool.id] = status
        statusDots[tool.id] = dot
        return tile
    }

    private fun buildFooter(): View {
        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, dp(Space.x6), 0, 0)
        }
        footer.addView(
            View(this).apply {
                background = GradientDrawable().apply {
                    setColor(color(R.color.brass).withAlpha(0x2E))
                }
            },
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(Space.hair)
            )
        )
        footer.addView(
            text("新工具加一条目录即可上架", Type.caption, color(R.color.last_action)).apply {
                gravity = Gravity.CENTER
                letterSpacing = 0.04f
                setPadding(0, dp(Space.x4), 0, 0)
            }
        )
        footer.addView(
            text("READING ROOM · TOOLBOX", Type.micro, color(R.color.muted).withAlpha(0x8C)).apply {
                gravity = Gravity.CENTER
                letterSpacing = 0.18f
                setPadding(0, dp(Space.x1 + 2f), 0, 0)
            }
        )
        return footer
    }

    private fun updateStatuses() {
        val tools = ToolCatalog.tools
        val litTool = tools.firstOrNull { it.lit?.invoke(store) == true }
        headerStatus?.text = when {
            litTool != null -> "在架 ${tools.size} 件 · ${litTool.title}常亮中"
            store.paused -> "在架 ${tools.size} 件 · 监控已暂停"
            else -> "在架 ${tools.size} 件 · 全部待命"
        }
        headerDot?.background = dotDrawable(
            if (litTool != null) color(R.color.brass) else color(R.color.lamp_off).withAlpha(0x99)
        )

        tools.forEach { tool ->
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
