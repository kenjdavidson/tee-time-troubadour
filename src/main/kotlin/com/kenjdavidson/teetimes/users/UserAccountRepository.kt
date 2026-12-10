package com.kenjdavidson.teetimes.users

interface UserAccountRepository {
    fun create(profile: UserProfile, credential: LocalCredential)

    fun findCredentialByEmail(email: String): LocalCredential?

    fun findProfileById(id: String): UserProfile?
}
