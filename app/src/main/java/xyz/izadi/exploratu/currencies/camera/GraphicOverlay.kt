package xyz.izadi.exploratu.currencies.camera

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.View

/**
 * Draws the converted prices on top of the camera preview, each one as a label right
 * above the price it was read from.
 *
 * [showPrices] is called with the prices of every analyzed frame and keeps one label per
 * tracked price, so a label stays the same one while the camera moves. The preview fills
 * the view by cutting off the sides of the frame, which is why frame coordinates are
 * placed with a [FillCenterTransform].
 */
class GraphicOverlay(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    /** Gives the text to show for a price: its converted amount with the currency sign */
    var priceText: ((Double) -> String)? = null

    private val lock = Any()
    private val labels = HashMap<Int, OcrGraphic>()
    private val style = LabelStyle(context)
    private var frameWidth = 0f
    private var frameHeight = 0f
    private var zoomRatio = 1f

    /** Size of the frames the prices are read from, turned the way the screen is */
    fun setFrameSize(width: Int, height: Int) {
        synchronized(lock) {
            frameWidth = width.toFloat()
            frameHeight = height.toFloat()
        }
        postInvalidate()
    }

    /** Pinch-zoom of the preview; the frames the prices are read from never zoom */
    fun setZoom(zoomRatio: Float) {
        synchronized(lock) {
            this.zoomRatio = zoomRatio
        }
        postInvalidate()
    }

    fun showPrices(prices: List<TrackedPrice>) {
        synchronized(lock) {
            val shown = prices.map { it.id }.toSet()
            labels.keys.filter { it !in shown }.forEach { labels.remove(it) }
            prices.forEach { price ->
                labels[price.id]?.moveTo(price.amount, price.box)
                    ?: labels.put(price.id, OcrGraphic(price.amount, price.box))
            }
        }
        postInvalidate()
    }

    // Removes every label.
    fun clear() {
        synchronized(lock) {
            labels.clear()
        }
        postInvalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val text = priceText ?: return
        val now = System.currentTimeMillis()

        val shown = synchronized(lock) {
            if (frameWidth <= 0f || frameHeight <= 0f) return
            val transform = FillCenterTransform(
                frameWidth, frameHeight, width.toFloat(), height.toFloat(), zoomRatio
            )
            labels.values.map {
                ShownLabel(it.amount, transform.box(it.currentBox(now)), it.isMovingAt(now))
            }
        }

        // a price that has moved off the screen takes its label with it
        val onScreen = shown.filter {
            LabelPlacer.isOnScreen(it.price, width.toFloat(), (height - paddingBottom).toFloat())
        }

        val texts = onScreen.map { text(it.amount) }
        val placements = LabelPlacer.place(
            labels = onScreen.map { it.price }.zip(texts.map { style.sizeFor(it) }),
            viewWidth = width.toFloat(),
            // the bottom bar covers the bottom of the view
            viewHeight = (height - paddingBottom).toFloat(),
            gap = style.gap,
            margin = style.margin,
            spacing = style.spacing,
            pointerRoom = style.pointerRoom
        )
        onScreen.indices.forEach {
            style.draw(canvas, texts[it], onScreen[it].price, placements[it])
        }

        // keep drawing while a label is on its way to a new place
        if (shown.any { it.moving }) postInvalidateOnAnimation()
    }

    private class ShownLabel(val amount: Double, val price: Box, val moving: Boolean)
}
