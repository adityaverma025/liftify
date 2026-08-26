package com.adityaverma.liftify.profile.domain.repository

import android.net.Uri
import com.adityaverma.liftify.profile.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface UserProfileRepository {
    fun getUserProfile(userId: String): Flow<UserProfile?>
    suspend fun saveUserProfile(profile: UserProfile)
    suspend fun updateWeight(userId: String, weightKg: Double)
    suspend fun uploadProfilePhoto(userId: String, imageUri: Uri): String?
}
