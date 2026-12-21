package studio.injan.polariz.launcher

import android.content.Context
import android.graphics.drawable.Drawable

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

object Style {
    /** Glossy blue glass panel, like the Polariz Glass desktop panels. */
    fun glass(ctx: Context, radiusDp: Int): Drawable = GlassDrawable(ctx, radiusDp)
}
