package com.mesh.messenger.domain.repository

import com.mesh.messenger.domain.model.*
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for authentication operations.
 * Abstracts Firebase Auth or custom auth implementation.
 */
interface AuthRepository {
    
    /**
     * Current authenticated user flow
     */
    val currentUser: Flow<User?>
    
    /**
     * Check if user is currently authenticated
     */
    fun isAuthenticated(): Boolean
    
    /**
     * Get current user ID if authenticated
     */
    fun getCurrentUserId(): String?
    
    /**
     * Register new user with email and password
     */
    suspend fun register(email: String, password: String): Result<User>
    
    /**
     * Sign in with email and password
     */
    suspend fun login(email: String, password: String): Result<User>
    
    /**
     * Sign out current user
     */
    suspend fun logout(): Result<Unit>
    
    /**
     * Send email verification
     */
    suspend fun sendEmailVerification(): Result<Unit>
    
    /**
     * Check if email is verified
     */
    suspend fun isEmailVerified(): Boolean
    
    /**
     * Reset password via email
     */
    suspend fun resetPassword(email: String): Result<Unit>
    
    /**
     * Delete user account permanently
     */
    suspend fun deleteAccount(): Result<Unit>
    
    /**
     * Update user display name
     */
    suspend fun updateDisplayName(name: String): Result<Unit>
    
    /**
     * Upload and set public key for E2EE
     */
    suspend fun uploadPublicKey(publicKey: String): Result<Unit>
    
    /**
     * Get user's public key from server
     */
    suspend fun getPublicKey(userId: String): Result<String>
}
