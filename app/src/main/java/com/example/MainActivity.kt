package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.AddonRepository
import com.example.data.McAddonPackager
import com.example.model.CustomAddon
import com.example.model.UiState
import com.example.ui.AddonViewModel
import com.example.ui.components.InstallGuideDialog
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.AddonCraftTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val ROUTE_EXPLORE = "explore"
private const val ROUTE_STUDIO = "studio"
private const val ROUTE_LIBRARY = "library"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AddonCraftTheme {
                AddonCraftShell()
            }
        }
    }
}

@Composable
private fun AddonCraftShell() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    var showGuideDialog by remember { mutableStateOf(false) }

    val viewModel: AddonViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                AddonViewModel(
                    repository = AddonRepository(app)
                )
            }
        }
    )

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var pendingFileExportAddon by remember { mutableStateOf<CustomAddon?>(null) }
    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val addon = pendingFileExportAddon
        pendingFileExportAddon = null
        if (uri != null && addon != null) {
            scope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            McAddonPackager.writeMcAddonArchive(addon, out)
                        } ?: error("Tidak dapat membuka lokasi file.")
                    }
                }
                result.onSuccess {
                    if (addon.id.isNotBlank()) {
                        viewModel.incrementAddonExport(addon.id)
                    }
                    viewModel.emitMessage("File .mcaddon berhasil disimpan!")
                }.onFailure { err ->
                    viewModel.emitMessage(err.localizedMessage ?: "Gagal menyimpan file .mcaddon.")
                }
            }
        }
    }

    fun launchShareOrOpenMcAddon(addon: CustomAddon) {
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    McAddonPackager.exportToCacheUri(context, addon)
                }
            }
            result.onSuccess { uri ->
                if (addon.id.isNotBlank()) {
                    viewModel.incrementAddonExport(addon.id)
                }
                openOrShareMcAddonUri(context, uri, addon.name)
            }.onFailure { err ->
                viewModel.emitMessage(err.localizedMessage ?: "Gagal membuat paket .mcaddon.")
            }
        }
    }

    fun launchSaveFileDialog(addon: CustomAddon) {
        pendingFileExportAddon = addon
        val slug = McAddonPackager.sanitizeSlug(addon.name).ifBlank { "addon_craft" }
        createDocumentLauncher.launch("$slug.mcaddon")
    }

    val customAddonsState by viewModel.customAddonsState.collectAsStateWithLifecycle()
    val savedPacksState by viewModel.savedPacksState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val filteredPacks by viewModel.filteredCatalogPacks.collectAsStateWithLifecycle()
    val studioForm by viewModel.studioForm.collectAsStateWithLifecycle()

    val savedPacksList = (savedPacksState as? UiState.Success)?.data.orEmpty()

    val tabs = remember {
        listOf(
            NavTab(ROUTE_EXPLORE, R.string.nav_explore, Icons.Filled.Explore, Icons.Outlined.Explore, "nav_explore"),
            NavTab(ROUTE_STUDIO, R.string.nav_studio, Icons.Filled.Build, Icons.Outlined.Build, "nav_studio"),
            NavTab(ROUTE_LIBRARY, R.string.nav_library, Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks, "nav_library")
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_EXPLORE

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.statusBars,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_EXPLORE
                    ) {
                        composable(ROUTE_EXPLORE) {
                            ExploreScreen(
                                packs = filteredPacks,
                                searchQuery = searchQuery,
                                selectedCategory = selectedCategory,
                                savedPacks = savedPacksList,
                                onSearchChange = viewModel::updateSearchQuery,
                                onCategorySelect = viewModel::selectCategory,
                                onToggleFavorite = viewModel::toggleFavoritePack,
                                onSharePack = { pack ->
                                    viewModel.recordPackExport(pack)
                                    val blueprint = McAddonPackager.fromCatalogPack(pack).copy(id = "")
                                    launchShareOrOpenMcAddon(blueprint)
                                },
                                onSaveFilePack = { pack ->
                                    viewModel.recordPackExport(pack)
                                    val blueprint = McAddonPackager.fromCatalogPack(pack).copy(id = "")
                                    launchSaveFileDialog(blueprint)
                                },
                                onOpenGuide = { showGuideDialog = true },
                                onOpenInStudio = { remixAddon ->
                                    viewModel.loadAddonIntoStudio(remixAddon)
                                    navigateToTab(ROUTE_STUDIO)
                                },
                                onShowMessage = viewModel::emitMessage
                            )
                        }

                        composable(ROUTE_STUDIO) {
                            StudioScreen(
                                form = studioForm,
                                onTypeSelect = viewModel::updateStudioType,
                                onUpdateForm = viewModel::updateStudioForm,
                                onNameChange = viewModel::autoGenerateIdentifierFromName,
                                onResetForm = viewModel::resetStudioForm,
                                onSaveToCloud = viewModel::saveStudioAddon,
                                onShareMcAddon = { addon ->
                                    launchShareOrOpenMcAddon(addon)
                                },
                                onSaveFileMcAddon = { addon ->
                                    launchSaveFileDialog(addon)
                                },
                                onShowMessage = viewModel::emitMessage
                            )
                        }

                        composable(ROUTE_LIBRARY) {
                            LibraryScreen(
                                customAddonsState = customAddonsState,
                                savedPacksState = savedPacksState,
                                onEditAddon = { addon ->
                                    viewModel.loadAddonIntoStudio(addon)
                                    navigateToTab(ROUTE_STUDIO)
                                },
                                onDeleteAddon = viewModel::deleteCustomAddon,
                                onShareCustomAddon = { addon ->
                                    launchShareOrOpenMcAddon(addon)
                                },
                                onSaveCustomAddonFile = { addon ->
                                    launchSaveFileDialog(addon)
                                },
                                onShareCatalogPack = { pack ->
                                    viewModel.recordPackExport(pack)
                                    val blueprint = McAddonPackager.fromCatalogPack(pack).copy(id = "")
                                    launchShareOrOpenMcAddon(blueprint)
                                },
                                onRemoveSavedPack = viewModel::removeSavedPack,
                                onGoToStudio = { navigateToTab(ROUTE_STUDIO) },
                                onOpenGuide = { showGuideDialog = true }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showGuideDialog) {
        InstallGuideDialog(onDismiss = { showGuideDialog = false })
    }
}

private fun openOrShareMcAddonUri(
    context: Context,
    uri: android.net.Uri,
    packTitle: String
) {
    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/octet-stream")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/octet-stream"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "$packTitle.mcaddon")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(viewIntent, "Buka atau bagikan $packTitle.mcaddon").apply {
        putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(shareIntent))
    }
    context.startActivity(chooser)
}
