package com.adityaverma.liftify.profile.domain.model

import java.time.LocalDateTime

data class WeightEntry(
    val date: LocalDateTime,
    val weightKg: Double
)

data class UserProfile(
    val userId: String,
    val name: String? = null,
    val heightCm: Double? = null,
    val currentWeightKg: Double? = null,
    val weightHistory: List<WeightEntry> = emptyList(),
    val photoUrl: String? = null,
    val lastUpdated: Long = System.currentTimeMillis()
)
