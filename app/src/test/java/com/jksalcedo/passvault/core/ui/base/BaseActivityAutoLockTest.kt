package com.jksalcedo.passvault.core.ui.base

import androidx.test.core.app.ApplicationProvider
import com.jksalcedo.passvault.PassVaultApplication
import com.jksalcedo.passvault.core.util.SessionManager
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = PassVaultApplication::class)
class BaseActivityAutoLockTest {

    private lateinit var app: PassVaultApplication

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        SessionManager.isUnlocked = true
        app.container.preferenceRepository.setAutoLockTimeout(1_000L)
    }

    @After
    fun tearDown() {
        SessionManager.isUnlocked = false
    }

    @Test
    fun `stale interaction time locks the screen on resume`() {
        app.container.preferenceRepository.setLastInteractionTime(
            System.currentTimeMillis() - 10_000L
        )

        val controller = Robolectric.buildActivity(TestBaseActivity::class.java).create().start()
        controller.resume()

        assertTrue(controller.get().isFinishing)
    }

    @Test
    fun `recording interaction prevents an immediate auto lock`() {
        app.container.preferenceRepository.setLastInteractionTime(
            System.currentTimeMillis() - 10_000L
        )

        val controller = Robolectric.buildActivity(TestBaseActivity::class.java).create().start()
        // Simulates returning from the system file picker: the picker was open longer than
        // the auto-lock timeout, but the result was just delivered to the app.
        app.recordInteraction()
        controller.resume()

        assertFalse(controller.get().isFinishing)
    }

    private class TestBaseActivity : BaseActivity() {
        override fun onCreate(savedInstanceState: android.os.Bundle?) {
            setTheme(com.jksalcedo.passvault.R.style.Theme_PassVault)
            super.onCreate(savedInstanceState)
        }
    }
}
