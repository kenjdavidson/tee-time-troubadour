package com.kenjdavidson.teetimes.users

import com.kenjdavidson.teetimes.domain.DomainRuleViolation
import com.kenjdavidson.teetimes.service.CommandHandler
import jakarta.inject.Singleton
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID

@Singleton
class AuthenticateUserHandler(
    private val profileRepository: UserProfileRepository,
    private val credentialRepository: LocalCredentialRepository,
    private val crypto: PiiCrypto,
) : CommandHandler<AuthenticateUser, UserProfile?> {
    private val encoder = BCryptPasswordEncoder()
    private val dummyHash = encoder.encode(UUID.randomUUID().toString())

    override fun handle(command: AuthenticateUser): UserProfile? {
        val email = try {
            EmailAddress.of(command.email)
        } catch (_: DomainRuleViolation) {
            null
        }
        val credential = email?.let { credentialRepository.findByEmail(crypto.emailLookup(it.value)) }
        val matches = encoder.matches(command.password, credential?.passwordHash ?: dummyHash)
        if (!matches || command.password.toByteArray(StandardCharsets.UTF_8).size > 72) return null
        return credential?.let { profileRepository.findById(it.profileId).orElse(null) }
    }
}
