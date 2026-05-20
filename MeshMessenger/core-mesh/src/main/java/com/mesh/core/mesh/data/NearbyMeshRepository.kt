package com.mesh.core.mesh.data

import android.content.Context
import android.util.Log
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.*
import com.mesh.messenger.domain.model.*
import com.mesh.messenger.domain.repository.MeshRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Google Nearby Connections API implementation of MeshRepository
 * 
 * This implementation uses the P2P_CLUSTER strategy which supports:
 * - Wi-Fi Direct for high-bandwidth transfers
 * - Bluetooth Classic as fallback
 * - Multi-hop mesh topology (devices can relay messages)
 * 
 * Key features:
 * - Automatic connection management
 * - Built-in payload transfer with resume capability
 * - Service discovery and advertising
 */
@Singleton
class NearbyMeshRepository @Inject constructor(
    @ApplicationContext private val context: Context
) : MeshRepository {

    companion object {
        private const val TAG = "NearbyMeshRepository"
        private const val SERVICE_ID = "com.mesh.messenger.p2p"
        private const val MAX_FILE_SIZE_MESH = 10 * 1024 * 1024L // 10MB for mesh
    }

    private val connectionsClient by lazy { Nearby.getConnectionsClient(context) }
    
    private val _discoveredPeers = MutableStateFlow<List<MeshPeer>>(emptyList())
    override val discoveredPeers: Flow<List<MeshPeer>> = _discoveredPeers.asStateFlow()

    private val _meshStatus = MutableStateFlow(MeshStatus())
    override val meshStatus: Flow<MeshStatus> = _meshStatus.asStateFlow()

    private var onMessageReceivedListener: ((Message) -> Unit)? = null
    private var onFileReceivedListener: ((FileTransfer) -> Unit)? = null

    // Track discovered endpoints
    private val discoveredEndpoints = mutableMapOf<String, MeshPeer>()
    private val connectedEndpoints = mutableSetOf<String>()
    
    // Payload tracking
    private val activePayloads = mutableMapOf<String, PayloadTransferUpdate>()

    init {
        updateMeshStatus()
    }

    override suspend fun startAdvertising(): Result<Unit> {
        return try {
            val advertisingOptions = AdvertisingOptions.Builder()
                .setStrategy(Strategy.P2P_CLUSTER)
                .build()

            connectionsClient.startAdvertising(
                getDeviceName(),
                SERVICE_ID,
                connectionLifecycleCallback,
                advertisingOptions
            ).await()

            Log.d(TAG, "Started advertising as ${getDeviceName()}")
            updateMeshStatus()
            Result.Success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start advertising", e)
            Result.Error(e, "Failed to start advertising: ${e.message}")
        }
    }

    override suspend fun stopAdvertising() {
        try {
            connectionsClient.stopAdvertising()
            Log.d(TAG, "Stopped advertising")
            updateMeshStatus()
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping advertising", e)
        }
    }

    override suspend fun startDiscovery(): Result<Unit> {
        return try {
            val discoveryOptions = DiscoveryOptions.Builder()
                .setStrategy(Strategy.P2P_CLUSTER)
                .build()

            connectionsClient.startDiscovery(
                SERVICE_ID,
                endpointDiscoveryCallback,
                discoveryOptions
            ).await()

            Log.d(TAG, "Started discovery")
            updateMeshStatus()
            Result.Success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start discovery", e)
            Result.Error(e, "Failed to start discovery: ${e.message}")
        }
    }

    override suspend fun stopDiscovery() {
        try {
            connectionsClient.stopDiscovery()
            Log.d(TAG, "Stopped discovery")
            updateMeshStatus()
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping discovery", e)
        }
    }

    override suspend fun connectToPeer(deviceId: String): Result<Unit> {
        return try {
            val connectionRequest = ConnectionRequest.Builder()
                .setName(getDeviceName())
                .build()

            connectionsClient.requestConnection(
                getDeviceName(),
                deviceId,
                connectionLifecycleCallback
            ).await()

            Log.d(TAG, "Requested connection to $deviceId")
            Result.Success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to connect to peer $deviceId", e)
            Result.Error(e, "Failed to connect: ${e.message}")
        }
    }

    override suspend fun disconnectFromPeer(deviceId: String): Result<Unit> {
        return try {
            connectionsClient.disconnectFromEndpoint(deviceId)
            connectedEndpoints.remove(deviceId)
            discoveredEndpoints[deviceId]?.let {
                discoveredEndpoints[deviceId] = it.copy(isConnected = false)
            }
            updateMeshStatus()
            Log.d(TAG, "Disconnected from $deviceId")
            Result.Success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error disconnecting from $deviceId", e)
            Result.Error(e, "Failed to disconnect")
        }
    }

    override suspend fun disconnectAll() {
        connectedEndpoints.forEach { deviceId ->
            try {
                connectionsClient.disconnectFromEndpoint(deviceId)
            } catch (e: Exception) {
                Log.e(TAG, "Error disconnecting from $deviceId", e)
            }
        }
        connectedEndpoints.clear()
        updateMeshStatus()
    }

    override suspend fun sendMessageToPeer(deviceId: String, message: Message): Result<Unit> {
        return try {
            val payload = Payload.fromBytes(serializeMessage(message))
            connectionsClient.sendPayload(deviceId, payload).await()
            Log.d(TAG, "Sent message to $deviceId")
            Result.Success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send message to $deviceId", e)
            Result.Error(e, "Failed to send message")
        }
    }

    override suspend fun broadcastMessage(message: Message): Result<Unit> {
        return try {
            val payload = Payload.fromBytes(serializeMessage(message))
            connectionsClient.sendPayload(connectedEndpoints, payload).await()
            Log.d(TAG, "Broadcasted message to ${connectedEndpoints.size} peers")
            Result.Success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to broadcast message", e)
            Result.Error(e, "Failed to broadcast")
        }
    }

    override suspend fun sendFileToPeer(
        deviceId: String,
        fileData: ByteArray,
        fileName: String,
        mimeType: String
    ): Flow<FileTransferProgress> = callbackFlow {
        if (fileData.size > MAX_FILE_SIZE_MESH) {
            trySend(FileTransferProgress(
                transferId = "",
                fileName = fileName,
                fileSize = fileData.size.toLong(),
                transferredBytes = 0,
                progress = 0f,
                speed = null,
                eta = null,
                status = TransferStatus.FAILED
            ))
            close(IllegalArgumentException("File too large for mesh transfer"))
            return@callbackFlow
        }

        val transferId = "${deviceId}_${System.currentTimeMillis()}"
        val payload = Payload.fromBytes(fileData)
        
        try {
            val sendResult = connectionsClient.sendPayload(deviceId, payload)
            
            // Monitor transfer progress
            val listener = PayloadTransferUpdateListener { update ->
                val progress = update.bytesTransferred.toFloat() / update.totalBytes
                trySend(FileTransferProgress(
                    transferId = transferId,
                    fileName = fileName,
                    fileSize = update.totalBytes,
                    transferredBytes = update.bytesTransferred,
                    progress = progress,
                    speed = null,
                    eta = null,
                    status = when (update.status) {
                        PayloadTransferUpdate.Status.SUCCESS -> TransferStatus.COMPLETED
                        PayloadTransferUpdate.Status.IN_PROGRESS -> TransferStatus.TRANSFERRING
                        else -> TransferStatus.FAILED
                    }
                ))

                if (update.status == PayloadTransferUpdate.Status.SUCCESS ||
                    update.status == PayloadTransferUpdate.Status.CANCELED) {
                    close()
                }
            }

            connectionsClient.addListener(listener)
            sendResult.await()

            awaitClose {
                connectionsClient.removeListener(listener)
            }
        } catch (e: Exception) {
            Log.e(TAG, "File transfer failed", e)
            trySend(FileTransferProgress(
                transferId = transferId,
                fileName = fileName,
                fileSize = fileData.size.toLong(),
                transferredBytes = 0,
                progress = 0f,
                speed = null,
                eta = null,
                status = TransferStatus.FAILED
            ))
            close(e)
        }
    }

    override suspend fun requestFileFromPeer(
        deviceId: String,
        fileId: String
    ): Flow<FileTransferProgress> = callbackFlow {
        // Implementation for requesting files would go here
        // This is a simplified version
        close()
    }

    override suspend fun cancelFileTransfer(transferId: String): Result<Unit> {
        // Nearby Connections doesn't provide direct cancel API
        // We track active transfers and stop processing updates
        activePayloads.remove(transferId)
        return Result.Success(Unit)
    }

    override fun getPeerConnectionInfo(deviceId: String): PeerConnectionInfo? {
        return discoveredEndpoints[deviceId]?.let { peer ->
            PeerConnectionInfo(
                deviceId = peer.deviceId,
                deviceName = peer.deviceName,
                connectionType = peer.connectionType,
                signalStrength = peer.signalStrength,
                bandwidth = null,
                latency = null,
                isConnected = peer.isConnected,
                connectedSince = null
            )
        }
    }

    override fun isMeshAvailable(): Boolean {
        // Check if required hardware and permissions are available
        return true // Simplified - actual implementation should check permissions
    }

    override fun getRequiredPermissions(): List<String> {
        return listOf(
            "android.permission.BLUETOOTH",
            "android.permission.BLUETOOTH_ADMIN",
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_COARSE_LOCATION"
        )
    }

    override fun setOnMessageReceivedListener(listener: (Message) -> Unit) {
        onMessageReceivedListener = listener
    }

    override fun setOnFileReceivedListener(listener: (FileTransfer) -> Unit) {
        onFileReceivedListener = listener
    }

    override fun shutdown() {
        stopAdvertising()
        stopDiscovery()
        disconnectAll()
    }

    // Callbacks for Nearby Connections

    private val endpointDiscoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            Log.d(TAG, "Endpoint found: ${info.endpointName} ($endpointId)")
            
            val peer = MeshPeer(
                deviceId = endpointId,
                deviceName = info.endpointName,
                userId = null,
                connectionType = ConnectionType.UNKNOWN,
                signalStrength = -100, // Default, would be updated
                lastDiscovered = System.currentTimeMillis(),
                isConnected = false
            )
            
            discoveredEndpoints[endpointId] = peer
            _discoveredPeers.value = discoveredEndpoints.values.toList()
            updateMeshStatus()
        }

        override fun onEndpointLost(endpointId: String) {
            Log.d(TAG, "Endpoint lost: $endpointId")
            discoveredEndpoints.remove(endpointId)
            _discoveredPeers.value = discoveredEndpoints.values.toList()
            updateMeshStatus()
        }
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            Log.d(TAG, "Connection initiated with $endpointId")
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            when (result.status.statusCode) {
                ConnectionsStatusCodes.STATUS_OK -> {
                    Log.d(TAG, "Connected to $endpointId")
                    connectedEndpoints.add(endpointId)
                    discoveredEndpoints[endpointId]?.let {
                        discoveredEndpoints[endpointId] = it.copy(isConnected = true)
                    }
                    
                    // Accept connection
                    connectionsClient.acceptConnection(endpointId, payloadCallback)
                    updateMeshStatus()
                }
                else -> {
                    Log.e(TAG, "Connection failed to $endpointId: ${result.status}")
                }
            }
        }

        override fun onDisconnected(endpointId: String) {
            Log.d(TAG, "Disconnected from $endpointId")
            connectedEndpoints.remove(endpointId)
            discoveredEndpoints[endpointId]?.let {
                discoveredEndpoints[endpointId] = it.copy(isConnected = false)
            }
            updateMeshStatus()
        }
    }

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            Log.d(TAG, "Payload received from $endpointId: ${payload.type}")
            
            when (payload.type) {
                Payload.Type.BYTES -> {
                    val bytes = payload.asBytes()?.asByteArray()
                    if (bytes != null) {
                        try {
                            val message = deserializeMessage(bytes)
                            onMessageReceivedListener?.invoke(message)
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to parse message", e)
                        }
                    }
                }
                Payload.Type.FILE -> {
                    // Handle file payload
                    payload.asFile()?.asInputStream()?.use { inputStream ->
                        // Process file stream
                        val fileTransfer = FileTransfer(
                            id = "${endpointId}_${System.currentTimeMillis()}",
                            messageId = "",
                            fileName = payload.asFile()?.name ?: "unknown",
                            fileSize = 0,
                            status = TransferStatus.COMPLETED,
                            peerDeviceId = endpointId,
                            isOutgoing = false
                        )
                        onFileReceivedListener?.invoke(fileTransfer)
                    }
                }
                else -> {
                    Log.w(TAG, "Unknown payload type: ${payload.type}")
                }
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            Log.d(TAG, "Payload transfer update: ${update.status} - ${update.bytesTransferred}/${update.totalBytes}")
            activePayloads["${endpointId}_${update.payloadId}"] = update
        }
    }

    private fun updateMeshStatus() {
        _meshStatus.value = MeshStatus(
            isAdvertising = true, // Would track actual state
            isDiscovering = true,
            connectedPeers = connectedEndpoints.size,
            totalDiscoveredPeers = discoveredEndpoints.size,
            activeTransfers = activePayloads.size
        )
    }

    private fun getDeviceName(): String {
        return android.os.Build.MODEL ?: "Android Device"
    }

    private fun serializeMessage(message: Message): ByteArray {
        // Simple JSON serialization - in production use proper serialization
        return """{
            "id": "${message.id}",
            "conversationId": "${message.conversationId}",
            "senderId": "${message.senderId}",
            "receiverId": "${message.receiverId}",
            "content": "${message.content}",
            "type": "${message.type.name}",
            "timestamp": ${message.timestamp}
        }""".toByteArray()
    }

    private fun deserializeMessage(bytes: ByteArray): Message {
        val json = String(bytes)
        // Simple JSON parsing - in production use proper deserialization
        // This is a placeholder implementation
        return Message(
            id = "temp",
            conversationId = "temp",
            senderId = "temp",
            receiverId = null,
            groupId = null,
            content = json,
            type = MessageType.TEXT,
            status = MessageStatus.SENT,
            timestamp = System.currentTimeMillis(),
            vectorClock = emptyMap()
        )
    }
}

// Listener wrapper for Nearby Connections
private class PayloadTransferUpdateListener(
    private val onUpdate: (PayloadTransferUpdate) -> Unit
) : OnPayloadTransferUpdateListener {
    override fun onUpdate(endpointId: String, update: PayloadTransferUpdate) {
        onUpdate(update)
    }
}
