package com.kenjdavidson.teetimes.users

data class LocalCredential(
    val profileId: String,
    val email: String,
    val passwordHash: String,
)
