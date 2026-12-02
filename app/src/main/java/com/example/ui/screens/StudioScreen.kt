package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AddonPackagePreview
import com.example.data.McAddonPackager
import com.example.model.AddonColorTheme
import com.example.model.AddonType
import com.example.model.CustomAddon
import com.example.model.RecipePreset
import com.example.ui.StudioFormState
import com.example.ui.components.CraftingGridPreview
import com.example.ui.components.JsonInspectorDialog
import com.example.ui.components.PixelSpritePreview

@Composable
fun StudioScreen(
    form: StudioFormState,
    onTypeSelect: (AddonType) -> Unit,
    onUpdateForm: ((StudioFormState) -> StudioFormState) -> Unit,
    onNameChange: (String) -> Unit,
    onResetForm: () -> Unit,
    onSaveToCloud: () -> Unit,
    onShareMcAddon: (CustomAddon) -> Unit,
    onSaveFileMcAddon: (CustomAddon) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var jsonPreview by remember { mutableStateOf<AddonPackagePreview?>(null) }

    val ingredients = remember {
        listOf(
            "minecraft:emerald" to "Emerald",
            "minecraft:diamond" to "Diamond",
            "minecraft:amethyst_shard" to "Amethyst",
            "minecraft:netherite_ingot" to "Netherite",
            "minecraft:gold_ingot" to "Gold"
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (form.editingId.isBlank()) "Studio Addon Baru" else "Edit Addon Kustom",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Rancang komponen Bedrock dan ekspor jadi .mcaddon asli",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (form.editingId.isNotBlank()) {
                    TextButton(
                        onClick = onResetForm,
                        modifier = Modifier.testTag("studio_new_addon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Buat Baru")
                    }
                }
            }

            // Live Voxel Preview Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                        MaterialTheme.shapes.large
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PixelSpritePreview(
                        type = form.addonType,
                        colorTheme = form.colorTheme,
                        recipePreset = form.recipePreset,
                        modifier = Modifier.size(92.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = form.displayName.ifBlank { "Addon Tanpa Nama" },
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = form.identifier.ifBlank { "custom:addon" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = when (form.addonType) {
                                AddonType.ITEM -> "Damage ${form.primaryStat} • Durability ${form.secondaryStat}"
                                AddonType.MOB -> "HP ${form.primaryStat} • Kecepatan ${form.secondaryStat / 100f}"
                                AddonType.BLOCK -> "Hardness ${form.primaryStat / 10f}s • Cahaya Lv.${form.secondaryStat}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Type Selector
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                AddonType.entries.forEachIndexed { index, type ->
                    SegmentedButton(
                        selected = form.addonType == type,
                        onClick = { onTypeSelect(type) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = AddonType.entries.size
                        ),
                        modifier = Modifier.testTag("studio_type_${type.name.lowercase()}")
                    ) {
                        Text(
                            text = type.labelId,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }
            }

            // Color Theme Swatches
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Palet Material & Tekstur",
                    style = MaterialTheme.typography.titleSmall
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AddonColorTheme.entries.forEach { theme ->
                        val selected = form.colorTheme == theme
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(MaterialTheme.shapes.small)
                                .clickable { onUpdateForm { it.copy(colorTheme = theme) } }
                                .padding(vertical = 6.dp)
                                .testTag("color_theme_${theme.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(theme.primaryHex))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                                        shape = CircleShape
                                    )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = theme.labelId,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Identity Fields
            OutlinedTextField(
                value = form.name,
                onValueChange = onNameChange,
                label = { Text("Nama Proyek Addon") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_name_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = form.displayName,
                    onValueChange = { v -> onUpdateForm { it.copy(displayName = v.take(64)) } },
                    label = { Text("Nama di Game") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_display_name_input")
                )
                OutlinedTextField(
                    value = form.identifier,
                    onValueChange = { v -> onUpdateForm { it.copy(identifier = v.take(64)) } },
                    label = { Text("Identifier (ns:id)") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_identifier_input")
                )
            }

            OutlinedTextField(
                value = form.description,
                onValueChange = { v -> onUpdateForm { it.copy(description = v.take(300)) } },
                label = { Text("Deskripsi Singkat") },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_description_input")
            )

            // Type-specific stats
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Parameter Komponen",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    when (form.addonType) {
                        AddonType.ITEM -> {
                            StatSliderRow(
                                label = "Attack Damage",
                                valueLabel = "${form.primaryStat}",
                                value = form.primaryStat.toFloat(),
                                range = 1f..50f,
                                onValueChange = { v -> onUpdateForm { it.copy(primaryStat = v.toInt()) } }
                            )
                            StatSliderRow(
                                label = "Durability",
                                valueLabel = "${form.secondaryStat}",
                                value = form.secondaryStat.toFloat(),
                                range = 100f..4000f,
                                onValueChange = { v -> onUpdateForm { it.copy(secondaryStat = (v / 50f).toInt() * 50) } }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Kilau Enchantment (Glint)", style = MaterialTheme.typography.bodyMedium)
                                    Text("Menambahkan efek kilau ungu di tangan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = form.tertiaryStat > 0,
                                    onCheckedChange = { checked ->
                                        onUpdateForm { it.copy(tertiaryStat = if (checked) 1 else 0) }
                                    },
                                    modifier = Modifier.testTag("studio_glint_switch")
                                )
                            }
                        }

                        AddonType.MOB -> {
                            StatSliderRow(
                                label = "Nyawa Maksimum (HP)",
                                valueLabel = "${form.primaryStat} HP",
                                value = form.primaryStat.toFloat(),
                                range = 10f..400f,
                                onValueChange = { v -> onUpdateForm { it.copy(primaryStat = v.toInt()) } }
                            )
                            StatSliderRow(
                                label = "Kecepatan Gerak",
                                valueLabel = String.format("%.2f", form.secondaryStat / 100f),
                                value = form.secondaryStat.toFloat(),
                                range = 15f..60f,
                                onValueChange = { v -> onUpdateForm { it.copy(secondaryStat = v.toInt()) } }
                            )
                            Text("Perilaku AI", style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0 to "Ramah", 1 to "Netral", 2 to "Agresif").forEach { (tier, label) ->
                                    FilterChip(
                                        selected = form.tertiaryStat == tier,
                                        onClick = { onUpdateForm { it.copy(tertiaryStat = tier) } },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }

                        AddonType.BLOCK -> {
                            StatSliderRow(
                                label = "Waktu Hancur (Hardness)",
                                valueLabel = String.format("%.1f detik", form.primaryStat / 10f),
                                value = form.primaryStat.toFloat(),
                                range = 5f..150f,
                                onValueChange = { v -> onUpdateForm { it.copy(primaryStat = v.toInt()) } }
                            )
                            StatSliderRow(
                                label = "Tingkat Cahaya",
                                valueLabel = "Level ${form.secondaryStat}",
                                value = form.secondaryStat.toFloat(),
                                range = 0f..15f,
                                onValueChange = { v -> onUpdateForm { it.copy(secondaryStat = v.toInt()) } }
                            )
                            StatSliderRow(
                                label = "Ketahanan Ledakan",
                                valueLabel = "${form.tertiaryStat}",
                                value = form.tertiaryStat.toFloat(),
                                range = 1f..100f,
                                onValueChange = { v -> onUpdateForm { it.copy(tertiaryStat = v.toInt()) } }
                            )
                        }
                    }
                }
            }

            // Crafting Recipe Section for Items
            if (form.addonType == AddonType.ITEM) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Resep Crafting Table (3x3)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CraftingGridPreview(
                                recipePreset = form.recipePreset,
                                colorTheme = form.colorTheme
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Pola Resep", style = MaterialTheme.typography.labelMedium)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(RecipePreset.SWORD to "Pedang", RecipePreset.AXE to "Kapak").forEach { (preset, lbl) ->
                                        FilterChip(
                                            selected = form.recipePreset == preset,
                                            onClick = { onUpdateForm { it.copy(recipePreset = preset) } },
                                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(RecipePreset.PICKAXE to "Beliung", RecipePreset.NONE to "Tanpa").forEach { (preset, lbl) ->
                                        FilterChip(
                                            selected = form.recipePreset == preset,
                                            onClick = { onUpdateForm { it.copy(recipePreset = preset) } },
                                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }

                        if (form.recipePreset != RecipePreset.NONE) {
                            Text("Bahan Utama", style = MaterialTheme.typography.labelMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ingredients.take(3).forEach { (id, label) ->
                                    FilterChip(
                                        selected = form.ingredientId == id,
                                        onClick = { onUpdateForm { it.copy(ingredientId = id) } },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ingredients.drop(3).forEach { (id, label) ->
                                    FilterChip(
                                        selected = form.ingredientId == id,
                                        onClick = { onUpdateForm { it.copy(ingredientId = id) } },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Action Buttons
            val currentAddon = form.toCustomAddon()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { jsonPreview = McAddonPackager.buildPreview(currentAddon) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("studio_inspect_json_button")
                ) {
                    Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Lihat JSON")
                }

                Button(
                    onClick = onSaveToCloud,
                    enabled = !form.isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("studio_save_cloud_button")
                ) {
                    if (form.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.BookmarkAdded, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (form.editingId.isBlank()) "Simpan Koleksi" else "Perbarui")
                    }
                }
            }

            Button(
                onClick = { onShareMcAddon(currentAddon) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("studio_share_mcaddon_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.open_share_mcaddon))
            }

            OutlinedButton(
                onClick = { onSaveFileMcAddon(currentAddon) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("studio_save_file_button")
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.save_file_mcaddon))
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    val preview = jsonPreview
    if (preview != null) {
        JsonInspectorDialog(
            title = form.name.ifBlank { "Pratinjau JSON" },
            preview = preview,
            onCopied = { onShowMessage("Kode JSON disalin ke clipboard.") },
            onDismiss = { jsonPreview = null }
        )
    }
}

@Composable
private fun StatSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}
