package com.boostofsound.app.audio

import kotlin.math.roundToInt

/**
 * Very high clean ceiling for 200% (~+100 dB LE target).
 * LoudnessEnhancer soft-limits peaks — keep a single session-0 path only.
 */
object GainMapper {
    const val MIN_PERCENT = 100
    const val MAX_PERCENT = 200
    val BOOST_STEPS = listOf(100, 125, 150, 175, 200)

    /** +100 dB target at 200%. */
    private const val MAX_GAIN_MB = 10_000

    fun clampPercent(percent: Int): Int = percent.coerceIn(MIN_PERCENT, MAX_PERCENT)

    fun percentToMillibels(percent: Int): Int {
        val p = clampPercent(percent)
        if (p <= MIN_PERCENT) return 0
        val t = (p - MIN_PERCENT) / 100.0
        val shaped = t * 0.88 + (t * t) * 0.12
        return (shaped * MAX_GAIN_MB).roundToInt().coerceIn(0, MAX_GAIN_MB)
    }

    fun nextBoostStep(current: Int): Int {
        val snapped = BOOST_STEPS.minByOrNull { kotlin.math.abs(it - current) } ?: current
        val idx = BOOST_STEPS.indexOf(snapped).coerceAtLeast(0)
        return BOOST_STEPS.getOrElse(idx + 1) { BOOST_STEPS.last() }
    }

    fun previousBoostStep(current: Int): Int {
        val snapped = BOOST_STEPS.minByOrNull { kotlin.math.abs(it - current) } ?: current
        val idx = BOOST_STEPS.indexOf(snapped).let { if (it < 0) BOOST_STEPS.lastIndex else it }
        return BOOST_STEPS.getOrElse(idx - 1) { BOOST_STEPS.first() }
    }

    fun nudge(current: Int, delta: Int): Int = clampPercent(current + delta)

    fun formatDb(percent: Int): String {
        val db = percentToMillibels(percent) / 100.0
        return if (db <= 0) "0 dB" else "+%.0f dB".format(db)
    }

    @Deprecated("Use clampPercent", ReplaceWith("clampPercent(percent)"))
    fun clampToStep(percent: Int): Int = clampPercent(percent)
}
