package com.kenjdavidson.teetimes.users

import com.kenjdavidson.teetimes.service.CommandHandler
import io.micronaut.context.event.ApplicationEventPublisher
import jakarta.inject.Singleton
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID

@Singleton
class RegisterUserHandler(
    private val accountRegistrationService: UserAccountRegistrationService,
    private val events: ApplicationEventPublisher<UserRegistered>,
) : CommandHandler<RegisterUser, UserProfile> {
    private val encoder = BCryptPasswordEncoder()

    override fun handle(command: RegisterUser): UserProfile {
        val email = normalizeEmail(command.email).also {
            require(isValidEmail(it)) { "Invalid email address" }
        }

        val password = command.password.also {
            val passwordBytes = it.toByteArray(StandardCharsets.UTF_8)
            require(it.length >= 12 && passwordBytes.size <= 72) {
                "Password must be at least 12 characters and at most 72 UTF-8 bytes"
            }
        }

        val profile = UserProfile(UUID.randomUUID().toString(), email, "USER")
        val credential = LocalCredential(profile.id, email, encoder.encode(password))
        accountRegistrationService.create(profile, credential)

        events.publishEvent(UserRegistered(profile.id))
        return profile
    }
}
