package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.storage.StorageManager
import android.os.storage.StorageVolume
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.FileOperationsRepository
import com.example.data.SafFileHelper
import com.example.data.VaultCryptoManager
import com.example.data.collections.CollectionsRepository
import com.example.data.collections.FolioDatabase
import com.example.data.collections.toFileEntry
import com.example.data.scanners.BlurDetector
import com.example.data.scanners.CleanupScanners
import com.example.data.scanners.StorageVolumeScanner
import com.example.model.DateRangeFilter
import com.example.model.FileCategory
import com.example.model.FileEntry
import com.example.model.JunkCategory
import com.example.model.MediaCleanupCategory
import com.example.model.SizeRangeFilter
import com.example.model.SortOption
import com.example.util.FileFormatters
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FolioNewFeaturesTest {

    private lateinit var context: Context
    private lateinit var repo: FileOperationsRepository
    private lateinit var db: FolioDatabase
    private lateinit var collectionsRepo: CollectionsRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.filesDir.deleteRecursively()
        context.cacheDir.deleteRecursively()
        repo = FileOperationsRepository(context, SafFileHelper(context), VaultCryptoManager())
        db = Room.inMemoryDatabaseBuilder(context, FolioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        collectionsRepo = CollectionsRepository(db.collectionDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun junkDetectionClassifiesAndScansGroupsCorrectly() = runBlocking {
        assertEquals(JunkCategory.TEMP_BACKUP, CleanupScanners.classifyJunkCategory("draft.tmp", "docs/draft.tmp"))
        assertEquals(JunkCategory.TEMP_BACKUP, CleanupScanners.classifyJunkCategory("config.bak", "config.bak"))
        assertEquals(JunkCategory.CACHE_LOGS, CleanupScanners.classifyJunkCategory("sync.log", "logs/sync.log"))
        assertEquals(JunkCategory.CACHE_LOGS, CleanupScanners.classifyJunkCategory("index.cache", "index.cache"))
        assertEquals(
            JunkCategory.THUMBNAILS_APP_CACHE,
            CleanupScanners.classifyJunkCategory("img01.jpg", ".thumbnails/img01.jpg")
        )
        assertNull(CleanupScanners.classifyJunkCategory("report.pdf", "docs/report.pdf"))

        File(repo.workspaceRoot, "session.tmp").writeBytes(ByteArray(512))
        File(repo.workspaceRoot, "app.log").writeBytes(ByteArray(256))
        val previewDir = File(context.cacheDir, "folio_preview").apply { mkdirs() }
        File(previewDir, "thumb_1.png").writeBytes(ByteArray(128))
        File(repo.workspaceRoot, "important.txt").writeText("keep me")

        val groups = CleanupScanners.scanJunkGroups(
            workspaceRoot = repo.workspaceRoot,
            previewCacheDir = previewDir,
            mountedSafRoots = emptyList(),
            safHelper = SafFileHelper(context)
        )

        val categories = groups.map { it.category }.toSet()
        assertTrue(categories.contains(JunkCategory.TEMP_BACKUP))
        assertTrue(categories.contains(JunkCategory.CACHE_LOGS))
        assertTrue(categories.contains(JunkCategory.THUMBNAILS_APP_CACHE))
        assertEquals(512L, groups.first { it.category == JunkCategory.TEMP_BACKUP }.totalBytes)
        assertEquals(256L, groups.first { it.category == JunkCategory.CACHE_LOGS }.totalBytes)
        assertEquals(128L, groups.first { it.category == JunkCategory.THUMBNAILS_APP_CACHE }.totalBytes)
    }

    @Test
    fun blurScoreDistinguishesFlatBlurredImageFromSharpPattern() = runBlocking {
        val blurryBmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(120, 120, 120))
        }
        val sharpBmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sharpBmp)
        val whitePaint = Paint().apply { color = Color.WHITE }
        val blackPaint = Paint().apply { color = Color.BLACK }
        for (y in 0 until 64 step 4) {
            for (x in 0 until 64 step 4) {
                val p = if (((x + y) / 4) % 2 == 0) whitePaint else blackPaint
                canvas.drawRect(x.toFloat(), y.toFloat(), (x + 4).toFloat(), (y + 4).toFloat(), p)
            }
        }

        val blurryVariance = BlurDetector.computeLaplacianVariance(blurryBmp)
        val sharpVariance = BlurDetector.computeLaplacianVariance(sharpBmp)

        assertTrue("Flat image should have near-zero variance, got $blurryVariance", blurryVariance < 5.0)
        assertTrue("High-contrast pattern should have high variance ($sharpVariance)", sharpVariance > 500.0)
        assertTrue(sharpVariance > blurryVariance * 50.0)

        // End-to-end scan & cache verification
        val flatFile = File(repo.workspaceRoot, "blurry_shot.png")
        FileOutputStream(flatFile).use { blurryBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val sharpFile = File(repo.workspaceRoot, "sharp_shot.png")
        FileOutputStream(sharpFile).use { sharpBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }

        val candidates = BlurDetector.scanBlurryPhotos(
            context = context,
            workspaceRoot = repo.workspaceRoot,
            mountedSafRoots = emptyList(),
            safHelper = SafFileHelper(context)
        )
        assertEquals(2, candidates.size)
        assertEquals("blurry_shot.png", candidates.first().entry.name)
        assertTrue(File(context.cacheDir, "blur_scores_cache.json").exists())
    }

    @Test
    fun mediaAndOldDownloadsFilterClassifiesCorrectly() = runBlocking {
        val now = System.currentTimeMillis()
        val fortyDaysAgo = now - 40L * 24L * 60L * 60L * 1000L
        val twoDaysAgo = now - 2L * 24L * 60L * 60L * 1000L

        assertEquals(
            MediaCleanupCategory.SCREENSHOTS,
            CleanupScanners.classifyMediaCleanup(
                fileName = "Screenshot_20260101.png",
                folderPath = "Pictures",
                category = FileCategory.IMAGE,
                lastModifiedMillis = twoDaysAgo,
                nowMillis = now,
                isDownloadFolder = false
            )
        )
        assertEquals(
            MediaCleanupCategory.MESSAGING_MEDIA,
            CleanupScanners.classifyMediaCleanup(
                fileName = "IMG-20260102-WA0004.jpg",
                folderPath = "WhatsApp/Media",
                category = FileCategory.IMAGE,
                lastModifiedMillis = twoDaysAgo,
                nowMillis = now,
                isDownloadFolder = false
            )
        )
        assertEquals(
            MediaCleanupCategory.OLD_DOWNLOADS,
            CleanupScanners.classifyMediaCleanup(
                fileName = "installer_v1.pdf",
                folderPath = "Downloads",
                category = FileCategory.DOCUMENT,
                lastModifiedMillis = fortyDaysAgo,
                nowMillis = now,
                isDownloadFolder = true
            )
        )
        assertNull(
            CleanupScanners.classifyMediaCleanup(
                fileName = "recent.pdf",
                folderPath = "Downloads",
                category = FileCategory.DOCUMENT,
                lastModifiedMillis = twoDaysAgo,
                nowMillis = now,
                isDownloadFolder = true
            )
        )

        val dlDir = repo.getOrCreateWorkspaceDownloadsDir()
        val oldDl = File(dlDir, "archive_old.pdf").apply {
            writeText("old")
            setLastModified(fortyDaysAgo)
        }
        val freshDl = File(dlDir, "archive_new.pdf").apply {
            writeText("fresh")
            setLastModified(twoDaysAgo)
        }
        File(repo.workspaceRoot, "Screenshot_home.png").writeBytes(ByteArray(32))

        val groups = CleanupScanners.scanMediaAndOldDownloads(
            workspaceRoot = repo.workspaceRoot,
            mountedSafRoots = emptyList(),
            safHelper = SafFileHelper(context),
            nowMillis = now
        )
        val oldGroup = groups.firstOrNull { it.category == MediaCleanupCategory.OLD_DOWNLOADS }
        assertNotNull(oldGroup)
        assertEquals(1, oldGroup!!.items.size)
        assertEquals(oldDl.name, oldGroup.items.first().name)
        assertFalse(oldGroup.items.any { it.name == freshDl.name })
        assertTrue(groups.any { it.category == MediaCleanupCategory.SCREENSHOTS })
    }

    @Test
    fun collectionsRoomCrudAndCascadeDeleteWork() = runBlocking {
        val colId = collectionsRepo.createCollection("Tax Docs", pinToHome = true)
        val entry = FileEntry(
            id = "/workspace/tax_2026.pdf",
            name = "tax_2026.pdf",
            pathOrUri = "/workspace/tax_2026.pdf",
            isDirectory = false,
            sizeBytes = 4096L,
            lastModifiedMillis = 123456L,
            mimeType = "application/pdf",
            category = FileCategory.DOCUMENT,
            extension = "pdf"
        )
        collectionsRepo.addEntriesToCollection(colId, listOf(entry))

        var all = collectionsRepo.collections.first()
        assertEquals(1, all.size)
        assertEquals("Tax Docs", all.first().collection.name)
        assertTrue(all.first().collection.isPinnedToHome)
        assertEquals(1, all.first().items.size)
        assertEquals("tax_2026.pdf", all.first().items.first().toFileEntry().name)

        collectionsRepo.renameCollection(colId, "Tax 2026 Archive")
        collectionsRepo.setPinned(colId, false)
        all = collectionsRepo.collections.first()
        assertEquals("Tax 2026 Archive", all.first().collection.name)
        assertFalse(all.first().collection.isPinnedToHome)

        collectionsRepo.removeItemFromCollection(colId, entry.id)
        all = collectionsRepo.collections.first()
        assertTrue(all.first().items.isEmpty())

        collectionsRepo.deleteCollection(colId)
        all = collectionsRepo.collections.first()
        assertTrue(all.isEmpty())
    }

    @Test
    fun storageVolumeScannerReportsVolumesAndParsesUuids() {
        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as StorageManager
        val shadowSm = Shadows.shadowOf(storageManager)

        val primaryDir = File(context.filesDir, "vol_primary").apply { mkdirs() }
        val sdDir = File(context.filesDir, "vol_sd").apply { mkdirs() }
        org.robolectric.shadows.ShadowStatFs.registerStats(primaryDir.absolutePath, 1000, 400, 400)
        org.robolectric.shadows.ShadowStatFs.registerStats(sdDir.absolutePath, 2000, 500, 500)

        val primaryVol = org.robolectric.shadows.StorageVolumeBuilder(
            "primary",
            primaryDir,
            "Internal Shared Storage",
            android.os.Process.myUserHandle(),
            android.os.Environment.MEDIA_MOUNTED
        ).setIsPrimary(true).build()

        val sdUuid = UUID.randomUUID()
        val sdVol = org.robolectric.shadows.StorageVolumeBuilder(
            "sdcard_ext",
            sdDir,
            "SanDisk SD Card",
            android.os.Process.myUserHandle(),
            android.os.Environment.MEDIA_MOUNTED
        ).setIsRemovable(true).setFsUuid(sdUuid.toString()).build()

        shadowSm.addStorageVolume(primaryVol)
        shadowSm.addStorageVolume(sdVol)

        val stats = StorageVolumeScanner.getStorageVolumesStats(context)
        assertEquals(2, stats.size)

        val primaryStat = stats.firstOrNull { it.isPrimary }
        assertNotNull(primaryStat)
        assertFalse(primaryStat!!.isRemovable)

        val sdStat = stats.firstOrNull { it.isRemovable }
        assertNotNull(sdStat)
        assertEquals("SanDisk SD Card", sdStat!!.description)
        assertEquals(android.os.Environment.MEDIA_MOUNTED, sdStat.state)
        assertTrue(sdStat.totalBytes > 0L)
        assertEquals(sdStat.totalBytes - sdStat.freeBytes, sdStat.usedBytes)
        assertEquals(primaryVol.storageUuid, StorageVolumeScanner.parseVolumeUuid(primaryVol))
        assertEquals(sdVol.storageUuid, StorageVolumeScanner.parseVolumeUuid(sdVol))
    }

    @Test
    fun appsCategoryAndSearchDateSizeFiltersWork() = runBlocking {
        assertEquals(
            FileCategory.APPS,
            FileFormatters.categorizeFile("folio-release.apk", "application/vnd.android.package-archive", false)
        )

        val smallRecent = File(repo.workspaceRoot, "small.txt").apply {
            writeText("hi")
            setLastModified(System.currentTimeMillis())
        }
        val oldLarge = File(repo.workspaceRoot, "old_archive.zip").apply {
            writeBytes(ByteArray(2 * 1024 * 1024))
            setLastModified(System.currentTimeMillis() - 40L * 24L * 60L * 60L * 1000L)
        }

        val onlyOld = repo.listLocalDirectory(
            dir = repo.workspaceRoot,
            showHidden = false,
            sortOption = SortOption.NAME_ASC,
            query = "",
            categoryFilter = null,
            dateFilter = DateRangeFilter.OLDER_THAN_30_DAYS,
            sizeFilter = SizeRangeFilter.ANY
        )
        assertEquals(listOf(oldLarge.name), onlyOld.map { it.name })

        val onlyUnder1Mb = repo.listLocalDirectory(
            dir = repo.workspaceRoot,
            showHidden = false,
            sortOption = SortOption.NAME_ASC,
            query = "",
            categoryFilter = null,
            dateFilter = DateRangeFilter.TODAY,
            sizeFilter = SizeRangeFilter.UNDER_1MB
        )
        assertEquals(listOf(smallRecent.name), onlyUnder1Mb.map { it.name })
    }
}
