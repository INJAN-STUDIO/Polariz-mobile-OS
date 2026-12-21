package studio.injan.polariz.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable

/** Blue glass panel: gradient body, bright sheen on the top half and a light rim. */
class GlassDrawable(private val ctx: Context, private val radiusDp: Int) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    override fun draw(canvas: Canvas) {
        rect.set(bounds)
        val r = ctx.dp(radiusDp).toFloat()
        val hair = maxOf(1f, ctx.dp(1) / 2f)

        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            0f, rect.top, 0f, rect.bottom,
            Color.parseColor("#A08FB0F2"), Color.parseColor("#90467CD8"),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, r, r, paint)

        paint.shader = LinearGradient(
            0f, rect.top, 0f, rect.centerY(),
            Color.parseColor("#66FFFFFF"), Color.parseColor("#0AFFFFFF"),
            Shader.TileMode.CLAMP
        )
        canvas.save()
        canvas.clipRect(rect.left, rect.top, rect.right, rect.centerY())
        canvas.drawRoundRect(rect, r, r, paint)
        canvas.restore()

        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = hair
        paint.color = Color.parseColor("#B8FFFFFF")
        val inset = hair / 2f
        canvas.drawRoundRect(
            rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset,
            r, r, paint
        )
    }

    override fun setAlpha(alpha: Int) {}

    override fun setColorFilter(colorFilter: ColorFilter?) {}

    @Suppress("OVERRIDE_DEPRECATION")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
