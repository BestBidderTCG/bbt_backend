package com.bestbidder.domain.user

/**
 * Reglas de formato del nombre de usuario. Compartidas por el registro y por la edición de perfil.
 */
object UsernamePolicy {
    const val INVALID_MESSAGE =
        "El username debe tener entre 3 y 50 caracteres, solo minúsculas, " +
            "números, guion bajo o punto, y contener al menos una letra."

    private val pattern = "^(?=.*[a-z])[a-z0-9_.]{3,50}$".toRegex()

    fun isValid(username: String): Boolean = pattern.matches(username)

    fun requireValid(username: String) {
        require(isValid(username)) { INVALID_MESSAGE }
    }
}
