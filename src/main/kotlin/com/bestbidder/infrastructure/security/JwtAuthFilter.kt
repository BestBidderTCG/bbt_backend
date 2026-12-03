package com.bestbidder.infrastructure.security

import com.bestbidder.infrastructure.config.JwtService
import com.bestbidder.usecase.port.UserRepository
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@Component
class JwtAuthFilter(
    private val jwtService: JwtService,
    private val userRepository: UserRepository,
) : OncePerRequestFilter() {
    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val header = request.getHeader("Authorization")
        if (header != null && header.startsWith("Bearer ")) {
            val parsed = jwtService.parseAccessToken(header.substring(7))
            if (parsed != null) {
                val user = userRepository.findById(parsed.userId)
                if (user != null && user.deletedAt == null) {
                    // El username se toma de la BD, no del token: si el usuario lo cambia,
                    // los access tokens ya emitidos siguen mostrando el nombre antiguo.
                    val principal = AuthenticatedUser(user.id, user.username)
                    val auth = UsernamePasswordAuthenticationToken(principal, null, emptyList())
                    SecurityContextHolder.getContext().authentication = auth
                }
            }
        }
        filterChain.doFilter(request, response)
    }
}
