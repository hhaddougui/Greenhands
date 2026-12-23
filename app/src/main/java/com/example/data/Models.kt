package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class VolunteerStatus(val label: String) {
    PENDING("Pending"),
    REVIEWED("Reviewed"),
    ADDED_TO_GROUP("Added to Group");

    companion object {
        fun fromRaw(raw: String?): VolunteerStatus {
            return enumValues<VolunteerStatus>().firstOrNull { it.name == raw } ?: PENDING
        }
    }
}

@Keep
@IgnoreExtraProperties
data class OrganizationProfile(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val orgName: String = "GreenHands Community",
    val coordinatorWhatsApp: String = "",
    val whatsappGroupName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VolunteerSubmission(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val firstName: String = "",
    val phoneNumber: String = "",
    val availabilityDays: List<String> = emptyList(),
    val availabilityTimes: List<String> = emptyList(),
    val skills: List<String> = emptyList(),
    val notes: String = "",
    val status: String = VolunteerStatus.PENDING.name,
    val whatsappShared: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: VolunteerStatus
        get() = VolunteerStatus.fromRaw(status)

    val formattedAvailability: String
        get() {
            val daysPart = availabilityDays.joinToString(", ")
            val timesPart = availabilityTimes.joinToString(", ")
            return listOf(daysPart, timesPart)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
        }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object KioskOptions {
    val allDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val weekdays = listOf("Mon", "Tue", "Wed", "Thu", "Fri")
    val weekends = listOf("Sat", "Sun")
    val timeSlots = listOf("Morning", "Afternoon", "Evening")
    val skills = listOf(
        "Event Setup",
        "Registration",
        "First Aid",
        "Logistics",
        "Outreach",
        "Gardening",
        "Media",
        "Translation"
    )
}
