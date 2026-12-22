package xyz.izadi.exploratu.currencies.camera

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.util.TypedValue
import kotlin.math.min

/** How a label looks, how much room it takes and how it is drawn */
class LabelStyle(context: Context) {
    private val metrics = context.resources.displayMetrics
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, TEXT_SIZE_SP, metrics)
    }
    private val shapePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BACKGROUND_COLOR }
    private val fontMetrics = textPaint.fontMetrics
    private val horizontalPadding = dp(8)
    private val verticalPadding = dp(3)
    private val cornerRadius = dp(6)
    private val pointerHeight = dp(5)
    private val pointerWidth = dp(10)

    /** Room left between a label and its price */
    val gap = dp(6)

    /** Room kept from the edges of the view */
    val margin = dp(2)

    /** Room left between two labels */
    val spacing = dp(2)

    /** At both ends of a label, the part the pointer can't reach */
    val pointerRoom = cornerRadius + pointerWidth / 2f

    private val labelHeight = fontMetrics.descent - fontMetrics.ascent + 2 * verticalPadding

    fun sizeFor(text: String) = LabelSize(
        width = textPaint.measureText(text) + 2 * horizontalPadding,
        height = labelHeight
    )

    /** Draws [text] at [placement], with a small pointer from the label to its [price] */
    fun draw(canvas: Canvas, text: String, price: Box, placement: LabelPlacement) {
        val label = placement.box
        val (tipY, baseY) = if (placement.isAbove) {
            label.bottom + pointerHeight to label.bottom
        } else {
            label.top - pointerHeight to label.top
        }
        // the pointer stays on the straight part of the edge, away from the rounded corners
        val leftmostTip = label.left + cornerRadius + pointerWidth / 2f
        val tipX = price.centerX.coerceIn(
            leftmostTip,
            (label.right - cornerRadius - pointerWidth / 2f).coerceAtLeast(leftmostTip)
        )
        // label and pointer are filled as one shape, so the see-through color doesn't overlap itself
        val shape = Path().apply {
            addRoundRect(
                label.left, label.top, label.right, label.bottom,
                min(cornerRadius, label.height / 2f), min(cornerRadius, label.height / 2f),
                Path.Direction.CW
            )
            moveTo(tipX - pointerWidth / 2f, baseY)
            lineTo(tipX, tipY)
            lineTo(tipX + pointerWidth / 2f, baseY)
            close()
        }
        canvas.drawPath(shape, shapePaint)

        val baseline = label.top + verticalPadding - fontMetrics.ascent
        canvas.drawText(text, label.left + horizontalPadding, baseline, textPaint)
    }

    private fun dp(value: Int) =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), metrics)

    private companion object {
        const val TEXT_SIZE_SP = 14f
        // dark but not fully solid, so the shelf can still be made out under a label
        const val BACKGROUND_COLOR = 0xE61A1A1A.toInt()
    }
}
