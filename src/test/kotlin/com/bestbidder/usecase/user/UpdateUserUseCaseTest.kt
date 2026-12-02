package com.bestbidder.usecase.user

import com.bestbidder.domain.user.User
import com.bestbidder.domain.user.exceptions.UserNotFoundException
import com.bestbidder.domain.user.exceptions.UsernameAlreadyExistsException
import com.bestbidder.usecase.port.UserRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.dao.DataIntegrityViolationException
import java.util.UUID

class UpdateUserUseCaseTest {
    private val userRepository: UserRepository = mock(UserRepository::class.java)
    private val useCase = UpdateUserUseCase(userRepository)
    private val userId = UUID.randomUUID()

    private val existingUser =
        User(
            id = userId,
            email = "david@test.com",
            username = "david_85",
            passwordHash = "hashed",
            description = "Hola",
            avatarNum = 1,
        )

    @Test
    @DisplayName("Debe actualizar correctamente la descripción y el avatar")
    fun `should update profile successfully`() {
        `when`(userRepository.findById(userId)).thenReturn(existingUser)
        `when`(userRepository.save(any(User::class.java))).thenAnswer { it.arguments[0] as User }

        val result = useCase.updateProfile(userId, "Nueva descripción", 5)

        assertEquals("Nueva descripción", result.description)
        assertEquals(5, result.avatarNum)
        verify(userRepository, times(1)).save(any(User::class.java))
    }

    @Test
    @DisplayName("Debe borrar la descripción si se envía vacía o en blanco")
    fun `should clear description when blank`() {
        `when`(userRepository.findById(userId)).thenReturn(existingUser)
        `when`(userRepository.save(any(User::class.java))).thenAnswer { it.arguments[0] as User }

        val result = useCase.updateProfile(userId, "   ", null)

        assertNull(result.description)
        assertEquals(1, result.avatarNum)
    }

    @Test
    @DisplayName("Debe lanzar excepción si la descripción supera los 500 caracteres")
    fun `should throw exception when description is too long`() {
        `when`(userRepository.findById(userId)).thenReturn(existingUser)
        val longString = "a".repeat(501)

        assertThrows(IllegalArgumentException::class.java) {
            useCase.updateProfile(userId, longString, null)
        }
    }

    @Test
    @DisplayName("Debe lanzar excepción si el avatar es negativo")
    fun `should throw exception when avatar is negative`() {
        `when`(userRepository.findById(userId)).thenReturn(existingUser)

        assertThrows(IllegalArgumentException::class.java) {
            useCase.updateProfile(userId, null, -1)
        }
    }

    @Test
    @DisplayName("Debe lanzar excepción si el usuario no existe")
    fun `should throw exception when user not found`() {
        `when`(userRepository.findById(userId)).thenReturn(null)

        assertThrows(UserNotFoundException::class.java) {
            useCase.updateProfile(userId, "test", null)
        }
    }

    @Test
    @DisplayName("Debe cambiar el username si es válido y está libre")
    fun `should change username`() {
        `when`(userRepository.findById(userId)).thenReturn(existingUser)
        `when`(userRepository.existsByUsername("david.nuevo")).thenReturn(false)
        `when`(userRepository.save(any(User::class.java))).thenAnswer { it.arguments[0] as User }

        val result = useCase.updateProfile(userId, null, null, "david.nuevo")

        assertEquals("david.nuevo", result.username)
        assertEquals("Hola", result.description)
        assertEquals(1, result.avatarNum)
    }

    @Test
    @DisplayName("Debe mantener el username si no se envía")
    fun `should keep username when not provided`() {
        `when`(userRepository.findById(userId)).thenReturn(existingUser)
        `when`(userRepository.save(any(User::class.java))).thenAnswer { it.arguments[0] as User }

        val result = useCase.updateProfile(userId, "Otra", null)

        assertEquals("david_85", result.username)
        verify(userRepository, never()).existsByUsername(anyString())
    }

    @Test
    @DisplayName("No debe fallar ni consultar duplicados si el username enviado es el actual")
    fun `should ignore username when unchanged`() {
        `when`(userRepository.findById(userId)).thenReturn(existingUser)
        `when`(userRepository.save(any(User::class.java))).thenAnswer { it.arguments[0] as User }

        val result = useCase.updateProfile(userId, null, null, "david_85")

        assertEquals("david_85", result.username)
        verify(userRepository, never()).existsByUsername(anyString())
    }

    @Test
    @DisplayName("Debe lanzar excepción si el username ya está en uso")
    fun `should throw when username is taken`() {
        `when`(userRepository.findById(userId)).thenReturn(existingUser)
        `when`(userRepository.existsByUsername("ocupado")).thenReturn(true)

        assertThrows(UsernameAlreadyExistsException::class.java) {
            useCase.updateProfile(userId, null, null, "ocupado")
        }
        verify(userRepository, never()).save(any(User::class.java))
    }

    @Test
    @DisplayName("Debe lanzar excepción si el username tiene un formato inválido")
    fun `should throw when username format is invalid`() {
        `when`(userRepository.findById(userId)).thenReturn(existingUser)

        listOf("", "ab", "David", "12345", "con espacios", "a".repeat(51)).forEach { invalid ->
            assertThrows(IllegalArgumentException::class.java) {
                useCase.updateProfile(userId, null, null, invalid)
            }
        }
        verify(userRepository, never()).save(any(User::class.java))
    }

    @Test
    @DisplayName("Debe traducir la violación de unicidad de BD en UsernameAlreadyExistsException")
    fun `should map unique violation to conflict`() {
        `when`(userRepository.findById(userId)).thenReturn(existingUser)
        `when`(userRepository.existsByUsername("carrera")).thenReturn(false)
        `when`(userRepository.save(any(User::class.java))).thenThrow(DataIntegrityViolationException("unique"))

        assertThrows(UsernameAlreadyExistsException::class.java) {
            useCase.updateProfile(userId, null, null, "carrera")
        }
    }
}
