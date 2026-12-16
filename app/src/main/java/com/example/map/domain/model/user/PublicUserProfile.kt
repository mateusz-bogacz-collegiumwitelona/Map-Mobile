package com.example.map.domain.model.user

data class PublicUserProfile(
    val id: String,
    val firstName: String,
    val lastName: String,
    val bio: String? = null,
    val isPublic: Boolean = false,
) {
    val displayName: String
        get() =
            listOf(firstName.trim(), lastName.trim())
                .filter { it.isNotEmpty() }
                .joinToString(" ")
                .ifEmpty { "Użytkownik" }

    val initials: String
        get() {
            val initials =
                listOf(firstName.trim(), lastName.trim())
                    .filter { it.isNotEmpty() }
                    .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                    .joinToString("")

            return initials.ifEmpty { "?" }
        }
}
