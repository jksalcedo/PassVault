package com.jksalcedo.passvault.presentation.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.os.BundleCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.jksalcedo.passvault.R
import com.jksalcedo.passvault.core.ui.adapter.ImportStatusAdapter
import com.jksalcedo.passvault.data.model.ImportResult
import com.jksalcedo.passvault.databinding.DialogImportStatusBinding
import java.text.NumberFormat

/**
 * Bottom sheet that summarizes the result of an import.
 *
 * The sheet shows an overall status, success/failure counts, and the entries that could not
 * be imported. Results are passed through arguments so the dialog can be recreated safely
 * after a configuration change.
 */
class ImportStatusDialog : BottomSheetDialogFragment() {

    private var _binding: DialogImportStatusBinding? = null
    private val binding get() = _binding!!

    private val results: List<ImportResult> by lazy {
        arguments?.let {
            BundleCompat.getParcelableArrayList(it, ARG_RESULTS, ImportResult::class.java)
        }.orEmpty()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogImportStatusBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val successCount = results.count { it.isSuccess }
        val failedResults = results.filterNot { it.isSuccess }
        val failedCount = failedResults.size

        when {
            results.isEmpty() -> bindSummary(
                iconRes = R.drawable.ic_info,
                tintRes = R.color.grey_600,
                title = getString(R.string.import_nothing_title),
                message = getString(R.string.import_no_entries)
            )

            failedCount == 0 -> bindSummary(
                iconRes = R.drawable.ic_check_circle,
                tintRes = R.color.green_500,
                title = getString(R.string.import_complete_title),
                message = getString(R.string.import_complete_all, successCount)
            )

            successCount == 0 -> bindSummary(
                iconRes = R.drawable.ic_error,
                tintRes = R.color.red_500,
                title = getString(R.string.import_failed_title),
                message = getString(R.string.import_failed_all, failedCount)
            )

            else -> bindSummary(
                iconRes = R.drawable.ic_info,
                tintRes = R.color.strength_fair,
                title = getString(R.string.import_completed_with_issues_title),
                message = getString(R.string.import_partial_summary, successCount, results.size)
            )
        }

        binding.statsContainer.isVisible = failedCount > 0
        if (failedCount > 0) {
            val numberFormat = NumberFormat.getIntegerInstance()
            binding.tvSuccessCount.text = numberFormat.format(successCount)
            binding.tvFailedCount.text = numberFormat.format(failedCount)
        }

        val hasFailures = failedResults.isNotEmpty()
        binding.tvFailedLabel.isVisible = hasFailures
        binding.rvImportStatus.isVisible = hasFailures
        if (hasFailures) {
            binding.tvFailedLabel.text = getString(R.string.import_failed_entries, failedCount)
            binding.rvImportStatus.layoutManager = LinearLayoutManager(requireContext())
            binding.rvImportStatus.adapter = ImportStatusAdapter(failedResults)
        }

        binding.btClose.setOnClickListener {
            dismiss()
        }
    }

    private fun bindSummary(iconRes: Int, tintRes: Int, title: String, message: String) {
        binding.ivSummaryStatus.setImageResource(iconRes)
        binding.ivSummaryStatus.setColorFilter(
            ContextCompat.getColor(requireContext(), tintRes)
        )
        binding.ivSummaryStatus.contentDescription = title
        binding.tvSummary.text = title
        binding.tvSummaryMessage.text = message
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvImportStatus.adapter = null
        _binding = null
    }

    companion object {
        const val TAG = "ImportStatusDialog"
        private const val ARG_RESULTS = "results"

        fun newInstance(results: List<ImportResult>) = ImportStatusDialog().apply {
            arguments = Bundle().apply {
                putParcelableArrayList(ARG_RESULTS, ArrayList(results))
            }
        }
    }
}
