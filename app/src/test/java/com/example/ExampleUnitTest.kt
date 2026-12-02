package com.example

import com.example.data.AddonDao
import com.example.data.AddonRepository
import com.example.data.CatalogData
import com.example.data.McAddonPackager
import com.example.model.CustomAddon
import com.example.model.SavedPack
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class InMemoryAddonDao : AddonDao {
    private val addons = MutableStateFlow<Map<String, CustomAddon>>(emptyMap())
    private val savedPacks = MutableStateFlow<Map<String, SavedPack>>(emptyMap())

    override fun observeCustomAddons(): Flow<List<CustomAddon>> =
        addons.map { map -> map.values.sortedByDescending { it.updatedAt } }

    override fun observeSavedPacks(): Flow<List<SavedPack>> =
        savedPacks.map { map -> map.values.sortedByDescending { it.updatedAt } }

    override suspend fun getCustomAddonById(id: String): CustomAddon? = addons.value[id]

    override suspend fun upsertCustomAddon(addon: CustomAddon) {
        addons.value = addons.value + (addon.id to addon)
    }

    override suspend fun incrementAddonExport(addonId: String, updatedAt: Long) {
        val current = addons.value[addonId] ?: return
        addons.value = addons.value + (addonId to current.copy(exportCount = current.exportCount + 1, updatedAt = updatedAt))
    }

    override suspend fun deleteCustomAddon(addonId: String) {
        addons.value = addons.value - addonId
    }

    override suspend fun getSavedPackById(packId: String): SavedPack? = savedPacks.value[packId]

    override suspend fun upsertSavedPack(pack: SavedPack) {
        savedPacks.value = savedPacks.value + (pack.packId to pack)
    }

    override suspend fun deleteSavedPack(packId: String) {
        savedPacks.value = savedPacks.value - packId
    }
}

class ExampleUnitTest {
    @Test
    fun `repository saves, increments export, and deletes custom addon`() = runTest {
        val repo = AddonRepository(InMemoryAddonDao())
        val saveResult = repo.saveCustomAddon(
            CustomAddon(
                name = "Pedang Obsidian",
                displayName = "Obsidian Blade",
                identifier = "custom:obsidian_blade",
                primaryStat = 18L,
                secondaryStat = 2400L
            )
        )
        assertTrue(saveResult.isSuccess)
        val savedId = saveResult.getOrThrow()

        val listAfterSave = repo.observeCustomAddons().first()
        assertEquals(1, listAfterSave.size)
        assertEquals("Pedang Obsidian", listAfterSave.first().name)

        repo.incrementAddonExport(savedId)
        assertEquals(1L, repo.observeCustomAddons().first().first().exportCount)

        repo.deleteCustomAddon(savedId)
        assertTrue(repo.observeCustomAddons().first().isEmpty())
    }

    @Test
    fun `repository rejects invalid identifier format`() = runTest {
        val repo = AddonRepository(InMemoryAddonDao())
        val result = repo.saveCustomAddon(
            CustomAddon(
                name = "Bad Addon",
                displayName = "Bad Addon",
                identifier = "invalid identifier"
            )
        )
        assertTrue(result.isFailure)
    }

    @Test
    fun `repository toggles favorite catalog pack`() = runTest {
        val repo = AddonRepository(InMemoryAddonDao())
        val pack = CatalogData.packs.first()

        val firstToggle = repo.toggleFavoritePack(pack, null)
        assertTrue(firstToggle.getOrThrow())
        val saved = repo.observeSavedPacks().first().first()
        assertTrue(saved.favorite)

        val secondToggle = repo.toggleFavoritePack(pack, saved)
        assertFalse(secondToggle.getOrThrow())
    }

    @Test
    fun `packager converts catalog pack and sanitizes slug`() {
        val pack = CatalogData.packs.first()
        val blueprint = McAddonPackager.fromCatalogPack(pack)
        assertEquals(pack.sampleIdentifier, blueprint.identifier)
        assertEquals("emerald_nova_blade", McAddonPackager.sanitizeSlug("Emerald Nova Blade!"))
    }
}
