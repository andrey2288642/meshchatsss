package com.mesh.core.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for storing messages locally with encryption
 */
@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey
    val id: String,
    val conversationId: String,
    val senderId: String,
    val receiverId: String?,
    val groupId: String?,
    val content: String, // Encrypted content
    val type: String, // TEXT, IMAGE, VIDEO, FILE, SYSTEM
    val status: String, // SENDING, SENT, DELIVERED, READ, FAILED
    val timestamp: Long,
    val vectorClock: String, // JSON map for conflict resolution
    val attachmentUrl: String?,
    val attachmentMimeType: String?,
    val attachmentSize: Long?,
    val isEncrypted: Boolean = true,
    val nonce: String?,
    val isDeleted: Boolean = false,
    val syncedAt: Long? = null // When synced to server
)

/**
 * Room entity for conversations
 */
@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey
    val id: String,
    val participants: String, // JSON array of user IDs
    val name: String?,
    val isGroup: Boolean = false,
    val lastMessageId: String?,
    val lastMessageTime: Long = 0,
    val unreadCount: Int = 0,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean = false
)

/**
 * Room entity for contacts
 */
@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey
    val userId: String,
    val email: String,
    val displayName: String?,
    val publicKey: String,
    val addedAt: Long,
    val isBlocked: Boolean = false,
    val isFavorite: Boolean = false,
    val localName: String? // User's custom name for this contact
)

/**
 * Room entity for pending messages (to sync when online)
 */
@Entity(tableName = "pending_messages")
data class PendingMessageEntity(
    @PrimaryKey
    val messageId: String,
    val conversationId: String,
    val retryCount: Int = 0,
    val lastRetryAt: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Room entity for encryption keys
 */
@Entity(tableName = "encryption_keys")
data class EncryptionKeyEntity(
    @PrimaryKey
    val userId: String,
    val identityKey: String,
    val identityPrivateKey: String, // Encrypted with Keystore
    val signedPreKeyId: Int,
    val signedPreKey: String,
    val signedPreKeySignature: String,
    val preKeys: String, // JSON array of pre-keys
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Room entity for file transfers
 */
@Entity(tableName = "file_transfers")
data class FileTransferEntity(
    @PrimaryKey
    val id: String,
    val messageId: String,
    val fileName: String,
    val fileSize: Long,
    val transferredBytes: Long = 0,
    val status: String,
    val peerDeviceId: String,
    val isOutgoing: Boolean,
    val canResume: Boolean = false,
    val chunkIndex: Int = 0,
    val totalChunks: Int = 1,
    val checksum: String?,
    val filePath: String?, // Local path for received files
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

/**
 * Room entity for mesh peers cache
 */
@Entity(tableName = "mesh_peers")
data class MeshPeerEntity(
    @PrimaryKey
    val deviceId: String,
    val deviceName: String,
    val userId: String?,
    val connectionType: String,
    val signalStrength: Int,
    val lastDiscovered: Long,
    val isConnected: Boolean = false,
    val lastSeen: Long = System.currentTimeMillis()
)
