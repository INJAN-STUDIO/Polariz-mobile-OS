package studio.injan.polariz.launcher

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.cos
import kotlin.math.sin

/** Hand-drawn white glyphs for the core apps, drawn inside a square box. */
object Glyphs {

    fun draw(kind: String, c: Canvas, box: RectF, glyph: Int, cut: Int) {
        val s = box.width()
        c.save()
        c.translate(box.left, box.top)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = glyph

        fun r(l: Float, t: Float, rt: Float, b: Float) = RectF(l * s, t * s, rt * s, b * s)

        when (kind) {
            "phone" -> {
                p.style = Paint.Style.STROKE
                p.strokeWidth = s * 0.2f
                p.strokeCap = Paint.Cap.ROUND
                c.drawArc(r(0.08f, 0.08f, 0.92f, 0.92f), 80f, 110f, false, p)
                p.style = Paint.Style.FILL
                val a1 = Math.toRadians(80.0)
                val a2 = Math.toRadians(190.0)
                c.drawCircle(s * (0.5f + 0.42f * cos(a1).toFloat()), s * (0.5f + 0.42f * sin(a1).toFloat()), s * 0.14f, p)
                c.drawCircle(s * (0.5f + 0.42f * cos(a2).toFloat()), s * (0.5f + 0.42f * sin(a2).toFloat()), s * 0.14f, p)
            }
            "messages" -> {
                c.drawRoundRect(r(0.05f, 0.1f, 0.95f, 0.75f), s * 0.2f, s * 0.2f, p)
                val t = Path()
                t.moveTo(s * 0.22f, s * 0.68f)
                t.lineTo(s * 0.16f, s * 0.95f)
                t.lineTo(s * 0.5f, s * 0.72f)
                t.close()
                c.drawPath(t, p)
                p.color = cut
                for (x in listOf(0.3f, 0.5f, 0.7f)) c.drawCircle(s * x, s * 0.42f, s * 0.07f, p)
            }
            "browser" -> {
                p.style = Paint.Style.STROKE
                p.strokeWidth = s * 0.09f
                c.drawCircle(s * 0.5f, s * 0.5f, s * 0.42f, p)
                c.drawOval(r(0.3f, 0.08f, 0.7f, 0.92f), p)
                c.drawLine(s * 0.08f, s * 0.5f, s * 0.92f, s * 0.5f, p)
                c.drawLine(s * 0.14f, s * 0.3f, s * 0.86f, s * 0.3f, p)
                c.drawLine(s * 0.14f, s * 0.7f, s * 0.86f, s * 0.7f, p)
            }
            "camera" -> {
                c.drawRoundRect(r(0.05f, 0.25f, 0.95f, 0.85f), s * 0.12f, s * 0.12f, p)
                c.drawRoundRect(r(0.3f, 0.13f, 0.58f, 0.32f), s * 0.05f, s * 0.05f, p)
                p.color = cut
                c.drawCircle(s * 0.5f, s * 0.55f, s * 0.21f, p)
                p.color = glyph
                c.drawCircle(s * 0.5f, s * 0.55f, s * 0.11f, p)
            }
            "gallery" -> {
                c.drawRoundRect(r(0.08f, 0.12f, 0.92f, 0.88f), s * 0.12f, s * 0.12f, p)
                p.color = cut
                val m = Path()
                m.moveTo(s * 0.15f, s * 0.8f)
                m.lineTo(s * 0.4f, s * 0.45f)
                m.lineTo(s * 0.58f, s * 0.68f)
                m.lineTo(s * 0.7f, s * 0.55f)
                m.lineTo(s * 0.86f, s * 0.8f)
                m.close()
                c.drawPath(m, p)
                c.drawCircle(s * 0.7f, s * 0.3f, s * 0.08f, p)
            }
            "mail" -> {
                c.drawRoundRect(r(0.05f, 0.2f, 0.95f, 0.8f), s * 0.1f, s * 0.1f, p)
                p.color = cut
                p.style = Paint.Style.STROKE
                p.strokeWidth = s * 0.07f
                p.strokeCap = Paint.Cap.ROUND
                val v = Path()
                v.moveTo(s * 0.12f, s * 0.3f)
                v.lineTo(s * 0.5f, s * 0.58f)
                v.lineTo(s * 0.88f, s * 0.3f)
                c.drawPath(v, p)
            }
            "music" -> {
                c.drawCircle(s * 0.32f, s * 0.78f, s * 0.16f, p)
                c.drawRect(r(0.43f, 0.15f, 0.53f, 0.78f), p)
                val f = Path()
                f.moveTo(s * 0.53f, s * 0.15f)
                f.lineTo(s * 0.88f, s * 0.28f)
                f.lineTo(s * 0.88f, s * 0.44f)
                f.lineTo(s * 0.53f, s * 0.31f)
                f.close()
                c.drawPath(f, p)
            }
            "calendar" -> {
                c.drawRoundRect(r(0.1f, 0.12f, 0.9f, 0.9f), s * 0.12f, s * 0.12f, p)
                p.color = cut
                c.drawRoundRect(r(0.1f, 0.12f, 0.9f, 0.36f), s * 0.12f, s * 0.12f, p)
                c.drawRect(r(0.1f, 0.26f, 0.9f, 0.36f), p)
                for (x in listOf(0.28f, 0.5f, 0.72f)) {
                    for (y in listOf(0.52f, 0.72f)) c.drawCircle(s * x, s * y, s * 0.05f, p)
                }
            }
            "settings" -> {
                p.style = Paint.Style.STROKE
                p.strokeWidth = s * 0.16f
                c.drawCircle(s * 0.5f, s * 0.5f, s * 0.28f, p)
                p.style = Paint.Style.FILL
                c.drawCircle(s * 0.5f, s * 0.5f, s * 0.09f, p)
                for (i in 0 until 8) {
                    c.save()
                    c.rotate(i * 45f, s * 0.5f, s * 0.5f)
                    c.drawRoundRect(r(0.43f, 0.02f, 0.57f, 0.18f), s * 0.04f, s * 0.04f, p)
                    c.restore()
                }
            }
            "files" -> {
                val k = s / 64f
                c.scale(k, k)
                val body = Path()
                body.moveTo(12f, 38f)
                body.cubicTo(14f, 24f, 30f, 14f, 46f, 21f)
                body.cubicTo(42f, 22f, 41f, 25f, 42f, 28f)
                body.cubicTo(47f, 27f, 52f, 29f, 53f, 31f)
                body.cubicTo(49f, 32f, 46f, 33f, 43f, 35f)
                body.cubicTo(37f, 45f, 24f, 47f, 12f, 38f)
                body.close()
                c.drawPath(body, p)
                val fin = Path()
                fin.moveTo(28f, 19f)
                fin.cubicTo(30f, 12f, 35f, 10f, 38f, 11f)
                fin.cubicTo(34f, 13f, 33f, 17f, 34f, 20f)
                fin.close()
                c.drawPath(fin, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 3f
                p.strokeCap = Paint.Cap.ROUND
                p.color = android.graphics.Color.parseColor("#BFEAFF")
                val wave = Path()
                wave.moveTo(10f, 52f)
                wave.cubicTo(16f, 47f, 21f, 56f, 28f, 51f)
                wave.cubicTo(35f, 46f, 40f, 56f, 46f, 51f)
                wave.cubicTo(50f, 48f, 53f, 49f, 56f, 51f)
                c.drawPath(wave, p)
            }
            "terminal" -> {
                p.style = Paint.Style.STROKE
                p.strokeWidth = s * 0.1f
                p.strokeCap = Paint.Cap.ROUND
                p.strokeJoin = Paint.Join.ROUND
                val a = Path()
                a.moveTo(s * 0.15f, s * 0.28f)
                a.lineTo(s * 0.42f, s * 0.5f)
                a.lineTo(s * 0.15f, s * 0.72f)
                c.drawPath(a, p)
                c.drawLine(s * 0.52f, s * 0.74f, s * 0.86f, s * 0.74f, p)
            }
            "store" -> {
                c.drawRoundRect(r(0.15f, 0.32f, 0.85f, 0.9f), s * 0.1f, s * 0.1f, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = s * 0.07f
                p.strokeCap = Paint.Cap.ROUND
                c.drawArc(r(0.33f, 0.1f, 0.67f, 0.5f), 180f, 180f, false, p)
            }
            "contacts" -> {
                c.drawCircle(s * 0.5f, s * 0.34f, s * 0.17f, p)
                c.drawArc(r(0.2f, 0.58f, 0.8f, 1.1f), 180f, 180f, true, p)
            }
            else -> {}
        }
        c.restore()
    }
}
