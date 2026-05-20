package com.mesh.messenger.domain.model

/**
 * Represents a user in the mesh messenger system.
 * Users are identified by their unique ID (from Firebase Auth) and email.
 */
data class User(
    val id: String,
    val email: String,
    val displayName: String?,
    val publicKey: String, // Signal Protocol public identity key
    val createdAt: Long,
    val lastSeen: Long? = null,
    val isVerified: Boolean = false
)

/**
 * Network connection status for the hybrid network model
 */
enum class NetworkStatus {
    ONLINE,      // Connected to internet via WiFi/Mobile data
    MESH,        // Connected via P2P mesh network only
    OFFLINE,     // No connectivity
    CONNECTING   // Attempting to establish connection
}

/**
 * Message delivery status
 */
enum class MessageStatus {
    SENDING,     // Message is being sent
    SENT,        // Message sent to server/mesh
    DELIVERED,   // Message delivered to recipient
    READ,        // Message read by recipient
    FAILED       // Failed to send
}

/**
 * Message type enumeration
 */
enum class MessageType {
    TEXT,
    IMAGE,
    VIDEO,
    FILE,
    SYSTEM
}

/**
 * Core message model used throughout the application
 */
data class Message(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val receiverId: String?, // Null for group chats
    val groupId: String?,    // Not null for group chats
    val content: String,     // Encrypted content
    val type: MessageType,
    val status: MessageStatus,
    val timestamp: Long,
    val vectorClock: Map<String, Long>, // For conflict resolution
    val attachmentUrl: String? = null,
    val attachmentMimeType: String? = null,
    val attachmentSize: Long? = null,
    val isEncrypted: Boolean = true,
    val nonce: String? = null // Encryption nonce
)

/**
 * Conversation model representing a chat thread
 */
data class Conversation(
    val id: String,
    val participants: List<String>, // User IDs
    val name: String? = null, // For group chats
    val isGroup: Boolean = false,
    val lastMessage: Message? = null,
    val lastMessageTime: Long = 0,
    val unreadCount: Int = 0,
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * Contact model for the address book
 */
data class Contact(
    val userId: String,
    val email: String,
    val displayName: String?,
    val publicKey: String,
    val addedAt: Long,
    val isBlocked: Boolean = false,
    val isFavorite: Boolean = false
)

/**
 * Mesh peer information for P2P connections
 */
data class MeshPeer(
    val deviceId: String,
    val deviceName: String,
    val userId: String?, // If known (after handshake)
    val connectionType: ConnectionType,
    val signalStrength: Int, // RSSI value
    val lastDiscovered: Long,
    val isConnected: Boolean = false
)

/**
 * Type of P2P connection
 */
enum class ConnectionType {
    WIFI_DIRECT,
    BLUETOOTH_CLASSIC,
    BLUETOOTH_BLE,
    UNKNOWN
}

/**
 * File transfer state for mesh transfers
 */
data class FileTransfer(
    val id: String,
    val messageId: String,
    val fileName: String,
    val fileSize: Long,
    val transferredBytes: Long = 0,
    val status: TransferStatus,
    val peerDeviceId: String,
    val isOutgoing: Boolean,
    val canResume: Boolean = false,
    val chunkIndex: Int = 0,
    val totalChunks: Int = 1,
    val checksum: String? = null // SHA-256 of complete file
)

/**
 * File transfer status
 */
enum class TransferStatus {
    PENDING,
    TRANSFERRING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED
}

/**
 * Encryption key pair for Signal Protocol
 */
data class KeyPair(
    val identityKey: String,
    val identityPrivateKey: String,
    val signedPreKey: String,
    val signedPreKeySignature: String,
    val oneTimePreKeys: List<String>,
    val oneTimePreKeyIds: List<Int>
)

/**
 * Result wrapper for operations that can fail
 */
sealed class Result<out T> {
    data class Success<out T>(val data: T) : Result<T>()
    data class Error(val exception: Throwable, val message: String? = null) : Result<Nothing>()
    
    fun getOrNull(): T? = when (this) {
        is Success -> data
        is Error -> null
    }
    
    fun getOrThrow(): T = when (this) {
        is Success -> data
        is Error -> throw exception
    }
    
    fun isSuccess(): Boolean = this is Success
    fun isError(): Boolean = this is Error
}

/**
 * Sync state for messages between mesh and server
 */
data class SyncState(
    val pendingMessages: List<String>, // Message IDs waiting to sync
    val lastSyncTime: Long,
    val isSyncing: Boolean,
    val syncProgress: Float = 0f
)
