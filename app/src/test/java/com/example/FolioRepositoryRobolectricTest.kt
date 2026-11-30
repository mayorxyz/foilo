package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.FileOperationsRepository
import com.example.data.SafFileHelper
import com.example.data.VaultCryptoManager
import com.example.model.SortOption
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FolioRepositoryRobolectricTest {

    private lateinit var context: Context
    private lateinit var repo: FileOperationsRepository
    private lateinit var crypto: VaultCryptoManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.filesDir.deleteRecursively()
        crypto = VaultCryptoManager()
        repo = FileOperationsRepository(context, SafFileHelper(context), crypto)
    }

    @Test
    fun createListRenameAndTrashRestoreFlow() = runBlocking {
        val folder = repo.createLocalFolder(repo.workspaceRoot, "Invoices").getOrThrow()
        assertTrue(folder.isDirectory)

        val file = repo.createLocalFile(File(folder.pathOrUri), "bill.txt", "Amount: 42").getOrThrow()
        assertFalse(file.isDirectory)

        val renamed = repo.renameEntry(file, "receipt.txt").getOrThrow()
        assertEquals("receipt.txt", renamed.name)

        val trashedCount = repo.moveToTrash(listOf(renamed)).getOrThrow()
        assertEquals(1, trashedCount)
        assertFalse(File(renamed.pathOrUri).exists())

        val trashItems = repo.listTrashItems()
        assertEquals(1, trashItems.size)
        repo.restoreFromTrash(trashItems.first()).getOrThrow()

        val listed = repo.listLocalDirectory(File(folder.pathOrUri), false, SortOption.NAME_ASC, "", null)
        assertEquals(1, listed.size)
        assertEquals("receipt.txt", listed.first().name)
    }

    @Test
    fun zipCompressInspectAndExtract() = runBlocking {
        val f1 = repo.createLocalFile(repo.workspaceRoot, "alpha.txt", "Alpha content").getOrThrow()
        val f2 = repo.createLocalFile(repo.workspaceRoot, "beta.json", "{\"ok\":true}").getOrThrow()

        val zipEntry = repo.createZipArchive(listOf(f1, f2), repo.workspaceRoot, "bundle").getOrThrow()
        assertEquals("bundle.zip", zipEntry.name)

        val entries = repo.inspectZipArchive(zipEntry).getOrThrow()
        assertEquals(2, entries.size)

        val extractedDir = repo.extractZipArchive(zipEntry, repo.workspaceRoot).getOrThrow()
        assertTrue(File(extractedDir.pathOrUri, "alpha.txt").exists())
        assertTrue(File(extractedDir.pathOrUri, "beta.json").exists())
    }

    @Test
    fun duplicateDetectionAndBatchRename() = runBlocking {
        val a = repo.createLocalFile(repo.workspaceRoot, "doc_a.md", "identical payload").getOrThrow()
        val b = repo.createLocalFile(repo.workspaceRoot, "doc_b.md", "identical payload").getOrThrow()

        val duplicates = repo.findDuplicates()
        assertEquals(1, duplicates.size)
        assertEquals(2, duplicates.first().files.size)

        val previews = repo.previewBatchRename(
            entries = listOf(a, b),
            prefix = "v2_",
            suffix = "",
            findText = "doc",
            replaceText = "note",
            useNumbering = true,
            startNumber = 1
        )
        assertEquals("v2_note_a_001.md", previews[0].newName)
        assertEquals("v2_note_b_002.md", previews[1].newName)

        val renamedCount = repo.applyBatchRename(previews).getOrThrow()
        assertEquals(2, renamedCount)
    }

    @Test
    fun vaultPinHashingAndAesGcmRoundTrip() = runBlocking {
        val (hash, salt) = crypto.createPinHash("2580")
        assertTrue(crypto.verifyPin("2580", hash, salt))
        assertFalse(crypto.verifyPin("9999", hash, salt))

        val secretDoc = repo.createLocalFile(repo.workspaceRoot, "keys.txt", "TOP_SECRET_VALUE").getOrThrow()
        val vaultItem = repo.lockFileInVault(secretDoc, "2580").getOrThrow()
        assertFalse(File(secretDoc.pathOrUri).exists())
        assertTrue(File(vaultItem.encryptedFilePath).exists())

        val restored = repo.unlockVaultItemToWorkspace(vaultItem, "2580").getOrThrow()
        assertEquals("TOP_SECRET_VALUE", File(restored.pathOrUri).readText())
    }
}
