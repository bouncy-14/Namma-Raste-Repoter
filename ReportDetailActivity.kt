package com.nammaraste.reporter.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import coil.load
import com.nammaraste.reporter.R
import com.nammaraste.reporter.data.FirebaseService
import com.nammaraste.reporter.data.LocalReportStore
import com.nammaraste.reporter.databinding.ActivityReportDetailBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReportDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReportDetailBinding
    private lateinit var localReportStore: LocalReportStore
    private lateinit var firebaseService: FirebaseService
    private val dateFormatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReportDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        localReportStore = LocalReportStore(this)
        firebaseService = FirebaseService()

        binding.backButton.setOnClickListener { finish() }
        binding.openMapsButton.setOnClickListener { openInMaps() }
        binding.deleteButton.setOnClickListener { deleteCurrentReport() }

        bindReportDetails()
    }

    private fun bindReportDetails() {
        val ticketId = intent.getStringExtra(EXTRA_TICKET_ID).orEmpty()
        val imageUrl = intent.getStringExtra(EXTRA_IMAGE_URL).orEmpty()
        val latitude = intent.getDoubleExtra(EXTRA_LATITUDE, 0.0)
        val longitude = intent.getDoubleExtra(EXTRA_LONGITUDE, 0.0)
        val locationAddress = intent.getStringExtra(EXTRA_LOCATION_ADDRESS).orEmpty()
        val issueType = intent.getStringExtra(EXTRA_ISSUE_TYPE).orEmpty()
        val severity = intent.getStringExtra(EXTRA_SEVERITY).orEmpty()
        val description = intent.getStringExtra(EXTRA_DESCRIPTION).orEmpty()
        val timestamp = intent.getLongExtra(EXTRA_TIMESTAMP, 0L)
        val status = intent.getStringExtra(EXTRA_STATUS).orEmpty()
        val syncError = intent.getStringExtra(EXTRA_SYNC_ERROR).orEmpty()

        binding.ticketIdText.text = ticketId
        binding.issueTypeText.text = issueType
        binding.statusText.text = getDisplayStatus(status)
        binding.statusText.setTextColor(
            ContextCompat.getColor(this, getStatusColorRes(status))
        )
        binding.severityText.text = getString(R.string.detail_severity, severity)
        binding.descriptionText.text = description.ifBlank {
            getString(R.string.detail_no_description)
        }
        binding.addressText.text = locationAddress.ifBlank {
            getString(R.string.detail_address_unavailable)
        }
        binding.coordinatesText.text = getString(R.string.detail_coordinates, latitude, longitude)
        binding.timestampText.text = dateFormatter.format(Date(timestamp))
        binding.syncErrorText.text = syncError.ifBlank {
            getString(R.string.detail_no_sync_error)
        }

        binding.reportImageView.load(imageUrl.ifBlank { null }) {
            crossfade(true)
            placeholder(R.drawable.ic_camera_placeholder)
            error(R.drawable.ic_camera_placeholder)
        }
    }

    private fun openInMaps() {
        val latitude = intent.getDoubleExtra(EXTRA_LATITUDE, 0.0)
        val longitude = intent.getDoubleExtra(EXTRA_LONGITUDE, 0.0)
        val mapsUrl = "https://www.google.com/maps/search/?api=1&query=$latitude,$longitude"
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(mapsUrl)))
    }

    private fun deleteCurrentReport() {
        val ticketId = intent.getStringExtra(EXTRA_TICKET_ID).orEmpty()
        if (ticketId.isBlank()) {
            Toast.makeText(this, "Ticket ID is missing.", Toast.LENGTH_SHORT).show()
            return
        }

        localReportStore.deleteReport(ticketId)
        firebaseService.deleteReport(
            ticketId = ticketId,
            onSuccess = {
                Toast.makeText(this, "Report deleted.", Toast.LENGTH_SHORT).show()
            },
            onError = {
                // Local delete is the priority so the item disappears from the phone immediately.
            }
        )
        finish()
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

    companion object {
        const val EXTRA_TICKET_ID = "extra_ticket_id"
        const val EXTRA_IMAGE_URL = "extra_image_url"
        const val EXTRA_LATITUDE = "extra_latitude"
        const val EXTRA_LONGITUDE = "extra_longitude"
        const val EXTRA_LOCATION_ADDRESS = "extra_location_address"
        const val EXTRA_ISSUE_TYPE = "extra_issue_type"
        const val EXTRA_SEVERITY = "extra_severity"
        const val EXTRA_DESCRIPTION = "extra_description"
        const val EXTRA_TIMESTAMP = "extra_timestamp"
        const val EXTRA_STATUS = "extra_status"
        const val EXTRA_SYNC_ERROR = "extra_sync_error"
    }
}
