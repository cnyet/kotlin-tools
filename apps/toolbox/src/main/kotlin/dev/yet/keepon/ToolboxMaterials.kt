package dev.yet.keepon

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable

/**
 * 首页展柜的手绘材质：毡面底纹、黄铜层板、烟熏玻璃展牌与玻璃灯罩。
 * 所有颜色取自 Pigment（colors.xml 的镜像），角度统一为左上主光。
 */

/** 深绿毡面：织物底纹、顶部灯光与暗角。 */
internal class ReadingRoomBackdropDrawable(private val weavePx: Float) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val weave: Bitmap by lazy {
        val size = weavePx.toInt().coerceAtLeast(4)
        val tile = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(tile)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 1f
            color = 0x0EFFFFFF
        }
        c.drawLine(0f, 0.5f, size.toFloat(), 0.5f, line)
        c.drawLine(0.5f, 0f, 0.5f, size.toFloat(), line)
        line.color = 0x08000000
        c.drawLine(0f, size * 0.5f + 0.5f, size.toFloat(), size * 0.5f + 0.5f, line)
        tile
    }

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return

        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(Pigment.feltDeep, Pigment.felt, Pigment.feltDeep),
            floatArrayOf(0f, 0.46f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)

        paint.shader = BitmapShader(weave, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        canvas.drawRect(0f, 0f, w, h, paint)

        paint.shader = RadialGradient(
            w * 0.5f, -h * 0.04f, h * 0.6f,
            intArrayOf(
                Pigment.brassLight.withAlpha(0x30),
                Pigment.brass.withAlpha(0x14),
                Pigment.brass.withAlpha(0x00)
            ),
            floatArrayOf(0f, 0.42f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)

        paint.shader = RadialGradient(
            w * 0.5f, h * 0.4f, h * 0.78f,
            intArrayOf(0x00000000, 0x00000000, 0x66000000),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** 主灯从上方洒下的一束柔光：三层递减的锥形叠出软边，只在有规则生效时点亮。 */
internal class LampConeDrawable(private val active: Boolean) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return

        val base = if (active) 0x16 else 0x07
        listOf(1.0f to 1.15f, 0.82f to 0.9f, 0.62f to 0.7f).forEachIndexed { i, (spread, inner) ->
            val top = w * (0.5f - 0.02f * i)
            val half = w * 0.5f * spread
            val cone = Path().apply {
                moveTo(top, -h * 0.1f)
                lineTo(top + half, h * (0.95f + 0.05f * i))
                lineTo(top - half, h * (0.95f + 0.05f * i))
                close()
            }
            paint.shader = LinearGradient(
                0f, 0f, 0f, h,
                intArrayOf(
                    Pigment.brassLight.withAlpha(base),
                    Pigment.brass.withAlpha((base * 0.35f).toInt()),
                    Pigment.brass.withAlpha(0x00)
                ),
                floatArrayOf(0f, 0.4f + 0.08f * inner, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(cone, paint)
        }

        paint.shader = RadialGradient(
            w * 0.5f, -h * 0.06f, w * 0.65f,
            intArrayOf(
                Pigment.brassLight.withAlpha(if (active) 0x38 else 0x1A),
                Pigment.brass.withAlpha(0x00)
            ),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** 黄铜层板：顶面受光、前脸厚度、铜线镶边与下方投影。 */
internal class ShelfPlankDrawable(private val cornerPx: Float) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return

        val faceTop = h * 0.42f
        val bottom = h * 0.86f

        // 下方投影：柔和的短投影
        paint.shader = LinearGradient(
            0f, bottom, 0f, h,
            intArrayOf(0x66000000, 0x00000000),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, bottom, w, h, paint)

        // 前脸：背光的木/铜深色
        rect.set(0f, faceTop, w, bottom)
        paint.shader = LinearGradient(
            0f, faceTop, 0f, bottom,
            intArrayOf(Pigment.brassMid, Pigment.brassDeep, Pigment.brassShadow),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)

        // 顶面：受光的亮铜
        rect.set(0f, 0f, w, faceTop + cornerPx)
        paint.shader = LinearGradient(
            0f, 0f, 0f, faceTop + cornerPx,
            intArrayOf(Pigment.brassLight, Pigment.brassMid, Pigment.brassDeep),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)

        // 左右端头收暗
        paint.shader = LinearGradient(
            0f, 0f, w, 0f,
            intArrayOf(0x992A1A0C.toInt(), 0x002A1A0C, 0x002A1A0C, 0x992A1A0C.toInt()),
            floatArrayOf(0f, 0.12f, 0.88f, 1f),
            Shader.TileMode.CLAMP
        )
        rect.set(0f, faceTop, w, bottom)
        canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)

        // 顶面高光线
        paint.shader = LinearGradient(
            0f, 0f, w, 0f,
            intArrayOf(0x00FFFFFF, 0x99FFFFFF.toInt(), 0x00FFFFFF),
            null,
            Shader.TileMode.CLAMP
        )
        paint.strokeWidth = cornerPx * 0.55f
        canvas.drawLine(w * 0.04f, cornerPx * 0.35f, w * 0.96f, cornerPx * 0.35f, paint)

        // 顶面与前脸交界的暖铜镶线
        paint.shader = LinearGradient(
            0f, 0f, w, 0f,
            intArrayOf(Pigment.brass.withAlpha(0x00), Pigment.brassLight.withAlpha(0xCC), Pigment.brass.withAlpha(0x00)),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(w * 0.03f, faceTop - 0.5f, w * 0.97f, faceTop + 1.2f, paint)

        paint.shader = null
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** 烟熏玻璃展牌：斜向高光、内阴影、黄铜倒角与四角铜扣。 */
internal class GlassPlaqueDrawable(
    private val cornerPx: Float,
    private val strong: Boolean,
    private val rimPx: Float
) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val gloss = Path()

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return
        val inset = rimPx * 0.5f
        rect.set(inset, inset, w - inset, h - inset)

        // 玻璃体：上暖下深的透光渐变
        val fillTop = if (strong) Pigment.feltHigh.withAlpha(0x8C) else Pigment.tile.withAlpha(0x33)
        val fillBottom = if (strong) Pigment.glassInk.withAlpha(0xE0) else Pigment.glassInk.withAlpha(0x55)
        paint.shader = LinearGradient(
            0f, 0f, w * 0.3f, h,
            intArrayOf(fillTop, fillBottom),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)

        // 左上受光
        paint.shader = RadialGradient(
            w * 0.18f, h * 0.06f, w * 0.95f,
            intArrayOf(if (strong) 0x38FFFFFF else 0x1CFFFFFF, 0x00FFFFFF),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)

        // 黄铜倒角边
        paint.shader = LinearGradient(
            0f, 0f, w, h,
            intArrayOf(
                if (strong) Pigment.brassLight.withAlpha(0xCC) else Pigment.brass.withAlpha(0x55),
                Pigment.brass.withAlpha(0x1F),
                if (strong) Pigment.brassDeep.withAlpha(0x88) else Pigment.brassDeep.withAlpha(0x26)
            ),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = rimPx
        canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)

        // 底部内阴影
        val inner = RectF(rect).apply { inset(rimPx * 1.4f, rimPx * 1.4f) }
        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(0x00000000, 0x00000000, 0x99000000.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.strokeWidth = rimPx * 1.3f
        canvas.drawRoundRect(inner, cornerPx * 0.72f, cornerPx * 0.72f, paint)
        paint.style = Paint.Style.FILL

        // 斜向镜面反光带
        gloss.reset()
        gloss.moveTo(inset + cornerPx, inset)
        gloss.lineTo(w * 0.56f, inset)
        gloss.lineTo(w * 0.24f, h * 0.52f)
        gloss.lineTo(inset, h * 0.44f)
        gloss.close()
        paint.shader = LinearGradient(
            inset, inset, w * 0.5f, h * 0.45f,
            intArrayOf(if (strong) 0x3DFFFFFF else 0x1AFFFFFF, 0x00FFFFFF),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(gloss, paint)

        // 顶边窄反光
        paint.shader = LinearGradient(
            w * 0.12f, 0f, w * 0.8f, 0f,
            intArrayOf(0x00FFFFFF, if (strong) 0x55FFFFFF else 0x22FFFFFF, 0x00FFFFFF),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(w * 0.12f, rimPx * 0.7f, w * 0.8f, rimPx * 1.15f, paint)

        // 左侧竖反光
        paint.shader = LinearGradient(
            0f, h * 0.1f, 0f, h * 0.6f,
            intArrayOf(0x3DFFFFFF, 0x00FFFFFF),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(rimPx * 0.85f, h * 0.12f, rimPx * 1.3f, h * 0.6f, paint)

        // 底边铜色映光
        paint.shader = LinearGradient(
            w * 0.1f, 0f, w * 0.9f, 0f,
            intArrayOf(Pigment.brass.withAlpha(0x00), Pigment.brass.withAlpha(0x55), Pigment.brass.withAlpha(0x00)),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(w * 0.1f, h - rimPx * 1.7f, w * 0.9f, h - rimPx * 0.85f, paint)

        // 四角铜扣：让玻璃看起来嵌在柜架里
        if (strong && cornerPx >= rimPx * 4f) {
            val leg = cornerPx * 0.62f
            val thick = rimPx * 0.85f
            val pad = rimPx * 1.1f
            paint.shader = null
            paint.color = Pigment.brass.withAlpha(0xB8)
            listOf(
                Pair(pad, pad) to Pair(1f, 1f),
                Pair(w - pad, pad) to Pair(-1f, 1f),
                Pair(pad, h - pad) to Pair(1f, -1f),
                Pair(w - pad, h - pad) to Pair(-1f, -1f)
            ).forEach { (origin, dir) ->
                val x = origin.first
                val y = origin.second
                canvas.drawRoundRect(
                    RectF(
                        if (dir.first > 0) x else x - leg,
                        if (dir.second > 0) y else y - thick,
                        if (dir.first > 0) x + leg else x,
                        if (dir.second > 0) y + thick else y
                    ),
                    thick * 0.5f, thick * 0.5f, paint
                )
                canvas.drawRoundRect(
                    RectF(
                        if (dir.first > 0) x else x - thick,
                        if (dir.second > 0) y else y - leg,
                        if (dir.first > 0) x + thick else x,
                        if (dir.second > 0) y + leg else y
                    ),
                    thick * 0.5f, thick * 0.5f, paint
                )
            }
        }

        paint.shader = null
    }

    override fun getOutline(outline: Outline) {
        outline.setRoundRect(0, 0, bounds.width(), bounds.height(), cornerPx)
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** 空展位：只有一圈虚线玻璃轮廓与淡淡的雾面。 */
internal class GhostPlaqueDrawable(
    private val cornerPx: Float,
    private val rimPx: Float
) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return
        rect.set(rimPx * 2f, rimPx * 2f, w - rimPx * 2f, h - rimPx * 2f)

        paint.shader = LinearGradient(
            0f, 0f, w * 0.3f, h,
            intArrayOf(Pigment.feltHigh.withAlpha(0x26), Pigment.glassInk.withAlpha(0x26)),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)

        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = rimPx
        paint.color = Pigment.brass.withAlpha(0x33)
        paint.pathEffect = DashPathEffect(floatArrayOf(rimPx * 3f, rimPx * 3f), 0f)
        canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)
        paint.pathEffect = null
        paint.style = Paint.Style.FILL
    }

    override fun getOutline(outline: Outline) {
        outline.setRoundRect(0, 0, bounds.width(), bounds.height(), cornerPx)
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** 工具图标下的黄铜玻璃灯罩。 */
internal class GlassDomeDrawable(private val rimPx: Float) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return
        rect.set(rimPx, rimPx, w - rimPx, h - rimPx)

        // 罩内烟面：中心暖、边缘沉
        paint.shader = RadialGradient(
            w * 0.44f, h * 0.34f, w * 0.7f,
            intArrayOf(
                Pigment.feltHigh.withAlpha(0xCC),
                Pigment.feltDeep.withAlpha(0xE6),
                Pigment.glassInk.withAlpha(0xF2)
            ),
            floatArrayOf(0f, 0.56f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawOval(rect, paint)

        // 黄铜口沿
        paint.shader = LinearGradient(
            0f, 0f, w, h,
            intArrayOf(
                Pigment.brassLight.withAlpha(0xCC),
                Pigment.brass.withAlpha(0x44),
                Pigment.brassDeep.withAlpha(0x99)
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = rimPx
        canvas.drawOval(rect, paint)

        // 左上玻璃弧光
        paint.shader = null
        paint.color = 0x66FFFFFF
        paint.strokeWidth = rimPx * 0.85f
        canvas.drawArc(
            RectF(
                rect.left + rimPx * 1.8f, rect.top + rimPx * 1.8f,
                rect.right - rimPx * 4f, rect.bottom - rimPx * 4f
            ),
            202f, 62f, false, paint
        )

        // 底部小反光点
        paint.color = Pigment.brassLight.withAlpha(0x99)
        paint.strokeWidth = rimPx * 0.7f
        canvas.drawArc(
            RectF(
                rect.left + rimPx * 4f, rect.top + rimPx * 4f,
                rect.right - rimPx * 1.8f, rect.bottom - rimPx * 1.8f
            ),
            24f, 44f, false, paint
        )
        paint.style = Paint.Style.FILL
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** 黄铜主按钮：受光渐变 + 顶边高光 + 底边压暗。 */
internal class BrassButtonDrawable(private val cornerPx: Float) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return

        rect.set(0f, 0f, w, h)
        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(Pigment.brassLight, Pigment.brass, Pigment.brassMid),
            floatArrayOf(0f, 0.42f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)

        // 顶边高光
        paint.shader = LinearGradient(
            0f, 0f, 0f, h * 0.45f,
            intArrayOf(0x55FFFFFF, 0x00FFFFFF),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)

        // 底部压暗
        paint.shader = LinearGradient(
            0f, h * 0.55f, 0f, h,
            intArrayOf(0x00000000, Pigment.brassShadow.withAlpha(0x55)),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)

        paint.shader = LinearGradient(
            0f, 0f, w, 0f,
            intArrayOf(Pigment.brassShadow.withAlpha(0x55), 0x00FFFFFF.toInt(), Pigment.brassShadow.withAlpha(0x55)),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = cornerPx * 0.34f
        canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)
        paint.style = Paint.Style.FILL
        paint.shader = null
    }

    override fun getOutline(outline: Outline) {
        outline.setRoundRect(0, 0, bounds.width(), bounds.height(), cornerPx)
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
