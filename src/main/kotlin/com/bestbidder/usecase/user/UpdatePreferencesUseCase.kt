package com.bestbidder.usecase.user

import com.bestbidder.domain.user.CategoryPreferences
import com.bestbidder.domain.user.exceptions.UserNotFoundException
import com.bestbidder.usecase.port.UserRepository
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class UpdatePreferencesUseCase(
    private val userRepository: UserRepository,
) {
    fun execute(
        userId: UUID,
        preferences: CategoryPreferences,
    ): CategoryPreferences {
        val current = userRepository.findById(userId) ?: throw UserNotFoundException(userId)
        return userRepository.save(current.copy(preferences = preferences)).preferences
    }

    /** Edición parcial: solo cambia las categorías que no son null; el resto se mantiene. */
    fun patch(
        userId: UUID,
        pokemon: Boolean?,
        riftbound: Boolean?,
        magic: Boolean?,
    ): CategoryPreferences {
        val current = userRepository.findById(userId) ?: throw UserNotFoundException(userId)
        val merged =
            current.preferences.copy(
                pokemon = pokemon ?: current.preferences.pokemon,
                riftbound = riftbound ?: current.preferences.riftbound,
                magic = magic ?: current.preferences.magic,
            )
        return userRepository.save(current.copy(preferences = merged)).preferences
    }
}
