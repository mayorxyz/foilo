package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.unit.Density
import com.example.model.BreadcrumbItem
import com.example.model.FileCategory
import com.example.model.FileEntry
import com.example.model.MountedRoot
import com.example.model.RecentActivity
import com.example.model.StorageOverview
import com.example.model.VaultAuthMode
import com.example.model.ViewMode
import com.example.ui.FolioUiState
import com.example.ui.screens.BrowseScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.FolioTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FolioUiRedesignTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleState(viewMode: ViewMode = ViewMode.LIST): FolioUiState {
        val root = MountedRoot("workspace", "Workspace", isSaf = false)
        val entries = listOf(
            FileEntry(
                id = "folder_docs",
                name = "Client Docs",
                pathOrUri = "/workspace/Client Docs",
                isDirectory = true,
                sizeBytes = 0L,
                lastModifiedMillis = 1_730_000_000_000L,
                mimeType = "inode/directory",
                category = FileCategory.FOLDER,
                childCount = 4
            ),
            FileEntry(
                id = "file_spec",
                name = "Q4_Roadmap.md",
                pathOrUri = "/workspace/Q4_Roadmap.md",
                isDirectory = false,
                sizeBytes = 18_432L,
                lastModifiedMillis = 1_730_005_000_000L,
                mimeType = "text/markdown",
                category = FileCategory.DOCUMENT,
                extension = "md"
            ),
            FileEntry(
                id = "file_photo",
                name = "Studio_Shoot.jpg",
                pathOrUri = "/workspace/Studio_Shoot.jpg",
                isDirectory = false,
                sizeBytes = 2_450_000L,
                lastModifiedMillis = 1_730_010_000_000L,
                mimeType = "image/jpeg",
                category = FileCategory.IMAGE,
                extension = "jpg"
            )
        )
        return FolioUiState(
            mountedRoots = listOf(root),
            currentRoot = root,
            breadcrumbs = listOf(BreadcrumbItem("Workspace", "/workspace", isSaf = false)),
            entries = entries,
            isLoading = false,
            viewMode = viewMode,
            recentActivities = listOf(
                RecentActivity(
                    id = "act_1",
                    title = "Q4_Roadmap.md",
                    action = "Edited",
                    timestampMillis = 1_730_005_000_000L,
                    pathOrUri = "/workspace/Q4_Roadmap.md",
                    category = FileCategory.DOCUMENT
                )
            ),
            storageOverview = StorageOverview(
                deviceTotalBytes = 128L * 1024L * 1024L * 1024L,
                deviceFreeBytes = 44L * 1024L * 1024L * 1024L,
                deviceUsedBytes = 84L * 1024L * 1024L * 1024L,
                workspaceTotalBytes = 2_468_432L,
                categoryBreakdown = mapOf(
                    FileCategory.IMAGE to 2_450_000L,
                    FileCategory.DOCUMENT to 18_432L
                ),
                fileCount = 2,
                folderCount = 1
            )
        )
    }

    @Test
    fun homeScreenRendersInLightAndDarkThemesAndNavigates() {
        var dark by mutableStateOf(false)
        var navigatedCategory: FileCategory? = FileCategory.OTHER
        var openedVault = false
        val state = sampleState()

        composeTestRule.setContent {
            FolioTheme(darkTheme = dark) {
                HomeScreen(
                    state = state,
                    onNavigateToBrowse = { navigatedCategory = it },
                    onNavigateToClean = {},
                    onNavigateToVault = { openedVault = true },
                    onNavigateToTools = {},
                    onOpenPath = { _, _ -> },
                    onOpenEntry = {},
                    onOpenProperties = {},
                    onOpenCollection = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_storage_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_lazy_list").performScrollToKey("home_quick_access")
        composeTestRule.onNodeWithTag("quick_recent").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_vault").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_vault").performClick()
        composeTestRule.waitForIdle()
        assertTrue(openedVault)

        composeTestRule.onNodeWithTag("home_lazy_list").performScrollToKey("home_categories")
        composeTestRule.onNodeWithTag("home_cat_folder").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_cat_folder").performClick()
        composeTestRule.waitForIdle()
        assertEquals(FileCategory.FOLDER, navigatedCategory)

        composeTestRule.onNodeWithTag("home_lazy_list").performScrollToKey("home_recent_act_1_1730005000000")
        composeTestRule.onNodeWithText("Q4_Roadmap.md").assertIsDisplayed()

        // Switch to Dark Theme and re-verify key elements
        dark = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_lazy_list").performScrollToKey("home_storage_card")
        composeTestRule.onNodeWithTag("home_storage_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_lazy_list").performScrollToKey("home_categories")
        composeTestRule.onNodeWithTag("home_cat_document").assertIsDisplayed()
    }

    @Test
    fun browseScreenRendersListAndGridInLightAndDarkThemes() {
        var dark by mutableStateOf(false)
        var viewMode by mutableStateOf(ViewMode.LIST)
        var toggleCount = 0

        composeTestRule.setContent {
            FolioTheme(darkTheme = dark) {
                BrowseScreen(
                    state = sampleState(viewMode = viewMode),
                    onSelectRoot = {},
                    onOpenDownloadsShortcut = {},
                    onMountFolderRequest = {},
                    onImportMediaRequest = {},
                    onImportDocumentsRequest = {},
                    onOpenEntry = {},
                    onNavigateBreadcrumb = {},
                    onNavigateUp = { false },
                    onSearchChange = {},
                    onFilterCategory = {},
                    onDateFilter = {},
                    onSizeFilter = {},
                    onSortOption = {},
                    onToggleViewMode = {
                        toggleCount++
                        viewMode = if (viewMode == ViewMode.LIST) ViewMode.GRID else ViewMode.LIST
                    },
                    onToggleSelection = {},
                    onSelectAll = {},
                    onClearSelection = {},
                    onCreateFolder = {},
                    onCreateFile = { _, _ -> },
                    onRenameEntry = { _, _ -> },
                    onDuplicateEntry = {},
                    onToggleStar = {},
                    onStageClipboard = { _, _ -> },
                    onPasteClipboard = {},
                    onClearClipboard = {},
                    onCreateZip = { _, _ -> },
                    onExtractZip = {},
                    onOpenProperties = {},
                    onOpenBatchRename = {},
                    onLockInVault = {},
                    onShareEntries = {},
                    onMoveToTrash = {},
                    onOpenCollection = {},
                    onAddToCollection = {},
                    onGenerateStarterKit = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("browse_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("view_mode_toggle_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("Client Docs").assertIsDisplayed()
        composeTestRule.onNodeWithText("Q4_Roadmap.md").assertIsDisplayed()

        // Toggle to Grid view and Dark theme
        dark = true
        composeTestRule.onNodeWithTag("view_mode_grid_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, toggleCount)
        composeTestRule.onNodeWithText("Client Docs").assertIsDisplayed()
        composeTestRule.onNodeWithTag("browse_grid_list").performScrollToKey("file_photo")
        composeTestRule.onNodeWithText("Studio_Shoot.jpg").assertIsDisplayed()
    }

    @Test
    fun homeScreenSupports200PercentFontScaleWithoutFailure() {
        val state = sampleState()
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 2f)) {
                FolioTheme(darkTheme = false) {
                    HomeScreen(
                        state = state,
                        onNavigateToBrowse = {},
                        onNavigateToClean = {},
                        onNavigateToVault = {},
                        onNavigateToTools = {},
                        onOpenPath = { _, _ -> },
                        onOpenEntry = {},
                        onOpenProperties = {},
                        onOpenCollection = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_storage_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_lazy_list").performScrollToKey("home_categories")
        composeTestRule.onNodeWithTag("home_cat_folder").assertIsDisplayed()
    }

    @Test
    fun vaultPinKeypadSubmitsPinCorrectly() {
        var submittedPin: String? = null
        val lockedState = FolioUiState(
            isPinConfigured = true,
            vaultAuthMode = VaultAuthMode.PIN,
            isVaultUnlocked = false
        )

        composeTestRule.setContent {
            FolioTheme(darkTheme = true) {
                VaultScreen(
                    state = lockedState,
                    onSetupPin = {},
                    onUnlockPin = { submittedPin = it },
                    onSetAuthMode = {},
                    onSetupPattern = {},
                    onUnlockPattern = {},
                    onToggleBiometrics = {},
                    onRequestBiometricUnlock = {},
                    onLockVault = {},
                    onPreviewVaultItem = {},
                    onUnlockVaultItem = {},
                    onShredVaultItem = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pin_key_1").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("pin_key_2").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("pin_key_3").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("pin_key_4").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("vault_unlock_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals("1234", submittedPin)
    }
}
