package xyz.izadi.exploratu.currencies.camera

import kotlin.math.abs

/** The room a label needs on screen */
data class LabelSize(val width: Float, val height: Float)

/** Where a label is drawn, and on which side of its price */
data class LabelPlacement(val box: Box, val isAbove: Boolean)

/**
 * Finds a spot for every label: right above its own price, or under it when that spot
 * is outside the view or already has another price or label on it. When both are taken,
 * the label slides sideways along the same line until it clears the others, staying over
 * its own price so that its pointer can still reach it.
 */
object LabelPlacer {
    fun place(
        labels: List<Pair<Box, LabelSize>>,
        viewWidth: Float,
        viewHeight: Float,
        gap: Float,
        margin: Float,
        spacing: Float,
        pointerRoom: Float
    ): List<LabelPlacement> {
        val prices = labels.map { it.first }
        val taken = mutableListOf<Box>()
        val placements = arrayOfNulls<LabelPlacement>(labels.size)

        // upper prices first, so that a label gets the place right above its own price
        labels.indices.sortedBy { prices[it].top }.forEach { index ->
            val (price, size) = labels[index]
            val above = labelFor(price, size, viewWidth, gap, isAbove = true)
            val below = labelFor(price, size, viewWidth, gap, isAbove = false)
            val sides = listOf(above, below)
            val isInView: (Box) -> Boolean = { it.top >= margin && it.bottom <= viewHeight - margin }
            val hidesNoPrice: (Box) -> Boolean = { box -> prices.none { it.overlaps(box) } }
            val isFree: (Box) -> Boolean =
                { box -> hidesNoPrice(box) && taken.none { it.overlaps(box) } }

            val chosen = sides.firstOrNull { isInView(it) && isFree(it) }
                ?: sides.filter { isInView(it) }
                    .mapNotNull { slide(it, price, prices + taken, viewWidth, spacing, pointerRoom) }
                    .minByOrNull { abs(it.centerX - price.centerX) }
                ?: sides.firstOrNull { isInView(it) && hidesNoPrice(it) }
                ?: sides.firstOrNull { isInView(it) }
                ?: above.broughtIntoView(viewHeight, margin)
            taken.add(chosen)
            placements[index] = LabelPlacement(chosen, chosen.top == above.top)
        }
        return placements.map { requireNotNull(it) }
    }

    /** Whether any part of [box] is inside a view of this size */
    fun isOnScreen(box: Box, viewWidth: Float, viewHeight: Float) =
        box.right > 0f && box.left < viewWidth && box.bottom > 0f && box.top < viewHeight

    private fun labelFor(
        price: Box,
        size: LabelSize,
        viewWidth: Float,
        gap: Float,
        isAbove: Boolean
    ): Box {
        val left = (price.centerX - size.width / 2f)
            .coerceIn(0f, (viewWidth - size.width).coerceAtLeast(0f))
        val top = if (isAbove) price.top - gap - size.height else price.bottom + gap
        return Box(left, top, left + size.width, top + size.height)
    }

    // [label] moved sideways just enough to clear the [obstacles] on its line
    private fun slide(
        label: Box,
        price: Box,
        obstacles: List<Box>,
        viewWidth: Float,
        spacing: Float,
        pointerRoom: Float
    ): Box? {
        val moves = mutableListOf(0f)
        obstacles.filter { it.overlapsVertically(label) }.forEach { obstacle ->
            moves.add(obstacle.right + spacing - label.left)
            moves.add(obstacle.left - spacing - label.right)
        }
        return moves
            .map { label.movedSideways(it) }
            .filter {
                it.left >= 0f && it.right <= viewWidth
                    && obstacles.none { obstacle -> obstacle.overlaps(it) }
                    && it.left + pointerRoom <= price.right && price.left <= it.right - pointerRoom
            }
            .minByOrNull { abs(it.centerX - price.centerX) }
    }

    // the price is too close to the edges for either side: keep the label inside anyway
    private fun Box.broughtIntoView(viewHeight: Float, margin: Float): Box {
        val insideTop = top.coerceIn(margin, (viewHeight - margin - height).coerceAtLeast(margin))
        return copy(top = insideTop, bottom = insideTop + height)
    }

    private fun Box.movedSideways(by: Float) = copy(left = left + by, right = right + by)

    private fun Box.overlaps(other: Box) =
        left < other.right && other.left < right && top < other.bottom && other.top < bottom

    private fun Box.overlapsVertically(other: Box) = top < other.bottom && other.top < bottom
}
