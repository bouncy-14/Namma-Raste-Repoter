package com.nammaraste.reporter.ui.adapter

import androidx.core.content.ContextCompat
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.nammaraste.reporter.R
import com.nammaraste.reporter.databinding.ItemReportBinding
import com.nammaraste.reporter.model.Report
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReportAdapter(
    private val onReportClick: (Report) -> Unit
) : ListAdapter<Report, ReportAdapter.ReportViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReportViewHolder {
        val binding = ItemReportBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ReportViewHolder(binding, onReportClick)
    }

    override fun onBindViewHolder(holder: ReportViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ReportViewHolder(
        private val binding: ItemReportBinding,
        private val onReportClick: (Report) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        private val dateFormatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

        fun bind(report: Report) {
            binding.ticketIdText.text = report.ticketId
            binding.issueTypeText.text = report.issueType
            val displayStatus = getDisplayStatus(report.status)
            binding.statusText.text = displayStatus
            binding.statusText.setTextColor(
                ContextCompat.getColor(binding.root.context, getStatusColorRes(report.status))
            )
            binding.severityText.text = "Severity: ${report.severity}"
            binding.descriptionText.text = "Details: ${report.description}"
            binding.timestampText.text = dateFormatter.format(Date(report.timestamp))
            binding.root.setOnClickListener { onReportClick(report) }
        }

        private fun getDisplayStatus(status: String): String {
            return when (status) {
                "Pending Sync" -> "Saving"
                else -> status
            }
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
