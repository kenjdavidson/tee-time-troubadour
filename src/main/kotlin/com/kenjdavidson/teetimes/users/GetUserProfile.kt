package com.kenjdavidson.teetimes.users

import com.kenjdavidson.teetimes.service.Command

data class GetUserProfile(
    val id: String,
) : Command
