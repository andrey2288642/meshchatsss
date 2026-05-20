package com.mesh.messenger.domain.usecase

import com.mesh.messenger.domain.model.*
import com.mesh.messenger.domain.repository.MessageRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Use case to observe all conversations
 */
class ObserveConversationsUseCase @Inject constructor(
    private val messageRepository: MessageRepository
) {
    operator fun invoke(): Flow<List<Conversation>> {
        return messageRepository.conversations
    }
}

/**
 * Use case to get messages for a conversation
 */
class GetMessagesUseCase @Inject constructor(
    private val messageRepository: MessageRepository
) {
    operator fun invoke(conversationId: String): Flow<List<Message>> {
        return messageRepository.getMessages(conversationId)
    }
}

/**
 * Use case to send a text message
 */
class SendTextMessageUseCase @Inject constructor(
    private val messageRepository: MessageRepository
) {
    suspend operator fun invoke(
        conversationId: String,
        receiverId: String?,
        groupId: String?,
        content: String
    ): Result<Message> {
        if (content.isBlank()) {
            return Result.Error(
                IllegalArgumentException("Message cannot be empty"),
                "Message content is required"
            )
        }
        
        return messageRepository.sendTextMessage(
            conversationId = conversationId,
            receiverId = receiverId,
            groupId = groupId,
            content = content.trim()
        )
    }
}

/**
 * Use case to send an image message
 */
class SendImageMessageUseCase @Inject constructor(
    private val messageRepository: MessageRepository
) {
    suspend operator fun invoke(
        conversationId: String,
        receiverId: String?,
        groupId: String?,
        imageData: ByteArray,
        mimeType: String
    ): Result<Message> {
        // Limit image size for mesh transfers
        val maxSize = 10 * 1024 * 1024L // 10MB
        if (imageData.size > maxSize) {
            return Result.Error(
                IllegalArgumentException("Image too large"),
                "Image size exceeds maximum allowed (${maxSize / 1024 / 1024}MB)"
            )
        }
        
        return messageRepository.sendImageMessage(
            conversationId = conversationId,
            receiverId = receiverId,
            groupId = groupId,
            imageData = imageData,
            mimeType = mimeType
        )
    }
}

/**
 * Use case to delete a message
 */
class DeleteMessageUseCase @Inject constructor(
    private val messageRepository: MessageRepository
) {
    suspend operator fun invoke(messageId: String): Result<Unit> {
        return messageRepository.deleteMessage(messageId)
    }
}

/**
 * Use case to mark message as read
 */
class MarkAsReadUseCase @Inject constructor(
    private val messageRepository: MessageRepository
) {
    suspend operator fun invoke(messageId: String): Result<Unit> {
        return messageRepository.markAsRead(messageId)
    }
}

/**
 * Use case to mark entire conversation as read
 */
class MarkConversationAsReadUseCase @Inject constructor(
    private val messageRepository: MessageRepository
) {
    suspend operator fun invoke(conversationId: String): Result<Unit> {
        return messageRepository.markConversationAsRead(conversationId)
    }
}

/**
 * Use case to create a direct conversation
 */
class CreateConversationUseCase @Inject constructor(
    private val messageRepository: MessageRepository
) {
    suspend operator fun invoke(participantId: String): Result<Conversation> {
        return messageRepository.createConversation(participantId)
    }
}

/**
 * Use case to create a group conversation
 */
class CreateGroupConversationUseCase @Inject constructor(
    private val messageRepository: MessageRepository
) {
    suspend operator fun invoke(
        name: String,
        participantIds: List<String>
    ): Result<Conversation> {
        if (name.isBlank()) {
            return Result.Error(
                IllegalArgumentException("Group name cannot be empty"),
                "Please enter a group name"
            )
        }
        
        if (participantIds.size < 2) {
            return Result.Error(
                IllegalArgumentException("Not enough participants"),
                "A group needs at least 2 other participants"
            )
        }
        
        return messageRepository.createGroupConversation(name, participantIds)
    }
}

/**
 * Use case to search messages in a conversation
 */
class SearchMessagesUseCase @Inject constructor(
    private val messageRepository: MessageRepository
) {
    suspend operator fun invoke(
        conversationId: String,
        query: String
    ): List<Message> {
        if (query.isBlank()) {
            return emptyList()
        }
        return messageRepository.searchMessages(conversationId, query.trim())
    }
}

/**
 * Use case to search all messages across conversations
 */
class SearchAllMessagesUseCase @Inject constructor(
    private val messageRepository: MessageRepository
) {
    suspend operator fun invoke(query: String): List<Message> {
        if (query.isBlank()) {
            return emptyList()
        }
        return messageRepository.searchAllMessages(query.trim())
    }
}

/**
 * Use case to sync pending messages when coming online
 */
class SyncPendingMessagesUseCase @Inject constructor(
    private val messageRepository: MessageRepository
) {
    suspend operator fun invoke(): Result<Unit> {
        return messageRepository.syncPendingMessages()
    }
}

/**
 * Use case to get current network status
 */
class GetNetworkStatusUseCase @Inject constructor(
    private val messageRepository: MessageRepository
) {
    operator fun invoke(): NetworkStatus {
        return messageRepository.getNetworkStatus()
    }
}

/**
 * Use case to observe network status changes
 */
class ObserveNetworkStatusUseCase @Inject constructor(
    private val messageRepository: MessageRepository
) {
    operator fun invoke(): Flow<NetworkStatus> {
        return messageRepository.observeNetworkStatus()
    }
}

/**
 * Use case to refresh network status
 */
class RefreshNetworkStatusUseCase @Inject constructor(
    private val messageRepository: MessageRepository
) {
    suspend operator fun invoke() {
        messageRepository.refreshNetworkStatus()
    }
}
