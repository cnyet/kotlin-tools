package dev.yet.keepon

import android.content.Context
import android.content.Intent

enum class ToolCategory(val label: String, val order: Int) {
    SCREEN("屏幕与显示", 10),
    SYSTEM("系统", 20),
    EFFICIENCY("效率", 30),
    LAB("实验", 40)
}

data class Tool(
    val id: String,
    val title: String,
    val summary: String,
    val category: ToolCategory,
    val iconRes: Int,
    val launch: (Context) -> Intent,
    val status: ((RuleStore) -> String)? = null,
    val lit: ((RuleStore) -> Boolean)? = null
)

/** 工具箱目录：新增工具只需在这里加一条，首页自动按类别上架。 */
object ToolCatalog {
    val tools: List<Tool> = listOf(
        Tool(
            id = "keepon",
            title = "常亮规则",
            summary = "按应用延长息屏时间",
            category = ToolCategory.SCREEN,
            iconRes = R.drawable.ic_tool_keepon,
            launch = { context -> Intent(context, KeepOnActivity::class.java) },
            status = { store ->
                when {
                    store.paused -> "已暂停"
                    !store.hasActive() -> if (store.hasAny()) "全部关闭" else "未配置规则"
                    store.widgetLit -> "生效中 · ${store.widgetTitle}"
                    else -> "待命"
                }
            },
            lit = { store -> store.widgetLit && !store.paused }
        )
    )

    /** 只返回有工具的类别，按类别顺序排列。 */
    fun grouped(): List<Pair<ToolCategory, List<Tool>>> =
        tools.groupBy { it.category }
            .map { (category, items) -> category to items.sortedBy { it.title } }
            .sortedBy { it.first.order }
}
