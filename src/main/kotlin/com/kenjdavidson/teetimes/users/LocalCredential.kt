package com.kenjdavidson.teetimes.users

import io.micronaut.data.annotation.Id
import io.micronaut.data.annotation.MappedEntity
import io.micronaut.data.annotation.MappedProperty

@MappedEntity("local_credentials")
data class LocalCredential(
    @field:Id
    @field:MappedProperty("profile_id")
    val profileId: String,
    val email: String,
    @field:MappedProperty("password_hash")
    val passwordHash: String,
)
