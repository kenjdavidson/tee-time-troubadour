package com.kenjdavidson.teetimes.users

import io.micronaut.data.exceptions.DataAccessException
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

@Singleton
open class UserAccountRegistrationService(
    private val profileRepository: UserProfileRepository,
    private val credentialRepository: LocalCredentialRepository,
) {
    @Transactional
    open fun create(profile: UserProfile, credential: LocalCredential) {
        try {
            profileRepository.save(profile)
            credentialRepository.save(credential)
        } catch (e: DataAccessException) {
            if (e.message?.contains("unique", ignoreCase = true) == true) {
                throw EmailAlreadyRegistered()
            }
            throw e
        }
    }
}
