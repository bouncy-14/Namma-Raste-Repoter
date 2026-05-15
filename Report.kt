package com.nammaraste.reporter.model

data class Report(
    var ticketId: String = "",
    var imageUrl: String = "",
    var latitude: Double = 0.0,
    var longitude: Double = 0.0,
    var locationAddress: String = "",
    var issueType: String = "",
    var severity: String = "",
    var description: String = "",
    var timestamp: Long = 0L,
    var status: String = "Pending",
    var syncError: String = ""
)
