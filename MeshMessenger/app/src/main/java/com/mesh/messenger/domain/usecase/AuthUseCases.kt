package com.mesh.messenger.domain.usecase

import com.mesh.messenger.domain.model.Result
import com.mesh.messenger.domain.model.User
import com.mesh.messenger.domain.repository.AuthRepository
import javax.inject.Inject

/**
 * Use case for user registration
 */
class RegisterUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(email: String, password: String): Result<User> {
        // Validate email format
        if (!isValidEmail(email)) {
            return Result.Error(
                IllegalArgumentException("Invalid email format"),
                "Invalid email address"
            )
        }
        
        // Validate password strength
        if (password.length < 6) {
            return Result.Error(
                IllegalArgumentException("Password too weak"),
                "Password must be at least 6 characters"
            )
        }
        
        return authRepository.register(email, password)
    }
    
    private fun isValidEmail(email: String): Boolean {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }
}

/**
 * Use case for user login
 */
class LoginUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(email: String, password: String): Result<User> {
        if (!isValidEmail(email)) {
            return Result.Error(
                IllegalArgumentException("Invalid email format"),
                "Invalid email address"
            )
        }
        
        return authRepository.login(email, password)
    }
    
    private fun isValidEmail(email: String): Boolean {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }
}

/**
 * Use case for user logout
 */
class LogoutUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(): Result<Unit> {
        return authRepository.logout()
    }
}

/**
 * Use case to check if user is authenticated
 */
class IsAuthenticatedUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    operator fun invoke(): Boolean {
        return authRepository.isAuthenticated()
    }
}

/**
 * Use case to get current user
 */
class GetCurrentUserIdUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    operator fun invoke(): String? {
        return authRepository.getCurrentUserId()
    }
}

/**
 * Use case to send email verification
 */
class SendEmailVerificationUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(): Result<Unit> {
        return authRepository.sendEmailVerification()
    }
}

/**
 * Use case to check if email is verified
 */
class IsEmailVerifiedUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(): Boolean {
        return authRepository.isEmailVerified()
    }
}

/**
 * Use case for password reset
 */
class ResetPasswordUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(email: String): Result<Unit> {
        if (!isValidEmail(email)) {
            return Result.Error(
                IllegalArgumentException("Invalid email format"),
                "Invalid email address"
            )
        }
        return authRepository.resetPassword(email)
    }
    
    private fun isValidEmail(email: String): Boolean {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }
}

/**
 * Use case to delete user account
 */
class DeleteAccountUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(): Result<Unit> {
        return authRepository.deleteAccount()
    }
}

/**
 * Use case to upload public key for E2EE
 */
class UploadPublicKeyUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(publicKey: String): Result<Unit> {
        if (publicKey.isBlank()) {
            return Result.Error(
                IllegalArgumentException("Public key cannot be empty"),
                "Invalid public key"
            )
        }
        return authRepository.uploadPublicKey(publicKey)
    }
}

/**
 * Use case to get user's public key
 */
class GetPublicKeyUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(userId: String): Result<String> {
        if (userId.isBlank()) {
            return Result.Error(
                IllegalArgumentException("User ID cannot be empty"),
                "Invalid user ID"
            )
        }
        return authRepository.getPublicKey(userId)
    }
}
