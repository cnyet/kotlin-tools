package dev.yet.keepon

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable

/** 深绿毡面上的阅览室光晕与暗角。 */
internal class ReadingRoomBackdropDrawable : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return

        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(0xFF162D26.toInt(), 0xFF1E3A32.toInt(), 0xFF12261F.toInt()),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)

        paint.shader = RadialGradient(
            w * 0.5f, -h * 0.08f, h * 0.58f,
            intArrayOf(0x33F2B45C, 0x12F2B45C, 0x00F2B45C),
            floatArrayOf(0f, 0.46f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)

        paint.shader = RadialGradient(
            w * 0.5f, h * 0.42f, h * 0.75f,
            intArrayOf(0x00000000, 0x00000000, 0x73000000),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** 黄铜木色层板：顶面高光、层板厚度与下方投影。 */
internal class ShelfPlankDrawable(private val cornerPx: Float) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return
        val thickness = h * 0.58f

        paint.shader = LinearGradient(
            0f, thickness, 0f, h,
            intArrayOf(0x66000000, 0x00000000),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, thickness, w, h, paint)

        rect.set(0f, 0f, w, thickness)
        paint.shader = LinearGradient(
            0f, 0f, 0f, thickness,
            intArrayOf(
                0xFFF0CA8A.toInt(),
                0xFFD69B4E.toInt(),
                0xFF9A642B.toInt(),
                0xFF4D3218.toInt()
            ),
            floatArrayOf(0f, 0.22f, 0.7f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)

        paint.shader = LinearGradient(
            0f, 0f, w, 0f,
            intArrayOf(0xAA2A1A0C.toInt(), 0x112A1A0C, 0xAA2A1A0C.toInt()),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)

        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = cornerPx * 0.7f
        paint.color = 0xFFFFE0AE.toInt()
        canvas.drawLine(cornerPx, paint.strokeWidth * 0.5f, w - cornerPx, paint.strokeWidth * 0.5f, paint)
        paint.style = Paint.Style.FILL
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** 半透明烟熏玻璃展牌：斜向高光、内阴影、黄铜薄边。 */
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

        val fillTop = if (strong) 0x7A3A5C50 else 0x2429463C
        val fillBottom = if (strong) 0xCC0D1D18.toInt() else 0x4D0D1D18
        paint.shader = LinearGradient(
            0f, 0f, w * 0.28f, h,
            intArrayOf(fillTop, fillBottom),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)

        paint.shader = RadialGradient(
            w * 0.2f, h * 0.08f, w * 0.95f,
            intArrayOf(if (strong) 0x30FFFFFF else 0x16FFFFFF, 0x00FFFFFF),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)

        paint.shader = LinearGradient(
            0f, 0f, w, h,
            intArrayOf(
                if (strong) 0xCCF2B45C.toInt() else 0x55F2B45C,
                0x1FF2B45C,
                if (strong) 0x66A96E2C.toInt() else 0x22A96E2C
            ),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = rimPx
        canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)

        rect.inset(rimPx * 1.4f, rimPx * 1.4f)
        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(0x00000000, 0x00000000, 0x88000000.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.strokeWidth = rimPx * 1.3f
        canvas.drawRoundRect(rect, cornerPx * 0.72f, cornerPx * 0.72f, paint)
        paint.style = Paint.Style.FILL

        gloss.reset()
        gloss.moveTo(inset + cornerPx, inset)
        gloss.lineTo(w * 0.58f, inset)
        gloss.lineTo(w * 0.26f, h * 0.5f)
        gloss.lineTo(inset, h * 0.42f)
        gloss.close()
        paint.shader = LinearGradient(
            inset, inset, w * 0.5f, h * 0.45f,
            intArrayOf(if (strong) 0x35FFFFFF else 0x18FFFFFF, 0x00FFFFFF),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(gloss, paint)

        paint.shader = LinearGradient(
            w * 0.18f, 0f, w * 0.82f, 0f,
            intArrayOf(0x00FFFFFF, 0x30FFFFFF, 0x00FFFFFF),
            null,
            Shader.TileMode.CLAMP
        )
        val y = h - rimPx * 2.2f
        canvas.drawRect(w * 0.18f, y, w * 0.82f, y + rimPx * 0.3f, paint)

        paint.shader = LinearGradient(
            w * 0.1f, 0f, w * 0.78f, 0f,
            intArrayOf(0x00FFFFFF, 0x55FFFFFF, 0x00FFFFFF),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(w * 0.1f, rimPx * 0.72f, w * 0.78f, rimPx * 1.16f, paint)

        paint.shader = LinearGradient(
            0f, h * 0.1f, 0f, h * 0.62f,
            intArrayOf(0x3DFFFFFF, 0x00FFFFFF),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(rimPx * 0.8f, h * 0.1f, rimPx * 1.28f, h * 0.62f, paint)

        paint.shader = LinearGradient(
            w * 0.12f, 0f, w * 0.88f, 0f,
            intArrayOf(0x00F2B45C, 0x4DF2B45C, 0x00F2B45C),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(
            w * 0.12f, h - rimPx * 1.7f, w * 0.88f, h - rimPx * 0.85f, paint
        )
        paint.shader = null
    }

    override fun getOutline(outline: Outline) {
        outline.setRoundRect(0, 0, bounds.width(), bounds.height(), cornerPx)
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** 工具图标下的黄铜玻璃罩。 */
internal class GlassDomeDrawable(private val rimPx: Float) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return
        rect.set(rimPx, rimPx, w - rimPx, h - rimPx)

        paint.shader = RadialGradient(
            w * 0.44f, h * 0.34f, w * 0.72f,
            intArrayOf(0x99557868.toInt(), 0xCC18322A.toInt(), 0xF00A1713.toInt()),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawOval(rect, paint)

        paint.shader = LinearGradient(
            0f, 0f, w, h,
            intArrayOf(0x99F2B45C.toInt(), 0x22F2B45C, 0x66A96E2C),
            null,
            Shader.TileMode.CLAMP
        )
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = rimPx
        canvas.drawOval(rect, paint)

        paint.shader = null
        paint.color = 0x55FFFFFF
        paint.strokeWidth = rimPx * 0.8f
        canvas.drawArc(
            RectF(rect.left + rimPx * 1.8f, rect.top + rimPx * 1.8f, rect.right - rimPx * 4f, rect.bottom - rimPx * 4f),
            205f, 66f, false, paint
        )
        paint.style = Paint.Style.FILL
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
