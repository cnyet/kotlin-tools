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
import android.view.MotionEvent
import android.view.View
import android.view.ViewOutlineProvider
import android.view.animation.DecelerateInterpolator
import android.widget.TextView

/**
 * 共享设计系统：色板、间距、字体角色、动效与外观基元。
 * 界面代码只引用这里的刻度与 values/colors.xml 的具名 token。
 */

/** Canvas 材质用的色板镜像：由 Activity 启动时从 colors.xml 装载一次。 */
object Pigment {
    var felt = 0xFF1E3A32.toInt(); private set
    var feltDeep = 0xFF12261F.toInt(); private set
    var feltHigh = 0xFF24443A.toInt(); private set
    var tile = 0xFF223D34.toInt(); private set
    var glassInk = 0xFF0D1D18.toInt(); private set
    var paper = 0xFFF6F0E3.toInt(); private set
    var muted = 0xFFB7C3B8.toInt(); private set
    var lastAction = 0xFF9DB2A3.toInt(); private set
    var switchOff = 0xFF7C9084.toInt(); private set
    var lampOff = 0xFF5C6E62.toInt(); private set
    var brass = 0xFFF2B45C.toInt(); private set
    var brassLight = 0xFFF0CA8A.toInt(); private set
    var brassMid = 0xFFD69B4E.toInt(); private set
    var brassDeep = 0xFF9A642B.toInt(); private set
    var brassShadow = 0xFF4D3218.toInt(); private set
    var destructive = 0xFFE08A7A.toInt(); private set

    fun load(c: Context) {
        felt = c.color(R.color.felt)
        feltDeep = c.color(R.color.felt_deep)
        feltHigh = c.color(R.color.felt_high)
        tile = c.color(R.color.tile)
        glassInk = c.color(R.color.glass_ink)
        paper = c.color(R.color.paper)
        muted = c.color(R.color.muted)
        lastAction = c.color(R.color.last_action)
        switchOff = c.color(R.color.switch_off)
        lampOff = c.color(R.color.lamp_off)
        brass = c.color(R.color.brass)
        brassLight = c.color(R.color.brass_light)
        brassMid = c.color(R.color.brass_mid)
        brassDeep = c.color(R.color.brass_deep)
        brassShadow = c.color(R.color.brass_shadow)
        destructive = c.color(R.color.destructive)
    }
}

/** 间距刻度（dp）：4 的倍数，外加 1dp 发丝线与 48dp 触控下限。 */
object Space {
    const val hair = 1f
    const val x1 = 4f
    const val x2 = 8f
    const val x3 = 12f
    const val x4 = 16f
    const val x5 = 20f
    const val x6 = 24f
    const val x8 = 32f
    const val touch = 48f
}

/** 动效时长（ms）：按压缩放即响、入场稍慢、灯光居中；系统关闭动画时全部跳过。 */
object Motion {
    const val press = 80L
    const val release = 140L
    const val lamp = 220L
    const val enter = 320L
    const val stagger = 55L
}

/** 字体角色（sp）：只列界面真正用到的层级，中文标题一律无衬线。 */
object Type {
    const val masthead = 34f
    const val headline = 26f
    const val title = 22f
    const val display = 46f
    const val plaque = 15f
    const val body = 14f
    const val numeric = 16f
    const val small = 12f
    const val caption = 11f
    const val micro = 10f
}

/** 圆角刻度（dp）：纸角 3、展牌 10、玻璃罩与浮层 12、胶囊 999。 */
object Corner {
    const val control = 3f
    const val plaque = 10f
    const val panel = 12f
    const val pill = 999f
}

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
    mono: Boolean = false,
    tracking: Float = 0f
): TextView = TextView(this).apply {
    text = value
    textSize = sizeSp
    setTextColor(color)
    letterSpacing = tracking
    typeface = when {
        mono -> Typeface.MONOSPACE
        serif -> Typeface.create("serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        bold -> Typeface.DEFAULT_BOLD
        else -> Typeface.DEFAULT
    }
}

/** 小号全角标签：字距拉开，用于眉题与栏目标签。 */
fun Context.eyebrow(value: String, color: Int, sizeSp: Float = Type.micro): TextView =
    text(value, sizeSp, color, bold = true, tracking = 0.18f)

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

/** 按压缩放反馈：0.96 按下，弹回 1.0；系统关闭动画时保持静止。 */
fun Context.pressFeedback(view: View, pressedScale: Float = 0.96f) {
    if (reduceMotion()) return
    view.setOnTouchListener { v, event ->
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN ->
                v.animate().scaleX(pressedScale).scaleY(pressedScale)
                    .setDuration(Motion.press).start()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                v.animate().scaleX(1f).scaleY(1f)
                    .setDuration(Motion.release).start()
        }
        false
    }
}

/** 入场：自下 8dp 淡入，按 order 依次出现；减少动画时直接显示。 */
fun Context.enter(view: View, order: Int = 0) {
    if (reduceMotion()) return
    view.alpha = 0f
    view.translationY = dp(Space.x2).toFloat()
    view.animate()
        .alpha(1f)
        .translationY(0f)
        .setStartDelay(Motion.stagger * order)
        .setDuration(Motion.enter)
        .setInterpolator(DecelerateInterpolator(1.6f))
        .start()
}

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
