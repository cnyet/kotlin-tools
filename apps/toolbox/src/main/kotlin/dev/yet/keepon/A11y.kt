package dev.yet.keepon

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo

/** 让自定义可点击容器在读屏里按按钮播报；原生 Button 不需要。 */
fun View.asButton(): View = apply {
    accessibilityDelegate = object : View.AccessibilityDelegate() {
        override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
            super.onInitializeAccessibilityNodeInfo(host, info)
            info.className = "android.widget.Button"
        }
    }
}
