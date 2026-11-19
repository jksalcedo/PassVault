package com.jksalcedo.passvault.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class PreferenceRepositoryTest {

    private lateinit var preferences: PreferenceRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        preferences = PreferenceRepository(context).apply { clear() }
    }

    @After
    fun tearDown() {
        preferences.clear()
    }

    @Test
    fun `filename formats always include the default pattern`() {
        assertTrue(
            preferences.getBackupFileNameFormats()
                .contains("passvault_backup_{timestamp}")
        )
    }

    @Test
    fun `changing the filename format keeps previous patterns for retention`() {
        preferences.setBackupFileNameFormat("old_{timestamp}")
        preferences.setBackupFileNameFormat("new_{timestamp}")

        val formats = preferences.getBackupFileNameFormats()

        assertTrue(formats.contains("passvault_backup_{timestamp}"))
        assertTrue(formats.contains("old_{timestamp}"))
        assertTrue(formats.contains("new_{timestamp}"))
        assertEquals("new_{timestamp}", preferences.getBackupFileNameFormat())
    }
}
