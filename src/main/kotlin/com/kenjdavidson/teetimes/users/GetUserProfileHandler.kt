package com.kenjdavidson.teetimes.users

import com.kenjdavidson.teetimes.service.CommandHandler
import jakarta.inject.Singleton

@Singleton
class GetUserProfileHandler(
    private val repository: UserAccountRepository,
) : CommandHandler<GetUserProfile, UserProfile?> {
    override fun handle(command: GetUserProfile): UserProfile? = repository.findProfileById(command.id)
}
