package com.kenjdavidson.teetimes.users

import com.kenjdavidson.teetimes.domain.DomainRuleViolation
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

enum class ProfileField {
    GIVEN_NAME,
    SURNAME,
    DISPLAY_NAME,
    DOB,
    CONTACT_PHONE,
    PHONE_TYPE,
    HANDICAP,
    LOW_HANDICAP,
    HANDICAP_UPDATED_AT,
}

sealed interface ProfileChange {
    data class Text(val value: String?) : ProfileChange
    data class NumberValue(val value: Double?) : ProfileChange
    data class Timestamp(val value: Instant?) : ProfileChange
}

class ProfilePatch private constructor(changes: Map<ProfileField, ProfileChange>) {
    val changes: Map<ProfileField, ProfileChange> = changes.toMap()

    companion object {
        fun fromRequest(request: Map<String, Any?>): ProfilePatch {
            val changes = linkedMapOf<ProfileField, ProfileChange>()

            fun text(field: ProfileField, value: Any?, required: Boolean = false) {
                val fieldName = when (field) {
                    ProfileField.GIVEN_NAME -> "given_name"
                    ProfileField.SURNAME -> "surname"
                    ProfileField.DISPLAY_NAME -> "display_name"
                    ProfileField.CONTACT_PHONE -> "contact_phone"
                    ProfileField.PHONE_TYPE -> "phone_type"
                    else -> field.name.lowercase()
                }
                if (value != null && value !is String) throw DomainRuleViolation("Invalid $fieldName")
                val string = value as String?
                if (required && string.isNullOrBlank()) throw DomainRuleViolation("$fieldName is required")
                if (string != null && string.length > 254) throw DomainRuleViolation("Invalid $fieldName")
                changes[field] = ProfileChange.Text(string)
            }

            for ((key, value) in request) {
                when (key) {
                    "given_name" -> text(ProfileField.GIVEN_NAME, value, true)
                    "surname" -> text(ProfileField.SURNAME, value, true)
                    "display_name" -> text(ProfileField.DISPLAY_NAME, value)
                    "dob" -> {
                        if (value != null && value !is String) throw DomainRuleViolation("Invalid dob")
                        val date = (value as String?)?.let {
                            try {
                                LocalDate.parse(it)
                            } catch (_: DateTimeParseException) {
                                throw DomainRuleViolation("Invalid dob")
                            }
                        }
                        changes[ProfileField.DOB] = ProfileChange.Text(date?.toString())
                    }
                    "handicap", "low_handicap" -> {
                        if (value != null && (value !is Number || !value.toDouble().isFinite())) {
                            throw DomainRuleViolation("Invalid $key")
                        }
                        val field = if (key == "handicap") ProfileField.HANDICAP else ProfileField.LOW_HANDICAP
                        changes[field] = ProfileChange.NumberValue((value as Number?)?.toDouble())
                    }
                    "contact_info" -> {
                        if (value != null && value !is Map<*, *>) throw DomainRuleViolation("Invalid contact_info")
                        if (value == null) {
                            changes[ProfileField.CONTACT_PHONE] = ProfileChange.Text(null)
                            changes[ProfileField.PHONE_TYPE] = ProfileChange.Text(null)
                        } else {
                            for ((field, item) in value as Map<*, *>) {
                                when (field) {
                                    "phone" -> text(ProfileField.CONTACT_PHONE, item)
                                    "phone_type" -> {
                                        if (item != null && item != "home" && item != "mobile") {
                                            throw DomainRuleViolation("Invalid phone_type")
                                        }
                                        text(ProfileField.PHONE_TYPE, item)
                                    }
                                    else -> throw DomainRuleViolation("Invalid contact_info field")
                                }
                            }
                        }
                    }
                    "handicap_updated_at" -> {
                        if (value != null && value !is String) {
                            throw DomainRuleViolation("Invalid handicap_updated_at")
                        }
                        val timestamp = (value as String?)?.let {
                            try {
                                OffsetDateTime.parse(it).toInstant()
                            } catch (_: DateTimeParseException) {
                                throw DomainRuleViolation("Invalid handicap_updated_at")
                            }
                        }
                        changes[ProfileField.HANDICAP_UPDATED_AT] = ProfileChange.Timestamp(timestamp)
                    }
                    else -> throw DomainRuleViolation("Invalid profile field")
                }
            }

            return ProfilePatch(changes)
        }
    }
}
