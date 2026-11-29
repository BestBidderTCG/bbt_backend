package com.bestbidder.domain.user

/**
 * Categorías de cartas que le interesan al usuario. `true` = es una preferencia.
 */
data class CategoryPreferences(
    val pokemon: Boolean = false,
    val riftbound: Boolean = false,
    val magic: Boolean = false,
)
