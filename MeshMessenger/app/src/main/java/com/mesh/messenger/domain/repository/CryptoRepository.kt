package com.mesh.messenger.domain.repository

import com.mesh.messenger.domain.model.KeyPair
import com.mesh.messenger.domain.model.Message

/**
 * Repository interface for cryptographic operations.
 * Implements Signal Protocol for end-to-end encryption.
 */
interface CryptoRepository {
    
    /**
     * Generate new identity key pair (called once during setup)
     */
    suspend fun generateIdentityKeys(): KeyPair
    
    /**
     * Get stored identity keys
     */
    suspend fun getIdentityKeys(): KeyPair?
    
    /**
     * Check if identity keys exist
     */
    suspend fun hasIdentityKeys(): Boolean
    
    /**
     * Generate pre-key bundle for X3DH key agreement
     */
    suspend fun generatePreKeyBundle(): PreKeyBundle
    
    /**
     * Store pre-key bundle locally
     */
    suspend fun storePreKeyBundle(bundle: PreKeyBundle)
    
    /**
     * Get stored pre-key bundle
     */
    suspend fun getPreKeyBundle(): PreKeyBundle?
    
    /**
     * Process received pre-key bundle and create session
     */
    suspend fun processPreKeyBundle(
        bundle: PreKeyBundle,
        recipientId: String
    ): Result<Unit>
    
    /**
     * Encrypt message for a recipient
     */
    suspend fun encryptMessage(
        message: String,
        recipientId: String
    ): Result<EncryptedMessage>
    
    /**
     * Decrypt message from a sender
     */
    suspend fun decryptMessage(
        encryptedMessage: EncryptedMessage,
        senderId: String
    ): Result<String>
    
    /**
     * Encrypt file data
     */
    suspend fun encryptFile(fileData: ByteArray): Result<EncryptedFile>
    
    /**
     * Decrypt file data
     */
    suspend fun decryptFile(encryptedFile: EncryptedFile): Result<ByteArray>
    
    /**
     * Verify message signature
     */
    suspend fun verifySignature(
        message: ByteArray,
        signature: String,
        senderId: String
    ): Boolean
    
    /**
     * Sign message with identity key
     */
    suspend fun signMessage(message: ByteArray): String
    
    /**
     * Get fingerprint (safety number) for a session
     */
    suspend fun getFingerprint(recipientId: String): String?
    
    /**
     * Verify safety number with recipient
     */
    suspend fun verifySafetyNumber(
        recipientId: String,
        fingerprint: String
    ): Boolean
    
    /**
     * Delete session with a recipient (for re-keying)
     */
    suspend fun deleteSession(recipientId: String)
    
    /**
     * Get list of active sessions
     */
    suspend fun getActiveSessions(): List<String>
    
    /**
     * Derive shared secret using X3DH
     */
    suspend fun deriveSharedSecret(
        theirPublicKey: String,
        ourPrivateKey: String
    ): Result<ByteArray>
    
    /**
     * Hash data using SHA-256
     */
    fun hash(data: ByteArray): ByteArray
    
    /**
     * Generate random bytes for nonce/IV
     */
    fun generateRandomBytes(size: Int = 12): ByteArray
    
    /**
     * Convert bytes to hex string
     */
    fun bytesToHex(bytes: ByteArray): String
    
    /**
     * Convert hex string to bytes
     */
    fun hexToBytes(hex: String): ByteArray
}

/**
 * Pre-key bundle for X3DH key agreement
 */
data class PreKeyBundle(
    val registrationId: Int,
    val deviceId: Int,
    val signedPreKeyId: Int,
    val signedPreKey: String,
    val signedPreKeySignature: String,
    val identityKey: String,
    val oneTimePreKeyId: Int?,
    val oneTimePreKey: String?
)

/**
 * Encrypted message wrapper
 */
data class EncryptedMessage(
    val ciphertext: String,
    val messageType: Int, // Signal Protocol message type
    val registrationId: Int,
    val ephemeralKey: String,
    val baseKey: String?,
    val identityKey: String,
    val nonce: String,
    val signature: String
)

/**
 * Encrypted file wrapper
 */
data class EncryptedFile(
    val encryptedData: ByteArray,
    val nonce: ByteArray,
    val authTag: ByteArray,
    val originalSize: Long,
    val checksum: String // SHA-256 of original data
)
