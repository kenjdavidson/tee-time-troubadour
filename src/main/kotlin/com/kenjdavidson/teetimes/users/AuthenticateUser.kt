package com.kenjdavidson.teetimes.users

import com.kenjdavidson.teetimes.service.Command

data class AuthenticateUser(
    val email: String,
    val password: String,
) : Command
