package com.example.barometer

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import java.text.SimpleDateFormat
import java.util.*

class PressureChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var data: List<PressurePoint> = emptyList()

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4FC3F7")
        strokeWidth = 4f
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4FC3F7")
        style = Paint.Style.FILL
    }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#33FFFFFF")
        strokeWidth = 1f
        style = Paint.Style.STROKE
        pathEffect = DashPathEffect(floatArrayOf(8f, 8f), 0f)
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B0BEC5")
        textSize = 28f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#ECEFF1")
        textSize = 24f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }

    private val noDataPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#78909C")
        textSize = 36f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
    }

    private val paddingLeft = 120f
    private val paddingRight = 40f
    private val paddingTop = 30f
    private val paddingBottom = 60f

    fun setData(points: List<PressurePoint>) {
        data = points
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val chartWidth = width - paddingLeft - paddingRight
        val chartHeight = height - paddingTop - paddingBottom

        canvas.drawColor(Color.parseColor("#1A2332"))

        if (data.size < 2) {
            canvas.drawText(
                "Збір даних...",
                width / 2f,
                height / 2f,
                noDataPaint
            )
            canvas.drawText(
                "Потрібно кілька хвилин",
                width / 2f,
                height / 2f + 50f,
                noDataPaint.apply { textSize = 26f }
            )
            return
        }

        val minPressure = (data.minOf { it.pressure } - 2).coerceAtLeast(900f)
        val maxPressure = (data.maxOf { it.pressure } + 2).coerceAtMost(1100f)
        val pressureRange = (maxPressure - minPressure).coerceAtLeast(0.1f)

        val minTime = data.first().timestamp
        val maxTime = data.last().timestamp
        val timeRange = (maxTime - minTime).toFloat().coerceAtLeast(1f)

        fun toX(timestamp: Long): Float {
            return paddingLeft + (timestamp - minTime) / timeRange * chartWidth
        }

        fun toY(pressure: Float): Float {
            return paddingTop + chartHeight - (pressure - minPressure) / pressureRange * chartHeight
        }

        val gridLines = 4
        for (i in 0..gridLines) {
            val y = paddingTop + chartHeight / gridLines * i
            val pressureValue = maxPressure - pressureRange / gridLines * i
            canvas.drawLine(paddingLeft, y, paddingLeft + chartWidth, y, gridPaint)

            val label = String.format("%.0f", pressureValue)
            val rightTextPaint = Paint(textPaint).apply {
                textAlign = Paint.Align.RIGHT
            }

            canvas.drawText(label, paddingLeft - 10f, y + textPaint.textSize / 3, rightTextPaint)
        }

        val fillPath = Path()
        val linePath = Path()

        val firstX = toX(data.first().timestamp)
        val firstY = toY(data.first().pressure)

        fillPath.moveTo(firstX, paddingTop + chartHeight)
        fillPath.lineTo(firstX, firstY)
        linePath.moveTo(firstX, firstY)

        for (i in 1 until data.size) {
            val x = toX(data[i].timestamp)
            val y = toY(data[i].pressure)
            fillPath.lineTo(x, y)
            linePath.lineTo(x, y)
        }

        val lastX = toX(data.last().timestamp)
        fillPath.lineTo(lastX, paddingTop + chartHeight)
        fillPath.close()

        val gradient = LinearGradient(
            0f, paddingTop, 0f, paddingTop + chartHeight,
            Color.parseColor("#804FC3F7"),
            Color.parseColor("#004FC3F7"),
            Shader.TileMode.CLAMP
        )
        fillPaint.shader = gradient
        canvas.drawPath(fillPath, fillPaint)

        canvas.drawPath(linePath, linePaint)

        for (point in data) {
            val x = toX(point.timestamp)
            val y = toY(point.pressure)
            canvas.drawCircle(x, y, 5f, dotPaint)
        }

        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val step = (data.size / 4).coerceAtLeast(1)
        for (i in data.indices step step) {
            val x = toX(data[i].timestamp)
            val timeLabel = timeFormat.format(Date(data[i].timestamp))
            canvas.drawText(
                timeLabel,
                x,
                paddingTop + chartHeight + paddingBottom - 10f,
                textPaint.apply { textAlign = Paint.Align.CENTER }
            )
        }

        val lastPoint = data.last()
        val lastLabelX = toX(lastPoint.timestamp)
        val lastLabelY = toY(lastPoint.pressure) - 15f
        canvas.drawText(
            String.format("%.1f", lastPoint.pressure),
            lastLabelX - 5f,
            lastLabelY,
            labelPaint.apply { textAlign = Paint.Align.RIGHT }
        )
    }
}
