package dev.yet.keepon

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** 规则存储：SharedPreferences + JSON。 */
class RuleStore(context: Context) {

    data class Rule(
        var pkg: String = "",
        var label: String = "",
        var minutes: Int = 30,
        var enabled: Boolean = true
    ) {
        fun minutesText(): String = when {
            minutes == NEVER -> "永不熄灭"
            minutes == 60 -> "1 小时"
            else -> "$minutes 分钟"
        }
    }

    private val sp: SharedPreferences =
        context.getSharedPreferences("keepon", Context.MODE_PRIVATE)

    fun rules(): List<Rule> {
        val raw = sp.getString("rules", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val pkg = o.optString("pkg", "")
                    if (pkg.isEmpty()) continue
                    add(
                        Rule(
                            pkg = pkg,
                            label = o.optString("label", pkg),
                            minutes = o.optInt("minutes", 30),
                            enabled = o.optBoolean("enabled", true)
                        )
                    )
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(rules: List<Rule>) {
        val arr = JSONArray()
        rules.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("pkg", r.pkg)
                    put("label", r.label)
                    put("minutes", r.minutes)
                    put("enabled", r.enabled)
                }
            )
        }
        sp.edit().putString("rules", arr.toString()).apply()
    }

    fun find(pkg: String): Rule? = rules().firstOrNull { it.enabled && it.pkg == pkg }

    fun hasAny(): Boolean = rules().isNotEmpty()

    /** 至少有一条开启中的规则；全部关闭时不需要前台服务。 */
    fun hasActive(): Boolean = rules().any { it.enabled }

    /** 离开规则应用后恢复的熄屏时间（毫秒）。 */
    var baseTimeout: Int
        get() = sp.getInt("base_timeout", 30000)
        set(value) = sp.edit().putInt("base_timeout", value).apply()

    fun hasBase(): Boolean = sp.contains("base_timeout")

    var last: String
        get() = sp.getString("last_action", "尚未执行") ?: "尚未执行"
        set(value) {
            sp.edit().putString("last_action", value).apply()
        }

    /** 通知栏 / 桌面快捷方式 / 小组件的暂停开关。 */
    var paused: Boolean
        get() = sp.getBoolean("paused", false)
        set(value) = sp.edit().putBoolean("paused", value).apply()

    /** 当前被规则接管的应用包名，供界面与小组件读取。 */
    var activePkg: String
        get() = sp.getString("active_pkg", "") ?: ""
        set(value) = sp.edit().putString("active_pkg", value).apply()

    var widgetTitle: String
        get() = sp.getString("widget_title", "等待应用") ?: "等待应用"
        set(value) = sp.edit().putString("widget_title", value).apply()

    var widgetSub: String
        get() = sp.getString("widget_sub", "常亮规则待命") ?: "常亮规则待命"
        set(value) = sp.edit().putString("widget_sub", value).apply()

    var widgetLit: Boolean
        get() = sp.getBoolean("widget_lit", false)
        set(value) = sp.edit().putBoolean("widget_lit", value).apply()

    companion object {
        const val NEVER = -1 // 分钟
    }
}
