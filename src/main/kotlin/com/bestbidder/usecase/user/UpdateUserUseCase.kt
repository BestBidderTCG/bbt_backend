package com.bestbidder.usecase.user

import com.bestbidder.domain.user.User
import com.bestbidder.domain.user.UsernamePolicy
import com.bestbidder.domain.user.exceptions.UserNotFoundException
import com.bestbidder.domain.user.exceptions.UsernameAlreadyExistsException
import com.bestbidder.usecase.port.UserRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class UpdateUserUseCase(
    private val userRepository: UserRepository,
) {
    fun updateProfile(
        userId: UUID,
        description: String?,
        avatarNum: Int?,
        username: String? = null,
    ): User {
        val current = userRepository.findById(userId) ?: throw UserNotFoundException(userId)

        val newUsername = resolveUsername(current, username)

        val newDescription =
            when {
                description == null -> current.description
                description.isBlank() -> null
                description.length > 500 -> throw IllegalArgumentException("La descripción no puede tener más de 500 caracteres")
                else -> description.trim()
            }

        val newAvatarNum =
            if (avatarNum != null) {
                require(avatarNum >= 0) { "El número de avatar no puede ser negativo" }
                avatarNum
            } else {
                current.avatarNum
            }

        return saveUpdated(
            updated = current.copy(username = newUsername, description = newDescription, avatarNum = newAvatarNum),
            previousUsername = current.username,
        )
    }

    /**
     * `null` o el mismo username que ya tiene el usuario significa "sin cambios".
     * Si cambia, se valida el formato y que no esté en uso.
     */
    private fun resolveUsername(
        current: User,
        requested: String?,
    ): String {
        if (requested == null || requested == current.username) return current.username
        UsernamePolicy.requireValid(requested)
        if (userRepository.existsByUsername(requested)) throw UsernameAlreadyExistsException(requested)
        return requested
    }

    // Si dos usuarios piden el mismo username a la vez, la restricción UNIQUE de BD evita el duplicado
    // y aquí lo convertimos en el mismo 409 que el chequeo previo.
    private fun saveUpdated(
        updated: User,
        previousUsername: String,
    ): User =
        try {
            userRepository.save(updated)
        } catch (e: DataIntegrityViolationException) {
            if (updated.username != previousUsername) throw UsernameAlreadyExistsException(updated.username)
            throw e
        }
}
