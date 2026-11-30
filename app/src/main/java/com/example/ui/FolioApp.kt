package com.example.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.BiometricVaultHelper
import com.example.model.ThemeMode
import com.example.ui.components.AddToCollectionDialog
import com.example.ui.components.CollectionViewerDialog
import com.example.ui.components.CreateOrImportBottomSheet
import com.example.ui.components.FolioBottomBar
import com.example.ui.components.FolioElevation
import com.example.ui.components.FolioFab
import com.example.ui.components.FolioNavTab
import com.example.ui.components.NewFileDialog
import com.example.ui.components.NewFolderDialog
import com.example.ui.components.folioShadow
import com.example.ui.components.rememberAnimationsEnabled
import com.example.ui.screens.BatchRenameDialog
import com.example.ui.screens.BrowseScreen
import com.example.ui.screens.CleanScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImageViewerModal
import com.example.ui.screens.MediaPlayerModal
import com.example.ui.screens.PropertiesBottomSheet
import com.example.ui.screens.TextViewerModal
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.screens.ZipViewerModal
import com.example.ui.theme.FolioTheme
import com.example.ui.theme.folioColors
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

const val ROUTE_HOME = "home"
const val ROUTE_BROWSE = "browse"
const val ROUTE_CLEAN = "clean"
const val ROUTE_VAULT = "vault"
const val ROUTE_TOOLS = "tools"

private val FolioTabs = listOf(
    FolioNavTab(ROUTE_HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    FolioNavTab(ROUTE_BROWSE, R.string.nav_browse, Icons.Rounded.Folder, Icons.Outlined.Folder, "nav_browse"),
    FolioNavTab(ROUTE_CLEAN, R.string.nav_clean, Icons.Rounded.CleaningServices, Icons.Outlined.CleaningServices, "nav_clean"),
    FolioNavTab(ROUTE_TOOLS, R.string.nav_tools, Icons.Rounded.Handyman, Icons.Outlined.Handyman, "nav_tools")
)

@Composable
fun FolioApp(
    viewModel: FolioViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME
    var cleanInitialTab by remember { mutableIntStateOf(0) }
    var showHomeCreateSheet by remember { mutableStateOf(false) }
    var showHomeNewFolderDialog by remember { mutableStateOf(false) }
    var showHomeNewFileDialog by remember { mutableStateOf(false) }

    // Activity Result Launchers (Zero-Permission Photo Picker & SAF)
    val mountFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) viewModel.mountSafTree(uri)
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.importUris(uris)
    }

    val openDocsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.importUris(uris)
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.externalActions.collectLatest { action ->
            when (action) {
                is ExternalAction.OpenFile -> {
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(action.uri, action.entry.mimeType)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    try {
                        context.startActivity(Intent.createChooser(intent, "Open ${action.entry.name}"))
                    } catch (_: ActivityNotFoundException) {
                        snackbarHostState.showSnackbar("No installed app can open ${action.entry.extension.ifBlank { "this file" }}")
                    }
                }
                is ExternalAction.ShareFiles -> {
                    val intent = if (action.uris.size == 1) {
                        Intent(Intent.ACTION_SEND).apply {
                            type = action.mimeType
                            putExtra(Intent.EXTRA_STREAM, action.uris.first())
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    } else {
                        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                            type = "*/*"
                            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(action.uris))
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    }
                    try {
                        context.startActivity(Intent.createChooser(intent, "Share via"))
                    } catch (_: ActivityNotFoundException) {
                        snackbarHostState.showSnackbar("No share target available")
                    }
                }
            }
        }
    }

    val isDark = when (state.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    FolioTheme(darkTheme = isDark) {
        val colors = MaterialTheme.folioColors
        val animationsEnabled = rememberAnimationsEnabled()

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bg)
        ) {
            val useRail = maxWidth >= 600.dp

            val navigateToTab: (String) -> Unit = { route ->
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
                if (route == ROUTE_CLEAN) {
                    viewModel.refreshCleanerAndAnalytics()
                }
            }

            Scaffold(
                containerColor = colors.bg,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        val shape = RoundedCornerShape(20.dp)
                        Snackbar(
                            snackbarData = data,
                            shape = shape,
                            containerColor = colors.surface,
                            contentColor = colors.onSurface,
                            actionColor = colors.accentContent,
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .folioShadow(shape, FolioElevation.Medium)
                        )
                    }
                },
                bottomBar = {
                    if (!useRail && currentRoute != ROUTE_VAULT) {
                        FolioBottomBar(
                            tabs = FolioTabs,
                            currentRoute = currentRoute,
                            onSelectTab = { route ->
                                if (route == ROUTE_CLEAN) cleanInitialTab = 0
                                navigateToTab(route)
                            }
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        Row(modifier = Modifier.fillMaxHeight()) {
                            NavigationRail(
                                containerColor = colors.navSurface
                            ) {
                                FolioTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    val label = stringResource(tab.labelRes)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            if (tab.route == ROUTE_CLEAN) cleanInitialTab = 0
                                            navigateToTab(tab.route)
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = { Text(label) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = colors.accentContent,
                                            selectedTextColor = colors.accentContent,
                                            indicatorColor = colors.accentContainer,
                                            unselectedIconColor = colors.muted,
                                            unselectedTextColor = colors.muted
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                            VerticalDivider(
                                thickness = 1.dp,
                                color = colors.border,
                                modifier = Modifier.width(1.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HOME,
                            enterTransition = {
                                if (animationsEnabled) {
                                    fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                                        scaleIn(
                                            initialScale = 0.98f,
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                        )
                                } else {
                                    EnterTransition.None
                                }
                            },
                            exitTransition = {
                                if (animationsEnabled) {
                                    fadeOut(spring(stiffness = Spring.StiffnessMedium))
                                } else {
                                    ExitTransition.None
                                }
                            },
                            modifier = Modifier.widthIn(max = 1040.dp)
                        ) {
                            composable(ROUTE_HOME) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    HomeScreen(
                                        state = state,
                                        onNavigateToBrowse = { category ->
                                            if (category == null) {
                                                if (state.categoryFilter != null) {
                                                    viewModel.setCategoryFilter(null)
                                                }
                                            } else if (state.categoryFilter != category) {
                                                viewModel.setCategoryFilter(category)
                                            }
                                            navigateToTab(ROUTE_BROWSE)
                                        },
                                        onNavigateToClean = { initialTab ->
                                            cleanInitialTab = initialTab
                                            navigateToTab(ROUTE_CLEAN)
                                        },
                                        onNavigateToVault = {
                                            navController.navigate(ROUTE_VAULT) {
                                                launchSingleTop = true
                                            }
                                        },
                                        onNavigateToTools = { navigateToTab(ROUTE_TOOLS) },
                                        onOpenPath = { pathOrUri, isSaf ->
                                            viewModel.openStarredOrRecent(pathOrUri, isSaf)
                                        },
                                        onOpenEntry = viewModel::openEntry,
                                        onOpenProperties = viewModel::openProperties,
                                        onOpenCollection = { viewModel.openCollectionView(it) }
                                    )

                                    FolioFab(
                                        onClick = { showHomeCreateSheet = true },
                                        contentDescription = "Create or import",
                                        testTag = "home_create_fab",
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 20.dp, bottom = 20.dp)
                                    )
                                }
                            }
                            composable(ROUTE_BROWSE) {
                                BrowseScreen(
                                    state = state,
                                    onBackToHome = { navigateToTab(ROUTE_HOME) },
                                    onSelectRoot = viewModel::selectRoot,
                                    onOpenDownloadsShortcut = viewModel::openDownloadsShortcut,
                                    onMountFolderRequest = { mountFolderLauncher.launch(null) },
                                    onImportMediaRequest = {
                                        pickMediaLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                        )
                                    },
                                    onImportDocumentsRequest = {
                                        openDocsLauncher.launch(arrayOf("*/*"))
                                    },
                                    onOpenEntry = viewModel::openEntry,
                                    onNavigateBreadcrumb = viewModel::navigateToBreadcrumb,
                                    onNavigateUp = viewModel::navigateUp,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onFilterCategory = viewModel::setCategoryFilter,
                                    onDateFilter = viewModel::setDateFilter,
                                    onSizeFilter = viewModel::setSizeFilter,
                                    onSortOption = viewModel::setSortOption,
                                    onToggleViewMode = viewModel::toggleViewMode,
                                    onToggleSelection = viewModel::toggleSelection,
                                    onSelectAll = viewModel::selectAll,
                                    onClearSelection = viewModel::clearSelection,
                                    onCreateFolder = viewModel::createFolder,
                                    onCreateFile = viewModel::createFile,
                                    onRenameEntry = viewModel::renameEntry,
                                    onDuplicateEntry = viewModel::duplicateEntry,
                                    onToggleStar = viewModel::toggleStar,
                                    onStageClipboard = viewModel::stageClipboard,
                                    onPasteClipboard = viewModel::pasteClipboard,
                                    onClearClipboard = viewModel::clearClipboard,
                                    onCreateZip = viewModel::createZip,
                                    onExtractZip = viewModel::extractZip,
                                    onOpenProperties = viewModel::openProperties,
                                    onOpenBatchRename = viewModel::openBatchRename,
                                    onLockInVault = viewModel::moveEntriesToVault,
                                    onShareEntries = viewModel::shareEntries,
                                    onMoveToTrash = viewModel::moveToTrash,
                                    onOpenCollection = { viewModel.openCollectionView(it) },
                                    onAddToCollection = viewModel::openAddToCollectionDialog,
                                    onGenerateStarterKit = viewModel::generateStarterKit
                                )
                            }
                            composable(ROUTE_CLEAN) {
                                CleanScreen(
                                    state = state,
                                    initialTab = cleanInitialTab,
                                    onRefreshAnalysis = viewModel::refreshCleanerAndAnalytics,
                                    onCleanDuplicateGroup = viewModel::cleanDuplicateGroupKeepFirst,
                                    onCleanAllEmpty = viewModel::cleanAllEmptyItems,
                                    onSetLargeFileThreshold = viewModel::setLargeFileThresholdMb,
                                    onScanJunk = viewModel::scanJunkFiles,
                                    onScanMediaCleanup = viewModel::scanMediaAndDownloadsCleanup,
                                    onScanBlurry = viewModel::scanBlurryPhotos,
                                    onSetBlurSensitivity = viewModel::setBlurSensitivityThreshold,
                                    onRefreshUnusedApps = viewModel::refreshUnusedApps,
                                    onCancelScan = viewModel::cancelActiveCleanScan,
                                    onOpenFile = viewModel::openEntry,
                                    onTrashFiles = viewModel::moveToTrash,
                                    onRestoreTrash = viewModel::restoreTrashItem,
                                    onDeleteTrashPermanently = viewModel::deleteTrashItemPermanently,
                                    onEmptyTrash = viewModel::emptyTrash
                                )
                            }
                            composable(ROUTE_VAULT) {
                                VaultScreen(
                                    state = state,
                                    onSetupPin = viewModel::setupVaultPin,
                                    onUnlockPin = viewModel::unlockVault,
                                    onSetAuthMode = viewModel::setVaultAuthMode,
                                    onSetupPattern = viewModel::setupVaultPattern,
                                    onUnlockPattern = viewModel::unlockVaultPattern,
                                    onToggleBiometrics = viewModel::setBiometricVaultEnabled,
                                    onRequestBiometricUnlock = {
                                        val activity = context as? FragmentActivity
                                        if (activity != null) {
                                            BiometricVaultHelper.authenticateWithCrypto(
                                                activity = activity,
                                                onSuccess = viewModel::onBiometricUnlockSucceeded,
                                                onError = viewModel::onBiometricUnlockError
                                            )
                                        }
                                    },
                                    onLockVault = viewModel::lockVault,
                                    onPreviewVaultItem = viewModel::previewVaultItem,
                                    onUnlockVaultItem = viewModel::unlockVaultItem,
                                    onShredVaultItem = viewModel::shredVaultItem,
                                    onCancelLockGate = { navController.popBackStack() }
                                )
                            }
                            composable(ROUTE_TOOLS) {
                                ToolsScreen(
                                    state = state,
                                    onOpenPath = viewModel::openStarredOrRecent,
                                    onMountFolderRequest = { mountFolderLauncher.launch(null) },
                                    onUnmountSafRoot = viewModel::unmountSafRoot,
                                    onOpenBatchRenameWorkspace = {
                                        val files = state.entries.filter { !it.isDirectory }
                                        if (files.isEmpty()) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Open a folder with files in Browse first")
                                            }
                                        } else {
                                            viewModel.openBatchRename(files)
                                        }
                                    },
                                    onGenerateStarterKit = viewModel::generateStarterKit,
                                    onClearRecent = viewModel::clearRecentActivity,
                                    onToggleShowHidden = viewModel::setShowHidden,
                                    onSetThemeMode = viewModel::setThemeMode,
                                    onToggleCleanupNotifications = viewModel::setCleanupNotificationsEnabled,
                                    onCreateCollection = viewModel::createCollection,
                                    onRenameCollection = viewModel::renameCollection,
                                    onToggleCollectionPin = viewModel::setCollectionPinned,
                                    onDeleteCollection = viewModel::deleteCollection,
                                    onOpenCollection = { viewModel.openCollectionView(it) }
                                )
                            }
                        }
                    }
                }
            }

            if (showHomeCreateSheet) {
                CreateOrImportBottomSheet(
                    onDismiss = { showHomeCreateSheet = false },
                    onNewFolder = {
                        showHomeCreateSheet = false
                        showHomeNewFolderDialog = true
                    },
                    onNewFile = {
                        showHomeCreateSheet = false
                        showHomeNewFileDialog = true
                    },
                    onImportMedia = {
                        showHomeCreateSheet = false
                        pickMediaLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    onImportDocuments = {
                        showHomeCreateSheet = false
                        openDocsLauncher.launch(arrayOf("*/*"))
                    },
                    onMountFolder = {
                        showHomeCreateSheet = false
                        mountFolderLauncher.launch(null)
                    }
                )
            }

            if (showHomeNewFolderDialog) {
                NewFolderDialog(
                    onDismiss = { showHomeNewFolderDialog = false },
                    onConfirm = { name ->
                        viewModel.createFolder(name)
                        showHomeNewFolderDialog = false
                    }
                )
            }

            if (showHomeNewFileDialog) {
                NewFileDialog(
                    onDismiss = { showHomeNewFileDialog = false },
                    onConfirm = { name, content ->
                        viewModel.createFile(name, content)
                        showHomeNewFileDialog = false
                    }
                )
            }

            // Collections Modals (placed before media/file viewers so opening an item renders viewer on top)
            state.collectionTargetsForAdd?.let { targets ->
                AddToCollectionDialog(
                    targets = targets,
                    collections = state.collections,
                    onSelectCollection = { colId -> viewModel.addEntriesToCollection(colId, targets) },
                    onCreateAndAdd = { name, pin -> viewModel.createCollection(name, pin) },
                    onDismiss = viewModel::closeAddToCollectionDialog
                )
            }

            state.activeCollectionId?.let { activeId ->
                state.collections.find { it.collection.id == activeId }?.let { activeCol ->
                    CollectionViewerDialog(
                        collection = activeCol,
                        onOpenItem = { item ->
                            if (item.isDirectory) {
                                navigateToTab(ROUTE_BROWSE)
                            }
                            viewModel.openCollectionItem(item)
                        },
                        onRemoveItem = { entryId -> viewModel.removeItemFromCollection(activeId, entryId) },
                        onTogglePin = { pinned -> viewModel.setCollectionPinned(activeId, pinned) },
                        onClose = { viewModel.openCollectionView(null) }
                    )
                }
            }

            // Global Built-in File Viewers & Inspector Sheets
            state.textViewer?.let { textViewerState ->
                TextViewerModal(
                    state = textViewerState,
                    onToggleEdit = viewModel::toggleTextEditMode,
                    onUpdateContent = viewModel::updateTextViewerDraft,
                    onSave = viewModel::saveTextViewer,
                    onClose = viewModel::closeTextViewer
                )
            }

            state.imageViewer?.let { imageEntry ->
                ImageViewerModal(
                    entry = imageEntry,
                    onMessage = viewModel::notifyMessage,
                    onClose = viewModel::closeImageViewer
                )
            }

            state.mediaViewer?.let { mediaEntry ->
                MediaPlayerModal(
                    entry = mediaEntry,
                    onMinimizeForBackground = viewModel::closeMediaViewer,
                    onCloseAndStop = viewModel::closeMediaViewer
                )
            }

            state.zipViewer?.let { zipState ->
                ZipViewerModal(
                    state = zipState,
                    onExtract = viewModel::extractZip,
                    onClose = viewModel::closeZipViewer
                )
            }

            state.propertiesViewer?.let { propsState ->
                PropertiesBottomSheet(
                    state = propsState,
                    onDismiss = viewModel::closeProperties,
                    onCopiedMessage = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )
            }

            state.batchRenameTargets?.let { targets ->
                BatchRenameDialog(
                    targets = targets,
                    onPreview = viewModel::previewBatchRename,
                    onApply = viewModel::applyBatchRename,
                    onDismiss = viewModel::closeBatchRename
                )
            }
        }
    }
}
