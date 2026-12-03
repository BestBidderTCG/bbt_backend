package com.bestbidder.infrastructure.security

import com.bestbidder.domain.user.User
import com.bestbidder.infrastructure.config.JwtService
import com.bestbidder.infrastructure.config.ParsedAccessToken
import com.bestbidder.usecase.port.UserRepository
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.mock.web.MockFilterChain
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.core.context.SecurityContextHolder
import java.util.UUID

class JwtAuthFilterTest {
    private val jwtService: JwtService = mock(JwtService::class.java)
    private val userRepository: UserRepository = mock(UserRepository::class.java)
    private val filter = JwtAuthFilter(jwtService, userRepository)

    @AfterEach
    fun clearContext() = SecurityContextHolder.clearContext()

    @Test
    @DisplayName("El principal usa el username actual de la BD aunque el token lleve el antiguo")
    fun `should use current username from database`() {
        val userId = UUID.randomUUID()
        `when`(jwtService.parseAccessToken("token")).thenReturn(ParsedAccessToken(userId, "nombre_antiguo"))
        `when`(userRepository.findById(userId)).thenReturn(
            User(
                id = userId,
                email = "david@test.com",
                username = "nombre_nuevo",
                passwordHash = "hashed",
                description = null,
                avatarNum = 0,
            ),
        )

        val request = MockHttpServletRequest().apply { addHeader("Authorization", "Bearer token") }
        filter.doFilter(request, MockHttpServletResponse(), MockFilterChain())

        val principal = SecurityContextHolder.getContext().authentication.principal as AuthenticatedUser
        assertEquals(userId, principal.id)
        assertEquals("nombre_nuevo", principal.username)
    }
}
