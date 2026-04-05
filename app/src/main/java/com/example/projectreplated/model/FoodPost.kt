package com.example.projectreplated.model

data class FoodPost(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val quantity: String = "",
    val location: String = "",
    val providerId: String = "",
    val providerEmail: String = "",
    val status: String = "available",
    val claimedBy: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val expiryTime: Long = 0L,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val deliveredAt: Long = 0L,
    val completedAt: Long = 0L,
    val linkedRequestId: String = ""
)
