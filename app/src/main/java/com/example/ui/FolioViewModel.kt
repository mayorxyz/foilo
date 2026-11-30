package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FileOperationsRepository
import com.example.data.FolioPreferences
import com.example.data.SafFileHelper
import com.example.data.VaultCryptoManager
import com.example.data.collections.CollectionWithItems
import com.example.data.collections.CollectionsRepository
import com.example.data.collections.FolioDatabase
import com.example.data.collections.toFileEntry
import com.example.data.scanners.AppUsageAnalyzer
import com.example.data.scanners.BlurDetector
import com.example.data.scanners.CleanupScanners
import com.example.model.BatchRenamePreview
import com.example.model.BlurryPhotoCandidate
import com.example.model.BreadcrumbItem
import com.example.model.ClipboardAction
import com.example.model.ClipboardState
import com.example.model.DateRangeFilter
import com.example.model.DuplicateGroup
import com.example.model.FileCategory
import com.example.model.FileChecksums
import com.example.model.FileEntry
import com.example.model.JunkGroup
import com.example.model.MediaCleanupGroup
import com.example.model.MountedRoot
import com.example.model.RecentActivity
import com.example.model.SizeRangeFilter
import com.example.model.SortOption
import com.example.model.StorageOverview
import com.example.model.ThemeMode
import com.example.model.TrashItem
import com.example.model.UnusedAppInfo
import com.example.model.VaultAuthMode
import com.example.model.VaultItem
import com.example.model.ViewMode
import com.example.model.ZipEntryInfo
import com.example.util.FileFormatters
import com.example.work.CleanupNotificationHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class TextViewerState(
    val entry: FileEntry,
    val content: String,
    val isEditing: Boolean = false,
    val isSaving: Boolean = false
)

data class ZipViewerState(
    val entry: FileEntry,
    val items: List<ZipEntryInfo> = emptyList(),
    val isLoading: Boolean = true
)

data class PropertiesState(
    val entry: FileEntry,
    val checksums: FileChecksums? = null,
    val isLoading: Boolean = true
)

data class FolioUiState(
    val mountedRoots: List<MountedRoot> = emptyList(),
    val currentRoot: MountedRoot = MountedRoot("workspace", "Workspace", isSaf = false),
    val breadcrumbs: List<BreadcrumbItem> = emptyList(),
    val entries: List<FileEntry> = emptyList(),
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val categoryFilter: FileCategory? = null,
    val dateFilter: DateRangeFilter = DateRangeFilter.ANY,
    val sizeFilter: SizeRangeFilter = SizeRangeFilter.ANY,
    val sortOption: SortOption = SortOption.NAME_ASC,
    val viewMode: ViewMode = ViewMode.LIST,
    val showHidden: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val selectedIds: Set<String> = emptySet(),
    val clipboard: ClipboardState? = null,
    val starredIds: Set<String> = emptySet(),
    val collections: List<CollectionWithItems> = emptyList(),
    val activeCollectionId: Long? = null,
    val collectionTargetsForAdd: List<FileEntry>? = null,
    val recentActivities: List<RecentActivity> = emptyList(),
    val storageOverview: StorageOverview = StorageOverview(),
    val duplicateGroups: List<DuplicateGroup> = emptyList(),
    val largeFiles: List<FileEntry> = emptyList(),
    val largeFileThresholdMb: Long = 100L,
    val emptyItems: List<FileEntry> = emptyList(),
    val trashItems: List<TrashItem> = emptyList(),
    val junkGroups: List<JunkGroup> = emptyList(),
    val isScanningJunk: Boolean = false,
    val junkProgressText: String = "",
    val mediaCleanupGroups: List<MediaCleanupGroup> = emptyList(),
    val isScanningMediaCleanup: Boolean = false,
    val blurryCandidates: List<BlurryPhotoCandidate> = emptyList(),
    val blurSensitivityThreshold: Float = 90f,
    val isScanningBlur: Boolean = false,
    val blurScanProgress: Pair<Int, Int> = 0 to 0,
    val hasUsageAccess: Boolean = false,
    val unusedApps: List<UnusedAppInfo> = emptyList(),
    val isScanningApps: Boolean = false,
    val cleanupNotificationsEnabled: Boolean = false,
    val isAnalyzing: Boolean = false,
    val isPinConfigured: Boolean = false,
    val isPatternConfigured: Boolean = false,
    val vaultAuthMode: VaultAuthMode = VaultAuthMode.PIN,
    val biometricVaultEnabled: Boolean = false,
    val isVaultUnlocked: Boolean = false,
    val vaultItems: List<VaultItem> = emptyList(),
    val vaultError: String? = null,
    val textViewer: TextViewerState? = null,
    val imageViewer: FileEntry? = null,
    val mediaViewer: FileEntry? = null,
    val zipViewer: ZipViewerState? = null,
    val propertiesViewer: PropertiesState? = null,
    val batchRenameTargets: List<FileEntry>? = null
)

sealed interface ExternalAction {
    data class OpenFile(val entry: FileEntry, val uri: Uri) : ExternalAction
    data class ShareFiles(val uris: List<Uri>, val mimeType: String) : ExternalAction
}

class FolioViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = FolioPreferences(application)
    private val cryptoManager = VaultCryptoManager()
    private val safHelper = SafFileHelper(application)
    val repository = FileOperationsRepository(application, safHelper, cryptoManager)
    private val collectionsRepository = CollectionsRepository(
        FolioDatabase.getInstance(application).collectionDao()
    )
    private val previewCacheDir = File(application.cacheDir, "folio_preview")
    private var activeScanJob: Job? = null

    private val workspaceRootModel = MountedRoot(
        id = "workspace",
        label = "Workspace",
        isSaf = false
    )

    private val _uiState = MutableStateFlow(
        FolioUiState(
            mountedRoots = listOf(workspaceRootModel),
            currentRoot = workspaceRootModel,
            breadcrumbs = listOf(
                BreadcrumbItem(
                    label = "Workspace",
                    pathOrUri = repository.workspaceRoot.absolutePath,
                    isSaf = false
                )
            )
        )
    )
    val uiState: StateFlow<FolioUiState> = _uiState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _externalActions = MutableSharedFlow<ExternalAction>(extraBufferCapacity = 4)
    val externalActions: SharedFlow<ExternalAction> = _externalActions.asSharedFlow()

    private var activeVaultPin: String? = null

    init {
        observePreferences()
        refreshDirectory()
        refreshCleanerAndAnalytics()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            combine(
                preferences.sortOption,
                preferences.viewMode,
                preferences.showHidden,
                preferences.themeMode,
                preferences.starredIds
            ) { sort, view, hidden, theme, starred ->
                listOf(sort, view, hidden, theme, starred)
            }.collectLatest { values ->
                @Suppress("UNCHECKED_CAST")
                _uiState.update {
                    it.copy(
                        sortOption = values[0] as SortOption,
                        viewMode = values[1] as ViewMode,
                        showHidden = values[2] as Boolean,
                        themeMode = values[3] as ThemeMode,
                        starredIds = values[4] as Set<String>
                    )
                }
                refreshDirectory()
            }
        }

        viewModelScope.launch {
            preferences.mountedSafRoots.collectLatest { safRoots ->
                _uiState.update {
                    it.copy(mountedRoots = listOf(workspaceRootModel) + safRoots)
                }
            }
        }

        viewModelScope.launch {
            preferences.recentActivities.collectLatest { logs ->
                _uiState.update { it.copy(recentActivities = logs) }
            }
        }

        viewModelScope.launch {
            preferences.isVaultPinConfigured.collectLatest { configured ->
                _uiState.update { it.copy(isPinConfigured = configured) }
            }
        }

        viewModelScope.launch {
            combine(
                preferences.isVaultPatternConfigured,
                preferences.vaultAuthMode,
                preferences.biometricVaultEnabled,
                preferences.cleanupNotificationsEnabled
            ) { patConfigured, mode, bioEnabled, notifEnabled ->
                listOf(patConfigured, mode, bioEnabled, notifEnabled)
            }.collectLatest { values ->
                _uiState.update {
                    it.copy(
                        isPatternConfigured = values[0] as Boolean,
                        vaultAuthMode = values[1] as VaultAuthMode,
                        biometricVaultEnabled = values[2] as Boolean,
                        cleanupNotificationsEnabled = values[3] as Boolean
                    )
                }
            }
        }

        viewModelScope.launch {
            collectionsRepository.collections.collectLatest { list ->
                _uiState.update { it.copy(collections = list) }
            }
        }
    }

    fun refreshDirectory() {
        val state = _uiState.value
        val currentCrumb = state.breadcrumbs.lastOrNull() ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val list = if (currentCrumb.isSaf && currentCrumb.treeUriString != null) {
                repository.listSafDirectory(
                    treeUri = Uri.parse(currentCrumb.treeUriString),
                    parentDocUri = Uri.parse(currentCrumb.pathOrUri),
                    showHidden = state.showHidden,
                    sortOption = state.sortOption,
                    query = state.searchQuery,
                    categoryFilter = state.categoryFilter,
                    dateFilter = state.dateFilter,
                    sizeFilter = state.sizeFilter
                )
            } else {
                repository.listLocalDirectory(
                    dir = File(currentCrumb.pathOrUri),
                    showHidden = state.showHidden,
                    sortOption = state.sortOption,
                    query = state.searchQuery,
                    categoryFilter = state.categoryFilter,
                    dateFilter = state.dateFilter,
                    sizeFilter = state.sizeFilter
                )
            }
            _uiState.update { it.copy(entries = list, isLoading = false) }
        }
    }

    fun selectRoot(root: MountedRoot) {
        val initialCrumb = if (root.isSaf && root.treeUriString != null) {
            val treeUri = Uri.parse(root.treeUriString)
            val rootDoc = safHelper.getRootDocumentUri(treeUri)
            BreadcrumbItem(
                label = root.label,
                pathOrUri = rootDoc.toString(),
                isSaf = true,
                treeUriString = root.treeUriString
            )
        } else {
            BreadcrumbItem(
                label = "Workspace",
                pathOrUri = repository.workspaceRoot.absolutePath,
                isSaf = false
            )
        }
        _uiState.update {
            it.copy(
                currentRoot = root,
                breadcrumbs = listOf(initialCrumb),
                selectedIds = emptySet(),
                searchQuery = "",
                categoryFilter = null,
                dateFilter = DateRangeFilter.ANY,
                sizeFilter = SizeRangeFilter.ANY,
                activeCollectionId = null
            )
        }
        refreshDirectory()
    }

    fun openDownloadsShortcut() {
        val mountedDownloads = _uiState.value.mountedRoots.firstOrNull {
            it.isSaf && it.label.contains("download", ignoreCase = true)
        }
        if (mountedDownloads != null) {
            selectRoot(mountedDownloads)
            return
        }
        val downloadsDir = repository.getOrCreateWorkspaceDownloadsDir()
        _uiState.update {
            it.copy(
                currentRoot = workspaceRootModel,
                breadcrumbs = listOf(
                    BreadcrumbItem("Workspace", repository.workspaceRoot.absolutePath, false),
                    BreadcrumbItem("Downloads", downloadsDir.absolutePath, false)
                ),
                selectedIds = emptySet(),
                searchQuery = "",
                categoryFilter = null,
                activeCollectionId = null
            )
        }
        refreshDirectory()
        _snackbarEvents.tryEmit("Opened Workspace Downloads. Mount device Downloads via + Mount Folder for system downloads.")
    }

    fun mountSafTree(treeUri: Uri) {
        viewModelScope.launch {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                getApplication<Application>().contentResolver.takePersistableUriPermission(treeUri, flags)
            }
            val label = safHelper.resolveTreeDisplayName(treeUri)
            preferences.addMountedSafRoot(treeUri.toString(), label)
            val mounted = MountedRoot(
                id = "saf:$treeUri",
                label = label,
                isSaf = true,
                treeUriString = treeUri.toString()
            )
            selectRoot(mounted)
            logEvent("Mounted \"$label\"", "SAF Mount", treeUri.toString(), FileCategory.FOLDER, true)
            _snackbarEvents.tryEmit("Mounted folder \"$label\"")
        }
    }

    fun unmountSafRoot(root: MountedRoot) {
        val uriStr = root.treeUriString ?: return
        viewModelScope.launch {
            preferences.removeMountedSafRoot(uriStr)
            if (_uiState.value.currentRoot.id == root.id) {
                selectRoot(workspaceRootModel)
            }
            _snackbarEvents.tryEmit("Unmounted \"${root.label}\"")
        }
    }

    fun openEntry(entry: FileEntry) {
        if (_uiState.value.selectedIds.isNotEmpty()) {
            toggleSelection(entry.id)
            return
        }
        if (entry.isDirectory) {
            val crumb = BreadcrumbItem(
                label = entry.name,
                pathOrUri = entry.pathOrUri,
                isSaf = entry.isSaf,
                treeUriString = entry.treeUriString
            )
            _uiState.update {
                it.copy(
                    breadcrumbs = it.breadcrumbs + crumb,
                    selectedIds = emptySet()
                )
            }
            refreshDirectory()
            return
        }

        viewModelScope.launch {
            logEvent(entry.name, "Opened", entry.pathOrUri, entry.category, entry.isSaf)
        }

        when {
            entry.extension.equals("zip", ignoreCase = true) -> openZipViewer(entry)
            entry.category == FileCategory.IMAGE -> _uiState.update { it.copy(imageViewer = entry) }
            entry.category == FileCategory.AUDIO || entry.category == FileCategory.VIDEO -> {
                _uiState.update { it.copy(mediaViewer = entry) }
            }
            FileFormatters.isTextReadable(entry.name, entry.mimeType) -> openTextViewer(entry)
            else -> {
                val uri = repository.getShareableUri(entry)
                _externalActions.tryEmit(ExternalAction.OpenFile(entry, uri))
            }
        }
    }

    fun navigateToBreadcrumb(index: Int) {
        val current = _uiState.value.breadcrumbs
        if (index < 0 || index >= current.size) return
        _uiState.update {
            it.copy(
                breadcrumbs = current.take(index + 1),
                selectedIds = emptySet()
            )
        }
        refreshDirectory()
    }

    fun navigateUp(): Boolean {
        val current = _uiState.value.breadcrumbs
        if (current.size <= 1) return false
        navigateToBreadcrumb(current.size - 2)
        return true
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        refreshDirectory()
    }

    fun setCategoryFilter(category: FileCategory?) {
        _uiState.update {
            it.copy(categoryFilter = if (it.categoryFilter == category) null else category)
        }
        refreshDirectory()
    }

    fun setDateFilter(filter: DateRangeFilter) {
        _uiState.update {
            it.copy(dateFilter = if (it.dateFilter == filter) DateRangeFilter.ANY else filter)
        }
        refreshDirectory()
    }

    fun setSizeFilter(filter: SizeRangeFilter) {
        _uiState.update {
            it.copy(sizeFilter = if (it.sizeFilter == filter) SizeRangeFilter.ANY else filter)
        }
        refreshDirectory()
    }

    fun setSortOption(option: SortOption) {
        viewModelScope.launch { preferences.setSortOption(option) }
    }

    fun toggleViewMode() {
        val next = if (_uiState.value.viewMode == ViewMode.LIST) ViewMode.GRID else ViewMode.LIST
        viewModelScope.launch { preferences.setViewMode(next) }
    }

    fun setShowHidden(show: Boolean) {
        viewModelScope.launch { preferences.setShowHidden(show) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    // --- Selection & Clipboard ---

    fun toggleSelection(id: String) {
        _uiState.update { state ->
            val updated = state.selectedIds.toMutableSet()
            if (updated.contains(id)) updated.remove(id) else updated.add(id)
            state.copy(selectedIds = updated)
        }
    }

    fun selectAll() {
        _uiState.update { state ->
            state.copy(selectedIds = state.entries.map { it.id }.toSet())
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedIds = emptySet()) }
    }

    fun getSelectedEntries(): List<FileEntry> {
        val ids = _uiState.value.selectedIds
        return _uiState.value.entries.filter { ids.contains(it.id) }
    }

    fun stageClipboard(action: ClipboardAction, items: List<FileEntry>) {
        if (items.isEmpty()) return
        _uiState.update {
            it.copy(
                clipboard = ClipboardState(action, items),
                selectedIds = emptySet()
            )
        }
        val verb = if (action == ClipboardAction.COPY) "copied" else "ready to move"
        _snackbarEvents.tryEmit("${items.size} item(s) $verb. Navigate and tap Paste.")
    }

    fun clearClipboard() {
        _uiState.update { it.copy(clipboard = null) }
    }

    fun pasteClipboard() {
        val clipboard = _uiState.value.clipboard ?: return
        val destCrumb = _uiState.value.breadcrumbs.lastOrNull() ?: return
        viewModelScope.launch {
            repository.copyOrMoveItems(
                items = clipboard.items,
                destDirPathOrUri = destCrumb.pathOrUri,
                destIsSaf = destCrumb.isSaf,
                destTreeUriString = destCrumb.treeUriString,
                isMove = clipboard.action == ClipboardAction.MOVE
            ).onSuccess { count ->
                _uiState.update { it.copy(clipboard = null) }
                refreshDirectory()
                refreshCleanerAndAnalytics()
                _snackbarEvents.tryEmit("Pasted $count item(s) into ${destCrumb.label}")
            }.onFailure { err ->
                _snackbarEvents.tryEmit("Paste failed: ${err.message}")
            }
        }
    }

    // --- File Creation, Import & Editing ---

    fun createFolder(name: String) {
        val crumb = _uiState.value.breadcrumbs.lastOrNull() ?: return
        viewModelScope.launch {
            if (crumb.isSaf && crumb.treeUriString != null) {
                val created = safHelper.createDirectory(
                    Uri.parse(crumb.treeUriString),
                    Uri.parse(crumb.pathOrUri),
                    name
                )
                if (created != null) {
                    refreshDirectory()
                    _snackbarEvents.tryEmit("Created folder \"$name\"")
                } else {
                    _snackbarEvents.tryEmit("Could not create folder in mounted location")
                }
            } else {
                repository.createLocalFolder(File(crumb.pathOrUri), name)
                    .onSuccess {
                        logEvent(it.name, "Created folder", it.pathOrUri, FileCategory.FOLDER)
                        refreshDirectory()
                        refreshCleanerAndAnalytics()
                        _snackbarEvents.tryEmit("Created folder \"${it.name}\"")
                    }
                    .onFailure { _snackbarEvents.tryEmit(it.message ?: "Folder creation failed") }
            }
        }
    }

    fun createFile(name: String, content: String) {
        val crumb = _uiState.value.breadcrumbs.lastOrNull() ?: return
        viewModelScope.launch {
            if (crumb.isSaf && crumb.treeUriString != null) {
                val mime = FileFormatters.guessMimeType(name)
                val created = safHelper.createFile(
                    Uri.parse(crumb.treeUriString),
                    Uri.parse(crumb.pathOrUri),
                    name,
                    mime,
                    content.toByteArray(Charsets.UTF_8)
                )
                if (created != null) {
                    refreshDirectory()
                    _snackbarEvents.tryEmit("Created \"$name\"")
                } else {
                    _snackbarEvents.tryEmit("Could not create file in mounted location")
                }
            } else {
                repository.createLocalFile(File(crumb.pathOrUri), name, content)
                    .onSuccess {
                        logEvent(it.name, "Created file", it.pathOrUri, it.category)
                        refreshDirectory()
                        refreshCleanerAndAnalytics()
                        _snackbarEvents.tryEmit("Created \"${it.name}\"")
                    }
                    .onFailure { _snackbarEvents.tryEmit(it.message ?: "File creation failed") }
            }
        }
    }

    fun importUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val crumb = _uiState.value.breadcrumbs.lastOrNull() ?: return
        val destDir = if (crumb.isSaf) repository.workspaceRoot else File(crumb.pathOrUri)
        viewModelScope.launch {
            repository.importUrisToLocalDir(uris, destDir)
                .onSuccess { count ->
                    logEvent("$count imported file(s)", "Imported", destDir.absolutePath, FileCategory.OTHER)
                    if (crumb.isSaf) selectRoot(workspaceRootModel) else refreshDirectory()
                    refreshCleanerAndAnalytics()
                    _snackbarEvents.tryEmit("Imported $count item(s) to ${destDir.name}")
                }
                .onFailure { _snackbarEvents.tryEmit("Import failed: ${it.message}") }
        }
    }

    fun renameEntry(entry: FileEntry, newName: String) {
        viewModelScope.launch {
            repository.renameEntry(entry, newName)
                .onSuccess { renamed ->
                    logEvent(renamed.name, "Renamed", renamed.pathOrUri, renamed.category, renamed.isSaf)
                    refreshDirectory()
                    refreshCleanerAndAnalytics()
                    _snackbarEvents.tryEmit("Renamed to \"${renamed.name}\"")
                }
                .onFailure { _snackbarEvents.tryEmit("Rename failed: ${it.message}") }
        }
    }

    fun duplicateEntry(entry: FileEntry) {
        viewModelScope.launch {
            repository.duplicateLocalEntry(entry)
                .onSuccess {
                    refreshDirectory()
                    refreshCleanerAndAnalytics()
                    _snackbarEvents.tryEmit("Created \"${it.name}\"")
                }
                .onFailure { _snackbarEvents.tryEmit(it.message ?: "Duplicate failed") }
        }
    }

    fun toggleStar(entry: FileEntry) {
        viewModelScope.launch {
            val starred = preferences.toggleStarred(entry.id)
            _snackbarEvents.tryEmit(if (starred) "Added \"${entry.name}\" to Starred" else "Removed from Starred")
        }
    }

    fun shareEntries(entries: List<FileEntry>) {
        val filesOnly = entries.filter { !it.isDirectory }
        if (filesOnly.isEmpty()) {
            _snackbarEvents.tryEmit("Select files (not folders) to share")
            return
        }
        val uris = filesOnly.map { repository.getShareableUri(it) }
        val mime = if (filesOnly.size == 1) filesOnly.first().mimeType else "*/*"
        _externalActions.tryEmit(ExternalAction.ShareFiles(uris, mime))
    }

    // --- Trash & Cleanup ---

    fun moveToTrash(entries: List<FileEntry>) {
        if (entries.isEmpty()) return
        viewModelScope.launch {
            repository.moveToTrash(entries)
                .onSuccess { count ->
                    _uiState.update { it.copy(selectedIds = emptySet()) }
                    refreshDirectory()
                    refreshCleanerAndAnalytics()
                    _snackbarEvents.tryEmit("Moved $count item(s) to Trash")
                }
                .onFailure { _snackbarEvents.tryEmit("Delete failed: ${it.message}") }
        }
    }

    fun restoreTrashItem(item: TrashItem) {
        viewModelScope.launch {
            repository.restoreFromTrash(item)
                .onSuccess {
                    refreshDirectory()
                    refreshCleanerAndAnalytics()
                    _snackbarEvents.tryEmit("Restored \"${item.originalName}\"")
                }
                .onFailure { _snackbarEvents.tryEmit(it.message ?: "Restore failed") }
        }
    }

    fun deleteTrashItemPermanently(item: TrashItem) {
        viewModelScope.launch {
            repository.deleteTrashItemPermanently(item)
                .onSuccess {
                    refreshCleanerAndAnalytics()
                    _snackbarEvents.tryEmit("Permanently deleted \"${item.originalName}\"")
                }
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repository.emptyTrash()
                .onSuccess { count ->
                    refreshCleanerAndAnalytics()
                    _snackbarEvents.tryEmit("Emptied $count item(s) from Trash")
                }
        }
    }

    fun refreshCleanerAndAnalytics() {
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzing = true) }
            val overview = repository.computeStorageOverview()
            val duplicates = repository.findDuplicates()
            val large = repository.findLargeFiles()
            val empty = repository.findEmptyItems()
            val trash = repository.listTrashItems()
            _uiState.update {
                it.copy(
                    storageOverview = overview,
                    duplicateGroups = duplicates,
                    largeFiles = large,
                    emptyItems = empty,
                    trashItems = trash,
                    isAnalyzing = false
                )
            }
        }
    }

    fun cleanDuplicateGroupKeepFirst(group: DuplicateGroup) {
        val toTrash = group.files.drop(1)
        if (toTrash.isEmpty()) return
        moveToTrash(toTrash)
    }

    fun cleanAllEmptyItems() {
        val empty = _uiState.value.emptyItems
        if (empty.isEmpty()) return
        moveToTrash(empty)
    }

    fun setLargeFileThresholdMb(mb: Long) {
        _uiState.update { it.copy(largeFileThresholdMb = mb) }
    }

    fun cancelActiveCleanScan() {
        activeScanJob?.cancel()
        activeScanJob = null
        _uiState.update {
            it.copy(
                isScanningJunk = false,
                isScanningMediaCleanup = false,
                isScanningBlur = false,
                isScanningApps = false
            )
        }
    }

    fun scanJunkFiles() {
        activeScanJob?.cancel()
        activeScanJob = viewModelScope.launch {
            _uiState.update { it.copy(isScanningJunk = true, junkProgressText = "Starting junk scan...") }
            val safRoots = _uiState.value.mountedRoots.filter { it.isSaf }
            val groups = CleanupScanners.scanJunkGroups(
                workspaceRoot = repository.workspaceRoot,
                previewCacheDir = previewCacheDir,
                mountedSafRoots = safRoots,
                safHelper = safHelper,
                onProgress = { msg -> _uiState.update { it.copy(junkProgressText = msg) } }
            )
            _uiState.update { it.copy(junkGroups = groups, isScanningJunk = false, junkProgressText = "") }
        }
    }

    fun scanMediaAndDownloadsCleanup() {
        activeScanJob?.cancel()
        activeScanJob = viewModelScope.launch {
            _uiState.update { it.copy(isScanningMediaCleanup = true) }
            val safRoots = _uiState.value.mountedRoots.filter { it.isSaf }
            val groups = CleanupScanners.scanMediaAndOldDownloads(
                workspaceRoot = repository.workspaceRoot,
                mountedSafRoots = safRoots,
                safHelper = safHelper
            )
            _uiState.update { it.copy(mediaCleanupGroups = groups, isScanningMediaCleanup = false) }
        }
    }

    fun scanBlurryPhotos() {
        activeScanJob?.cancel()
        activeScanJob = viewModelScope.launch {
            _uiState.update { it.copy(isScanningBlur = true, blurScanProgress = 0 to 0) }
            val safRoots = _uiState.value.mountedRoots.filter { it.isSaf }
            val candidates = BlurDetector.scanBlurryPhotos(
                context = getApplication(),
                workspaceRoot = repository.workspaceRoot,
                mountedSafRoots = safRoots,
                safHelper = safHelper,
                onProgress = { cur, total ->
                    _uiState.update { it.copy(blurScanProgress = cur to total) }
                }
            )
            _uiState.update { it.copy(blurryCandidates = candidates, isScanningBlur = false) }
        }
    }

    fun setBlurSensitivityThreshold(threshold: Float) {
        _uiState.update { it.copy(blurSensitivityThreshold = threshold) }
    }

    fun refreshUnusedApps() {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val granted = AppUsageAnalyzer.hasUsageStatsPermission(ctx)
            _uiState.update { it.copy(hasUsageAccess = granted, isScanningApps = granted) }
            if (!granted) {
                _uiState.update { it.copy(unusedApps = emptyList(), isScanningApps = false) }
                return@launch
            }
            val apps = AppUsageAnalyzer.findUnusedApps(ctx, unusedDaysThreshold = 30)
            _uiState.update { it.copy(unusedApps = apps, isScanningApps = false) }
        }
    }

    fun setCleanupNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setCleanupNotificationsEnabled(enabled)
            val ctx = getApplication<Application>()
            if (enabled) {
                CleanupNotificationHelper.scheduleWeeklyCleanup(ctx)
                _snackbarEvents.tryEmit("Weekly cleanup alerts enabled")
            } else {
                CleanupNotificationHelper.cancelWeeklyCleanup(ctx)
                _snackbarEvents.tryEmit("Weekly cleanup alerts disabled")
            }
        }
    }

    // --- Collections (Room) ---

    fun openAddToCollectionDialog(entries: List<FileEntry>) {
        if (entries.isEmpty()) return
        _uiState.update { it.copy(collectionTargetsForAdd = entries, selectedIds = emptySet()) }
    }

    fun closeAddToCollectionDialog() {
        _uiState.update { it.copy(collectionTargetsForAdd = null) }
    }

    fun createCollection(name: String, pinToHome: Boolean = false) {
        viewModelScope.launch {
            val id = collectionsRepository.createCollection(name, pinToHome)
            val pending = _uiState.value.collectionTargetsForAdd
            if (!pending.isNullOrEmpty()) {
                collectionsRepository.addEntriesToCollection(id, pending)
                _uiState.update { it.copy(collectionTargetsForAdd = null) }
                _snackbarEvents.tryEmit("Added ${pending.size} item(s) to \"$name\"")
            } else {
                _snackbarEvents.tryEmit("Created collection \"$name\"")
            }
        }
    }

    fun addEntriesToCollection(collectionId: Long, entries: List<FileEntry>) {
        viewModelScope.launch {
            collectionsRepository.addEntriesToCollection(collectionId, entries)
            _uiState.update { it.copy(collectionTargetsForAdd = null) }
            _snackbarEvents.tryEmit("Added ${entries.size} item(s) to collection")
        }
    }

    fun renameCollection(id: Long, newName: String) {
        viewModelScope.launch {
            collectionsRepository.renameCollection(id, newName)
            _snackbarEvents.tryEmit("Renamed collection to \"$newName\"")
        }
    }

    fun setCollectionPinned(id: Long, pinned: Boolean) {
        viewModelScope.launch {
            collectionsRepository.setPinned(id, pinned)
        }
    }

    fun deleteCollection(id: Long) {
        viewModelScope.launch {
            collectionsRepository.deleteCollection(id)
            if (_uiState.value.activeCollectionId == id) {
                _uiState.update { it.copy(activeCollectionId = null) }
            }
            _snackbarEvents.tryEmit("Deleted collection")
        }
    }

    fun removeItemFromCollection(collectionId: Long, entryId: String) {
        viewModelScope.launch {
            collectionsRepository.removeItemFromCollection(collectionId, entryId)
        }
    }

    fun openCollectionView(collectionId: Long?) {
        _uiState.update { it.copy(activeCollectionId = collectionId) }
    }

    fun openCollectionItem(item: com.example.data.collections.CollectionItemEntity) {
        val entry = item.toFileEntry()
        if (entry.isDirectory) {
            openCollectionView(null)
            if (entry.isSaf && entry.treeUriString != null) {
                val root = _uiState.value.mountedRoots.find { it.treeUriString == entry.treeUriString }
                if (root != null) {
                    _uiState.update {
                        it.copy(
                            currentRoot = root,
                            breadcrumbs = listOf(
                                BreadcrumbItem(entry.name, entry.pathOrUri, true, entry.treeUriString)
                            )
                        )
                    }
                    refreshDirectory()
                }
            } else if (File(entry.pathOrUri).exists()) {
                _uiState.update {
                    it.copy(
                        currentRoot = workspaceRootModel,
                        breadcrumbs = listOf(
                            BreadcrumbItem("Workspace", repository.workspaceRoot.absolutePath, false),
                            BreadcrumbItem(entry.name, entry.pathOrUri, false)
                        )
                    )
                }
                refreshDirectory()
            }
        } else {
            openEntry(entry)
        }
    }

    // --- ZIP Archives ---

    fun createZip(entries: List<FileEntry>, archiveName: String) {
        val crumb = _uiState.value.breadcrumbs.lastOrNull() ?: return
        val destDir = if (crumb.isSaf) repository.workspaceRoot else File(crumb.pathOrUri)
        viewModelScope.launch {
            repository.createZipArchive(entries, destDir, archiveName)
                .onSuccess { zipEntry ->
                    _uiState.update { it.copy(selectedIds = emptySet()) }
                    logEvent(zipEntry.name, "Compressed ZIP", zipEntry.pathOrUri, FileCategory.ARCHIVE)
                    refreshDirectory()
                    refreshCleanerAndAnalytics()
                    _snackbarEvents.tryEmit("Created archive \"${zipEntry.name}\"")
                }
                .onFailure { _snackbarEvents.tryEmit("Compression failed: ${it.message}") }
        }
    }

    private fun openZipViewer(entry: FileEntry) {
        _uiState.update { it.copy(zipViewer = ZipViewerState(entry, emptyList(), isLoading = true)) }
        viewModelScope.launch {
            repository.inspectZipArchive(entry)
                .onSuccess { items ->
                    _uiState.update {
                        it.copy(zipViewer = ZipViewerState(entry, items, isLoading = false))
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(zipViewer = null) }
                    _snackbarEvents.tryEmit("Cannot inspect archive: ${err.message}")
                }
        }
    }

    fun closeZipViewer() {
        _uiState.update { it.copy(zipViewer = null) }
    }

    fun extractZip(entry: FileEntry) {
        val crumb = _uiState.value.breadcrumbs.lastOrNull()
        val destDir = if (crumb != null && !crumb.isSaf) File(crumb.pathOrUri) else repository.workspaceRoot
        viewModelScope.launch {
            repository.extractZipArchive(entry, destDir)
                .onSuccess { extractedDir ->
                    closeZipViewer()
                    logEvent(extractedDir.name, "Extracted ZIP", extractedDir.pathOrUri, FileCategory.FOLDER)
                    refreshDirectory()
                    refreshCleanerAndAnalytics()
                    _snackbarEvents.tryEmit("Extracted to \"${extractedDir.name}\"")
                }
                .onFailure { _snackbarEvents.tryEmit("Extraction failed: ${it.message}") }
        }
    }

    // --- Viewers & Inspector ---

    fun openTextViewer(entry: FileEntry) {
        viewModelScope.launch {
            repository.readTextFile(entry)
                .onSuccess { content ->
                    _uiState.update {
                        it.copy(textViewer = TextViewerState(entry = entry, content = content))
                    }
                }
                .onFailure { _snackbarEvents.tryEmit("Could not read file: ${it.message}") }
        }
    }

    fun toggleTextEditMode() {
        _uiState.update { state ->
            val current = state.textViewer ?: return@update state
            state.copy(textViewer = current.copy(isEditing = !current.isEditing))
        }
    }

    fun updateTextViewerDraft(newText: String) {
        _uiState.update { state ->
            val current = state.textViewer ?: return@update state
            state.copy(textViewer = current.copy(content = newText))
        }
    }

    fun saveTextViewer() {
        val current = _uiState.value.textViewer ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(textViewer = current.copy(isSaving = true)) }
            repository.saveTextFile(current.entry, current.content)
                .onSuccess {
                    _uiState.update {
                        it.copy(textViewer = current.copy(isEditing = false, isSaving = false))
                    }
                    logEvent(current.entry.name, "Edited", current.entry.pathOrUri, current.entry.category, current.entry.isSaf)
                    refreshDirectory()
                    refreshCleanerAndAnalytics()
                    _snackbarEvents.tryEmit("Saved \"${current.entry.name}\"")
                }
                .onFailure { err ->
                    _uiState.update { it.copy(textViewer = current.copy(isSaving = false)) }
                    _snackbarEvents.tryEmit("Save failed: ${err.message}")
                }
        }
    }

    fun closeTextViewer() {
        _uiState.update { it.copy(textViewer = null) }
    }

    fun closeImageViewer() {
        _uiState.update { it.copy(imageViewer = null) }
    }

    fun closeMediaViewer() {
        _uiState.update { it.copy(mediaViewer = null) }
    }

    fun notifyMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun openProperties(entry: FileEntry) {
        _uiState.update { it.copy(propertiesViewer = PropertiesState(entry, null, isLoading = true)) }
        viewModelScope.launch {
            if (entry.isDirectory) {
                _uiState.update {
                    it.copy(propertiesViewer = PropertiesState(entry, null, isLoading = false))
                }
            } else {
                repository.computeChecksums(entry)
                    .onSuccess { sums ->
                        _uiState.update {
                            it.copy(propertiesViewer = PropertiesState(entry, sums, isLoading = false))
                        }
                    }
                    .onFailure {
                        _uiState.update {
                            it.copy(propertiesViewer = PropertiesState(entry, null, isLoading = false))
                        }
                    }
            }
        }
    }

    fun closeProperties() {
        _uiState.update { it.copy(propertiesViewer = null) }
    }

    // --- Batch Rename ---

    fun openBatchRename(entries: List<FileEntry>) {
        if (entries.isEmpty()) return
        _uiState.update { it.copy(batchRenameTargets = entries, selectedIds = emptySet()) }
    }

    fun closeBatchRename() {
        _uiState.update { it.copy(batchRenameTargets = null) }
    }

    fun previewBatchRename(
        entries: List<FileEntry>,
        prefix: String,
        suffix: String,
        findText: String,
        replaceText: String,
        useNumbering: Boolean,
        startNumber: Int
    ): List<BatchRenamePreview> = repository.previewBatchRename(
        entries, prefix, suffix, findText, replaceText, useNumbering, startNumber
    )

    fun applyBatchRename(previews: List<BatchRenamePreview>) {
        viewModelScope.launch {
            repository.applyBatchRename(previews)
                .onSuccess { count ->
                    closeBatchRename()
                    refreshDirectory()
                    _snackbarEvents.tryEmit("Batch renamed $count item(s)")
                }
                .onFailure { _snackbarEvents.tryEmit("Batch rename failed: ${it.message}") }
        }
    }

    // --- Safe Vault ---

    fun setupVaultPin(pin: String) {
        if (pin.length < 4) {
            _uiState.update { it.copy(vaultError = "PIN must be at least 4 digits") }
            return
        }
        viewModelScope.launch {
            val (hash, salt) = cryptoManager.createPinHash(pin)
            preferences.saveVaultPinCredentials(hash, salt)
            activeVaultPin = pin
            val items = repository.listVaultItems()
            _uiState.update {
                it.copy(
                    isPinConfigured = true,
                    isVaultUnlocked = true,
                    vaultItems = items,
                    vaultError = null
                )
            }
            _snackbarEvents.tryEmit("Safe Vault PIN configured & unlocked")
        }
    }

    fun unlockVault(pin: String) {
        viewModelScope.launch {
            val creds = preferences.getVaultPinCredentials()
            if (creds == null) {
                setupVaultPin(pin)
                return@launch
            }
            val (storedHash, storedSalt) = creds
            if (cryptoManager.verifyPin(pin, storedHash, storedSalt)) {
                activeVaultPin = pin
                val items = repository.listVaultItems()
                _uiState.update {
                    it.copy(
                        isVaultUnlocked = true,
                        vaultItems = items,
                        vaultError = null
                    )
                }
            } else {
                _uiState.update { it.copy(vaultError = "Incorrect PIN. Try again.") }
            }
        }
    }

    fun lockVault() {
        activeVaultPin = null
        _uiState.update { it.copy(isVaultUnlocked = false, vaultItems = emptyList(), vaultError = null) }
    }

    fun setVaultAuthMode(mode: VaultAuthMode) {
        viewModelScope.launch {
            preferences.setVaultAuthMode(mode)
            _uiState.update { it.copy(vaultError = null) }
        }
    }

    fun setupVaultPattern(pattern: String) {
        val nodes = pattern.split("-").filter { it.isNotBlank() }
        if (nodes.size < 4) {
            _uiState.update { it.copy(vaultError = "Connect at least 4 nodes for your pattern") }
            return
        }
        viewModelScope.launch {
            val (hash, salt) = cryptoManager.createPinHash(pattern)
            preferences.saveVaultPatternCredentials(hash, salt)
            preferences.setVaultAuthMode(VaultAuthMode.PATTERN)
            activeVaultPin = pattern
            val items = repository.listVaultItems()
            _uiState.update {
                it.copy(
                    isPatternConfigured = true,
                    vaultAuthMode = VaultAuthMode.PATTERN,
                    isVaultUnlocked = true,
                    vaultItems = items,
                    vaultError = null
                )
            }
            _snackbarEvents.tryEmit("Safe Vault pattern configured & unlocked")
        }
    }

    fun unlockVaultPattern(pattern: String) {
        viewModelScope.launch {
            val creds = preferences.getVaultPatternCredentials()
            if (creds == null) {
                setupVaultPattern(pattern)
                return@launch
            }
            val (storedHash, storedSalt) = creds
            if (cryptoManager.verifyPin(pattern, storedHash, storedSalt)) {
                activeVaultPin = pattern
                val items = repository.listVaultItems()
                _uiState.update {
                    it.copy(
                        isVaultUnlocked = true,
                        vaultItems = items,
                        vaultError = null
                    )
                }
            } else {
                _uiState.update { it.copy(vaultError = "Incorrect pattern. Try again.") }
            }
        }
    }

    fun setBiometricVaultEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setBiometricVaultEnabled(enabled)
            _snackbarEvents.tryEmit(if (enabled) "Biometric unlock enabled" else "Biometric unlock disabled")
        }
    }

    fun onBiometricUnlockSucceeded() {
        viewModelScope.launch {
            activeVaultPin = "folio_biometric_session"
            val items = repository.listVaultItems()
            _uiState.update {
                it.copy(
                    isVaultUnlocked = true,
                    vaultItems = items,
                    vaultError = null
                )
            }
        }
    }

    fun onBiometricUnlockError(error: String) {
        _uiState.update { it.copy(vaultError = error) }
    }

    fun moveEntriesToVault(entries: List<FileEntry>) {
        val pin = activeVaultPin
        if (!_uiState.value.isPinConfigured && !_uiState.value.isPatternConfigured) {
            _snackbarEvents.tryEmit("Configure your Safe Vault PIN or Pattern in the Vault tab first")
            return
        }
        if (pin == null) {
            _snackbarEvents.tryEmit("Unlock Safe Vault in the Vault tab to lock files")
            return
        }
        val fileEntries = entries.filter { !it.isDirectory }
        if (fileEntries.isEmpty()) {
            _snackbarEvents.tryEmit("Folders cannot be vaulted directly; select files")
            return
        }
        viewModelScope.launch {
            var locked = 0
            for (entry in fileEntries) {
                if (repository.lockFileInVault(entry, pin).isSuccess) locked++
            }
            val vaultList = repository.listVaultItems()
            _uiState.update { it.copy(selectedIds = emptySet(), vaultItems = vaultList) }
            refreshDirectory()
            refreshCleanerAndAnalytics()
            _snackbarEvents.tryEmit("Encrypted & locked $locked file(s) in Safe Vault")
        }
    }

    fun unlockVaultItem(item: VaultItem) {
        val pin = activeVaultPin ?: return
        viewModelScope.launch {
            repository.unlockVaultItemToWorkspace(item, pin)
                .onSuccess { restored ->
                    val updated = repository.listVaultItems()
                    _uiState.update { it.copy(vaultItems = updated) }
                    refreshDirectory()
                    refreshCleanerAndAnalytics()
                    _snackbarEvents.tryEmit("Decrypted \"${restored.name}\" back to Workspace")
                }
                .onFailure { _snackbarEvents.tryEmit("Decrypt failed: ${it.message}") }
        }
    }

    fun previewVaultItem(item: VaultItem) {
        val pin = activeVaultPin ?: return
        viewModelScope.launch {
            repository.decryptVaultItemToPreviewFile(item, pin)
                .onSuccess { tempEntry ->
                    when {
                        tempEntry.category == FileCategory.IMAGE -> _uiState.update { it.copy(imageViewer = tempEntry) }
                        tempEntry.category == FileCategory.AUDIO || tempEntry.category == FileCategory.VIDEO -> {
                            _uiState.update { it.copy(mediaViewer = tempEntry) }
                        }
                        FileFormatters.isTextReadable(tempEntry.name, tempEntry.mimeType) -> openTextViewer(tempEntry)
                        tempEntry.extension.equals("zip", ignoreCase = true) -> openZipViewer(tempEntry)
                        else -> _externalActions.tryEmit(
                            ExternalAction.OpenFile(tempEntry, repository.getShareableUri(tempEntry))
                        )
                    }
                }
                .onFailure { _snackbarEvents.tryEmit("Decrypt preview failed: ${it.message}") }
        }
    }

    fun shredVaultItem(item: VaultItem) {
        viewModelScope.launch {
            repository.shredVaultItem(item)
                .onSuccess {
                    _uiState.update { it.copy(vaultItems = repository.listVaultItems()) }
                    refreshCleanerAndAnalytics()
                    _snackbarEvents.tryEmit("Shredded \"${item.originalName}\" permanently")
                }
        }
    }

    // --- Starter Kit & Utilities ---

    fun generateStarterKit() {
        viewModelScope.launch {
            repository.createStarterWorkspace()
                .onSuccess { count ->
                    selectRoot(workspaceRootModel)
                    refreshCleanerAndAnalytics()
                    logEvent("Explorer Starter Kit", "Generated $count files", repository.workspaceRoot.absolutePath, FileCategory.FOLDER)
                    _snackbarEvents.tryEmit("Created $count starter files & folders in Workspace")
                }
                .onFailure { _snackbarEvents.tryEmit("Starter kit failed: ${it.message}") }
        }
    }

    fun clearRecentActivity() {
        viewModelScope.launch {
            preferences.clearRecentActivity()
            _snackbarEvents.tryEmit("Cleared recent activity log")
        }
    }

    fun openStarredOrRecent(pathOrUri: String, isSaf: Boolean) {
        if (isSaf) {
            _snackbarEvents.tryEmit("Open mounted folder from Browse tab")
            return
        }
        val file = File(pathOrUri)
        if (!file.exists()) {
            _snackbarEvents.tryEmit("Item no longer exists at original location")
            return
        }
        val entry = FileEntry(
            id = file.absolutePath,
            name = file.name,
            pathOrUri = file.absolutePath,
            isDirectory = file.isDirectory,
            sizeBytes = if (file.isDirectory) 0L else file.length(),
            lastModifiedMillis = file.lastModified(),
            mimeType = if (file.isDirectory) "vnd.android.document/directory" else FileFormatters.guessMimeType(file.name),
            category = FileFormatters.categorizeFile(file.name, FileFormatters.guessMimeType(file.name), file.isDirectory),
            isSaf = false,
            extension = file.extension
        )
        openEntry(entry)
    }

    private suspend fun logEvent(
        title: String,
        action: String,
        pathOrUri: String,
        category: FileCategory,
        isSaf: Boolean = false
    ) {
        preferences.logActivity(
            RecentActivity(
                id = UUID.randomUUID().toString(),
                title = title,
                action = action,
                timestampMillis = System.currentTimeMillis(),
                pathOrUri = pathOrUri,
                category = category,
                isSaf = isSaf
            )
        )
    }
}
