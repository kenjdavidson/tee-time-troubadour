package com.kenjdavidson.teetimes.users

import com.kenjdavidson.teetimes.service.Command

data class RegisterUser(
    val email: String,
    val password: String,
) : Command
