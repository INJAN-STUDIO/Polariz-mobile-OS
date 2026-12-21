package studio.injan.polariz.launcher

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import android.view.animation.LinearInterpolator
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

/**
 * The Polariz wallpaper, drawn in code: night sky with twinkling stars, drifting aurora curtains,
 * snowy mountains and a frozen lake that reflects the lights.
 */
class AuroraView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val stars: List<FloatArray>
    private var phase = 0f

    private var curtain: Bitmap? = null
    private var skyShader: Shader? = null
    private var glowShader: Shader? = null
    private var lakeShader: Shader? = null
    private var farShader: Shader? = null
    private var nearShader: Shader? = null
    private var bankShader: Shader? = null
    private val farRidge = Path()
    private val farCaps = Path()
    private val nearRidge = Path()
    private val nearCaps = Path()
    private val bank = Path()
    private var lakeTop = 0f

    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 20000
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    init {
        val r = Random(11)
        stars = List(70) { floatArrayOf(r.nextFloat(), r.nextFloat() * 0.52f, 0.6f + r.nextFloat() * 1.5f) }
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) {
            if (!animator.isStarted) animator.start()
        } else {
            animator.cancel()
        }
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    private fun wave(k: Float, offset: Float): Float = sin(2.0 * PI * (phase * k + offset)).toFloat()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return
        val wf = w.toFloat()
        val hf = h.toFloat()
        lakeTop = hf * 0.69f

        skyShader = LinearGradient(
            0f, 0f, 0f, lakeTop,
            intArrayOf(Color.parseColor("#030B24"), Color.parseColor("#0A2763"), Color.parseColor("#1F5BB0"), Color.parseColor("#4F8FD8")),
            floatArrayOf(0f, 0.38f, 0.8f, 1f), Shader.TileMode.CLAMP
        )
        glowShader = RadialGradient(
            wf * 0.5f, hf * 0.36f, wf * 0.95f,
            intArrayOf(Color.parseColor("#4035E0D0"), Color.parseColor("#1A7BE0F0"), Color.parseColor("#0035E0D0")),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
        )
        lakeShader = LinearGradient(
            0f, lakeTop, 0f, hf,
            intArrayOf(Color.parseColor("#2A6BB8"), Color.parseColor("#0F3A78"), Color.parseColor("#06173A")),
            floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP
        )
        farShader = LinearGradient(0f, hf * 0.56f, 0f, lakeTop, Color.parseColor("#1A4A8C"), Color.parseColor("#0C2C5E"), Shader.TileMode.CLAMP)
        nearShader = LinearGradient(0f, hf * 0.6f, 0f, lakeTop, Color.parseColor("#0C2A5A"), Color.parseColor("#061A3E"), Shader.TileMode.CLAMP)
        bankShader = LinearGradient(0f, hf * 0.86f, 0f, hf, Color.parseColor("#F0F7FF"), Color.parseColor("#8FB3E3"), Shader.TileMode.CLAMP)

        buildRidge(
            farRidge, farCaps, wf, hf,
            floatArrayOf(0f, 0.10f, 0.20f, 0.31f, 0.43f, 0.55f, 0.67f, 0.80f, 0.91f, 1f),
            floatArrayOf(0.665f, 0.60f, 0.635f, 0.575f, 0.625f, 0.585f, 0.63f, 0.595f, 0.64f, 0.66f),
            0.05f
        )
        buildRidge(
            nearRidge, nearCaps, wf, hf,
            floatArrayOf(0f, 0.12f, 0.28f, 0.42f, 0.58f, 0.74f, 0.88f, 1f),
            floatArrayOf(0.68f, 0.635f, 0.665f, 0.615f, 0.66f, 0.628f, 0.67f, 0.675f),
            0.035f
        )

        bank.reset()
        bank.moveTo(0f, hf * 0.90f)
        bank.cubicTo(wf * 0.25f, hf * 0.865f, wf * 0.5f, hf * 0.915f, wf * 0.75f, hf * 0.885f)
        bank.cubicTo(wf * 0.9f, hf * 0.87f, wf * 0.97f, hf * 0.88f, wf, hf * 0.875f)
        bank.lineTo(wf, hf)
        bank.lineTo(0f, hf)
        bank.close()

        curtain?.recycle()
        curtain = buildCurtain(w, h)
    }

    private fun buildRidge(ridge: Path, caps: Path, w: Float, h: Float, xs: FloatArray, ys: FloatArray, capSize: Float) {
        ridge.reset()
        caps.reset()
        ridge.moveTo(0f, lakeTop)
        for (i in xs.indices) ridge.lineTo(xs[i] * w, ys[i] * h)
        ridge.lineTo(w, lakeTop)
        ridge.close()
        for (i in 1 until xs.size - 1) {
            if (ys[i] < ys[i - 1] && ys[i] < ys[i + 1]) {
                val x = xs[i] * w
                val y = ys[i] * h
                val cw = capSize * w
                val ch = capSize * h * 0.9f
                caps.moveTo(x, y)
                caps.lineTo(x - cw, y + ch)
                caps.lineTo(x - cw * 0.35f, y + ch * 0.7f)
                caps.lineTo(x + cw * 0.1f, y + ch * 1.1f)
                caps.lineTo(x + cw * 0.5f, y + ch * 0.72f)
                caps.lineTo(x + cw, y + ch)
                caps.close()
            }
        }
    }

    private fun auroraColor(t: Float): Int {
        val stops = intArrayOf(Color.parseColor("#3DFFB0"), Color.parseColor("#35E0D8"), Color.parseColor("#8E7CFF"), Color.parseColor("#FF6FB5"))
        val pos = t.coerceIn(0f, 0.999f) * (stops.size - 1)
        val i = pos.toInt()
        val f = pos - i
        val a = stops[i]
        val b = stops[i + 1]
        return Color.rgb(
            (Color.red(a) + (Color.red(b) - Color.red(a)) * f).toInt(),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * f).toInt(),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f).toInt()
        )
    }

    private fun withAlpha(c: Int, a: Int): Int = (c and 0x00FFFFFF) or (a shl 24)

    private fun buildCurtain(w: Int, h: Int): Bitmap {
        val cw = (w * 1.3f).toInt()
        val ch = (h * 0.5f).toInt()
        val bmp = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val step = 3f * resources.displayMetrics.density
        var x = 0f
        var i = 0
        while (x < cw) {
            val col = auroraColor(x / cw)
            val top = ch * (0.20f + 0.10f * sin(i * 0.045f) + 0.06f * sin(i * 0.13f + 1f))
            val len = ch * (0.34f + 0.22f * abs(sin(i * 0.09f + 0.6f)))
            val bottom = min(ch.toFloat(), top + len)
            p.shader = LinearGradient(
                0f, top, 0f, bottom,
                intArrayOf(withAlpha(col, 0), withAlpha(col, 80), withAlpha(col, 215)),
                floatArrayOf(0f, 0.68f, 1f), Shader.TileMode.CLAMP
            )
            c.drawRect(x, top, x + step * 1.8f, bottom, p)
            x += step
            i++
        }
        return bmp
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val density = resources.displayMetrics.density
        val sky = skyShader ?: return

        paint.style = Paint.Style.FILL
        paint.alpha = 255
        paint.shader = sky
        canvas.drawRect(0f, 0f, w, lakeTop, paint)
        paint.shader = glowShader
        canvas.drawRect(0f, 0f, w, lakeTop, paint)
        paint.shader = null

        paint.color = Color.WHITE
        for ((i, s) in stars.withIndex()) {
            val tw = wave(2f, i * 0.37f)
            val r = s[2] * density
            if (r > 1.6f * density) {
                paint.alpha = (30 + 25 * tw).toInt().coerceIn(5, 80)
                canvas.drawCircle(s[0] * w, s[1] * h, r * 3f, paint)
            }
            paint.alpha = (150 + 105 * tw).toInt().coerceIn(30, 255)
            canvas.drawCircle(s[0] * w, s[1] * h, r, paint)
        }
        paint.alpha = 255

        val cb = curtain
        val sway = wave(1f, 0f) * w * 0.04f
        if (cb != null) {
            bmpPaint.alpha = (200 + 50 * wave(1f, 0.1f)).toInt().coerceIn(120, 255)
            canvas.save()
            canvas.translate(-w * 0.15f + sway, h * 0.05f + h * 0.015f * wave(1f, 0.3f))
            canvas.drawBitmap(cb, 0f, 0f, bmpPaint)
            canvas.restore()

            bmpPaint.alpha = (115 + 40 * wave(1f, 0.6f)).toInt().coerceIn(60, 200)
            canvas.save()
            canvas.translate(w * 1.15f - sway * 1.4f, h * 0.13f)
            canvas.scale(-1f, 0.85f)
            canvas.drawBitmap(cb, 0f, 0f, bmpPaint)
            canvas.restore()
        }

        paint.shader = farShader
        canvas.drawPath(farRidge, paint)
        paint.shader = null
        paint.color = Color.parseColor("#D2E5FA")
        paint.alpha = 215
        canvas.drawPath(farCaps, paint)

        paint.alpha = 255
        paint.shader = nearShader
        canvas.drawPath(nearRidge, paint)
        paint.shader = null
        paint.color = Color.parseColor("#EAF4FF")
        paint.alpha = 235
        canvas.drawPath(nearCaps, paint)
        paint.alpha = 255

        paint.shader = lakeShader
        canvas.drawRect(0f, lakeTop, w, h, paint)
        paint.shader = null

        if (cb != null) {
            bmpPaint.alpha = (80 + 20 * wave(1f, 0.1f)).toInt().coerceIn(40, 120)
            canvas.save()
            canvas.clipRect(0f, lakeTop, w, h)
            canvas.translate(-w * 0.15f + sway, lakeTop * 1.4f - h * 0.024f)
            canvas.scale(1f, -0.4f)
            canvas.drawBitmap(cb, 0f, 0f, bmpPaint)
            canvas.restore()
        }

        paint.color = Color.WHITE
        paint.alpha = 22
        paint.strokeWidth = density
        paint.style = Paint.Style.STROKE
        for (i in 0 until 7) {
            val y = lakeTop + (h - lakeTop) * (0.08f + i * 0.1f)
            val shift = wave(1f, i * 0.2f) * w * 0.02f
            canvas.drawLine(w * (0.1f + 0.06f * i) + shift, y, w * (0.55f + 0.04f * i) + shift, y, paint)
        }
        paint.style = Paint.Style.FILL
        paint.alpha = 255

        paint.shader = bankShader
        canvas.drawPath(bank, paint)
        paint.shader = null
    }
}
