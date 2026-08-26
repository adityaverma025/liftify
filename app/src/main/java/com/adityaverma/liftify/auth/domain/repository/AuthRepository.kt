package com.adityaverma.liftify.auth.domain.repository

import kotlinx.coroutines.flow.Flow

/**
 * Interface for authentication repository.
 * Implementation will be provided later (Firebase, etc.).
 */
interface AuthRepository {
    val isAuthenticated: Flow<Boolean>
    val currentUser: Flow<LiftifyUser?>

    suspend fun login(email: String, password: String): Result<Unit>
    suspend fun register(name: String, email: String, password: String): Result<Unit>
    suspend fun loginWithGoogle(idToken: String): Result<Unit>
    suspend fun loginWithTestUser(): Result<Unit>
    suspend fun resetPassword(email: String): Result<Unit>
    suspend fun logout(): Result<Unit>
    suspend fun deleteAccount(): Result<Unit>
    suspend fun reauthenticate(password: String): Result<Unit>
}

data class LiftifyUser(
    val uid: String,
    val name: String?,
    val email: String?,
    val photoUrl: String? = null
)
