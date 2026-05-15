package com.nammaraste.reporter.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.nammaraste.reporter.data.AuthService
import com.nammaraste.reporter.data.FirebaseService
import com.nammaraste.reporter.databinding.ActivityAdminDashboardBinding
import com.nammaraste.reporter.model.Report
import com.nammaraste.reporter.ui.adapter.AdminReportAdapter

class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminDashboardBinding
    private lateinit var adapter: AdminReportAdapter
    private val authService = AuthService()
    private val firebaseService = FirebaseService()
    private var allReports: List<Report> = emptyList()
    private var currentFilter: String = FILTER_PENDING

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = AdminReportAdapter(
            onReportClick = { report ->
                startActivity(
                    Intent(this, ReportDetailActivity::class.java).apply {
                        putExtra(ReportDetailActivity.EXTRA_TICKET_ID, report.ticketId)
                        putExtra(ReportDetailActivity.EXTRA_IMAGE_URL, report.imageUrl)
                        putExtra(ReportDetailActivity.EXTRA_LATITUDE, report.latitude)
                        putExtra(ReportDetailActivity.EXTRA_LONGITUDE, report.longitude)
                        putExtra(ReportDetailActivity.EXTRA_LOCATION_ADDRESS, report.locationAddress)
                        putExtra(ReportDetailActivity.EXTRA_ISSUE_TYPE, report.issueType)
                        putExtra(ReportDetailActivity.EXTRA_SEVERITY, report.severity)
                        putExtra(ReportDetailActivity.EXTRA_DESCRIPTION, report.description)
                        putExtra(ReportDetailActivity.EXTRA_TIMESTAMP, report.timestamp)
                        putExtra(ReportDetailActivity.EXTRA_STATUS, report.status)
                        putExtra(ReportDetailActivity.EXTRA_SYNC_ERROR, report.syncError)
                    }
                )
            },
            onMarkInProgress = { report -> updateStatus(report.ticketId, STATUS_IN_PROGRESS) },
            onMarkResolved = { report -> updateStatus(report.ticketId, STATUS_RESOLVED) }
        )

        binding.reportsRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.reportsRecyclerView.adapter = adapter

        binding.pendingCard.setOnClickListener { applyFilter(FILTER_PENDING) }
        binding.inProgressCard.setOnClickListener { applyFilter(FILTER_IN_PROGRESS) }
        binding.resolvedCard.setOnClickListener { applyFilter(FILTER_RESOLVED) }
        binding.logoutButton.setOnClickListener {
            authService.logout()
            startActivity(Intent(this, LoginActivity::class.java))
            finishAffinity()
        }
        binding.swipeRefreshLayout.setOnRefreshListener { loadReports() }

        loadReports()
    }

    override fun onResume() {
        super.onResume()
        loadReports()
    }

    private fun loadReports() {
        binding.progressBar.visibility = View.VISIBLE
        firebaseService.fetchReports(
            onSuccess = { reports ->
                binding.progressBar.visibility = View.GONE
                binding.swipeRefreshLayout.isRefreshing = false
                allReports = reports
                updateCounters(reports)
                showFilteredReports()
            },
            onError = { error ->
                binding.progressBar.visibility = View.GONE
                binding.swipeRefreshLayout.isRefreshing = false
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun updateCounters(reports: List<Report>) {
        binding.pendingCountText.text = reports.count { it.status == STATUS_PENDING }.toString()
        binding.inProgressCountText.text = reports.count { it.status == STATUS_IN_PROGRESS }.toString()
        binding.resolvedCountText.text = reports.count { it.status == STATUS_RESOLVED }.toString()
    }

    private fun applyFilter(filter: String) {
        currentFilter = filter
        showFilteredReports()
    }

    private fun showFilteredReports() {
        val filtered = when (currentFilter) {
            FILTER_PENDING -> allReports.filter { it.status == STATUS_PENDING }
            FILTER_IN_PROGRESS -> allReports.filter { it.status == STATUS_IN_PROGRESS }
            FILTER_RESOLVED -> allReports.filter { it.status == STATUS_RESOLVED }
            else -> allReports
        }
        binding.emptyStateText.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        adapter.submitList(filtered)
    }

    private fun updateStatus(ticketId: String, status: String) {
        firebaseService.updateReportStatus(
            ticketId = ticketId,
            newStatus = status,
            onSuccess = { loadReports() },
            onError = { error ->
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show()
            }
        )
    }

    companion object {
        private const val STATUS_PENDING = "Pending"
        private const val STATUS_IN_PROGRESS = "In Progress"
        private const val STATUS_RESOLVED = "Resolved"

        private const val FILTER_PENDING = STATUS_PENDING
        private const val FILTER_IN_PROGRESS = STATUS_IN_PROGRESS
        private const val FILTER_RESOLVED = STATUS_RESOLVED
    }
}
