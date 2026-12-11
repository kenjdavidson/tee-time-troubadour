package com.kenjdavidson.teetimes.users

import io.micronaut.data.annotation.Id
import io.micronaut.data.annotation.MappedEntity
import io.micronaut.data.annotation.MappedProperty

@MappedEntity("user_profiles")
data class UserProfile(
    @field:Id
    val id: String,
    val email: String,
    val role: String,
    @field:MappedProperty("given_name") val givenName: String,
    val surname: String,
    val dob: String? = null,
    @field:MappedProperty("display_name") val displayName: String? = null,
    @field:MappedProperty("contact_phone") val contactPhone: String? = null,
    @field:MappedProperty("phone_type") val phoneType: String? = null,
    val handicap: String? = null,
    @field:MappedProperty("low_handicap") val lowHandicap: String? = null,
    @field:MappedProperty("handicap_updated_at") val handicapUpdatedAt: String? = null,
)
