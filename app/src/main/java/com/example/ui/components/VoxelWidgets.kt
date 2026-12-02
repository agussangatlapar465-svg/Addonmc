package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AddonPackagePreview
import com.example.model.AddonColorTheme
import com.example.model.AddonType
import com.example.model.RecipePreset
import com.example.ui.theme.CodeTextStyle

@Composable
fun PixelSpritePreview(
    type: AddonType,
    colorTheme: AddonColorTheme,
    recipePreset: RecipePreset,
    modifier: Modifier = Modifier
) {
    val primary = Color(colorTheme.primaryHex)
    val secondary = Color(colorTheme.secondaryHex)
    val handleColor = Color(0xFF8D5B32)
    val darkFrame = Color(0xFF141C24)

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(darkFrame)
            .border(1.5.dp, primary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(10.dp)
    ) {
        val grid = 12
        val cell = minOf(size.width, size.height) / grid
        val offsetX = (size.width - cell * grid) / 2f
        val offsetY = (size.height - cell * grid) / 2f

        fun drawPixel(gx: Int, gy: Int, color: Color) {
            drawRect(
                color = color,
                topLeft = Offset(offsetX + gx * cell, offsetY + gy * cell),
                size = Size(cell + 0.6f, cell + 0.6f)
            )
        }

        // Subtle pixel grid
        for (x in 0 until grid) {
            for (y in 0 until grid) {
                if ((x + y) % 2 == 0) {
                    drawPixel(x, y, Color.White.copy(alpha = 0.025f))
                }
            }
        }

        when (type) {
            AddonType.ITEM -> {
                when (recipePreset) {
                    RecipePreset.AXE -> {
                        for (i in 2..9) drawPixel(i, 11 - i, handleColor)
                        for (x in 5..9) {
                            for (y in 2..6) {
                                drawPixel(x, y, if ((x + y) % 2 == 0) primary else secondary)
                            }
                        }
                    }
                    RecipePreset.PICKAXE -> {
                        for (i in 2..9) drawPixel(i, 11 - i, handleColor)
                        for (i in 3..9) {
                            drawPixel(i, 2, primary)
                            drawPixel(9, i - 1, secondary)
                        }
                    }
                    else -> {
                        for (i in 1..3) drawPixel(i, 11 - i, handleColor)
                        drawPixel(3, 7, secondary)
                        drawPixel(4, 8, secondary)
                        for (i in 4..10) {
                            drawPixel(i, 11 - i, primary)
                            if (i < 10) drawPixel(i, 10 - i, secondary)
                        }
                    }
                }
            }
            AddonType.MOB -> {
                for (x in 2..9) {
                    for (y in 2..9) {
                        val isBorder = x == 2 || x == 9 || y == 2 || y == 9
                        drawPixel(x, y, if (isBorder) secondary else primary.copy(alpha = 0.85f))
                    }
                }
                // Eyes & mouth
                drawPixel(4, 5, darkFrame)
                drawPixel(7, 5, darkFrame)
                drawPixel(5, 7, darkFrame)
                drawPixel(6, 7, darkFrame)
            }
            AddonType.BLOCK -> {
                for (x in 2..9) {
                    for (y in 2..9) {
                        val topHighlight = y == 2 || y == 3
                        val edge = x == 2 || x == 9 || y == 9
                        drawPixel(
                            x,
                            y,
                            when {
                                edge -> secondary
                                topHighlight -> primary
                                (x + y) % 3 == 0 -> primary.copy(alpha = 0.78f)
                                else -> secondary.copy(alpha = 0.85f)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CraftingGridPreview(
    recipePreset: RecipePreset,
    colorTheme: AddonColorTheme,
    modifier: Modifier = Modifier
) {
    val cells: List<String> = when (recipePreset) {
        RecipePreset.SWORD -> listOf(
            "", "X", "",
            "", "X", "",
            "", "S", ""
        )
        RecipePreset.AXE -> listOf(
            "X", "X", "",
            "X", "S", "",
            "", "S", ""
        )
        RecipePreset.PICKAXE -> listOf(
            "X", "X", "X",
            "", "S", "",
            "", "S", ""
        )
        RecipePreset.NONE -> List(9) { "" }
    }
    val gemColor = Color(colorTheme.primaryHex)
    val stickColor = Color(0xFFB47B44)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (row in 0 until 3) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (col in 0 until 3) {
                    val token = cells[row * 3 + col]
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                RoundedCornerShape(6.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when (token) {
                            "X" -> Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(gemColor)
                            )
                            "S" -> Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .height(20.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(stickColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun JsonInspectorDialog(
    title: String,
    preview: AddonPackagePreview,
    onCopied: () -> Unit,
    onDismiss: () -> Unit
) {
    val tabs = remember(preview) {
        buildList {
            add("BP manifest.json" to preview.bpManifestJson)
            add("RP manifest.json" to preview.rpManifestJson)
            add("Komponen JSON" to preview.componentJson)
            if (preview.recipeJson != null) {
                add("Resep Crafting" to preview.recipeJson)
            }
        }
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    val clipboard = LocalClipboardManager.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup"
                        )
                    }
                }

                ScrollableTabRow(
                    selectedTabIndex = selectedTab.coerceIn(0, tabs.lastIndex),
                    edgePadding = 0.dp,
                    containerColor = Color.Transparent
                ) {
                    tabs.forEachIndexed { idx, (label, _) ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val code = tabs[selectedTab.coerceIn(0, tabs.lastIndex)].second
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(290.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF090D12))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                ) {
                    Text(
                        text = code,
                        style = CodeTextStyle,
                        color = Color(0xFFA7F3D0)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(code))
                            onCopied()
                        },
                        modifier = Modifier.testTag("copy_json_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Salin JSON")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = onDismiss) {
                        Text("Selesai")
                    }
                }
            }
        }
    }
}

@Composable
fun InstallGuideDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(R.string.install_guide_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GuideStep("1", "Ketuk \"Buka / Bagikan ke Minecraft\" atau \"Simpan File .mcaddon\" pada pack atau addon kustom Anda.")
                GuideStep("2", "Pilih aplikasi Minecraft saat diminta membuka file .mcaddon (atau buka file dari Pengelola File Android).")
                GuideStep("3", "Minecraft akan otomatis mengimpor Behavior Pack dan Resource Pack ke koleksi Anda.")
                GuideStep("4", "Saat membuat atau mengedit World, aktifkan keduanya di tab Behavior Packs & Resource Packs.")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Tips: Setiap file .mcaddon dari AddonCraft sudah berisi manifest.json v2 dengan UUID valid, tekstur piksel PNG, dan resep crafting.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Mengerti")
            }
        }
    )
}

@Composable
private fun GuideStep(number: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
