package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EqPresetDao {
    @Query("SELECT * FROM eq_presets ORDER BY isBuiltIn DESC, createdAt DESC")
    fun observeAll(): Flow<List<EqPresetEntity>>

    @Query("SELECT COUNT(*) FROM eq_presets WHERE isBuiltIn = 1")
    suspend fun countBuiltIn(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(presets: List<EqPresetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: EqPresetEntity)

    @Query("DELETE FROM eq_presets WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustom(id: String)
}
