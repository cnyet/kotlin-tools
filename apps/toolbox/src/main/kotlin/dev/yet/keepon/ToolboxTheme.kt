package dev.yet.keepon

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.provider.Settings
import android.util.TypedValue
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.TextView

/**
 * 共享外观基元。颜色一律取自 values/colors.xml，界面代码不再各自声明色值常量；
 * dp、文字、圆角与边到边处理也只在这里维护一份。
 */

/** 读取色板（API 23+，minSdk 29）。 */
fun Context.color(resId: Int): Int = getColor(resId)

/** 给颜色换透明度：withAlpha(0x66) 约为 40%。 */
fun Int.withAlpha(alpha: Int): Int = (this and 0x00FFFFFF) or (alpha shl 24)

fun Context.dp(value: Float): Int =
    TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics
    ).toInt()

fun Context.text(
    value: String,
    sizeSp: Float,
    color: Int,
    serif: Boolean = false,
    bold: Boolean = false,
    mono: Boolean = false
): TextView = TextView(this).apply {
    text = value
    textSize = sizeSp
    setTextColor(color)
    typeface = when {
        mono -> Typeface.MONOSPACE
        serif -> Typeface.create("serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        bold -> Typeface.DEFAULT_BOLD
        else -> Typeface.DEFAULT
    }
}

fun Context.dotDrawable(color: Int): GradientDrawable = GradientDrawable().apply {
    shape = GradientDrawable.OVAL
    setColor(color)
}

fun Context.roundedMask(radius: Int): GradientDrawable = GradientDrawable().apply {
    shape = GradientDrawable.RECTANGLE
    cornerRadius = radius.toFloat()
    setColor(Color.WHITE)
}

fun Context.roundedOutline(radius: Int): ViewOutlineProvider =
    object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            outline.setRoundRect(0, 0, view.width, view.height, radius.toFloat())
        }
    }

/** 系统关闭动画时，界面不再播过渡。 */
fun Context.reduceMotion(): Boolean =
    Settings.Global.getFloat(
        contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f
    ) == 0f

/** 大屏上把内容收进 maxContentDp 的阅读宽度，小屏沿用 baseDp。 */
fun Context.sideInset(baseDp: Float, maxContentDp: Float = 560f): Int =
    maxOf(dp(baseDp), (resources.displayMetrics.widthPixels - dp(maxContentDp)) / 2)

/** 边到边绘制，并按系统栏 insets 补齐内边距。horizontal 为左右内容边距（px）。 */
fun Activity.applyEdgeToEdge(root: View, horizontal: Int, topDp: Float, bottomDp: Float) {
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
            horizontal + insets.systemWindowInsetLeft,
            dp(topDp) + insets.systemWindowInsetTop,
            horizontal + insets.systemWindowInsetRight,
            dp(bottomDp) + insets.systemWindowInsetBottom
        )
        @Suppress("DEPRECATION")
        insets.consumeSystemWindowInsets()
    }
}
