package com.nammaraste.reporter.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.nammaraste.reporter.R
import com.nammaraste.reporter.databinding.ItemAdminReportBinding
import com.nammaraste.reporter.model.Report
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdminReportAdapter(
    private val onReportClick: (Report) -> Unit,
    private val onMarkInProgress: (Report) -> Unit,
    private val onMarkResolved: (Report) -> Unit
) : ListAdapter<Report, AdminReportAdapter.AdminReportViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AdminReportViewHolder {
        val binding = ItemAdminReportBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return AdminReportViewHolder(binding, onReportClick, onMarkInProgress, onMarkResolved)
    }

    override fun onBindViewHolder(holder: AdminReportViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class AdminReportViewHolder(
        private val binding: ItemAdminReportBinding,
        private val onReportClick: (Report) -> Unit,
        private val onMarkInProgress: (Report) -> Unit,
        private val onMarkResolved: (Report) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        private val dateFormatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

        fun bind(report: Report) {
            binding.ticketIdText.text = report.ticketId
            binding.issueTypeText.text = report.issueType
            binding.severityText.text = "Severity: ${report.severity}"
            binding.descriptionText.text = report.description
            binding.statusText.text = report.status
            binding.timestampText.text = dateFormatter.format(Date(report.timestamp))
            binding.statusText.setTextColor(
                ContextCompat.getColor(binding.root.context, getStatusColorRes(report.status))
            )

            binding.markInProgressButton.isEnabled = report.status != "In Progress"
            binding.markResolvedButton.isEnabled = report.status != "Resolved"
            binding.root.setOnClickListener { onReportClick(report) }
            binding.markInProgressButton.setOnClickListener { onMarkInProgress(report) }
            binding.markResolvedButton.setOnClickListener { onMarkResolved(report) }
        }

        private fun getStatusColorRes(status: String): Int {
            return when (status) {
                "Pending Sync" -> R.color.status_saving
                "Pending" -> R.color.status_pending
                "Failed" -> R.color.status_failed
                "Resolved" -> R.color.status_resolved
                "In Progress" -> R.color.brand_primary
                else -> R.color.brand_primary
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<Report>() {
        override fun areItemsTheSame(oldItem: Report, newItem: Report): Boolean {
            return oldItem.ticketId == newItem.ticketId
        }

        override fun areContentsTheSame(oldItem: Report, newItem: Report): Boolean {
            return oldItem == newItem
        }
    }
}
