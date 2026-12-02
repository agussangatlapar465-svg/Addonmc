package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AddonRepository
import com.example.data.CatalogData
import com.example.data.McAddonPackager
import com.example.model.AddonColorTheme
import com.example.model.AddonType
import com.example.model.CatalogAddonPack
import com.example.model.CustomAddon
import com.example.model.PackCategory
import com.example.model.RecipePreset
import com.example.model.SavedPack
import com.example.model.UiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StudioFormState(
    val editingId: String = "",
    val name: String = "Pedang Zamrud Nova",
    val description: String = "Pedang kustom bertenaga energi zamrud dengan kilau enchanted.",
    val addonType: AddonType = AddonType.ITEM,
    val identifier: String = "custom:emerald_nova_blade",
    val displayName: String = "Emerald Nova Blade",
    val colorTheme: AddonColorTheme = AddonColorTheme.EMERALD,
    val primaryStat: Int = 15,
    val secondaryStat: Int = 2000,
    val tertiaryStat: Int = 1,
    val recipePreset: RecipePreset = RecipePreset.SWORD,
    val ingredientId: String = "minecraft:emerald",
    val isSaving: Boolean = false
) {
    fun toCustomAddon(): CustomAddon = CustomAddon(
        id = editingId,
        name = name.trim(),
        description = description.trim(),
        addonType = addonType.name,
        identifier = identifier.trim().lowercase(),
        displayName = displayName.trim(),
        versionLabel = "1.21.0",
        colorTheme = colorTheme.name,
        primaryStat = primaryStat.toLong(),
        secondaryStat = secondaryStat.toLong(),
        tertiaryStat = tertiaryStat.toLong(),
        recipePreset = if (addonType == AddonType.ITEM) recipePreset.name else RecipePreset.NONE.name,
        ingredientId = ingredientId.trim().ifBlank { "minecraft:emerald" }
    )
}

class AddonViewModel(
    private val repository: AddonRepository
) : ViewModel() {

    val customAddonsState: StateFlow<UiState<List<CustomAddon>>> =
        repository.observeCustomAddons()
            .map<List<CustomAddon>, UiState<List<CustomAddon>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing custom addons", error)
                emit(UiState.Error(error.localizedMessage ?: "Gagal memuat addon kustom."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val savedPacksState: StateFlow<UiState<List<SavedPack>>> =
        repository.observeSavedPacks()
            .map<List<SavedPack>, UiState<List<SavedPack>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing saved packs", error)
                emit(UiState.Error(error.localizedMessage ?: "Gagal memuat pack tersimpan."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow(PackCategory.ALL)
    val selectedCategory: StateFlow<PackCategory> = _selectedCategory.asStateFlow()

    val filteredCatalogPacks: StateFlow<List<CatalogAddonPack>> =
        combine(_searchQuery, _selectedCategory) { query, category ->
            val q = query.trim().lowercase()
            CatalogData.packs.filter { pack ->
                val catMatch = category == PackCategory.ALL || pack.category == category
                val queryMatch = q.isEmpty() ||
                    pack.name.lowercase().contains(q) ||
                    pack.summary.lowercase().contains(q) ||
                    pack.category.labelId.lowercase().contains(q) ||
                    pack.author.lowercase().contains(q)
                catMatch && queryMatch
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CatalogData.packs
        )

    private val _studioForm = MutableStateFlow(StudioFormState())
    val studioForm: StateFlow<StudioFormState> = _studioForm.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: PackCategory) {
        _selectedCategory.value = category
    }

    fun updateStudioType(type: AddonType) {
        _studioForm.update { current ->
            val defaults = when (type) {
                AddonType.ITEM -> Triple(15, 2000, 1)
                AddonType.MOB -> Triple(80, 30, 0)
                AddonType.BLOCK -> Triple(25, 12, 30)
            }
            val defaultSlug = when (type) {
                AddonType.ITEM -> "custom:emerald_nova_blade"
                AddonType.MOB -> "custom:moss_companion"
                AddonType.BLOCK -> "custom:glow_basalt_block"
            }
            val defaultDisplay = when (type) {
                AddonType.ITEM -> "Emerald Nova Blade"
                AddonType.MOB -> "Moss Companion"
                AddonType.BLOCK -> "Glow Basalt Block"
            }
            val defaultName = when (type) {
                AddonType.ITEM -> "Pedang Zamrud Nova"
                AddonType.MOB -> "Golem Lumut Sahabat"
                AddonType.BLOCK -> "Blok Basalt Bercahaya"
            }
            if (current.editingId.isBlank()) {
                current.copy(
                    addonType = type,
                    name = defaultName,
                    identifier = defaultSlug,
                    displayName = defaultDisplay,
                    primaryStat = defaults.first,
                    secondaryStat = defaults.second,
                    tertiaryStat = defaults.third,
                    recipePreset = if (type == AddonType.ITEM) RecipePreset.SWORD else RecipePreset.NONE
                )
            } else {
                current.copy(
                    addonType = type,
                    primaryStat = defaults.first,
                    secondaryStat = defaults.second,
                    tertiaryStat = defaults.third
                )
            }
        }
    }

    fun updateStudioForm(transform: (StudioFormState) -> StudioFormState) {
        _studioForm.update(transform)
    }

    fun autoGenerateIdentifierFromName(name: String) {
        val slug = McAddonPackager.sanitizeSlug(name).ifBlank { "custom_addon" }
        _studioForm.update { it.copy(name = name.take(80), identifier = "custom:$slug") }
    }

    fun loadAddonIntoStudio(addon: CustomAddon) {
        _studioForm.value = StudioFormState(
            editingId = addon.id,
            name = addon.name,
            description = addon.description,
            addonType = addon.typeEnum(),
            identifier = addon.identifier,
            displayName = addon.displayName,
            colorTheme = addon.colorEnum(),
            primaryStat = addon.primaryStat.toInt(),
            secondaryStat = addon.secondaryStat.toInt(),
            tertiaryStat = addon.tertiaryStat.toInt(),
            recipePreset = addon.recipeEnum(),
            ingredientId = addon.ingredientId
        )
    }

    fun resetStudioForm() {
        _studioForm.value = StudioFormState()
    }

    fun saveStudioAddon() {
        val form = _studioForm.value
        val name = form.name.trim()
        val display = form.displayName.trim()
        val identifier = form.identifier.trim().lowercase()

        if (name.isEmpty()) {
            _messages.tryEmit("Nama addon tidak boleh kosong.")
            return
        }
        if (display.isEmpty()) {
            _messages.tryEmit("Nama tampilan di game tidak boleh kosong.")
            return
        }
        if (!identifier.matches(Regex("^[a-z0-9_]+:[a-z0-9_]+$"))) {
            _messages.tryEmit("Identifier harus berformat namespace:nama (contoh: custom:pedang_api).")
            return
        }

        viewModelScope.launch {
            _studioForm.update { it.copy(isSaving = true) }
            val result = repository.saveCustomAddon(form.toCustomAddon())
            _studioForm.update { it.copy(isSaving = false) }
            result.onSuccess { savedId ->
                _studioForm.update { it.copy(editingId = savedId) }
                _messages.tryEmit("Addon \"$name\" tersimpan ke koleksi!")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menyimpan addon.")
            }
        }
    }

    fun deleteCustomAddon(addon: CustomAddon) {
        viewModelScope.launch {
            val result = repository.deleteCustomAddon(addon.id)
            result.onSuccess {
                if (_studioForm.value.editingId == addon.id) {
                    resetStudioForm()
                }
                _messages.tryEmit("Addon \"${addon.name}\" dihapus.")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menghapus addon.")
            }
        }
    }

    fun incrementAddonExport(addonId: String) {
        if (addonId.isBlank()) return
        viewModelScope.launch {
            repository.incrementAddonExport(addonId)
        }
    }

    fun toggleFavoritePack(pack: CatalogAddonPack) {
        val existing = (savedPacksState.value as? UiState.Success)?.data?.firstOrNull { it.packId == pack.id }
        viewModelScope.launch {
            val result = repository.toggleFavoritePack(pack, existing)
            result.onSuccess { isFav ->
                _messages.tryEmit(
                    if (isFav) "\"${pack.name}\" disimpan ke Koleksi."
                    else "\"${pack.name}\" dihapus dari favorit."
                )
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal memperbarui bookmark.")
            }
        }
    }

    fun recordPackExport(pack: CatalogAddonPack) {
        val existing = (savedPacksState.value as? UiState.Success)?.data?.firstOrNull { it.packId == pack.id }
        viewModelScope.launch {
            repository.recordPackExport(pack, existing)
        }
    }

    fun removeSavedPack(packId: String) {
        viewModelScope.launch {
            val result = repository.removeSavedPack(packId)
            result.onSuccess {
                _messages.tryEmit("Pack dihapus dari koleksi.")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menghapus pack dari koleksi.")
            }
        }
    }

    fun emitMessage(message: String) {
        _messages.tryEmit(message)
    }

    private companion object {
        const val TAG = "AddonVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
