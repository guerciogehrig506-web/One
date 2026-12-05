package com.example.one.ui.stats

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.one.R

/**
 * 极简折线图：细线 + 圆点 + 低透明度网格与渐变填充。
 * points 取值 0..1，null 表示该位置无数据（断点）。
 */
class MoodChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var points: List<Float?> = emptyList()
        set(value) { field = value; invalidate() }
    var labels: List<String> = emptyList()
        set(value) { field = value; invalidate() }

    private val density = resources.displayMetrics.density
    private val accent = ContextCompat.getColor(context, R.color.accent)
    private val tertiary = ContextCompat.getColor(context, R.color.text_tertiary)

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        strokeWidth = 2 * density
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        alpha = 20 // 约 8%-12% 网格线
        strokeWidth = density
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = tertiary
        textSize = 10 * resources.displayMetrics.scaledDensity
        textAlign = Paint.Align.CENTER
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val fillPath = Path()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (points.isEmpty()) return

        val labelSpace = 22 * density
        val top = 12 * density
        val bottom = height - paddingBottom - labelSpace
        val left = paddingLeft + 12 * density
        val right = width - paddingRight - 12 * density
        if (bottom <= top || right <= left) return

        // 网格线（3 条）
        for (i in 0..2) {
            val y = top + (bottom - top) * i / 2f
            canvas.drawLine(left, y, right, y, gridPaint)
        }

        val count = points.size
        val stepX = if (count == 1) 0f else (right - left) / (count - 1)
        fun xAt(i: Int) = if (count == 1) (left + right) / 2f else left + stepX * i
        fun yAt(v: Float) = bottom - (bottom - top) * v.coerceIn(0f, 1f)

        path.reset()
        fillPath.reset()
        var segmentStartX = -1f
        var lastX = -1f
        var lastY = -1f
        var hasSegment = false

        fun closeSegment() {
            if (hasSegment) {
                fillPath.lineTo(lastX, bottom)
                fillPath.lineTo(segmentStartX, bottom)
                fillPath.close()
            }
            hasSegment = false
        }

        points.forEachIndexed { i, value ->
            if (value == null) {
                closeSegment()
                return@forEachIndexed
            }
            val x = xAt(i)
            val y = yAt(value)
            if (!hasSegment) {
                path.moveTo(x, y)
                fillPath.moveTo(x, bottom)
                fillPath.lineTo(x, y)
                segmentStartX = x
                hasSegment = true
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            lastX = x
            lastY = y
            if (i == points.lastIndex) closeSegment()
        }

        fillPaint.shader = LinearGradient(
            0f, top, 0f, bottom,
            Color.argb(70, Color.red(accent), Color.green(accent), Color.blue(accent)),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(path, linePaint)

        points.forEachIndexed { i, value ->
            if (value != null) {
                canvas.drawCircle(xAt(i), yAt(value), 3 * density, dotPaint)
            }
        }

        labels.forEachIndexed { i, label ->
            if (i < count) {
                canvas.drawText(label, xAt(i), bottom + 15 * density, textPaint)
            }
        }
    }
}
