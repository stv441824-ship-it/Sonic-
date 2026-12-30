package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "eq_presets")
data class EqPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val bandsCsv: String,
    val preAmpDb: Float,
    val bassBoost: Int,
    val trebleBoost: Float,
    val virtualizer: Int,
    val limiterEnabled: Boolean,
    val limiterThresholdDb: Float,
    val reverbRoom: String,
    val isBuiltIn: Boolean,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun decodedBands(): List<Float> = EqConstants.decodeBands(bandsCsv)
    fun resolvedReverb(): ReverbRoom = ReverbRoom.fromName(reverbRoom)
}
