package com.nammaraste.reporter.data

import com.google.firebase.firestore.FirebaseFirestore
import com.nammaraste.reporter.model.Report

class FirebaseService {

    private val firestore = FirebaseFirestore.getInstance()

    fun submitReport(
        report: Report,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        firestore.collection("reports")
            .document(report.ticketId)
            .set(report)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception ->
                onError(exception.message ?: "Report submission failed.")
            }
    }

    fun fetchReports(
        onSuccess: (List<Report>) -> Unit,
        onError: (String) -> Unit
    ) {
        firestore.collection("reports")
            .get()
            .addOnSuccessListener { snapshot ->
                val reports = snapshot.documents.map { document ->
                    Report(
                        ticketId = document.getString("ticketId").orEmpty(),
                        imageUrl = document.getString("imageUrl").orEmpty(),
                        latitude = document.getDouble("latitude") ?: 0.0,
                        longitude = document.getDouble("longitude") ?: 0.0,
                        locationAddress = document.getString("locationAddress").orEmpty(),
                        issueType = document.getString("issueType").orEmpty(),
                        severity = document.getString("severity").orEmpty(),
                        description = document.getString("description").orEmpty(),
                        timestamp = document.getLong("timestamp") ?: 0L,
                        status = document.getString("status").orEmpty().ifBlank { "Pending" },
                        syncError = document.getString("syncError").orEmpty()
                    )
                }.sortedByDescending { it.timestamp }
                onSuccess(reports)
            }
            .addOnFailureListener { exception ->
                onError(exception.message ?: "Could not load reports.")
            }
    }

    fun updateReportStatus(
        ticketId: String,
        newStatus: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        firestore.collection("reports")
            .document(ticketId)
            .update("status", newStatus)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception ->
                onError(exception.message ?: "Could not update report status.")
            }
    }

    fun deleteReport(
        ticketId: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        firestore.collection("reports")
            .document(ticketId)
            .delete()
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception ->
                onError(exception.message ?: "Could not delete report.")
            }
    }
}
