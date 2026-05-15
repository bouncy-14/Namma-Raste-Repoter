package com.nammaraste.reporter.data

import android.content.Context
import com.nammaraste.reporter.model.Report
import org.json.JSONArray
import org.json.JSONObject

class LocalReportStore(context: Context) {

    private val preferences = context.getSharedPreferences("local_reports", Context.MODE_PRIVATE)

    fun saveReport(report: Report) {
        val reports = getReports().toMutableList()
        reports.removeAll { it.ticketId == report.ticketId }
        reports.add(0, report)
        persistReports(reports)
    }

    fun deleteReport(ticketId: String) {
        val reports = getReports().toMutableList()
        reports.removeAll { it.ticketId == ticketId }
        persistReports(reports)
    }

    private fun persistReports(reports: List<Report>) {
        val jsonArray = JSONArray()

        reports.forEach { item ->
            jsonArray.put(
                JSONObject().apply {
                    put("ticketId", item.ticketId)
                    put("imageUrl", item.imageUrl)
                    put("latitude", item.latitude)
                    put("longitude", item.longitude)
                    put("locationAddress", item.locationAddress)
                    put("issueType", item.issueType)
                    put("severity", item.severity)
                    put("description", item.description)
                    put("timestamp", item.timestamp)
                    put("status", item.status)
                    put("syncError", item.syncError)
                }
            )
        }

        preferences.edit().putString("reports", jsonArray.toString()).apply()
    }

    fun getReports(): List<Report> {
        val savedJson = preferences.getString("reports", null) ?: return emptyList()
        val jsonArray = JSONArray(savedJson)
        val reports = mutableListOf<Report>()

        for (index in 0 until jsonArray.length()) {
            val item = jsonArray.getJSONObject(index)
            reports.add(
                Report(
                    ticketId = item.optString("ticketId"),
                    imageUrl = item.optString("imageUrl"),
                    latitude = item.optDouble("latitude"),
                    longitude = item.optDouble("longitude"),
                    locationAddress = item.optString("locationAddress"),
                    issueType = item.optString("issueType"),
                    severity = item.optString("severity"),
                    description = item.optString("description"),
                    timestamp = item.optLong("timestamp"),
                    status = item.optString("status", "Pending"),
                    syncError = item.optString("syncError")
                )
            )
        }

        return reports.sortedByDescending { it.timestamp }
    }

    fun getPendingSyncReports(): List<Report> {
        return getReports().filter { it.status == "Pending Sync" }
    }
}
