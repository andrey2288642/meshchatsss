package com.mesh.messenger.domain.repository

import com.mesh.messenger.domain.model.*
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for contact management.
 */
interface ContactRepository {
    
    /**
     * Flow of all contacts
     */
    val contacts: Flow<List<Contact>>
    
    /**
     * Get blocked contacts
     */
    val blockedContacts: Flow<List<Contact>>
    
    /**
     * Search users by email on server
     */
    suspend fun searchUsersByEmail(email: String): List<User>
    
    /**
     * Add contact by user ID
     */
    suspend fun addContact(userId: String): Result<Contact>
    
    /**
     * Add contact by email (searches first)
     */
    suspend fun addContactByEmail(email: String): Result<Contact>
    
    /**
     * Remove contact
     */
    suspend fun removeContact(userId: String): Result<Unit>
    
    /**
     * Block a contact
     */
    suspend fun blockContact(userId: String): Result<Unit>
    
    /**
     * Unblock a contact
     */
    suspend fun unblockContact(userId: String): Result<Unit>
    
    /**
     * Mark contact as favorite
     */
    suspend fun markAsFavorite(userId: String, isFavorite: Boolean): Result<Unit>
    
    /**
     * Update contact display name locally
     */
    suspend fun updateContactName(userId: String, displayName: String): Result<Unit>
    
    /**
     * Get contact by user ID
     */
    suspend fun getContact(userId: String): Contact?
    
    /**
     * Check if user is in contacts
     */
    suspend fun isContact(userId: String): Boolean
    
    /**
     * Import contacts from device address book
     */
    suspend fun importFromAddressBook(): Result<List<Contact>>
    
    /**
     * Get nearby mesh users (discovered via P2P)
     */
    fun observeNearbyUsers(): Flow<List<MeshPeer>>
}
