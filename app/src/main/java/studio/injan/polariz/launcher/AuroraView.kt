package studio.injan.polariz.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.view.View
import java.util.Random

/** The Polariz wallpaper: night sky, aurora ribbons and snowy ground, drawn in code. */
class AuroraView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stars: List<FloatArray>

    init {
        val r = Random(7)
        stars = List(45) { floatArrayOf(r.nextFloat(), r.nextFloat() * 0.45f, 0.6f + r.nextFloat() * 1.4f) }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val density = resources.displayMetrics.density

        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            Color.parseColor("#0B2A66"), Color.parseColor("#2A5FB5"),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        paint.color = Color.WHITE
        for (s in stars) {
            canvas.drawCircle(s[0] * w, s[1] * h, s[2] * density, paint)
        }

        ribbon(canvas, w, h, "#6635E0B0", floatArrayOf(0.50f, 0.20f, 0.38f, 0.15f, 0.02f, 0.20f, 0.10f), 0.50f)
        ribbon(canvas, w, h, "#4D7BE0F0", floatArrayOf(0.55f, 0.30f, 0.48f, 0.26f, 0.14f, 0.30f, 0.22f), 0.55f)
        ribbon(canvas, w, h, "#66FF6FB5", floatArrayOf(0.58f, 0.42f, 0.52f, 0.40f, 0.30f, 0.45f, 0.35f), 0.58f)

        paint.shader = LinearGradient(
            0f, h * 0.55f, 0f, h,
            Color.parseColor("#CFE3F7"), Color.parseColor("#7FA6D6"),
            Shader.TileMode.CLAMP
        )
        val hill1 = Path()
        hill1.moveTo(0f, h * 0.62f)
        hill1.cubicTo(w * 0.20f, h * 0.57f, w * 0.37f, h * 0.60f, w * 0.57f, h * 0.575f)
        hill1.cubicTo(w * 0.77f, h * 0.55f, w * 0.90f, h * 0.585f, w, h * 0.57f)
        hill1.lineTo(w, h)
        hill1.lineTo(0f, h)
        hill1.close()
        canvas.drawPath(hill1, paint)
        paint.shader = null

        paint.color = Color.parseColor("#B3A9C6EA")
        val hill2 = Path()
        hill2.moveTo(0f, h * 0.74f)
        hill2.cubicTo(w * 0.23f, h * 0.70f, w * 0.43f, h * 0.74f, w * 0.67f, h * 0.715f)
        hill2.cubicTo(w * 0.83f, h * 0.70f, w * 0.93f, h * 0.72f, w, h * 0.715f)
        hill2.lineTo(w, h)
        hill2.lineTo(0f, h)
        hill2.close()
        canvas.drawPath(hill2, paint)
    }

    private fun ribbon(canvas: Canvas, w: Float, h: Float, color: String, y: FloatArray, base: Float) {
        paint.color = Color.parseColor(color)
        val p = Path()
        p.moveTo(-0.05f * w, y[0] * h)
        p.cubicTo(0.13f * w, y[1] * h, 0.37f * w, y[2] * h, 0.57f * w, y[3] * h)
        p.cubicTo(0.72f * w, y[4] * h, 0.87f * w, y[5] * h, 1.05f * w, y[6] * h)
        p.lineTo(1.05f * w, base * h)
        p.lineTo(-0.05f * w, base * h)
        p.close()
        canvas.drawPath(p, paint)
    }
}
