package com.bestbidder.adapter.web.user.dto

import com.bestbidder.domain.user.CategoryPreferences

// Entrada y salida: true = el usuario prefiere esa categoría.
data class PreferencesRequest(
    val pokemon: Boolean,
    val riftbound: Boolean,
    val magic: Boolean,
) {
    fun toDomain() = CategoryPreferences(pokemon = pokemon, riftbound = riftbound, magic = magic)
}

// Edición parcial: solo se modifican las categorías que vengan en el JSON.
data class PatchPreferencesRequest(
    val pokemon: Boolean? = null,
    val riftbound: Boolean? = null,
    val magic: Boolean? = null,
)

data class PreferencesResponse(
    val pokemon: Boolean,
    val riftbound: Boolean,
    val magic: Boolean,
) {
    companion object {
        fun fromDomain(preferences: CategoryPreferences) =
            PreferencesResponse(
                pokemon = preferences.pokemon,
                riftbound = preferences.riftbound,
                magic = preferences.magic,
            )
    }
}
