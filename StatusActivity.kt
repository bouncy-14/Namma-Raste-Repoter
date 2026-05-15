package com.nammaraste.reporter.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.nammaraste.reporter.data.FirebaseService
import com.nammaraste.reporter.data.LocalReportStore
import com.nammaraste.reporter.databinding.ActivityStatusBinding
import com.nammaraste.reporter.model.Report
import com.nammaraste.reporter.ui.adapter.ReportAdapter

class StatusActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStatusBinding
    private lateinit var adapter: ReportAdapter
    private val firebaseService = FirebaseService()
    private lateinit var localReportStore: LocalReportStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStatusBinding.inflate(layoutInflater)
        setContentView(binding.root)

        localReportStore = LocalReportStore(this)
        adapter = ReportAdapter { report ->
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
        }
        binding.reportsRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.reportsRecyclerView.adapter = adapter

        binding.swipeRefreshLayout.setOnRefreshListener { loadReports() }

        showCachedReports()
        syncPendingReports()
        loadReports()
    }

    override fun onResume() {
        super.onResume()
        showCachedReports()
        syncPendingReports()
        loadReports()
    }

    private fun showCachedReports() {
        val cachedReports = localReportStore.getReports()
        if (cachedReports.isNotEmpty()) {
            adapter.submitList(cachedReports)
            binding.emptyStateText.visibility = View.GONE
        }
    }

    private fun loadReports() {
        binding.progressBar.visibility = View.VISIBLE
        binding.emptyStateText.visibility = View.GONE

        firebaseService.fetchReports(
            onSuccess = { reports ->
                binding.progressBar.visibility = View.GONE
                binding.swipeRefreshLayout.isRefreshing = false
                val localReports = localReportStore.getReports()
                val mergedReports = mergeReports(localReports, reports)

                mergedReports.forEach { localReportStore.saveReport(it) }
                adapter.submitList(mergedReports)
                binding.emptyStateText.visibility = if (mergedReports.isEmpty()) View.VISIBLE else View.GONE
            },
            onError = { errorMessage ->
                binding.progressBar.visibility = View.GONE
                binding.swipeRefreshLayout.isRefreshing = false
                val cachedReports = localReportStore.getReports()
                adapter.submitList(cachedReports)
                binding.emptyStateText.visibility = if (cachedReports.isEmpty()) View.VISIBLE else View.GONE
                Toast.makeText(this, errorMessage, Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun mergeReports(localReports: List<Report>, remoteReports: List<Report>): List<Report> {
        val localMap = localReports.associateBy { it.ticketId }.toMutableMap()

        remoteReports.forEach { remoteReport ->
            localMap[remoteReport.ticketId] = remoteReport
        }

        return localMap.values.sortedByDescending { it.timestamp }
    }

    private fun syncPendingReports() {
        localReportStore.getPendingSyncReports().forEach { pendingReport ->
            val reportToSync = pendingReport.copy(
                status = "Pending",
                syncError = ""
            )

            firebaseService.submitReport(
                report = reportToSync,
                onSuccess = {
                    localReportStore.saveReport(reportToSync)
                    showCachedReports()
                    loadReports()
                },
                onError = { errorMessage ->
                    pendingReport.syncError = errorMessage
                    localReportStore.saveReport(pendingReport)
                    showCachedReports()
                }
            )
        }
    }
}
