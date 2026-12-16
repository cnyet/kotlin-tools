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

    companion object {
        const val NEVER = -1 // 分钟
    }
}
