package studio.injan.polariz.launcher

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

object Style {

    /** Blue glass panel with a bright rim, like the Polariz Glass desktop panels. */
    fun glass(ctx: Context, radiusDp: Int): GradientDrawable {
        val d = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#8086A6EE"), Color.parseColor("#805A82DC"))
        )
        d.cornerRadius = ctx.dp(radiusDp).toFloat()
        d.setStroke(maxOf(1, ctx.dp(1) / 2), Color.parseColor("#99FFFFFF"))
        return d
    }

    /** Glossy tile that sits behind each app icon. */
    fun tile(ctx: Context): GradientDrawable {
        val d = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#80B8D8FF"), Color.parseColor("#803A6FD0"))
        )
        d.cornerRadius = ctx.dp(16).toFloat()
        d.setStroke(maxOf(1, ctx.dp(1) / 2), Color.parseColor("#99FFFFFF"))
        return d
    }
}
