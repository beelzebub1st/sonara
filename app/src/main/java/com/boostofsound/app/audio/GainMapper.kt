package com.boostofsound.app.audio

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Maps the 100–200% dial to a realistic drive (0..+15 dB).
 * Extra loudness comes from compression, not raw gain — past ~15 dB a limiter
 * only adds distortion, not volume.
 */
object GainMapper {
    const val MIN_PERCENT = 100
    const val MAX_PERCENT = 200
    val BOOST_STEPS = listOf(100, 125, 150, 175, 200)

    const val MAX_DRIVE_DB = 15f

    fun clampPercent(percent: Int): Int = percent.coerceIn(MIN_PERCENT, MAX_PERCENT)

    /** 0..1 position on the dial. */
    fun intensity(percent: Int): Float =
        (clampPercent(percent) - MIN_PERCENT) / (MAX_PERCENT - MIN_PERCENT).toFloat()

    /** Concave curve: early steps are clearly audible, top end eases in. 125%≈5.5, 150%≈10, 175%≈13.4 dB. */
    fun percentToDriveDb(percent: Int): Float {
        val t = intensity(percent)
        if (t <= 0f) return 0f
        return (MAX_DRIVE_DB * (1f - (1f - t).pow(1.6f))).coerceIn(0f, MAX_DRIVE_DB)
    }

    fun percentToMillibels(percent: Int): Int = (percentToDriveDb(percent) * 100f).roundToInt()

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
        val db = percentToDriveDb(percent)
        return if (db < 0.5f) "0 dB" else "+%.0f dB".format(db)
    }

    @Deprecated("Use clampPercent", ReplaceWith("clampPercent(percent)"))
    fun clampToStep(percent: Int): Int = clampPercent(percent)
}
