package com.example.data

import android.content.Context
import com.example.model.CatalogAddonPack
import com.example.model.CustomAddon
import com.example.model.SavedPack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class AddonRepository(
    private val dao: AddonDao
) {
    constructor(context: Context) : this(
        AppDatabase.getInstance(context.applicationContext).addonDao()
    )

    fun observeCustomAddons(): Flow<List<CustomAddon>> = dao.observeCustomAddons()

    fun observeSavedPacks(): Flow<List<SavedPack>> = dao.observeSavedPacks()

    suspend fun saveCustomAddon(addon: CustomAddon): Result<String> {
        return try {
            val trimmedName = addon.name.trim().take(80)
            val trimmedDesc = addon.description.trim().take(300)
            val trimmedDisplay = addon.displayName.trim().take(64)
            val cleanIdentifier = addon.identifier.trim().lowercase().take(64)
            require(trimmedName.isNotEmpty()) { "Nama addon tidak boleh kosong." }
            require(trimmedDisplay.isNotEmpty()) { "Nama tampilan in-game tidak boleh kosong." }
            require(cleanIdentifier.matches(Regex("^[a-z0-9_]+:[a-z0-9_]+$"))) {
                "Format identifier harus namespace:nama (huruf kecil, angka, garis bawah)."
            }

            val now = System.currentTimeMillis()
            val targetId = addon.id.ifBlank { UUID.randomUUID().toString() }
            val existing = if (addon.id.isNotBlank()) dao.getCustomAddonById(addon.id) else null

            val entity = CustomAddon(
                id = targetId,
                name = trimmedName,
                description = trimmedDesc,
                addonType = addon.typeEnum().name,
                identifier = cleanIdentifier,
                displayName = trimmedDisplay,
                versionLabel = addon.versionLabel.ifBlank { "1.21.0" }.take(20),
                colorTheme = addon.colorEnum().name,
                primaryStat = addon.primaryStat.coerceIn(1L, 5000L),
                secondaryStat = addon.secondaryStat.coerceIn(0L, 5000L),
                tertiaryStat = addon.tertiaryStat.coerceIn(0L, 100L),
                recipePreset = addon.recipeEnum().name,
                ingredientId = addon.ingredientId.trim().take(48),
                exportCount = existing?.exportCount ?: addon.exportCount,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
            dao.upsertCustomAddon(entity)
            Result.success(targetId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun incrementAddonExport(addonId: String): Result<Unit> {
        return try {
            require(addonId.isNotBlank()) { "ID addon kosong." }
            dao.incrementAddonExport(addonId, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteCustomAddon(addonId: String): Result<Unit> {
        return try {
            require(addonId.isNotBlank()) { "ID addon kosong." }
            dao.deleteCustomAddon(addonId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleFavoritePack(pack: CatalogAddonPack, existing: SavedPack?): Result<Boolean> {
        return try {
            val now = System.currentTimeMillis()
            val current = existing ?: dao.getSavedPackById(pack.id)
            if (current == null) {
                dao.upsertSavedPack(
                    SavedPack(
                        packId = pack.id,
                        packName = pack.name.take(80),
                        category = pack.category.labelId.take(32),
                        mcVersion = pack.mcVersion.take(20),
                        favorite = true,
                        exportedAt = null,
                        createdAt = now,
                        updatedAt = now
                    )
                )
                Result.success(true)
            } else {
                val nextFav = !current.favorite
                dao.upsertSavedPack(
                    current.copy(
                        packName = pack.name.take(80),
                        category = pack.category.labelId.take(32),
                        mcVersion = pack.mcVersion.take(20),
                        favorite = nextFav,
                        updatedAt = now
                    )
                )
                Result.success(nextFav)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordPackExport(pack: CatalogAddonPack, existing: SavedPack?): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            val current = existing ?: dao.getSavedPackById(pack.id)
            if (current == null) {
                dao.upsertSavedPack(
                    SavedPack(
                        packId = pack.id,
                        packName = pack.name.take(80),
                        category = pack.category.labelId.take(32),
                        mcVersion = pack.mcVersion.take(20),
                        favorite = false,
                        exportedAt = now,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            } else {
                dao.upsertSavedPack(
                    current.copy(
                        packName = pack.name.take(80),
                        category = pack.category.labelId.take(32),
                        mcVersion = pack.mcVersion.take(20),
                        exportedAt = now,
                        updatedAt = now
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeSavedPack(packId: String): Result<Unit> {
        return try {
            require(packId.isNotBlank()) { "ID pack kosong." }
            dao.deleteSavedPack(packId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
