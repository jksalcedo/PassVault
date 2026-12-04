package com.jksalcedo.passvault.presentation.settings

import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import androidx.test.core.app.ApplicationProvider
import com.jksalcedo.passvault.R
import com.jksalcedo.passvault.databinding.DialogImportBinding
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = com.jksalcedo.passvault.PassVaultApplication::class)
class ImportDialogTest {

    @Test
    fun `PassVault JSON is selected by default`() {
        val context = ContextThemeWrapper(
            ApplicationProvider.getApplicationContext(),
            R.style.Theme_PassVault
        )
        val binding = DialogImportBinding.inflate(LayoutInflater.from(context))

        assertTrue(binding.mrbPassvaultJson.isChecked)
        assertFalse(binding.mrbBitwardenJson.isChecked)
    }
}
