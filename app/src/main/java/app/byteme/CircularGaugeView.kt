package app.byteme

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

class CircularGaugeView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private val backgroundPaint = Paint().apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 20f
        isAntiAlias = true
    }

    private val progressPaint = Paint().apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 20f
        isAntiAlias = true
    }

    private val textPaint = Paint().apply {
        color = Color.BLACK
        textSize = 48f
        textAlign = Paint.Align.CENTER
    }

    private val labelPaint = Paint().apply {
        color = Color.BLACK
        textSize = 36f
        textAlign = Paint.Align.CENTER
    }

    private var progress = 0f
    private var label: String = "Label"

    fun setProgress(value: Float) {
        progress = value
        invalidate()
    }

    fun setLabel(value: String) {
        label = value
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val width = width.toFloat()
        val height = height.toFloat()
        val radius = Math.min(width, height) / 2.5f

        backgroundPaint.setColor(context.getColor(R.color.colorGray))
        progressPaint.setColor(context.getColor(R.color.colorSuccess))
        textPaint.setColor(context.getColor(R.color.colorTextPrimary))
        labelPaint.setColor(context.getColor(R.color.colorTextPrimary))
        canvas.drawCircle(width / 2, height / 2, radius, backgroundPaint)

        val rect = RectF(
            width / 2 - radius,
            height / 2 - radius,
            width / 2 + radius,
            height / 2 + radius
        )
        canvas.drawArc(rect, -90f, (progress / 100) * 360, false, progressPaint)

        canvas.drawText("%${progress.toInt()}", width / 2, height / 2, textPaint)

        canvas.drawText(label, width / 2, height / 2 + 60f, labelPaint)
    }
}
