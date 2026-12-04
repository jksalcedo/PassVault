package com.jksalcedo.passvault.presentation.settings

import android.os.Bundle
import android.os.Looper
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.jksalcedo.passvault.R
import com.jksalcedo.passvault.data.model.ImportResult
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = com.jksalcedo.passvault.PassVaultApplication::class)
class ImportStatusDialogTest {

    @Test
    fun `successful import hides the failure section`() {
        val dialog = showDialog(
            listOf(
                ImportResult("Entry one", isSuccess = true),
                ImportResult("Entry two", isSuccess = true)
            )
        )

        val view = dialog.requireView()
        assertEquals(View.GONE, view.findViewById<View>(R.id.rv_import_status).visibility)
        assertEquals(View.GONE, view.findViewById<View>(R.id.tv_failed_label).visibility)
        assertEquals(
            "All 2 entries were imported successfully.",
            view.findViewById<TextView>(R.id.tv_summary_message).text.toString()
        )
    }

    @Test
    fun `partial import shows counts and only failed entries`() {
        val dialog = showDialog(
            listOf(
                ImportResult("Imported entry", isSuccess = true),
                ImportResult("Failed entry", isSuccess = false, errorMessage = "Duplicate")
            )
        )

        val view = dialog.requireView()
        assertEquals("1", view.findViewById<TextView>(R.id.tv_success_count).text.toString())
        assertEquals("1", view.findViewById<TextView>(R.id.tv_failed_count).text.toString())
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.rv_import_status).visibility)
        assertEquals(
            1,
            view.findViewById<RecyclerView>(R.id.rv_import_status).adapter?.itemCount
        )
    }

    private fun showDialog(results: List<ImportResult>): ImportStatusDialog {
        val activity = Robolectric.buildActivity(HostActivity::class.java)
            .create()
            .start()
            .resume()
            .get()

        return ImportStatusDialog.newInstance(results).also {
            it.show(activity.supportFragmentManager, ImportStatusDialog.TAG)
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    class HostActivity : AppCompatActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.Theme_PassVault)
            super.onCreate(savedInstanceState)
        }
    }
}
