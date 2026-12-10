package com.kenjdavidson.teetimes.users

import jakarta.inject.Singleton
import java.sql.SQLException
import javax.sql.DataSource

@Singleton
class JdbcUserAccountRepository(
    private val dataSource: DataSource,
) : UserAccountRepository {
    override fun create(profile: UserProfile, credential: LocalCredential) {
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
                    it.setString(1, credential.profileId)
                    it.setString(2, credential.email)
                    it.setString(3, credential.passwordHash)
                    it.executeUpdate()
                }
                connection.commit()
            } catch (e: SQLException) {
                connection.rollback()
                if (e.sqlState == "23505" || e.errorCode == 19) throw EmailAlreadyRegistered()
                throw e
            }
        }
    }

    override fun findCredentialByEmail(email: String): LocalCredential? =
        dataSource.connection.use { connection ->
            connection.prepareStatement(
                "SELECT profile_id, email, password_hash FROM local_credentials WHERE email = ?"
            ).use {
                it.setString(1, email)
                it.executeQuery().use { rows ->
                    if (rows.next()) LocalCredential(rows.getString(1), rows.getString(2), rows.getString(3)) else null
                }
            }
        }

    override fun findProfileById(id: String): UserProfile? =
        dataSource.connection.use { connection ->
            connection.prepareStatement("SELECT id, email, role FROM user_profiles WHERE id = ?").use {
                it.setString(1, id)
                it.executeQuery().use { rows ->
                    if (rows.next()) UserProfile(rows.getString(1), rows.getString(2), rows.getString(3)) else null
                }
            }
        }
}
