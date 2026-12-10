package com.kenjdavidson.teetimes.users

import com.kenjdavidson.teetimes.domain.DomainEvent

data class UserRegistered(
    val profileId: String,
) : DomainEvent
