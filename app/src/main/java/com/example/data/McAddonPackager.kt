package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.model.AddonColorTheme
import com.example.model.AddonType
import com.example.model.CatalogAddonPack
import com.example.model.CustomAddon
import com.example.model.RecipePreset
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class AddonPackagePreview(
    val bpManifestJson: String,
    val rpManifestJson: String,
    val componentJson: String,
    val recipeJson: String?
)

object McAddonPackager {

    fun fromCatalogPack(pack: CatalogAddonPack): CustomAddon = CustomAddon(
        id = pack.id,
        name = pack.name,
        description = pack.summary,
        addonType = pack.blueprintType.name,
        identifier = pack.sampleIdentifier,
        displayName = pack.sampleDisplayName,
        versionLabel = "1.21.0",
        colorTheme = pack.colorTheme.name,
        primaryStat = pack.sampleStatPrimary.toLong(),
        secondaryStat = pack.sampleStatSecondary.toLong(),
        tertiaryStat = if (pack.blueprintType == AddonType.ITEM) 1L else 20L,
        recipePreset = pack.sampleRecipe.name,
        ingredientId = pack.sampleIngredient
    )

    fun exportToCacheUri(context: Context, addon: CustomAddon): Uri {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = sanitizeSlug(addon.name).ifBlank { "addon_craft" }
        val targetFile = File(exportDir, "$safeName.mcaddon")
        FileOutputStream(targetFile).use { fos ->
            writeMcAddonArchive(addon, fos)
        }
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            targetFile
        )
    }

    fun writeMcAddonArchive(addon: CustomAddon, outputStream: OutputStream) {
        val slug = sanitizeSlug(addon.identifier.substringAfter(':', addon.name)).ifBlank { "custom_item" }
        val namespace = sanitizeSlug(addon.identifier.substringBefore(':', "custom")).ifBlank { "custom" }
        val fullId = "$namespace:$slug"

        val bpHeaderUuid = deterministicUuid("bp-header-${addon.name}-$fullId")
        val bpModuleUuid = deterministicUuid("bp-module-${addon.name}-$fullId")
        val rpHeaderUuid = deterministicUuid("rp-header-${addon.name}-$fullId")
        val rpModuleUuid = deterministicUuid("rp-module-${addon.name}-$fullId")

        val bpManifest = buildManifestJson(
            name = "${addon.name} [BP]",
            description = addon.description.ifBlank { "Dibuat dengan AddonCraft" },
            headerUuid = bpHeaderUuid,
            moduleUuid = bpModuleUuid,
            moduleType = "data",
            dependencyUuid = rpHeaderUuid
        )
        val rpManifest = buildManifestJson(
            name = "${addon.name} [RP]",
            description = "${addon.displayName} Resource Pack",
            headerUuid = rpHeaderUuid,
            moduleUuid = rpModuleUuid,
            moduleType = "resources",
            dependencyUuid = null
        )

        val packIconBytes = renderPackIconPng(addon.typeEnum(), addon.colorEnum())
        val textureBytes = renderSpritePng(addon.typeEnum(), addon.colorEnum(), addon.recipeEnum())

        ZipOutputStream(outputStream).use { zip ->
            val bpPrefix = "behavior_pack/"
            val rpPrefix = "resource_pack/"

            putTextEntry(zip, "${bpPrefix}manifest.json", bpManifest)
            putBytesEntry(zip, "${bpPrefix}pack_icon.png", packIconBytes)

            putTextEntry(zip, "${rpPrefix}manifest.json", rpManifest)
            putBytesEntry(zip, "${rpPrefix}pack_icon.png", packIconBytes)

            when (addon.typeEnum()) {
                AddonType.ITEM -> {
                    val itemJson = buildItemJson(addon, fullId, slug)
                    putTextEntry(zip, "${bpPrefix}items/$slug.json", itemJson)

                    if (addon.recipeEnum() != RecipePreset.NONE) {
                        val recipeJson = buildRecipeJson(addon, fullId, slug)
                        putTextEntry(zip, "${bpPrefix}recipes/${slug}_recipe.json", recipeJson)
                    }

                    putTextEntry(zip, "${rpPrefix}textures/item_texture.json", buildItemTextureJson(slug))
                    putBytesEntry(zip, "${rpPrefix}textures/items/$slug.png", textureBytes)
                    putTextEntry(zip, "${rpPrefix}texts/en_US.lang", "item.$fullId.name=${addon.displayName}\n")
                    putTextEntry(zip, "${rpPrefix}texts/id_ID.lang", "item.$fullId.name=${addon.displayName}\n")
                }

                AddonType.MOB -> {
                    val entityJson = buildEntityJson(addon, fullId)
                    putTextEntry(zip, "${bpPrefix}entities/$slug.json", entityJson)
                    putTextEntry(zip, "${rpPrefix}texts/en_US.lang", "entity.$fullId.name=${addon.displayName}\n")
                    putTextEntry(zip, "${rpPrefix}texts/id_ID.lang", "entity.$fullId.name=${addon.displayName}\n")
                }

                AddonType.BLOCK -> {
                    val blockJson = buildBlockJson(addon, fullId, slug)
                    putTextEntry(zip, "${bpPrefix}blocks/$slug.json", blockJson)
                    putTextEntry(zip, "${rpPrefix}textures/terrain_texture.json", buildTerrainTextureJson(slug))
                    putBytesEntry(zip, "${rpPrefix}textures/blocks/$slug.png", textureBytes)
                    putTextEntry(zip, "${rpPrefix}texts/en_US.lang", "tile.$fullId.name=${addon.displayName}\n")
                    putTextEntry(zip, "${rpPrefix}texts/id_ID.lang", "tile.$fullId.name=${addon.displayName}\n")
                }
            }
        }
    }

    fun buildPreview(addon: CustomAddon): AddonPackagePreview {
        val slug = sanitizeSlug(addon.identifier.substringAfter(':', addon.name)).ifBlank { "custom_item" }
        val namespace = sanitizeSlug(addon.identifier.substringBefore(':', "custom")).ifBlank { "custom" }
        val fullId = "$namespace:$slug"

        val bpHeaderUuid = deterministicUuid("bp-header-${addon.name}-$fullId")
        val bpModuleUuid = deterministicUuid("bp-module-${addon.name}-$fullId")
        val rpHeaderUuid = deterministicUuid("rp-header-${addon.name}-$fullId")
        val rpModuleUuid = deterministicUuid("rp-module-${addon.name}-$fullId")

        val bpManifest = buildManifestJson(
            name = "${addon.name} [BP]",
            description = addon.description.ifBlank { "Dibuat dengan AddonCraft" },
            headerUuid = bpHeaderUuid,
            moduleUuid = bpModuleUuid,
            moduleType = "data",
            dependencyUuid = rpHeaderUuid
        )
        val rpManifest = buildManifestJson(
            name = "${addon.name} [RP]",
            description = "${addon.displayName} Resource Pack",
            headerUuid = rpHeaderUuid,
            moduleUuid = rpModuleUuid,
            moduleType = "resources",
            dependencyUuid = null
        )

        val componentJson = when (addon.typeEnum()) {
            AddonType.ITEM -> buildItemJson(addon, fullId, slug)
            AddonType.MOB -> buildEntityJson(addon, fullId)
            AddonType.BLOCK -> buildBlockJson(addon, fullId, slug)
        }
        val recipeJson = if (addon.typeEnum() == AddonType.ITEM && addon.recipeEnum() != RecipePreset.NONE) {
            buildRecipeJson(addon, fullId, slug)
        } else {
            null
        }
        return AddonPackagePreview(
            bpManifestJson = bpManifest,
            rpManifestJson = rpManifest,
            componentJson = componentJson,
            recipeJson = recipeJson
        )
    }

    private fun buildManifestJson(
        name: String,
        description: String,
        headerUuid: String,
        moduleUuid: String,
        moduleType: String,
        dependencyUuid: String?
    ): String {
        val versionArr = JSONArray().put(1).put(0).put(0)
        val minEngineArr = JSONArray().put(1).put(21).put(0)

        val header = JSONObject().apply {
            put("name", name)
            put("description", description)
            put("uuid", headerUuid)
            put("version", versionArr)
            put("min_engine_version", minEngineArr)
        }

        val module = JSONObject().apply {
            put("type", moduleType)
            put("uuid", moduleUuid)
            put("version", JSONArray().put(1).put(0).put(0))
        }

        val root = JSONObject().apply {
            put("format_version", 2)
            put("header", header)
            put("modules", JSONArray().put(module))
            if (dependencyUuid != null) {
                val dep = JSONObject().apply {
                    put("uuid", dependencyUuid)
                    put("version", JSONArray().put(1).put(0).put(0))
                }
                put("dependencies", JSONArray().put(dep))
            }
        }
        return root.toString(2)
    }

    private fun buildItemJson(addon: CustomAddon, fullId: String, slug: String): String {
        val damage = addon.primaryStat.coerceIn(1L, 250L).toInt()
        val durability = addon.secondaryStat.coerceIn(16L, 5000L).toInt()
        val foil = addon.tertiaryStat > 0L

        val components = JSONObject().apply {
            put("minecraft:icon", slug)
            put("minecraft:display_name", JSONObject().put("value", addon.displayName))
            put("minecraft:max_stack_size", 1)
            put("minecraft:hand_equipped", true)
            put("minecraft:damage", JSONObject().put("value", damage))
            put("minecraft:durability", JSONObject().put("max_durability", durability))
            if (foil) {
                put("minecraft:glint", true)
            }
        }

        val itemObj = JSONObject().apply {
            put(
                "description",
                JSONObject().apply {
                    put("identifier", fullId)
                    put(
                        "menu_category",
                        JSONObject().put("category", "equipment")
                    )
                }
            )
            put("components", components)
        }

        return JSONObject().apply {
            put("format_version", "1.21.0")
            put("minecraft:item", itemObj)
        }.toString(2)
    }

    private fun buildRecipeJson(addon: CustomAddon, fullId: String, slug: String): String {
        val pattern = when (addon.recipeEnum()) {
            RecipePreset.SWORD -> JSONArray().put(" X ").put(" X ").put(" S ")
            RecipePreset.AXE -> JSONArray().put("XX ").put("XS ").put(" S ")
            RecipePreset.PICKAXE -> JSONArray().put("XXX").put(" S ").put(" S ")
            RecipePreset.NONE -> JSONArray().put(" X ")
        }
        val ingredient = addon.ingredientId.ifBlank { "minecraft:emerald" }
        val keyObj = JSONObject().apply {
            put("X", JSONObject().put("item", ingredient))
            put("S", JSONObject().put("item", "minecraft:stick"))
        }

        val recipeBody = JSONObject().apply {
            put("description", JSONObject().put("identifier", "${fullId}_recipe"))
            put("tags", JSONArray().put("crafting_table"))
            put("pattern", pattern)
            put("key", keyObj)
            put("unlock", JSONArray().put(JSONObject().put("item", ingredient)))
            put("result", JSONObject().put("item", fullId))
        }

        return JSONObject().apply {
            put("format_version", "1.20.10")
            put("minecraft:recipe_shaped", recipeBody)
        }.toString(2)
    }

    private fun buildEntityJson(addon: CustomAddon, fullId: String): String {
        val health = addon.primaryStat.coerceIn(10L, 1000L).toInt()
        val speed = (addon.secondaryStat.coerceIn(10L, 80L) / 100.0)
        val behaviorTier = addon.tertiaryStat.toInt() // 0=Friendly, 1=Neutral, 2=Hostile

        val components = JSONObject().apply {
            put("minecraft:type_family", JSONObject().put("family", JSONArray().put("mob").put("addoncraft")))
            put("minecraft:health", JSONObject().put("value", health).put("max", health))
            put("minecraft:movement", JSONObject().put("value", speed))
            put("minecraft:movement.basic", JSONObject())
            put("minecraft:navigation.walk", JSONObject().put("can_path_over_water", true))
            put("minecraft:collision_box", JSONObject().put("width", 0.9).put("height", 1.8))
            put("minecraft:physics", JSONObject())
            put("minecraft:pushable", JSONObject().put("is_pushable", true).put("is_pushable_by_piston", true))
            put("minecraft:behavior.random_stroll", JSONObject().put("priority", 6).put("speed_multiplier", 1.0))
            put("minecraft:behavior.look_at_player", JSONObject().put("priority", 7).put("look_distance", 8.0))
            if (behaviorTier >= 1) {
                put("minecraft:attack", JSONObject().put("damage", 6))
                put("minecraft:behavior.melee_attack", JSONObject().put("priority", 3).put("speed_multiplier", 1.2))
            }
            if (behaviorTier == 2) {
                put(
                    "minecraft:behavior.nearest_attackable_target",
                    JSONObject().apply {
                        put("priority", 2)
                        put(
                            "entity_types",
                            JSONArray().put(
                                JSONObject().apply {
                                    put("filters", JSONObject().put("test", "is_family").put("subject", "other").put("value", "player"))
                                    put("max_dist", 16)
                                }
                            )
                        )
                    }
                )
            }
        }

        val entityObj = JSONObject().apply {
            put(
                "description",
                JSONObject().apply {
                    put("identifier", fullId)
                    put("is_spawnable", true)
                    put("is_summonable", true)
                    put("is_experimental", false)
                }
            )
            put("components", components)
        }

        return JSONObject().apply {
            put("format_version", "1.21.0")
            put("minecraft:entity", entityObj)
        }.toString(2)
    }

    private fun buildBlockJson(addon: CustomAddon, fullId: String, slug: String): String {
        val hardness = (addon.primaryStat.coerceIn(5L, 500L) / 10.0)
        val lightLevel = addon.secondaryStat.coerceIn(0L, 15L).toInt()
        val resistance = addon.tertiaryStat.coerceIn(1L, 100L).toDouble()
        val mapColorHex = String.format("#%06X", (addon.colorEnum().primaryHex and 0xFFFFFFL))

        val components = JSONObject().apply {
            put("minecraft:destructible_by_mining", JSONObject().put("seconds_to_destroy", hardness))
            put("minecraft:destructible_by_explosion", JSONObject().put("explosion_resistance", resistance))
            put("minecraft:light_emission", lightLevel)
            put("minecraft:map_color", mapColorHex)
            put(
                "minecraft:material_instances",
                JSONObject().put(
                    "*",
                    JSONObject().apply {
                        put("texture", slug)
                        put("render_method", "opaque")
                    }
                )
            )
        }

        val blockObj = JSONObject().apply {
            put(
                "description",
                JSONObject().apply {
                    put("identifier", fullId)
                    put("menu_category", JSONObject().put("category", "construction"))
                }
            )
            put("components", components)
        }

        return JSONObject().apply {
            put("format_version", "1.21.0")
            put("minecraft:block", blockObj)
        }.toString(2)
    }

    private fun buildItemTextureJson(slug: String): String {
        val textureData = JSONObject().put(
            slug,
            JSONObject().put("textures", "textures/items/$slug")
        )
        return JSONObject().apply {
            put("resource_pack_name", "addoncraft")
            put("texture_name", "atlas.items")
            put("texture_data", textureData)
        }.toString(2)
    }

    private fun buildTerrainTextureJson(slug: String): String {
        val textureData = JSONObject().put(
            slug,
            JSONObject().put("textures", "textures/blocks/$slug")
        )
        return JSONObject().apply {
            put("resource_pack_name", "addoncraft")
            put("texture_name", "atlas.terrain")
            put("padding", 8)
            put("num_mip_levels", 4)
            put("texture_data", textureData)
        }.toString(2)
    }

    private fun renderPackIconPng(type: AddonType, theme: AddonColorTheme): ByteArray {
        val size = 64
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint()

        paint.color = 0xFF0E141B.toInt()
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)

        paint.color = theme.secondaryHex.toInt()
        canvas.drawRect(6f, 6f, 58f, 58f, paint)

        paint.color = 0xFF111820.toInt()
        canvas.drawRect(10f, 10f, 54f, 54f, paint)

        paint.color = theme.primaryHex.toInt()
        when (type) {
            AddonType.ITEM -> {
                for (i in 0..5) {
                    val x = 18f + i * 5f
                    val y = 42f - i * 5f
                    canvas.drawRect(x, y, x + 6f, y + 6f, paint)
                }
            }
            AddonType.MOB -> {
                canvas.drawRect(20f, 18f, 44f, 44f, paint)
                paint.color = 0xFF0E141B.toInt()
                canvas.drawRect(24f, 26f, 29f, 31f, paint)
                canvas.drawRect(35f, 26f, 40f, 31f, paint)
            }
            AddonType.BLOCK -> {
                canvas.drawRect(16f, 16f, 48f, 48f, paint)
                paint.color = 0x55FFFFFF
                canvas.drawRect(16f, 16f, 48f, 24f, paint)
            }
        }

        return ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.toByteArray()
        }
    }

    private fun renderSpritePng(type: AddonType, theme: AddonColorTheme, recipe: RecipePreset): ByteArray {
        val size = 16
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val primary = theme.primaryHex.toInt()
        val secondary = theme.secondaryHex.toInt()
        val handle = 0xFF8D5B32.toInt()

        when (type) {
            AddonType.ITEM -> {
                when (recipe) {
                    RecipePreset.AXE -> {
                        for (i in 2..13) bitmap.setPixel(i, 15 - i, handle)
                        for (x in 7..13) for (y in 2..7) bitmap.setPixel(x, y, if ((x + y) % 2 == 0) primary else secondary)
                    }
                    RecipePreset.PICKAXE -> {
                        for (i in 2..13) bitmap.setPixel(i, 15 - i, handle)
                        for (i in 4..12) {
                            bitmap.setPixel(i, 3, primary)
                            bitmap.setPixel(12, i - 1, secondary)
                        }
                    }
                    else -> {
                        for (i in 2..4) bitmap.setPixel(i, 15 - i, handle)
                        bitmap.setPixel(4, 10, secondary)
                        bitmap.setPixel(5, 11, secondary)
                        for (i in 5..13) {
                            bitmap.setPixel(i, 15 - i, primary)
                            if (i < 13) bitmap.setPixel(i, 14 - i, secondary)
                        }
                    }
                }
            }
            AddonType.BLOCK, AddonType.MOB -> {
                for (x in 0 until size) {
                    for (y in 0 until size) {
                        val border = x == 0 || y == 0 || x == size - 1 || y == size - 1
                        val checker = (x + y) % 3 == 0
                        bitmap.setPixel(x, y, when {
                            border -> secondary
                            checker -> primary
                            else -> 0xFF1F2A36.toInt()
                        })
                    }
                }
            }
        }

        return ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.toByteArray()
        }
    }

    private fun putTextEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun putBytesEntry(zip: ZipOutputStream, path: String, bytes: ByteArray) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(bytes)
        zip.closeEntry()
    }

    private fun deterministicUuid(seed: String): String =
        UUID.nameUUIDFromBytes(seed.toByteArray(StandardCharsets.UTF_8)).toString()

    fun sanitizeSlug(raw: String): String =
        raw.lowercase()
            .replace(Regex("[^a-z0-9_]+"), "_")
            .trim('_')
            .take(36)
}
