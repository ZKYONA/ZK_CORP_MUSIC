package org.schabi.newpipe.ui.theme

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.util.TypedValue
import androidx.annotation.ColorInt

/**
 * Factory for Liquid Glass & 3D depth drawables.
 */
object ZkGlassDrawable {

    fun createGlassSurface(
        context: Context,
        theme: ZkThemeEngine.ZkTheme,
        cornerRadiusDp: Float = theme.cornerRadiusDp,
        @ColorInt fillColor: Int = theme.glassFill,
        @ColorInt strokeColor: Int = theme.glassStroke
    ): LayerDrawable {
        val radiusPx = dpToPx(context, cornerRadiusDp)
        val strokePx = dpToPx(context, 1.2f).toInt().coerceAtLeast(1)

        val base = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                adjustAlpha(fillColor, 1.25f),
                fillColor,
                adjustAlpha(fillColor, 0.75f)
            )
        ).apply {
            cornerRadius = radiusPx
            setStroke(strokePx, strokeColor)
        }

        val specular = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                Color.argb(55, 255, 255, 255),
                Color.TRANSPARENT
            )
        ).apply {
            cornerRadius = radiusPx
        }

        return LayerDrawable(arrayOf(base, specular))
    }

    fun createHeaderGradient(
        context: Context,
        theme: ZkThemeEngine.ZkTheme,
        cornerRadiusDp: Float = theme.cornerRadiusDp
    ): GradientDrawable {
        val radiusPx = dpToPx(context, cornerRadiusDp)
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(
                adjustAlpha(theme.primaryAccent, 0.55f),
                theme.glassFill,
                adjustAlpha(theme.secondaryAccent, 0.35f)
            )
        ).apply {
            cornerRadius = radiusPx
            setStroke(dpToPx(context, 1f).toInt().coerceAtLeast(1), theme.glassStroke)
        }
    }

    fun dpToPx(context: Context, dp: Float): Float = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        dp,
        context.resources.displayMetrics
    )

    @ColorInt
    private fun adjustAlpha(@ColorInt color: Int, factor: Float): Int {
        val alpha = (Color.alpha(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }
}
