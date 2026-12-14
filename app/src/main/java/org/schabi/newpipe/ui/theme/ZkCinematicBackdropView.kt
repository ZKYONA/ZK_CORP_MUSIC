package org.schabi.newpipe.ui.theme

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.cos
import kotlin.math.sin
import org.schabi.newpipe.R

/**
 * Full-bleed cinematic backdrop rendering the animated Japanese temple GIF
 * or Colo-Colo (Albo) theme with pausable motion.
 */
class ZkCinematicBackdropView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var theme: ZkThemeEngine.ZkTheme = ZkThemeEngine.getCurrentTheme(context)
    private var phase: Float = 0f
    var isMotionPaused: Boolean = false
        private set
    var isColoColoMode: Boolean = false
        private set

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var animator: ValueAnimator? = null
    private var gifDrawable: Drawable? = null

    init {
        loadGifBackdrop()
    }

    private fun loadGifBackdrop() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val source = android.graphics.ImageDecoder.createSource(resources, R.raw.zk_temple_bg)
                val drawable = android.graphics.ImageDecoder.decodeDrawable(source)
                drawable.callback = this
                if (drawable is AnimatedImageDrawable && !isMotionPaused) {
                    drawable.start()
                }
                gifDrawable = drawable
            } catch (_: Exception) {
                gifDrawable = null
            }
        }
    }

    override fun verifyDrawable(who: Drawable): Boolean = who == gifDrawable || super.verifyDrawable(who)

    fun setColoColoMode(enabled: Boolean) {
        isColoColoMode = enabled
        invalidate()
    }

    fun toggleMotion(): Boolean {
        isMotionPaused = !isMotionPaused
        val d = gifDrawable
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && d is AnimatedImageDrawable) {
            if (isMotionPaused) d.stop() else d.start()
        }
        if (isMotionPaused) animator?.pause() else animator?.resume()
        return isMotionPaused
    }

    fun applyTheme(newTheme: ZkThemeEngine.ZkTheme) {
        theme = newTheme
        updateShaders()
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateShaders()
        gifDrawable?.setBounds(0, 0, w, h)
    }

    private fun updateShaders() {
        if (width <= 0 || height <= 0) return
        bgPaint.shader = LinearGradient(
            0f,
            0f,
            width * 0.4f,
            height.toFloat(),
            intArrayOf(theme.bgStart, theme.bgMid, theme.bgEnd),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        val d = gifDrawable
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && d is AnimatedImageDrawable && !isMotionPaused) {
            d.start()
        }
        animator?.cancel()
        animator = ValueAnimator.ofFloat(0f, (Math.PI * 2).toFloat()).apply {
            duration = 14000L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        val d = gifDrawable
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && d is AnimatedImageDrawable) {
            d.stop()
        }
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        if (isColoColoMode) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    w,
                    h,
                    intArrayOf(0xFF050505.toInt(), 0xFF1E1E1E.toInt(), 0xFF0A0A0A.toInt()),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w, h, paint)
            return
        }

        val d = gifDrawable
        if (d != null) {
            d.setBounds(0, 0, width, height)
            d.draw(canvas)
            canvas.drawColor(Color.argb(140, 7, 7, 11))
        } else {
            canvas.drawRect(0f, 0f, w, h, bgPaint)
            val orb1X = w * (0.25f + 0.08f * cos(phase))
            val orb1Y = h * (0.18f + 0.05f * sin(phase))
            orbPaint.shader = RadialGradient(
                orb1X,
                orb1Y,
                w * 0.65f,
                intArrayOf(
                    Color.argb(
                        70,
                        Color.red(theme.primaryAccent),
                        Color.green(theme.primaryAccent),
                        Color.blue(theme.primaryAccent)
                    ),
                    Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(orb1X, orb1Y, w * 0.65f, orbPaint)
        }
    }
}
