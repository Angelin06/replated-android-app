package com.example.projectreplated.model

data class NgoRequest(
    val id: String = "",
    val ngoId: String = "",
    val location: String = "",
    val quantityNeeded: String = "",
    val description: String = "",
    val status: String = "open",
    val timestamp: Long = System.currentTimeMillis(),
    val assignedDonationId: String = "",
    val fulfilledAt: Long = 0L
)
