package com.adityaverma.liftify.profile.data.repository

import android.util.Log
import com.adityaverma.liftify.profile.domain.model.UserProfile
import com.adityaverma.liftify.profile.domain.model.WeightEntry
import com.adityaverma.liftify.profile.domain.repository.UserProfileRepository
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.Date
import android.net.Uri

class FirestoreUserProfileRepository(
    private val db: FirebaseFirestore,
    private val storage: FirebaseStorage
) : UserProfileRepository {
    private val TAG = "FirestoreProfileRepo"

    override fun getUserProfile(userId: String): Flow<UserProfile?> = callbackFlow {
        val subscription = db.collection("users").document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Error listening to profile", error)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    trySend(snapshot.toUserProfile())
                } else {
                    trySend(null)
                }
            }
        awaitClose { subscription.remove() }
    }

    override suspend fun saveUserProfile(profile: UserProfile) {
        try {
            db.collection("users").document(profile.userId)
                .set(profile.toFirestoreMap())
                .await()
            Log.d(TAG, "Successfully saved profile for ${profile.userId}")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving user profile", e)
        }
    }

    override suspend fun updateWeight(userId: String, weightKg: Double) {
        try {
            val profileDoc = db.collection("users").document(userId).get().await()
            val profile = if (profileDoc.exists()) profileDoc.toUserProfile() else UserProfile(userId)
            
            val newEntry = WeightEntry(LocalDateTime.now(), weightKg)
            val updatedHistory = (profile?.weightHistory ?: emptyList()) + newEntry
            
            val updatedProfile = profile!!.copy(
                currentWeightKg = weightKg,
                weightHistory = updatedHistory,
                lastUpdated = System.currentTimeMillis()
            )
            saveUserProfile(updatedProfile)
        } catch (e: Exception) {
            Log.e(TAG, "Error updating weight", e)
        }
    }

    override suspend fun uploadProfilePhoto(userId: String, imageUri: Uri): String? {
        return try {
            val ref = storage.reference.child("profile_photos/$userId.jpg")
            ref.putFile(imageUri).await()
            val url = ref.downloadUrl.await().toString()
            url
        } catch (e: Exception) {
            Log.e(TAG, "Error uploading photo", e)
            null
        }
    }

    private fun UserProfile.toFirestoreMap(): Map<String, Any?> = mapOf(
        "userId" to userId,
        "name" to name,
        "heightCm" to heightCm,
        "currentWeightKg" to currentWeightKg,
        "weightHistory" to weightHistory.map { it.toFirestoreMap() },
        "photoUrl" to photoUrl,
        "lastUpdated" to lastUpdated
    )

    private fun WeightEntry.toFirestoreMap(): Map<String, Any?> = mapOf(
        "date" to date.toTimestamp(),
        "weightKg" to weightKg
    )

    private fun com.google.firebase.firestore.DocumentSnapshot.toUserProfile(): UserProfile? {
        val data = data ?: return null
        return try {
            val historyRaw = data["weightHistory"] as? List<*>
            val weightHistoryList = historyRaw?.mapNotNull { item ->
                (item as? Map<*, *>)?.let { map ->
                    @Suppress("UNCHECKED_CAST")
                    (map as Map<String, Any?>).toWeightEntry()
                }
            } ?: emptyList()

            UserProfile(
                userId = data["userId"] as String,
                name = data["name"] as? String,
                heightCm = (data["heightCm"] as? Number)?.toDouble(),
                currentWeightKg = (data["currentWeightKg"] as? Number)?.toDouble(),
                weightHistory = weightHistoryList,
                photoUrl = data["photoUrl"] as? String,
                lastUpdated = (data["lastUpdated"] as? Number)?.toLong() ?: 0L
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error mapping UserProfile", e)
            null
        }
    }

    private fun Map<String, Any?>.toWeightEntry(): WeightEntry {
        return WeightEntry(
            date = (this["date"] as Timestamp).toLocalDateTime(),
            weightKg = (this["weightKg"] as Number).toDouble()
        )
    }

    private fun LocalDateTime.toTimestamp(): Timestamp {
        val instant = this.toInstant(ZoneOffset.UTC)
        return Timestamp(Date.from(instant))
    }

    private fun Timestamp.toLocalDateTime(): LocalDateTime {
        return LocalDateTime.ofInstant(this.toDate().toInstant(), ZoneOffset.UTC)
    }
}
