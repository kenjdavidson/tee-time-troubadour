package com.kenjdavidson.teetimes.users

import jakarta.inject.Singleton
import io.micronaut.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import javax.sql.DataSource

@Singleton
open class UpdateProfileService(
    private val dataSource: DataSource,
    private val crypto: PiiCrypto,
) {
    @Transactional
    open fun update(id: String, changes: Map<String, Any?>) {
        val encrypted = linkedMapOf<String, String?>()
        fun text(column: String, value: Any?, required: Boolean = false) {
            require(value == null || value is String) { "Invalid $column" }
            val string = value as String?
            require(!required || !string.isNullOrBlank()) { "$column is required" }
            require(string == null || string.length <= 254) { "Invalid $column" }
            encrypted[column] = crypto.encryptNullable(string)
        }
        for ((key, value) in changes) {
            when (key) {
                "given_name", "surname" -> text(key, value, true)
                "display_name" -> text(key, value)
                "dob" -> {
                    require(value == null || value is String) { "Invalid dob" }
                    if (value is String) {
                        try { LocalDate.parse(value) } catch (_: Exception) { throw IllegalArgumentException("Invalid dob") }
                    }
                    text(key, value)
                }
                "handicap", "low_handicap" -> {
                    require(value == null || value is Number && value.toDouble().isFinite()) { "Invalid $key" }
                    encrypted[key] = crypto.encryptNullable((value as Number?)?.toDouble()?.toString())
                }
                "contact_info" -> {
                    require(value == null || value is Map<*, *>) { "Invalid contact_info" }
                    if (value == null) {
                        encrypted["contact_phone"] = null
                        encrypted["phone_type"] = null
                    } else {
                        for ((field, item) in value as Map<*, *>) {
                            when (field) {
                                "phone" -> text("contact_phone", item)
                                "phone_type" -> {
                                    require(item == null || item == "home" || item == "mobile") { "Invalid phone_type" }
                                    text("phone_type", item)
                                }
                                else -> throw IllegalArgumentException("Invalid contact_info field")
                            }
                        }
                    }
                }
                "handicap_updated_at" -> {
                    require(value == null || value is String) { "Invalid handicap_updated_at" }
                    encrypted[key] = if (value == null) null else try {
                        java.time.OffsetDateTime.parse(value as String).toInstant().toString()
                    } catch (_: Exception) { throw IllegalArgumentException("Invalid handicap_updated_at") }
                }
                else -> throw IllegalArgumentException("Invalid profile field")
            }
        }
        if (encrypted.isEmpty()) return
        if (("handicap" in changes || "low_handicap" in changes) && "handicap_updated_at" !in changes) {
            encrypted["handicap_updated_at"] = Instant.now().toString()
        }
        val sql = "UPDATE user_profiles SET " + encrypted.keys.joinToString(", ") { "$it = ?" } + " WHERE id = ?"
        dataSource.connection.use { connection ->
            connection.prepareStatement(sql).use { statement ->
                encrypted.values.forEachIndexed { index, value -> statement.setString(index + 1, value) }
                statement.setString(encrypted.size + 1, id)
                statement.executeUpdate()
            }
        }
    }
}
