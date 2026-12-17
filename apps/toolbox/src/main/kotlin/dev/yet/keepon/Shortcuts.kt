package dev.yet.keepon

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.os.Build

/** 桌面长按快捷方式：发布在工具箱应用上，目标都是常亮规则工具。 */
object Shortcuts {
    fun publish(context: Context) {
        if (Build.VERSION.SDK_INT < 25) return
        val manager = context.getSystemService(ShortcutManager::class.java)

        fun shortcut(
            id: String, short: String, long: String, icon: Int, action: String
        ): ShortcutInfo {
            val intent = Intent(context, KeepOnActivity::class.java).apply {
                this.action = action
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return ShortcutInfo.Builder(context, id)
                .setShortLabel(short)
                .setLongLabel(long)
                .setIcon(Icon.createWithResource(context, icon))
                .setIntent(intent)
                .build()
        }

        manager.setDynamicShortcuts(
            listOf(
                shortcut(
                    "toggle", "暂停常亮", "暂停或恢复按应用常亮",
                    R.drawable.ic_stat, ActionReceiver.ACTION_TOGGLE
                ),
                shortcut(
                    "add", "添加应用", "添加一条常亮规则",
                    R.drawable.ic_tool_keepon, ActionReceiver.ACTION_ADD
                )
            )
        )
    }
}
