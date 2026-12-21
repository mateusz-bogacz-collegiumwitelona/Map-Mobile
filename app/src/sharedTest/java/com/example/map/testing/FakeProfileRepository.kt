package com.example.map.testing

import com.example.map.domain.model.user.ProfileUpdateResult
import com.example.map.domain.model.user.UserProfile
import com.example.map.domain.repository.ProfileRepository

class FakeProfileRepository(
    var profile: UserProfile? =
        UserProfile(
            firstName = "Jan",
            lastName = "Kowalski",
            isPublic = false,
        ),
) : ProfileRepository {
    var updateNamesResult: ProfileUpdateResult = ProfileUpdateResult.Success
    var setVisibilityResult: ProfileUpdateResult = ProfileUpdateResult.Success

    var updateNamesCalls = 0
    var setVisibilityCalls = 0

    var lastUpdatedFirstName: String? = null
    var lastUpdatedLastName: String? = null
    var lastSetVisibility: Boolean? = null

    override suspend fun getProfile(): UserProfile? = profile

    override suspend fun updateNames(
        firstName: String,
        lastName: String,
    ): ProfileUpdateResult {
        updateNamesCalls++
        lastUpdatedFirstName = firstName
        lastUpdatedLastName = lastName
        profile = profile?.copy(firstName = firstName, lastName = lastName)
        return updateNamesResult
    }

    override suspend fun setVisibility(isPublic: Boolean): ProfileUpdateResult {
        setVisibilityCalls++
        lastSetVisibility = isPublic
        profile = profile?.copy(isPublic = isPublic)
        return setVisibilityResult
    }
}
