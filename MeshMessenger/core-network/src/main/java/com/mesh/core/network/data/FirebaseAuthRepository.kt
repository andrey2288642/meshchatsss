package com.mesh.core.network.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.messaging.FirebaseMessaging
import com.mesh.messenger.domain.model.*
import com.mesh.messenger.domain.repository.AuthRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Firebase implementation of AuthRepository
 */
@Singleton
class FirebaseAuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val messaging: FirebaseMessaging
) : AuthRepository {

    override val currentUser: Flow<User?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (user != null) {
                trySend(getUserFromFirebase(user))
            } else {
                trySend(null)
            }
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override fun isAuthenticated(): Boolean {
        return auth.currentUser != null
    }

    override fun getCurrentUserId(): String? {
        return auth.currentUser?.uid
    }

    override suspend fun register(email: String, password: String): Result<User> {
        return try {
            val authResult = auth.createUserWithEmailAndPassword(email, password).await()
            val firebaseUser = authResult.user ?: throw IllegalStateException("User creation failed")
            
            // Create user document in Firestore
            val user = User(
                id = firebaseUser.uid,
                email = email,
                displayName = null,
                publicKey = "", // Will be set later
                createdAt = System.currentTimeMillis(),
                isVerified = false
            )
            
            firestore.collection("users")
                .document(user.id)
                .set(user.toMap())
                .await()
            
            // Send verification email
            firebaseUser.sendEmailVerification().await()
            
            Result.Success(user)
        } catch (e: Exception) {
            Result.Error(e, getAuthErrorMessage(e))
        }
    }

    override suspend fun login(email: String, password: String): Result<User> {
        return try {
            val authResult = auth.signInWithEmailAndPassword(email, password).await()
            val firebaseUser = authResult.user ?: throw IllegalStateException("Login failed")
            
            val user = getUserFromFirebase(firebaseUser)
            Result.Success(user)
        } catch (e: Exception) {
            Result.Error(e, getAuthErrorMessage(e))
        }
    }

    override suspend fun logout(): Result<Unit> {
        return try {
            auth.signOut()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e, "Logout failed")
        }
    }

    override suspend fun sendEmailVerification(): Result<Unit> {
        return try {
            auth.currentUser?.sendEmailVerification()?.await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e, "Failed to send verification email")
        }
    }

    override suspend fun isEmailVerified(): Boolean {
        return auth.currentUser?.isEmailVerified ?: false
    }

    override suspend fun resetPassword(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email).await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e, "Failed to send password reset email")
        }
    }

    override suspend fun deleteAccount(): Result<Unit> {
        return try {
            val userId = auth.currentUser?.uid ?: return Result.Error(
                IllegalStateException("No user logged in"),
                "Not authenticated"
            )
            
            // Delete user document
            firestore.collection("users").document(userId).delete().await()
            
            // Delete account
            auth.currentUser?.delete()?.await()
            
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e, "Failed to delete account")
        }
    }

    override suspend fun updateDisplayName(name: String): Result<Unit> {
        return try {
            val userId = auth.currentUser?.uid ?: return Result.Error(
                IllegalStateException("No user logged in"),
                "Not authenticated"
            )
            
            firestore.collection("users").document(userId)
                .update("displayName", name)
                .await()
            
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e, "Failed to update display name")
        }
    }

    override suspend fun uploadPublicKey(publicKey: String): Result<Unit> {
        return try {
            val userId = auth.currentUser?.uid ?: return Result.Error(
                IllegalStateException("No user logged in"),
                "Not authenticated"
            )
            
            // Store public key in dedicated collection for easy lookup
            firestore.collection("public_keys").document(userId)
                .set(mapOf("publicKey" to publicKey, "userId" to userId))
                .await()
            
            // Also update user document
            firestore.collection("users").document(userId)
                .update("publicKey", publicKey)
                .await()
            
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e, "Failed to upload public key")
        }
    }

    override suspend fun getPublicKey(userId: String): Result<String> {
        return try {
            val snapshot = firestore.collection("public_keys")
                .document(userId)
                .get()
                .await()
            
            val publicKey = snapshot.getString("publicKey")
                ?: return Result.Error(IllegalStateException("Public key not found"), "User has no public key")
            
            Result.Success(publicKey)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get public key")
        }
    }

    private fun getUserFromFirebase(firebaseUser: FirebaseUser): User {
        return User(
            id = firebaseUser.uid,
            email = firebaseUser.email ?: "",
            displayName = firebaseUser.displayName,
            publicKey = "", // Fetched separately
            createdAt = System.currentTimeMillis(),
            lastSeen = null,
            isVerified = firebaseUser.isEmailVerified
        )
    }

    private fun getAuthErrorMessage(exception: Exception): String {
        return when (val code = exception.message) {
            null -> "Authentication failed"
            else -> when {
                code.contains("EMAIL_ALREADY_IN_USE") -> "Email already registered"
                code.contains("INVALID_EMAIL") -> "Invalid email address"
                code.contains("WEAK_PASSWORD") -> "Password is too weak"
                code.contains("USER_NOT_FOUND") -> "User not found"
                code.contains("WRONG_PASSWORD") -> "Incorrect password"
                code.contains("USER_DISABLED") -> "This account has been disabled"
                code.contains("NETWORK_REQUEST_FAILED") -> "Network error. Please check your connection"
                else -> "Authentication error occurred"
            }
        }
    }
}

// Extension to convert User to Map for Firestore
private fun User.toMap(): Map<String, Any?> {
    return mapOf(
        "id" to id,
        "email" to email,
        "displayName" to displayName,
        "publicKey" to publicKey,
        "createdAt" to createdAt,
        "lastSeen" to lastSeen,
        "isVerified" to isVerified
    )
}
