package com.bestbidder.usecase.user

import com.bestbidder.domain.user.CategoryPreferences
import com.bestbidder.domain.user.User
import com.bestbidder.domain.user.exceptions.UserNotFoundException
import com.bestbidder.usecase.port.UserRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.util.UUID

class UpdatePreferencesUseCaseTest {
    private val userRepository: UserRepository = mock(UserRepository::class.java)
    private val useCase = UpdatePreferencesUseCase(userRepository)

    private val userId = UUID.randomUUID()
    private val user =
        User(
            id = userId,
            email = "paula@test.com",
            passwordHash = "hash",
            username = "paula",
            description = null,
            avatarNum = null,
        )

    @Test
    fun `should save the new preferences and return them`() {
        val preferences = CategoryPreferences(pokemon = true, riftbound = false, magic = true)
        `when`(userRepository.findById(userId)).thenReturn(user)
        val updatedUser = user.copy(preferences = preferences)
        `when`(userRepository.save(updatedUser)).thenReturn(updatedUser)

        assertEquals(preferences, useCase.execute(userId, preferences))
    }

    @Test
    fun `should only change the provided categories when patching`() {
        val existing = user.copy(preferences = CategoryPreferences(pokemon = true, riftbound = false, magic = false))
        val expected = existing.copy(preferences = CategoryPreferences(pokemon = true, riftbound = true, magic = false))
        `when`(userRepository.findById(userId)).thenReturn(existing)
        `when`(userRepository.save(expected)).thenReturn(expected)

        val result = useCase.patch(userId, pokemon = null, riftbound = true, magic = null)

        assertEquals(CategoryPreferences(pokemon = true, riftbound = true, magic = false), result)
    }

    @Test
    fun `should fail when the user does not exist`() {
        `when`(userRepository.findById(userId)).thenReturn(null)

        assertThrows(UserNotFoundException::class.java) {
            useCase.execute(userId, CategoryPreferences(pokemon = true))
        }
    }
}
