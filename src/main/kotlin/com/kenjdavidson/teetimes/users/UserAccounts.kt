package com.kenjdavidson.teetimes.users

import com.kenjdavidson.teetimes.domain.DomainEvent
import com.kenjdavidson.teetimes.service.Command
import com.kenjdavidson.teetimes.service.CommandHandler
import io.micronaut.context.event.ApplicationEventPublisher
import jakarta.inject.Singleton
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.nio.charset.StandardCharsets
import java.sql.SQLException
import java.util.Locale
import java.util.UUID
import javax.sql.DataSource

data class UserProfile(val id: String, val email: String, val role: String)

data class RegisterUser(val email: String, val password: String) : Command

data class UserRegistered(val profileId: String) : DomainEvent

class EmailAlreadyRegistered : RuntimeException()

@Singleton
class UserAccounts(
    private val dataSource: DataSource,
    private val events: ApplicationEventPublisher<UserRegistered>,
) : CommandHandler<RegisterUser, UserProfile> {
    private val encoder = BCryptPasswordEncoder()
    private val dummyHash = encoder.encode(UUID.randomUUID().toString())

    override fun handle(command: RegisterUser): UserProfile {
        val email = normalizeEmail(command.email)
        require(email.length <= 254 && EMAIL.matches(email)) { "Invalid email address" }
        val passwordBytes = command.password.toByteArray(StandardCharsets.UTF_8)
        require(command.password.length >= 12 && passwordBytes.size <= 72) {
            "Password must be at least 12 characters and at most 72 UTF-8 bytes"
        }
        val profile = UserProfile(UUID.randomUUID().toString(), email, "USER")
        val hash = encoder.encode(command.password)
        dataSource.connection.use { connection ->
            connection.autoCommit = false
            try {
                connection.prepareStatement("INSERT INTO user_profiles (id, email, role) VALUES (?, ?, ?)").use {
                    it.setString(1, profile.id)
                    it.setString(2, profile.email)
                    it.setString(3, profile.role)
                    it.executeUpdate()
                }
                connection.prepareStatement("INSERT INTO local_credentials (profile_id, email, password_hash) VALUES (?, ?, ?)").use {
                    it.setString(1, profile.id)
                    it.setString(2, email)
                    it.setString(3, hash)
                    it.executeUpdate()
                }
                connection.commit()
            } catch (e: SQLException) {
                connection.rollback()
                if (e.sqlState == "23505" || e.errorCode == 19) throw EmailAlreadyRegistered()
                throw e
            }
        }
        events.publishEvent(UserRegistered(profile.id))
        return profile
    }

    fun authenticate(email: String, password: String): UserProfile? {
        val credentials = dataSource.connection.use { connection ->
            connection.prepareStatement(
                "SELECT p.id, p.email, p.role, c.password_hash FROM local_credentials c " +
                    "JOIN user_profiles p ON p.id = c.profile_id WHERE c.email = ?"
            ).use {
                it.setString(1, normalizeEmail(email))
                it.executeQuery().use { rows ->
                    if (rows.next()) {
                        UserProfile(rows.getString(1), rows.getString(2), rows.getString(3)) to rows.getString(4)
                    } else null
                }
            }
        }
        val matches = encoder.matches(password, credentials?.second ?: dummyHash)
        return if (matches && password.toByteArray(StandardCharsets.UTF_8).size <= 72) credentials?.first else null
    }

    fun findProfile(id: String): UserProfile? =
        dataSource.connection.use { connection ->
            connection.prepareStatement("SELECT id, email, role FROM user_profiles WHERE id = ?").use {
                it.setString(1, id)
                it.executeQuery().use { rows ->
                    if (rows.next()) UserProfile(rows.getString(1), rows.getString(2), rows.getString(3)) else null
                }
            }
        }

    companion object {
        private val EMAIL = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
        private fun normalizeEmail(email: String) = email.trim().lowercase(Locale.ROOT)
    }
}
