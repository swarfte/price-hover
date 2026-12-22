package xyz.izadi.exploratu.currencies.camera

import kotlin.math.hypot
import kotlin.math.max

/**
 * Follows the prices of consecutive camera frames so that what is shown stays put:
 *
 *  - a price is matched by where it is, not by its value: shelves have repeated prices
 *  - it only shows up once it has been read in more than one frame
 *  - a value that differs has to be read twice in a row before it replaces the shown one,
 *    so a single misreading doesn't change it
 *  - it stays for a while after it stops being read, so it doesn't blink while the
 *    recognition skips it
 */
class PriceTracker(
    private val framesToShow: Int = FRAMES_TO_SHOW,
    private val framesToChangeValue: Int = FRAMES_TO_CHANGE_VALUE,
    private val keepAliveMs: Long = KEEP_ALIVE_MS
) {
    private class Track(
        val id: Int,
        var amount: Double,
        var box: Box,
        var timesRead: Int,
        var lastReadAtMs: Long
    ) {
        // the last value that differed from [amount], and how many times in a row it was read
        var candidate: Double? = null
        var candidateTimes: Int = 0
    }

    private val tracks = mutableListOf<Track>()
    private var lastId = 0

    /** Feeds the [prices] of a new frame, [frameWidth] wide, read at [nowMs] */
    fun update(prices: List<Price>, frameWidth: Float, nowMs: Long): List<TrackedPrice> {
        tracks.removeAll { nowMs - it.lastReadAtMs > keepAliveMs }

        // closest pairs go first; a price with another value only matches once nothing
        // closer reads the same
        val pairings = tracks.flatMap { track ->
            prices.indices.mapNotNull { index ->
                val distance = distance(track.box, prices[index].box)
                val reach = reach(track.box, frameWidth)
                if (distance > reach) {
                    null
                } else {
                    Pairing(
                        track,
                        index,
                        distance + if (track.amount == prices[index].amount) 0f else reach
                    )
                }
            }
        }.sortedBy { it.cost }

        val usedTracks = HashSet<Track>()
        val usedPrices = HashSet<Int>()
        for (pairing in pairings) {
            if (pairing.track in usedTracks || pairing.price in usedPrices) continue
            usedTracks.add(pairing.track)
            usedPrices.add(pairing.price)
            pairing.track.follow(prices[pairing.price], nowMs)
        }

        prices.forEachIndexed { index, price ->
            if (index !in usedPrices) {
                tracks.add(Track(lastId++, price.amount, price.box, 1, nowMs))
            }
        }

        return tracks
            .filter { it.timesRead >= framesToShow }
            .map { TrackedPrice(it.id, it.amount, it.box) }
    }

    fun clear() = tracks.clear()

    private fun Track.follow(price: Price, nowMs: Long) {
        lastReadAtMs = nowMs
        timesRead++
        // follow the new place halfway, which smooths out the jitter of the recognition
        box = Box(
            left = box.left + (price.box.left - box.left) * FOLLOW,
            top = box.top + (price.box.top - box.top) * FOLLOW,
            right = box.right + (price.box.right - box.right) * FOLLOW,
            bottom = box.bottom + (price.box.bottom - box.bottom) * FOLLOW
        )
        when (price.amount) {
            amount -> {
                candidate = null
                candidateTimes = 0
            }
            candidate -> if (++candidateTimes >= framesToChangeValue) {
                amount = price.amount
                candidate = null
            }
            else -> {
                candidate = price.amount
                candidateTimes = 1
            }
        }
    }

    private class Pairing(val track: Track, val price: Int, val cost: Float)

    private companion object {
        // share of the way towards the place the price was read at
        const val FOLLOW = 0.5f
        // how far away a price may be read from one frame to the next
        const val REACH = 0.08f
        const val REACH_HEIGHTS = 2.5f
        const val FRAMES_TO_SHOW = 2
        const val FRAMES_TO_CHANGE_VALUE = 2
        // three frames, so a single recognition that misses a price doesn't make it blink
        const val KEEP_ALIVE_MS = 1500L

        fun distance(a: Box, b: Box) =
            hypot(a.centerX - b.centerX, a.centerY - b.centerY).toFloat()

        fun reach(box: Box, frameWidth: Float) =
            max(frameWidth * REACH, box.height * REACH_HEIGHTS)
    }
}
