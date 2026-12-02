package com.example.model

import androidx.annotation.DrawableRes
import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AddonType(val labelId: String, val badge: String) {
    ITEM("Senjata & Item", "ITEM"),
    MOB("Mob Kustom", "MOB"),
    BLOCK("Blok Dekorasi", "BLOK");

    companion object {
        fun fromRaw(raw: String): AddonType =
            entries.firstOrNull { it.name == raw } ?: ITEM
    }
}

enum class AddonColorTheme(
    val labelId: String,
    val primaryHex: Long,
    val secondaryHex: Long
) {
    EMERALD("Zamrud", 0xFF2EE59D, 0xFF0A6847),
    AMETHYST("Amethyst", 0xFFC084FC, 0xFF5B21B6),
    GOLD("Emas Forge", 0xFFFFB74D, 0xFFB45309),
    FROST("Es Kristal", 0xFF38BDF8, 0xFF0369A1),
    NETHERITE("Netherite", 0xFF94A3B8, 0xFF334155);

    companion object {
        fun fromRaw(raw: String): AddonColorTheme =
            entries.firstOrNull { it.name == raw } ?: EMERALD
    }
}

enum class RecipePreset(val labelId: String) {
    SWORD("Resep Pedang"),
    AXE("Resep Kapak"),
    PICKAXE("Resep Beliung"),
    NONE("Tanpa Resep");

    companion object {
        fun fromRaw(raw: String): RecipePreset =
            entries.firstOrNull { it.name == raw } ?: SWORD
    }
}

enum class PackCategory(val labelId: String) {
    ALL("Semua"),
    WEAPONS("Senjata"),
    MOBS("Mob & Bos"),
    FURNITURE("Furnitur"),
    SURVIVAL("Survival"),
    BIOMES("Bioma")
}

@Entity(tableName = "custom_addons")
data class CustomAddon(
    @PrimaryKey val id: String = "",
    val name: String = "",
    val description: String = "",
    val addonType: String = AddonType.ITEM.name,
    val identifier: String = "custom:emerald_blade",
    val displayName: String = "Emerald Blade",
    val versionLabel: String = "1.21.0",
    val colorTheme: String = AddonColorTheme.EMERALD.name,
    val primaryStat: Long = 12L,
    val secondaryStat: Long = 1500L,
    val tertiaryStat: Long = 1L,
    val recipePreset: String = RecipePreset.SWORD.name,
    val ingredientId: String = "minecraft:emerald",
    val exportCount: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun typeEnum(): AddonType = AddonType.fromRaw(addonType)
    fun colorEnum(): AddonColorTheme = AddonColorTheme.fromRaw(colorTheme)
    fun recipeEnum(): RecipePreset = RecipePreset.fromRaw(recipePreset)
}

@Entity(tableName = "saved_packs")
data class SavedPack(
    @PrimaryKey val packId: String = "",
    val packName: String = "",
    val category: String = "",
    val mcVersion: String = "1.21+",
    val favorite: Boolean = true,
    val exportedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class CatalogAddonPack(
    val id: String,
    val name: String,
    val author: String,
    val category: PackCategory,
    val mcVersion: String,
    val packTypeLabel: String,
    val rating: Double,
    val downloadsLabel: String,
    val sizeLabel: String,
    val summary: String,
    val description: String,
    val features: List<String>,
    val changelog: String,
    @DrawableRes val coverRes: Int,
    val blueprintType: AddonType,
    val colorTheme: AddonColorTheme,
    val sampleIdentifier: String,
    val sampleDisplayName: String,
    val sampleStatPrimary: Int,
    val sampleStatSecondary: Int,
    val sampleRecipe: RecipePreset,
    val sampleIngredient: String
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
