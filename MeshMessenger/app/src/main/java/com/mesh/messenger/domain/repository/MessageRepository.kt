package com.mesh.messenger.domain.repository

import com.mesh.messenger.domain.model.*
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for message and conversation operations.
 * Handles both server-based (Firebase) and mesh-based messaging.
 */
interface MessageRepository {
    
    /**
     * Flow of all conversations for current user
     */
    val conversations: Flow<List<Conversation>>
    
    /**
     * Get messages for a specific conversation as a Flow
     */
    fun getMessages(conversationId: String): Flow<List<Message>>
    
    /**
     * Send a text message
     * Automatically routes through server or mesh based on connectivity
     */
    suspend fun sendTextMessage(
        conversationId: String,
        receiverId: String?,
        groupId: String?,
        content: String
    ): Result<Message>
    
    /**
     * Send an image message
     */
    suspend fun sendImageMessage(
        conversationId: String,
        receiverId: String?,
        groupId: String?,
        imageData: ByteArray,
        mimeType: String
    ): Result<Message>
    
    /**
     * Send a file message
     */
    suspend fun sendFileMessage(
        conversationId: String,
        receiverId: String?,
        groupId: String?,
        fileData: ByteArray,
        fileName: String,
        mimeType: String
    ): Result<Message>
    
    /**
     * Delete a message locally and from server if possible
     */
    suspend fun deleteMessage(messageId: String): Result<Unit>
    
    /**
     * Mark message as read
     */
    suspend fun markAsRead(messageId: String): Result<Unit>
    
    /**
     * Mark all messages in conversation as read
     */
    suspend fun markConversationAsRead(conversationId: String): Result<Unit>
    
    /**
     * Create a new conversation (direct chat)
     */
    suspend fun createConversation(participantId: String): Result<Conversation>
    
    /**
     * Create a group conversation
     */
    suspend fun createGroupConversation(
        name: String,
        participantIds: List<String>
    ): Result<Conversation>
    
    /**
     * Leave a group conversation
     */
    suspend fun leaveGroup(conversationId: String): Result<Unit>
    
    /**
     * Add participants to a group
     */
    suspend fun addGroupParticipants(
        conversationId: String,
        userIds: List<String>
    ): Result<Unit>
    
    /**
     * Remove participants from a group
     */
    suspend fun removeGroupParticipants(
        conversationId: String,
        userIds: List<String>
    ): Result<Unit>
    
    /**
     * Update group name
     */
    suspend fun updateGroupName(conversationId: String, newName: String): Result<Unit>
    
    /**
     * Search messages in conversation
     */
    suspend fun searchMessages(conversationId: String, query: String): List<Message>
    
    /**
     * Full-text search across all conversations
     */
    suspend fun searchAllMessages(query: String): List<Message>
    
    /**
     * Get conversation by ID
     */
    suspend fun getConversation(conversationId: String): Conversation?
    
    /**
     * Sync pending messages from mesh to server when online
     */
    suspend fun syncPendingMessages(): Result<Unit>
    
    /**
     * Get current network status
     */
    fun getNetworkStatus(): NetworkStatus
    
    /**
     * Observe network status changes
     */
    fun observeNetworkStatus(): Flow<NetworkStatus>
    
    /**
     * Force refresh network status
     */
    suspend fun refreshNetworkStatus()
}
