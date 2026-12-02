package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.model.CustomAddon
import com.example.model.SavedPack
import kotlinx.coroutines.flow.Flow

@Dao
interface AddonDao {
    @Query("SELECT * FROM custom_addons ORDER BY updatedAt DESC")
    fun observeCustomAddons(): Flow<List<CustomAddon>>

    @Query("SELECT * FROM saved_packs ORDER BY updatedAt DESC")
    fun observeSavedPacks(): Flow<List<SavedPack>>

    @Query("SELECT * FROM custom_addons WHERE id = :id LIMIT 1")
    suspend fun getCustomAddonById(id: String): CustomAddon?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomAddon(addon: CustomAddon)

    @Query("UPDATE custom_addons SET exportCount = exportCount + 1, updatedAt = :updatedAt WHERE id = :addonId")
    suspend fun incrementAddonExport(addonId: String, updatedAt: Long)

    @Query("DELETE FROM custom_addons WHERE id = :addonId")
    suspend fun deleteCustomAddon(addonId: String)

    @Query("SELECT * FROM saved_packs WHERE packId = :packId LIMIT 1")
    suspend fun getSavedPackById(packId: String): SavedPack?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedPack(pack: SavedPack)

    @Query("DELETE FROM saved_packs WHERE packId = :packId")
    suspend fun deleteSavedPack(packId: String)
}
