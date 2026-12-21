package com.example.map.ui.viewmodels.user

import com.example.map.domain.model.trip.PublicTrip
import com.example.map.domain.model.trip.TripsError
import com.example.map.domain.model.trip.VisitedCountrySummary
import com.example.map.domain.model.user.PublicProfileError
import com.example.map.domain.model.user.PublicUserProfile
import com.example.map.domain.model.user.ReportUserError
import com.example.map.domain.validation.ReportReasonError
import com.example.map.domain.validation.ReportReasonValidator
import com.example.map.ui.viewmodels.trip.TripsUiState

data class PublicProfileUiState(
    val profile: PublicUserProfile? = null,
    val trips: List<PublicTrip> = emptyList(),
    val visitedCountries: List<VisitedCountrySummary> = emptyList(),
    val isLoadingProfile: Boolean = false,
    val isLoadingTrips: Boolean = false,
    val isLoadingCountries: Boolean = false,
    val isRefreshing: Boolean = false,
    val profileError: PublicProfileError? = null,
    val profileErrorMessage: String? = null,
    val tripsError: PublicProfileError? = null,
    val tripsErrorMessage: String? = null,
    val countriesError: PublicProfileError? = null,
    val isReportDialogVisible: Boolean = false,
    val reportReason: String = "",
    val isSubmittingReport: Boolean = false,
    val reportError: ReportUserError? = null,
    val reportErrorMessage: String? = null,
    val reportSuccessMessage: String? = null,
) {
    val isLoading: Boolean
        get() = isLoadingProfile || isLoadingTrips || isLoadingCountries || isRefreshing

    val isUnavailable: Boolean
        get() =
            profileError == PublicProfileError.UNAVAILABLE ||
                profile?.isPublic == false ||
                tripsError == PublicProfileError.UNAVAILABLE

    val tripCount: Int?
        get() =
            trips.size.takeIf {
                !isLoadingTrips && tripsError == null
            }

    val totalDistanceKm: Double?
        get() =
            trips.sumOf { it.totalDistanceKm }.takeIf {
                !isLoadingTrips && tripsError == null
            }

    val countryCount: Int?
        get() =
            visitedCountries.size.takeIf {
                !isLoadingCountries && countriesError == null
            }

    val tripsUiState: TripsUiState
        get() =
            TripsUiState(
                items = trips.map { it.toSummary() },
                isLoading = isLoadingTrips,
                isRefreshing = isRefreshing,
                error = tripsError?.toTripsError(),
                errorMessage = tripsErrorMessage,
            )

    val trimmedLength: Int
        get() = reportReason.trim().length

    val reasonValidationError: ReportReasonError?
        get() =
            if (reportReason.isEmpty()) {
                null
            } else {
                ReportReasonValidator.validate(reportReason)
            }

    val isReasonTooShort: Boolean
        get() = reasonValidationError == ReportReasonError.TOO_SHORT

    val canSubmitReport: Boolean
        get() = ReportReasonValidator.validate(reportReason) == null && !isSubmittingReport
}

fun PublicProfileError.toTripsError(): TripsError =
    when (this) {
        PublicProfileError.UNAUTHORIZED -> TripsError.UNAUTHORIZED
        PublicProfileError.RATE_LIMITED -> TripsError.RATE_LIMITED
        PublicProfileError.NETWORK -> TripsError.NETWORK
        PublicProfileError.UNAVAILABLE,
        PublicProfileError.UNKNOWN,
        -> TripsError.UNKNOWN
    }

fun PublicProfileError.toUserMessage(fallback: String? = null): String =
    when (this) {
        PublicProfileError.UNAVAILABLE -> "Ten profil jest prywatny lub niedostępny."
        PublicProfileError.UNAUTHORIZED -> "Sesja wygasła. Zaloguj się ponownie."
        PublicProfileError.RATE_LIMITED -> "Zbyt wiele żądań. Odczekaj chwilę."
        PublicProfileError.NETWORK -> "Brak połączenia z internetem."
        PublicProfileError.UNKNOWN ->
            fallback?.takeIf { it.isNotBlank() }
                ?: "Nie udało się pobrać danych profilu."
    }
