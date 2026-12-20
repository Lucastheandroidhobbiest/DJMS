package com.example.dj_ms.model

import kotlinx.serialization.Serializable

@Serializable
data class BarOrderLog(
    val id: String = java.util.UUID.randomUUID().toString(),
    val timestampMs: Long = System.currentTimeMillis(),
    val senderPhone: String = "",
    val guestName: String = "",
    val itemName: String = "",
    val quantity: Int = 1
)
