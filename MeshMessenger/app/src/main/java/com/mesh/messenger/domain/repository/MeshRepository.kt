package com.mesh.messenger.domain.repository

import com.mesh.messenger.domain.model.*
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for mesh network operations.
 * Handles P2P connections via Wi-Fi Direct and Bluetooth.
 */
interface MeshRepository {
    
    /**
     * Flow of discovered mesh peers
     */
    val discoveredPeers: Flow<List<MeshPeer>>
    
    /**
     * Flow of current mesh connection status
     */
    val meshStatus: Flow<MeshStatus>
    
    /**
     * Start advertising this device for discovery
     */
    suspend fun startAdvertising(): Result<Unit>
    
    /**
     * Stop advertising
     */
    suspend fun stopAdvertising()
    
    /**
     * Start discovering nearby devices
     */
    suspend fun startDiscovery(): Result<Unit>
    
    /**
     * Stop discovering
     */
    suspend fun stopDiscovery()
    
    /**
     * Connect to a specific peer device
     */
    suspend fun connectToPeer(deviceId: String): Result<Unit>
    
    /**
     * Disconnect from a peer
     */
    suspend fun disconnectFromPeer(deviceId: String): Result<Unit>
    
    /**
     * Disconnect from all peers
     */
    suspend fun disconnectAll()
    
    /**
     * Send message to a specific peer via mesh
     */
    suspend fun sendMessageToPeer(
        deviceId: String,
        message: Message
    ): Result<Unit>
    
    /**
     * Broadcast message to all connected peers
     */
    suspend fun broadcastMessage(message: Message): Result<Unit>
    
    /**
     * Send file to peer with progress tracking
     */
    suspend fun sendFileToPeer(
        deviceId: String,
        fileData: ByteArray,
        fileName: String,
        mimeType: String
    ): Flow<FileTransferProgress>
    
    /**
     * Request file from peer
     */
    suspend fun requestFileFromPeer(
        deviceId: String,
        fileId: String
    ): Flow<FileTransferProgress>
    
    /**
     * Cancel ongoing file transfer
     */
    suspend fun cancelFileTransfer(transferId: String): Result<Unit>
    
    /**
     * Get connection info for a peer
     */
    fun getPeerConnectionInfo(deviceId: String): PeerConnectionInfo?
    
    /**
     * Check if mesh is available (hardware and permissions)
     */
    fun isMeshAvailable(): Boolean
    
    /**
     * Get list of required permissions for mesh
     */
    fun getRequiredPermissions(): List<String>
    
    /**
     * Set callback for incoming messages from mesh
     */
    fun setOnMessageReceivedListener(listener: (Message) -> Unit)
    
    /**
     * Set callback for incoming file transfers
     */
    fun setOnFileReceivedListener(listener: (FileTransfer) -> Unit)
    
    /**
     * Clean up resources
     */
    fun shutdown()
}

/**
 * Overall mesh network status
 */
data class MeshStatus(
    val isAdvertising: Boolean = false,
    val isDiscovering: Boolean = false,
    val connectedPeers: Int = 0,
    val totalDiscoveredPeers: Int = 0,
    val activeTransfers: Int = 0
)

/**
 * Connection information for a peer
 */
data class PeerConnectionInfo(
    val deviceId: String,
    val deviceName: String,
    val connectionType: ConnectionType,
    val signalStrength: Int,
    val bandwidth: Long?, // Estimated bandwidth in bytes/sec
    val latency: Long?,   // Latency in ms
    val isConnected: Boolean,
    val connectedSince: Long?
)

/**
 * File transfer progress
 */
data class FileTransferProgress(
    val transferId: String,
    val fileName: String,
    val fileSize: Long,
    val transferredBytes: Long,
    val progress: Float, // 0.0 to 1.0
    val speed: Long?,    // Bytes per second
    val eta: Long?,      // Estimated time remaining in seconds
    val status: TransferStatus
) {
    val percentage: Int
        get() = (progress * 100).toInt()
}
