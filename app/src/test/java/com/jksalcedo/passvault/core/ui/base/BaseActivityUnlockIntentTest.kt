package com.jksalcedo.passvault.core.ui.base

import android.content.Context
import android.content.Intent
import androidx.core.content.IntentCompat
import androidx.test.core.app.ApplicationProvider
import com.jksalcedo.passvault.presentation.settings.SettingsActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class BaseActivityUnlockIntentTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `screens that opt in are restored after unlock`() {
        val intent = BaseActivity.createUnlockIntent(
            context = context,
            targetActivity = SettingsActivity::class.java,
            redirect = true
        )

        val redirectIntent = IntentCompat.getParcelableExtra(
            intent,
            BaseActivity.EXTRA_REDIRECT_INTENT,
            Intent::class.java
        )

        assertEquals(SettingsActivity::class.java.name, redirectIntent?.component?.className)
    }

    @Test
    fun `screens that do not opt in return to the main vault`() {
        val intent = BaseActivity.createUnlockIntent(
            context = context,
            targetActivity = SettingsActivity::class.java,
            redirect = false
        )

        assertNull(
            IntentCompat.getParcelableExtra(
                intent,
                BaseActivity.EXTRA_REDIRECT_INTENT,
                Intent::class.java
            )
        )
    }
}
