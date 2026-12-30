package com.example.data

object BuiltInPresets {
    val all: List<PresetSeed> = listOf(
        PresetSeed(
            id = "builtin_flat",
            name = "Flat",
            description = "Reference neutral studio response",
            bands = EqConstants.FLAT_BANDS,
            preAmpDb = 0f,
            bassBoost = 0,
            trebleBoost = 0f,
            virtualizer = 0,
            limiterEnabled = true,
            limiterThresholdDb = -1.5f,
            reverbRoom = ReverbRoom.NONE
        ),
        PresetSeed(
            id = "builtin_bass_boost",
            name = "Bass Boost",
            description = "Deep sub-bass impact with controlled mids",
            bands = listOf(
                5.5f, 6.2f, 6.8f, 6.5f, 5.8f, 5.0f, 4.2f, 3.2f,
                2.0f, 1.0f, 0.2f, -0.4f, -0.6f, -0.5f, -0.2f, 0.0f,
                0.0f, 0.2f, 0.4f, 0.5f, 0.6f, 0.8f, 1.0f, 1.2f,
                1.4f, 1.5f, 1.2f, 1.0f, 0.8f, 0.5f, 0.2f
            ),
            preAmpDb = -2.5f,
            bassBoost = 520,
            trebleBoost = 1.0f,
            virtualizer = 120,
            limiterEnabled = true,
            limiterThresholdDb = -2.5f,
            reverbRoom = ReverbRoom.NONE
        ),
        PresetSeed(
            id = "builtin_v_shaped",
            name = "V-Shaped",
            description = "Exciting punchy lows and sparkling highs",
            bands = listOf(
                5.0f, 5.5f, 5.8f, 5.2f, 4.5f, 3.8f, 2.8f, 1.8f,
                0.5f, -0.6f, -1.5f, -2.2f, -2.6f, -2.8f, -2.6f, -2.2f,
                -1.8f, -1.2f, -0.5f, 0.2f, 1.0f, 1.8f, 2.8f, 3.5f,
                4.2f, 4.8f, 5.0f, 4.6f, 4.0f, 3.2f, 2.4f
            ),
            preAmpDb = -2.0f,
            bassBoost = 380,
            trebleBoost = 2.0f,
            virtualizer = 220,
            limiterEnabled = true,
            limiterThresholdDb = -2.0f,
            reverbRoom = ReverbRoom.NONE
        ),
        PresetSeed(
            id = "builtin_cinema",
            name = "Cinema",
            description = "Rumbling LFE sub-bass & wide dialogue clarity",
            bands = listOf(
                6.0f, 6.5f, 6.2f, 5.2f, 4.0f, 2.8f, 1.8f, 1.0f,
                0.2f, -0.5f, -0.8f, -0.4f, 0.0f, 0.5f, 1.0f, 1.6f,
                2.2f, 2.8f, 3.0f, 2.6f, 2.0f, 1.5f, 1.2f, 1.4f,
                1.8f, 2.2f, 2.6f, 2.8f, 2.4f, 1.8f, 1.2f
            ),
            preAmpDb = -2.5f,
            bassBoost = 480,
            trebleBoost = 1.5f,
            virtualizer = 620,
            limiterEnabled = true,
            limiterThresholdDb = -3.0f,
            reverbRoom = ReverbRoom.MEDIUM_HALL
        ),
        PresetSeed(
            id = "builtin_vocal",
            name = "Vocal",
            description = "Forward intelligible voice & tame low rumble",
            bands = listOf(
                -4.5f, -4.0f, -3.5f, -3.0f, -2.2f, -1.5f, -0.8f, -0.4f,
                0.0f, 0.4f, 0.8f, 1.2f, 1.6f, 2.0f, 2.6f, 3.2f,
                3.8f, 4.2f, 4.4f, 4.0f, 3.6f, 3.0f, 2.4f, 1.8f,
                1.2f, 0.6f, 0.0f, -0.6f, -1.0f, -1.5f, -2.0f
            ),
            preAmpDb = 0f,
            bassBoost = 0,
            trebleBoost = 0.5f,
            virtualizer = 80,
            limiterEnabled = true,
            limiterThresholdDb = -1.5f,
            reverbRoom = ReverbRoom.SMALL_ROOM
        ),
        PresetSeed(
            id = "builtin_rock",
            name = "Rock",
            description = "Tight kick punch, crunchy guitars & crisp cymbals",
            bands = listOf(
                3.2f, 3.8f, 4.0f, 3.6f, 3.0f, 2.4f, 1.6f, 0.8f,
                0.2f, -0.4f, -1.0f, -1.2f, -0.8f, -0.2f, 0.6f, 1.4f,
                2.0f, 2.4f, 2.2f, 1.8f, 1.4f, 1.8f, 2.4f, 3.0f,
                3.4f, 3.6f, 3.2f, 2.8f, 2.2f, 1.6f, 1.0f
            ),
            preAmpDb = -1.5f,
            bassBoost = 240,
            trebleBoost = 1.2f,
            virtualizer = 180,
            limiterEnabled = true,
            limiterThresholdDb = -2.0f,
            reverbRoom = ReverbRoom.SMALL_ROOM
        ),
        PresetSeed(
            id = "builtin_pop",
            name = "Pop",
            description = "Balanced modern loudness & glossy vocal shimmer",
            bands = listOf(
                1.6f, 2.0f, 2.4f, 2.6f, 2.4f, 2.0f, 1.4f, 0.8f,
                0.2f, -0.2f, -0.4f, -0.2f, 0.2f, 0.6f, 1.0f, 1.4f,
                1.8f, 2.0f, 2.2f, 2.0f, 1.8f, 2.0f, 2.4f, 2.8f,
                3.0f, 2.8f, 2.4f, 2.0f, 1.6f, 1.2f, 0.8f
            ),
            preAmpDb = -1.0f,
            bassBoost = 200,
            trebleBoost = 1.0f,
            virtualizer = 250,
            limiterEnabled = true,
            limiterThresholdDb = -1.5f,
            reverbRoom = ReverbRoom.NONE
        ),
        PresetSeed(
            id = "builtin_electronic",
            name = "Electronic",
            description = "Club-grade sub extension & ultra-airy stereo top",
            bands = listOf(
                6.0f, 6.4f, 6.0f, 5.4f, 4.6f, 3.8f, 2.6f, 1.4f,
                0.4f, -0.6f, -1.2f, -1.6f, -1.4f, -1.0f, -0.4f, 0.0f,
                0.4f, 0.8f, 1.2f, 1.6f, 2.0f, 2.4f, 2.8f, 3.4f,
                4.0f, 4.6f, 5.0f, 5.2f, 4.6f, 3.8f, 3.0f
            ),
            preAmpDb = -3.0f,
            bassBoost = 580,
            trebleBoost = 2.0f,
            virtualizer = 420,
            limiterEnabled = true,
            limiterThresholdDb = -2.5f,
            reverbRoom = ReverbRoom.LARGE_HALL
        )
    )
}

data class PresetSeed(
    val id: String,
    val name: String,
    val description: String,
    val bands: List<Float>,
    val preAmpDb: Float,
    val bassBoost: Int,
    val trebleBoost: Float,
    val virtualizer: Int,
    val limiterEnabled: Boolean,
    val limiterThresholdDb: Float,
    val reverbRoom: ReverbRoom
)
