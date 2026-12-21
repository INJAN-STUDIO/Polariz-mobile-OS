package studio.injan.polariz.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View

/** The Polariz mark: mountain with an aurora ribbon, inside a round dark button. */
class LogoView(context: Context) : View(context) {

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()

        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#0E2A3F")
        canvas.drawCircle(w / 2, h / 2, w / 2, p)

        p.style = Paint.Style.STROKE
        p.strokeWidth = 2f
        p.color = Color.parseColor("#7BE0F0")
        canvas.drawCircle(w / 2, h / 2, w / 2 - 1f, p)

        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#B31FD3B8")
        val ribbon = Path()
        ribbon.moveTo(0.18f * w, 0.60f * h)
        ribbon.cubicTo(0.35f * w, 0.30f * h, 0.60f * w, 0.50f * h, 0.82f * w, 0.25f * h)
        ribbon.cubicTo(0.72f * w, 0.55f * h, 0.50f * w, 0.55f * h, 0.35f * w, 0.72f * h)
        ribbon.close()
        canvas.drawPath(ribbon, p)

        p.color = Color.WHITE
        val mountain = Path()
        mountain.moveTo(0.28f * w, 0.72f * h)
        mountain.lineTo(0.50f * w, 0.34f * h)
        mountain.lineTo(0.60f * w, 0.52f * h)
        mountain.lineTo(0.68f * w, 0.42f * h)
        mountain.lineTo(0.78f * w, 0.72f * h)
        mountain.close()
        canvas.drawPath(mountain, p)
    }
}
