package com.jksalcedo.passvault.core.backup

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.jksalcedo.passvault.data.repository.PreferenceRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class BackupStorageTest {

    private lateinit var context: Context
    private lateinit var preferences: PreferenceRepository
    private lateinit var backupsDirectory: File

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        preferences = PreferenceRepository(context).apply { clear() }
        backupsDirectory = File(context.getExternalFilesDir(null), "backups")
        backupsDirectory.deleteRecursively()
        backupsDirectory.mkdirs()
    }

    @After
    fun tearDown() {
        backupsDirectory.deleteRecursively()
        preferences.clear()
    }

    @Test
    fun `prune keeps the newest backups up to the retention limit`() {
        preferences.setBackupRetention(2)
        (1..5).forEach { day ->
            createBackup("passvault_backup_2026-01-0${day}_00-00-00.json", 1_000L + day)
        }

        val deleted = BackupStorage.pruneBackups(context, preferences)

        assertEquals(3, deleted)
        assertEquals(
            listOf(
                "passvault_backup_2026-01-05_00-00-00.json",
                "passvault_backup_2026-01-04_00-00-00.json"
            ),
            backupsDirectory.listFiles()!!.map { it.name }.sortedDescending()
        )
    }

    @Test
    fun `prune includes backups created with an older filename pattern`() {
        preferences.setBackupRetention(2)

        // Created before the user changed the pattern.
        createBackup("passvault_backup_2026-01-01_00-00-00.json", 1_000L)
        createBackup("passvault_backup_2026-01-02_00-00-00.json", 2_000L)

        // Created after the user changed the pattern.
        preferences.setBackupFileNameFormat("custom_{timestamp}")
        createBackup("custom_2026-01-03_00-00-00.json", 3_000L)

        val deleted = BackupStorage.pruneBackups(context, preferences)

        assertEquals(1, deleted)
        assertEquals(
            listOf(
                "custom_2026-01-03_00-00-00.json",
                "passvault_backup_2026-01-02_00-00-00.json"
            ),
            backupsDirectory.listFiles()!!.map { it.name }.sorted()
        )
    }

    @Test
    fun `prune does nothing when retention is unlimited`() {
        preferences.setBackupRetention(-1)
        (1..3).forEach { day ->
            createBackup("passvault_backup_2026-02-0${day}_00-00-00.json", 1_000L + day)
        }

        assertEquals(0, BackupStorage.pruneBackups(context, preferences))
        assertEquals(3, backupsDirectory.listFiles()!!.size)
    }

    private fun createBackup(name: String, lastModified: Long) {
        File(backupsDirectory, name).apply {
            writeText("backup")
            setLastModified(lastModified)
        }
    }
}
