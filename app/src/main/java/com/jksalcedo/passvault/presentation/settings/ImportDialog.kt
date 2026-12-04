package com.jksalcedo.passvault.presentation.settings

import android.app.Activity.RESULT_OK
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.jksalcedo.passvault.R
import com.jksalcedo.passvault.core.ui.base.BaseActivity
import com.jksalcedo.passvault.core.util.Utility
import com.jksalcedo.passvault.data.enums.ImportType
import com.jksalcedo.passvault.data.model.ImportResult
import com.jksalcedo.passvault.databinding.DialogImportBinding

/**
 * A bottom sheet dialog for importing passwords from a file.
 */
class ImportDialog : BottomSheetDialogFragment() {

    private var _binding: DialogImportBinding? = null
    private val binding get() = _binding!!
    private var vaultActionHost: VaultActionHost? = null
    private val settingsViewModel: SettingsViewModel by viewModels {
        SettingsModelFactory(
            application = requireActivity().application
        )
    }

    private var type: ImportType = ImportType.PASSVAULT_JSON

    companion object {
        const val TAG = "ImportDialog"
        private const val KEY_IMPORT_TYPE = "import_type"
    }

    private val openFileLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            // Returning from the picker is a user interaction. Refresh the inactivity timer
            // before the activity resumes so the app does not immediately auto-lock and drop
            // the import after a long file search.
            recordInteraction()

            if (result.resultCode == RESULT_OK) {
                result.data?.data?.let { uri ->
                    when (type) {
                        ImportType.KEEPASS_KDBX -> {
                            vaultActionHost?.ensurePasswordExists(true) { password ->
                                settingsViewModel.startImport(uri, type, password)
                            }
                        }

                        ImportType.PASSVAULT_JSON, ImportType.PASSVAULT_CSV -> {
                            vaultActionHost?.ensurePasswordExists(true) { password ->
                                settingsViewModel.startImport(uri, type, password)
                            }
                        }

                        else -> {
                            settingsViewModel.startImport(uri, type, "")
                        }
                    }
                }
            }
        }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        if (context is VaultActionHost) {
            vaultActionHost = context
        } else {
            throw IllegalStateException("The activity must implement VaultActionHost.")
        }
    }

    private fun recordInteraction() {
        (activity as? BaseActivity)?.recordInteraction()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The file picker result can arrive after the fragment was recreated, so keep the
        // selected importer in saved state instead of relying on the in-memory field.
        type = savedInstanceState
            ?.getString(KEY_IMPORT_TYPE)
            ?.let { saved -> runCatching { ImportType.valueOf(saved) }.getOrNull() }
            ?: ImportType.PASSVAULT_JSON
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_IMPORT_TYPE, type.name)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogImportBinding.inflate(layoutInflater)
        val dialog = BottomSheetDialog(this.requireContext())
        dialog.apply {
            setTitle("Import from file")
            setContentView(binding.root)
            setOnShowListener {
                binding.tilPassword.visibility = View.GONE
                prepareImport(selectedImportType())
                binding.radioGroup.setOnCheckedChangeListener { _, _ ->
                    prepareImport(selectedImportType())
                }
            }
        }

        observeImportUiState()

        return dialog
    }

    /**
     * Prepares the import process based on the selected import type.
     * @param importType The type of import to prepare for.
     */
    private fun prepareImport(importType: ImportType) {
        binding.btProceed.setOnClickListener {
            type = importType
            openFileForImport()
        }
    }

    /**
     * Reads the type from the radio group instead of assuming a hardcoded default.
     * This keeps the selected option and the importer used for the file in sync.
     */
    private fun selectedImportType(): ImportType =
        when (binding.radioGroup.checkedRadioButtonId) {
            binding.mrbBitwardenJson.id -> ImportType.BITWARDEN_JSON
            binding.mrbKeepassCsv.id -> ImportType.KEEPASS_CSV
            binding.mrbKeepassKdbx.id -> ImportType.KEEPASS_KDBX
            binding.mrbPassvaultCsv.id -> ImportType.PASSVAULT_CSV
            binding.mrbChromeCsv.id -> ImportType.CHROME_CSV
            else -> ImportType.PASSVAULT_JSON
        }

    /**
     * Opens a file picker for the user to select a file to import.
     */
    private fun openFileForImport() {
        val mimeTypes = when (type) {
            ImportType.BITWARDEN_JSON, ImportType.PASSVAULT_JSON -> arrayOf(
                "application/json",
                "text/plain",
                "application/octet-stream"
            )

            ImportType.KEEPASS_CSV, ImportType.PASSVAULT_CSV, ImportType.CHROME_CSV -> arrayOf(
                "text/csv",
                "text/comma-separated-values",
                "text/plain",
                "application/csv",
                "application/excel",
                "application/vnd.ms-excel",
                "application/vnd.msexcel",
                "application/octet-stream"
            )

            ImportType.KEEPASS_KDBX -> arrayOf(
                "application/octet-stream",
                "application/x-keepass2",
                "application/kdbx"
            )
        }

        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            this.type = "*/*" // Allow all, then filter with EXTRA_MIME_TYPES
            putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes)
        }
        openFileLauncher.launch(intent)
    }

    /**
     * Observes the import UI state and updates the UI accordingly.
     */
    private fun observeImportUiState() {
        settingsViewModel.importUiState.observe(this) { state ->
            when (state) {
                is ImportUiState.Loading -> showLoading(state.progress, state.total)

                is ImportUiState.Success -> {
                    settingsViewModel.resetImportState()
                    showImportStatus(state.results)
                    dismissAllowingStateLoss()
                }

                is ImportUiState.Error -> {
                    showOptions()
                    activity?.let {
                        Utility.showToast(it, "Error: ${state.exception.message}")
                    }
                    settingsViewModel.resetImportState()
                    dismissAllowingStateLoss()
                }

                is ImportUiState.Idle -> showOptions()
            }
        }
    }

    /**
     * Swaps the type selection for a focused progress view and prevents the sheet from
     * being dismissed while entries are being written to the vault.
     */
    private fun showLoading(progress: Int, total: Int) {
        binding.importOptionsContainer.isVisible = false
        binding.importLoadingContainer.isVisible = true
        isCancelable = false

        val hasProgress = total > 0
        binding.progressImporter.isIndeterminate = !hasProgress
        if (hasProgress) {
            val safeProgress = progress.coerceIn(0, total)
            binding.progressImporter.max = total
            binding.progressImporter.setProgressCompat(safeProgress, true)
            binding.tvProgress.text = getString(
                R.string.importing_progress,
                safeProgress,
                total
            )
            val percent = (safeProgress * 100 / total).coerceIn(0, 100)
            binding.tvProgressPercent.text = getString(
                R.string.importing_progress_percent,
                percent
            )
            binding.tvProgressPercent.isVisible = true
        } else {
            binding.progressImporter.setProgressCompat(0, false)
            binding.tvProgress.text = getString(R.string.importing_preparing)
            binding.tvProgressPercent.isVisible = false
        }
    }

    private fun showOptions() {
        binding.importLoadingContainer.isVisible = false
        binding.importOptionsContainer.isVisible = true
        isCancelable = true
    }

    /**
     * Shows the import summary only when the fragment manager is still able to accept a
     * transaction. Import results are posted from a background coroutine and can arrive
     * while the app is being locked or backgrounded.
     */
    private fun showImportStatus(results: List<ImportResult>) {
        val manager = parentFragmentManager
        if (manager.isStateSaved || manager.isDestroyed) return

        ImportStatusDialog.newInstance(results).show(manager, ImportStatusDialog.TAG)
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }

    override fun onDetach() {
        super.onDetach()
        vaultActionHost = null
    }
}