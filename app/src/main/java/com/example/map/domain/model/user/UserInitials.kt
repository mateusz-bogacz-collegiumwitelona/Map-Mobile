package com.example.map.domain.model.user

fun initialsOf(
    firstName: String,
    lastName: String,
): String = initialsOfNames(listOf(firstName, lastName))

fun String.toInitials(): String = initialsOfNames(split(" "))

private fun initialsOfNames(names: List<String>): String =
    names
        .map(String::trim)
        .filter(String::isNotEmpty)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifEmpty { "?" }
