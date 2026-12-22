package com.example.map.domain.model.user

data class UserSummary(
    val id: String,
    val firstName: String,
    val lastName: String,
) {
    val displayName: String
        get() =
            listOf(firstName.trim(), lastName.trim())
                .filter { it.isNotEmpty() }
                .joinToString(" ")
                .ifEmpty { "Użytkownik" }

    val initials: String
        get() = initialsOf(firstName, lastName)
}
