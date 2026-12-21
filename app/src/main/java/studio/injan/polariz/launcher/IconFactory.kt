package studio.injan.polariz.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable

/** Turns any app icon into a glossy Polariz gradient tile; core apps get a custom glyph. */
class IconFactory(private val ctx: Context) {

    private val tile = ctx.dp(58)
    private val pad = ctx.dp(5)
    private val size = tile + pad * 2

    private class Look(val top: String, val bottom: String, val glyph: String)

    private val looks = mapOf(
        "files" to Look("#6CC2FF", "#1F6FD0", "#FFFFFF"),
        "browser" to Look("#47DCC0", "#138A9A", "#FFFFFF"),
        "terminal" to Look("#9A7CF5", "#4A2FC0", "#FFFFFF"),
        "settings" to Look("#F1F4FA", "#8F9BB5", "#2A3F6A"),
        "store" to Look("#5A9BFF", "#1D4FC4", "#FFFFFF"),
        "mail" to Look("#6DB4FF", "#2A62D8", "#FFFFFF"),
        "music" to Look("#FF7FB2", "#D4286E", "#FFFFFF"),
        "camera" to Look("#7A8CB5", "#2C3A5E", "#FFFFFF"),
        "phone" to Look("#5BE38A", "#1F9A4A", "#FFFFFF"),
        "messages" to Look("#7FD0FF", "#2A8FD8", "#FFFFFF"),
        "gallery" to Look("#FFB36B", "#E0562A", "#FFFFFF"),
        "calendar" to Look("#FF8A8A", "#D13B4B", "#FFFFFF"),
        "contacts" to Look("#7FB2FF", "#3A62D0", "#FFFFFF")
    )

    fun build(icon: Drawable, kind: String?): Drawable {
        val look = if (kind != null) looks[kind] else null
        val top: Int
        val bottom: Int
        var glyphColor = Color.WHITE
        if (look != null) {
            top = Color.parseColor(look.top)
            bottom = Color.parseColor(look.bottom)
            glyphColor = Color.parseColor(look.glyph)
        } else {
            var base = dominant(icon)
            val l = luma(base)
            if (l > 0.85f || l < 0.04f) base = Color.parseColor("#3A6FD0")
            top = mix(base, Color.WHITE, 0.25f)
            bottom = mix(base, Color.BLACK, 0.3f)
        }

        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(pad.toFloat(), pad.toFloat(), (pad + tile).toFloat(), (pad + tile).toFloat())
        val radius = tile * 0.28f

        p.color = bottom
        p.setShadowLayer(ctx.dp(4).toFloat(), 0f, ctx.dp(2).toFloat(), Color.parseColor("#66000000"))
        c.drawRoundRect(rect, radius, radius, p)
        p.clearShadowLayer()

        p.shader = LinearGradient(0f, rect.top, 0f, rect.bottom, top, bottom, Shader.TileMode.CLAMP)
        c.drawRoundRect(rect, radius, radius, p)
        p.shader = null

        val clip = Path()
        clip.addRoundRect(rect, radius, radius, Path.Direction.CW)
        c.save()
        c.clipPath(clip)

        val cx = rect.centerX()
        val cy = rect.centerY()
        if (look != null) {
            val gs = if (kind == "files") tile * 0.76f else tile * 0.56f
            Glyphs.draw(kind ?: "", c, RectF(cx - gs / 2, cy - gs / 2, cx + gs / 2, cy + gs / 2), glyphColor, bottom)
        } else if (icon is AdaptiveIconDrawable) {
            val fg = icon.foreground
            if (fg != null) {
                val big = (tile * 1.3f).toInt()
                fg.setBounds((cx - big / 2).toInt(), (cy - big / 2).toInt(), (cx + big / 2).toInt(), (cy + big / 2).toInt())
                fg.draw(c)
            } else {
                drawCentered(icon, c, cx, cy, (tile * 0.7f).toInt())
            }
        } else {
            drawCentered(icon, c, cx, cy, (tile * 0.66f).toInt())
        }

        p.style = Paint.Style.FILL
        p.color = Color.argb(72, 255, 255, 255)
        c.drawOval(RectF(rect.left - tile * 0.3f, rect.top - tile * 0.75f, rect.right + tile * 0.3f, rect.top + tile * 0.46f), p)
        p.shader = LinearGradient(
            0f, rect.bottom - tile * 0.35f, 0f, rect.bottom,
            Color.argb(0, 255, 255, 255), Color.argb(60, 255, 255, 255), Shader.TileMode.CLAMP
        )
        c.drawRect(rect, p)
        p.shader = null
        c.restore()

        p.style = Paint.Style.STROKE
        p.strokeWidth = maxOf(1f, ctx.dp(1) / 2f)
        p.color = Color.argb(160, 255, 255, 255)
        c.drawRoundRect(rect, radius, radius, p)

        return BitmapDrawable(ctx.resources, bmp)
    }

    private fun drawCentered(d: Drawable, c: Canvas, cx: Float, cy: Float, s: Int) {
        d.setBounds((cx - s / 2f).toInt(), (cy - s / 2f).toInt(), (cx + s / 2f).toInt(), (cy + s / 2f).toInt())
        d.draw(c)
    }

    private fun dominant(icon: Drawable): Int {
        val src: Drawable = if (icon is AdaptiveIconDrawable) (icon.background ?: icon) else icon
        val n = 16
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        src.setBounds(0, 0, n, n)
        src.draw(c)
        var r = 0L
        var g = 0L
        var b = 0L
        var count = 0
        for (y in 0 until n) {
            for (x in 0 until n) {
                val px = bmp.getPixel(x, y)
                if (Color.alpha(px) > 128) {
                    r += Color.red(px)
                    g += Color.green(px)
                    b += Color.blue(px)
                    count++
                }
            }
        }
        bmp.recycle()
        if (count == 0) return Color.parseColor("#3A6FD0")
        return Color.rgb((r / count).toInt(), (g / count).toInt(), (b / count).toInt())
    }

    private fun luma(c: Int): Float =
        (0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)) / 255f

    private fun mix(a: Int, b: Int, t: Float): Int = Color.rgb(
        (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt(),
        (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt(),
        (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt()
    )
}
