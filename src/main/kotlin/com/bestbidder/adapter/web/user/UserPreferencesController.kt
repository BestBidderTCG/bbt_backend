package com.bestbidder.adapter.web.user

import com.bestbidder.adapter.web.user.dto.PatchPreferencesRequest
import com.bestbidder.adapter.web.user.dto.PreferencesRequest
import com.bestbidder.adapter.web.user.dto.PreferencesResponse
import com.bestbidder.infrastructure.security.AuthenticatedUser
import com.bestbidder.usecase.user.GetUserUseCase
import com.bestbidder.usecase.user.UpdatePreferencesUseCase
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/users/me/preferences")
class UserPreferencesController(
    private val getUserUseCase: GetUserUseCase,
    private val updatePreferencesUseCase: UpdatePreferencesUseCase,
) {
    private fun getCurrentUser(): AuthenticatedUser {
        return SecurityContextHolder.getContext().authentication.principal as AuthenticatedUser
    }

    @GetMapping
    fun get(): PreferencesResponse {
        val user = getUserUseCase.getById(getCurrentUser().id)
        return PreferencesResponse.fromDomain(user.preferences)
    }

    @PutMapping
    fun update(
        @RequestBody req: PreferencesRequest,
    ): PreferencesResponse {
        val saved = updatePreferencesUseCase.execute(getCurrentUser().id, req.toDomain())
        return PreferencesResponse.fromDomain(saved)
    }

    @PatchMapping
    fun patch(
        @RequestBody req: PatchPreferencesRequest,
    ): PreferencesResponse {
        val saved =
            updatePreferencesUseCase.patch(
                userId = getCurrentUser().id,
                pokemon = req.pokemon,
                riftbound = req.riftbound,
                magic = req.magic,
            )
        return PreferencesResponse.fromDomain(saved)
    }
}
