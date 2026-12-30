package com.example.data

import kotlinx.coroutines.flow.Flow
import java.util.UUID

class EqRepository(private val dao: EqPresetDao) {
    val allPresets: Flow<List<EqPresetEntity>> = dao.observeAll()

    suspend fun ensureBuiltInPresetsSeeded() {
        if (dao.countBuiltIn() == 0) {
            val entities = BuiltInPresets.all.mapIndexed { idx, seed ->
                EqPresetEntity(
                    id = seed.id,
                    name = seed.name,
                    description = seed.description,
                    bandsCsv = EqConstants.encodeBands(seed.bands),
                    preAmpDb = seed.preAmpDb,
                    bassBoost = seed.bassBoost,
                    trebleBoost = seed.trebleBoost,
                    virtualizer = seed.virtualizer,
                    limiterEnabled = seed.limiterEnabled,
                    limiterThresholdDb = seed.limiterThresholdDb,
                    reverbRoom = seed.reverbRoom.name,
                    isBuiltIn = true,
                    createdAt = idx.toLong()
                )
            }
            dao.insertAll(entities)
        }
    }

    suspend fun saveCustomPreset(
        name: String,
        description: String,
        settings: DspSettings
    ): EqPresetEntity {
        val trimmed = name.trim().ifEmpty { "Custom EQ" }
        val entity = EqPresetEntity(
            id = "custom_${UUID.randomUUID()}",
            name = trimmed,
            description = description.ifBlank { "Custom 31-band curve" },
            bandsCsv = EqConstants.encodeBands(settings.bandGainsDb),
            preAmpDb = settings.preAmpDb,
            bassBoost = settings.bassBoostStrength,
            trebleBoost = settings.trebleBoostDb,
            virtualizer = settings.virtualizerStrength,
            limiterEnabled = settings.limiterEnabled,
            limiterThresholdDb = settings.limiterThresholdDb,
            reverbRoom = settings.reverbRoom.name,
            isBuiltIn = false,
            createdAt = System.currentTimeMillis()
        )
        dao.insert(entity)
        return entity
    }

    suspend fun deleteCustomPreset(id: String) {
        dao.deleteCustom(id)
    }
}
