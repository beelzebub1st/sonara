package com.boostofsound.app.data

/**
 * Band gains in dB for a normalized 5-band layout:
 * ~60Hz, ~230Hz, ~910Hz, ~3.6kHz, ~14kHz
 * Applied by remapping onto whatever band count the device reports.
 */
data class EqPreset(
    val id: String,
    val name: String,
    val bandGainsDb: FloatArray,
    val bassBoost: Int = 0,
    val virtualizer: Int = 0,
    val builtIn: Boolean = true
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is EqPreset) return false
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()
}

object BuiltInPresets {
    val ALL: List<EqPreset> = listOf(
        // Gentler curves — stay musical under volume boost (no harsh peaks)
        EqPreset("flat", "Flat · Clean", floatArrayOf(0f, 0f, 0f, 0f, 0f)),
        EqPreset("bass", "Bass Booster", floatArrayOf(5f, 3f, 0f, 0f, 0f), bassBoost = 400),
        EqPreset("treble", "Treble Booster", floatArrayOf(0f, 0f, 1f, 3f, 5f)),
        EqPreset("vocal", "Vocal / Podcast", floatArrayOf(-2f, 1f, 4f, 3f, 1f)),
        EqPreset("rock", "Rock", floatArrayOf(4f, 2f, -1f, 2f, 3f), bassBoost = 250),
        EqPreset("pop", "Pop", floatArrayOf(-1f, 2f, 3f, 2f, 1f)),
        EqPreset("hiphop", "Hip-Hop", floatArrayOf(5f, 3f, 0f, 1f, 2f), bassBoost = 450),
        EqPreset("edm", "EDM / Electronic", floatArrayOf(4f, 2f, 0f, 2f, 4f), bassBoost = 350, virtualizer = 250),
        EqPreset("jazz", "Jazz", floatArrayOf(2f, 1f, 0f, 2f, 2f)),
        EqPreset("classical", "Classical", floatArrayOf(3f, 1f, -1f, 2f, 4f)),
        EqPreset("rnb", "R&B / Soul", floatArrayOf(4f, 2f, 1f, 2f, 1f), bassBoost = 300),
        EqPreset("metal", "Metal", floatArrayOf(3f, 1f, 0f, 3f, 4f), bassBoost = 200),
        EqPreset("latin", "Latin", floatArrayOf(3f, 2f, 1f, 2f, 3f), virtualizer = 200),
        EqPreset("acoustic", "Acoustic", floatArrayOf(2f, 2f, 1f, 2f, 2f)),
        EqPreset("custom", "Custom", floatArrayOf(0f, 0f, 0f, 0f, 0f), builtIn = false)
    )

    fun byId(id: String): EqPreset = ALL.find { it.id == id } ?: ALL.first()
}
