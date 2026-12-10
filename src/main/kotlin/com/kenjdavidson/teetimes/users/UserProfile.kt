package com.kenjdavidson.teetimes.users

import io.micronaut.data.annotation.Id
import io.micronaut.data.annotation.MappedEntity

@MappedEntity("user_profiles")
data class UserProfile(
    @field:Id
    val id: String,
    val email: String,
    val role: String,
)
