package com.mesh.core.db.dao

import androidx.room.*
import com.mesh.core.db.entity.*
import kotlinx.coroutines.flow.Flow

/**
 * DAO for message operations with full-text search support
 */
@Dao
interface MessageDao {
    
    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    fun getMessagesByConversation(conversationId: String): Flow<List<MessageEntity>>
    
    @Query("SELECT * FROM messages WHERE id = :messageId")
    suspend fun getMessageById(messageId: String): MessageEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<MessageEntity>)
    
    @Update
    suspend fun updateMessage(message: MessageEntity)
    
    @Delete
    suspend fun deleteMessage(message: MessageEntity)
    
    @Query("UPDATE messages SET status = :status, syncedAt = :syncedAt WHERE id = :messageId")
    suspend fun updateMessageStatus(messageId: String, status: String, syncedAt: Long = System.currentTimeMillis())
    
    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun deleteMessagesByConversation(conversationId: String)
    
    // Full-text search
    @Query("""
        SELECT * FROM messages 
        WHERE conversationId = :conversationId 
        AND content LIKE '%' || :query || '%'
        ORDER BY timestamp DESC
    """)
    suspend fun searchMessages(conversationId: String, query: String): List<MessageEntity>
    
    @Query("""
        SELECT * FROM messages 
        WHERE content LIKE '%' || :query || '%'
        ORDER BY timestamp DESC
        LIMIT 50
    """)
    suspend fun searchAllMessages(query: String): List<MessageEntity>
    
    // Get unsynced messages
    @Query("SELECT * FROM messages WHERE syncedAt IS NULL ORDER BY timestamp ASC")
    suspend fun getUnsyncedMessages(): List<MessageEntity>
    
    // Get pending messages for a conversation
    @Query("SELECT * FROM pending_messages WHERE conversationId = :conversationId")
    suspend fun getPendingMessagesForConversation(conversationId: String): List<PendingMessageEntity>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPendingMessage(pending: PendingMessageEntity)
    
    @Delete
    suspend fun deletePendingMessage(pending: PendingMessageEntity)
    
    @Query("DELETE FROM pending_messages WHERE messageId = :messageId")
    suspend fun removePendingMessage(messageId: String)
}

/**
 * DAO for conversation operations
 */
@Dao
interface ConversationDao {
    
    @Query("SELECT * FROM conversations WHERE isDeleted = 0 ORDER BY lastMessageTime DESC")
    fun getAllConversations(): Flow<List<ConversationEntity>>
    
    @Query("SELECT * FROM conversations WHERE id = :conversationId")
    suspend fun getConversationById(conversationId: String): ConversationEntity?
    
    @Query("SELECT * FROM conversations WHERE id = :conversationId")
    fun observeConversation(conversationId: String): Flow<ConversationEntity?>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(conversation: ConversationEntity)
    
    @Update
    suspend fun updateConversation(conversation: ConversationEntity)
    
    @Delete
    suspend fun deleteConversation(conversation: ConversationEntity)
    
    @Query("UPDATE conversations SET lastMessageId = :lastMessageId, lastMessageTime = :timestamp, unreadCount = unreadCount + 1, updatedAt = :timestamp WHERE id = :conversationId")
    suspend fun updateLastMessage(conversationId: String, lastMessageId: String?, timestamp: Long)
    
    @Query("UPDATE conversations SET unreadCount = 0 WHERE id = :conversationId")
    suspend fun markAsRead(conversationId: String)
    
    @Query("SELECT * FROM conversations WHERE participants LIKE '%' || :userId || '%' AND isDeleted = 0")
    suspend fun getConversationsWithUser(userId: String): List<ConversationEntity>
    
    @Query("SELECT COUNT(*) FROM conversations WHERE unreadCount > 0")
    suspend fun getUnreadConversationsCount(): Int
}

/**
 * DAO for contact operations
 */
@Dao
interface ContactDao {
    
    @Query("SELECT * FROM contacts WHERE isBlocked = 0 ORDER BY displayName COLLATE NOCASE ASC")
    fun getAllContacts(): Flow<List<ContactEntity>>
    
    @Query("SELECT * FROM contacts WHERE isBlocked = 1 ORDER BY displayName COLLATE NOCASE ASC")
    fun getBlockedContacts(): Flow<List<ContactEntity>>
    
    @Query("SELECT * FROM contacts WHERE userId = :userId")
    suspend fun getContactByUserId(userId: String): ContactEntity?
    
    @Query("SELECT * FROM contacts WHERE email = :email")
    suspend fun getContactByEmail(email: String): ContactEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: ContactEntity)
    
    @Update
    suspend fun updateContact(contact: ContactEntity)
    
    @Delete
    suspend fun deleteContact(contact: ContactEntity)
    
    @Query("DELETE FROM contacts WHERE userId = :userId")
    suspend fun deleteContactByUserId(userId: String)
    
    @Query("SELECT EXISTS(SELECT 1 FROM contacts WHERE userId = :userId)")
    suspend fun isContact(userId: String): Boolean
    
    @Query("UPDATE contacts SET isFavorite = :isFavorite WHERE userId = :userId")
    suspend fun setFavorite(userId: String, isFavorite: Boolean)
    
    @Query("UPDATE contacts SET isBlocked = :isBlocked WHERE userId = :userId")
    suspend fun setBlocked(userId: String, isBlocked: Boolean)
    
    @Query("UPDATE contacts SET localName = :localName WHERE userId = :userId")
    suspend fun setLocalName(userId: String, localName: String?)
    
    @Query("SELECT * FROM contacts WHERE email LIKE '%' || :query || '%' OR displayName LIKE '%' || :query || '%'")
    suspend fun searchContacts(query: String): List<ContactEntity>
}

/**
 * DAO for encryption key storage
 */
@Dao
interface EncryptionKeyDao {
    
    @Query("SELECT * FROM encryption_keys WHERE userId = :userId")
    suspend fun getKeysForUser(userId: String): EncryptionKeyEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKeys(keys: EncryptionKeyEntity)
    
    @Update
    suspend fun updateKeys(keys: EncryptionKeyEntity)
    
    @Delete
    suspend fun deleteKeys(keys: EncryptionKeyEntity)
    
    @Query("SELECT EXISTS(SELECT 1 FROM encryption_keys WHERE userId = :userId)")
    suspend fun hasKeysForUser(userId: String): Boolean
}

/**
 * DAO for file transfer tracking
 */
@Dao
interface FileTransferDao {
    
    @Query("SELECT * FROM file_transfers WHERE id = :transferId")
    suspend fun getFileTransfer(transferId: String): FileTransferEntity?
    
    @Query("SELECT * FROM file_transfers WHERE messageId = :messageId")
    suspend fun getFileTransferForMessage(messageId: String): FileTransferEntity?
    
    @Query("SELECT * FROM file_transfers WHERE status IN ('TRANSFERRING', 'PENDING')")
    suspend fun getActiveTransfers(): List<FileTransferEntity>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFileTransfer(transfer: FileTransferEntity)
    
    @Update
    suspend fun updateFileTransfer(transfer: FileTransferEntity)
    
    @Delete
    suspend fun deleteFileTransfer(transfer: FileTransferEntity)
    
    @Query("UPDATE file_transfers SET transferredBytes = :bytes, status = :status WHERE id = :transferId")
    suspend fun updateTransferProgress(transferId: String, bytes: Long, status: String)
}

/**
 * DAO for mesh peer cache
 */
@Dao
interface MeshPeerDao {
    
    @Query("SELECT * FROM mesh_peers ORDER BY lastDiscovered DESC")
    fun getAllPeers(): Flow<List<MeshPeerEntity>>
    
    @Query("SELECT * FROM mesh_peers WHERE deviceId = :deviceId")
    suspend fun getPeer(deviceId: String): MeshPeerEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeer(peer: MeshPeerEntity)
    
    @Update
    suspend fun updatePeer(peer: MeshPeerEntity)
    
    @Delete
    suspend fun deletePeer(peer: MeshPeerEntity)
    
    @Query("DELETE FROM mesh_peers WHERE lastSeen < :threshold")
    suspend fun removeOldPeers(threshold: Long)
    
    @Query("SELECT * FROM mesh_peers WHERE isConnected = 1")
    suspend fun getConnectedPeers(): List<MeshPeerEntity>
}
