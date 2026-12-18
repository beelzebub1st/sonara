package com.boostofsound.app.audio

import android.media.audiofx.DynamicsProcessing
import android.os.Build
import androidx.annotation.RequiresApi
import kotlin.math.abs

/**
 * One DynamicsProcessing effect on the global mix (session 0):
 * input gain → 5-band tone EQ → 4-band compressor → stereo-linked limiter.
 * Loudness comes from the compressor raising density; the limiter only catches
 * transients, so it never runs hard enough to crackle.
 */
@RequiresApi(Build.VERSION_CODES.P)
class DynamicsEngine private constructor(private val dp: DynamicsProcessing) {
    var appliedDriveDb = 0f
        private set
    private var mbcIntensity = -1f

    val hasControl: Boolean
        get() = try {
            dp.hasControl()
        } catch (_: Exception) {
            false
        }

    var enabled: Boolean
        get() = dp.enabled
        set(value) {
            if (dp.enabled != value) dp.enabled = value
        }

    fun setDrive(db: Float) {
        val k = (db / GainMapper.MAX_DRIVE_DB).coerceIn(0f, 1f)
        // Compressor follows drive so it is already holding peaks when the gain arrives
        if (db > appliedDriveDb) updateMbc(k)
        dp.setInputGainAllChannelsTo(db)
        if (db <= appliedDriveDb) updateMbc(k)
        appliedDriveDb = db
    }

    private fun updateMbc(k: Float) {
        if (abs(k - mbcIntensity) < MBC_STEP && !(k == 0f && mbcIntensity != 0f)) return
        for (i in 0 until MBC_BANDS) {
            dp.setMbcBandAllChannelsTo(i, mbcBand(i, k))
        }
        mbcIntensity = k
    }

    fun setTone(bandsDb: List<Float>?) {
        for (i in 0 until TONE_BANDS) {
            val gain = bandsDb?.getOrNull(i)?.coerceIn(-MAX_TONE_DB, MAX_TONE_DB) ?: 0f
            dp.setPreEqBandAllChannelsTo(i, DynamicsProcessing.EqBand(true, TONE_CUTOFFS[i], gain))
        }
    }

    fun release() {
        try {
            dp.enabled = false
        } catch (_: Exception) {
        }
        try {
            dp.release()
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val PRIORITY = 1000
        private const val CHANNELS = 2
        private const val FRAME_MS = 10f

        const val TONE_BANDS = 5
        private const val MAX_TONE_DB = 12f
        // Upper edges between the 60 / 230 / 910 / 3.6k / 14k preset centres
        private val TONE_CUTOFFS = floatArrayOf(120f, 460f, 1800f, 7000f, 24000f)

        private const val MBC_BANDS = 4
        private const val MBC_STEP = 0.04f
        private val MBC_CUTOFFS = floatArrayOf(160f, 2500f, 6000f, 24000f)
        // Slow on bass (no waveform ripple), fast on treble (catches top-note transients)
        private val MBC_ATTACK_MS = floatArrayOf(20f, 8f, 4f, 2f)
        private val MBC_RELEASE_MS = floatArrayOf(200f, 120f, 80f, 60f)
        private val MBC_RATIO_EXTRA = floatArrayOf(1.5f, 2.0f, 2.5f, 3.0f)
        private val MBC_THRESHOLD_DB = floatArrayOf(-12f, -10f, -12f, -16f)
        private val MBC_KNEE_DB = floatArrayOf(10f, 8f, 8f, 8f)
        private const val TREBLE_TRIM_DB = 1.5f

        private const val LIMITER_ATTACK_MS = 1f
        private const val LIMITER_RELEASE_MS = 80f
        private const val LIMITER_RATIO = 10f
        private const val LIMITER_THRESHOLD_DB = -1f

        fun create(): DynamicsEngine {
            val eq = DynamicsProcessing.Eq(true, true, TONE_BANDS)
            for (i in 0 until TONE_BANDS) {
                eq.setBand(i, DynamicsProcessing.EqBand(true, TONE_CUTOFFS[i], 0f))
            }
            val mbc = DynamicsProcessing.Mbc(true, true, MBC_BANDS)
            for (i in 0 until MBC_BANDS) {
                mbc.setBand(i, mbcBand(i, 0f))
            }
            val config = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                CHANNELS,
                true, TONE_BANDS,
                true, MBC_BANDS,
                false, 0,
                true
            )
                .setPreferredFrameDuration(FRAME_MS)
                .setInputGainAllChannelsTo(0f)
                .setPreEqAllChannelsTo(eq)
                .setMbcAllChannelsTo(mbc)
                .setLimiterAllChannelsTo(limiter())
                .build()
            val dp = DynamicsProcessing(PRIORITY, 0, config)
            return DynamicsEngine(dp).also { it.mbcIntensity = 0f }
        }

        /** Bands must stay enabled — a disabled MBC band is muted, not bypassed. */
        private fun mbcBand(i: Int, k: Float) = DynamicsProcessing.MbcBand(
            true,
            MBC_CUTOFFS[i],
            MBC_ATTACK_MS[i],
            MBC_RELEASE_MS[i],
            1f + MBC_RATIO_EXTRA[i] * k,
            MBC_THRESHOLD_DB[i],
            MBC_KNEE_DB[i],
            -90f,
            1f,
            0f,
            if (i == MBC_BANDS - 1) -TREBLE_TRIM_DB * k else 0f
        )

        private fun limiter() = DynamicsProcessing.Limiter(
            true,
            true,
            0,
            LIMITER_ATTACK_MS,
            LIMITER_RELEASE_MS,
            LIMITER_RATIO,
            LIMITER_THRESHOLD_DB,
            0f
        )
    }
}
