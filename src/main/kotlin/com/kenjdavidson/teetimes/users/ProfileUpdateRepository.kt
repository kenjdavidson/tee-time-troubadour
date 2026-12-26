package com.kenjdavidson.teetimes.users

import jakarta.inject.Singleton
import javax.sql.DataSource

interface ProfileUpdateRepository {
    fun update(id: String, changes: Map<ProfileField, String?>)
}

@Singleton
class JdbcProfileUpdateRepository(private val dataSource: DataSource) : ProfileUpdateRepository {
    override fun update(id: String, changes: Map<ProfileField, String?>) {
        require(changes.isNotEmpty())
        val sql = "UPDATE user_profiles SET " + changes.keys.joinToString(", ") { "${it.column()} = ?" } + " WHERE id = ?"
        dataSource.connection.use { connection ->
            connection.prepareStatement(sql).use { statement ->
                changes.values.forEachIndexed { index, value -> statement.setString(index + 1, value) }
                statement.setString(changes.size + 1, id)
                statement.executeUpdate()
            }
        }
    }

    private fun ProfileField.column(): String = when (this) {
        ProfileField.GIVEN_NAME -> "given_name"
        ProfileField.SURNAME -> "surname"
        ProfileField.DISPLAY_NAME -> "display_name"
        ProfileField.DOB -> "dob"
        ProfileField.CONTACT_PHONE -> "contact_phone"
        ProfileField.PHONE_TYPE -> "phone_type"
        ProfileField.HANDICAP -> "handicap"
        ProfileField.LOW_HANDICAP -> "low_handicap"
        ProfileField.HANDICAP_UPDATED_AT -> "handicap_updated_at"
    }
}
