package com.bestbidder.domain.user

/**
 * Categorías de cartas que le interesan al usuario. `true` = es una preferencia.
 */
data class CategoryPreferences(
    val pokemon: Boolean = false,
    val riftbound: Boolean = false,
    val magic: Boolean = false,
) {
    /**
     * Nombres de categoría (tal y como están en CardCatalog) que el usuario ha marcado como preferidas.
     */
    fun preferredCategories(): List<String> =
        buildList {
            if (pokemon) add("Pokémon")
            if (riftbound) add("Riftbound")
            if (magic) add("Magic")
        }
}
