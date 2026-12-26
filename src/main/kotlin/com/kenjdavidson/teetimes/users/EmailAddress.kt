package com.kenjdavidson.teetimes.users

import com.kenjdavidson.teetimes.domain.DomainRuleViolation
import java.util.Locale

private val EMAIL = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

@JvmInline
value class EmailAddress private constructor(val value: String) {
    companion object {
        fun of(value: String): EmailAddress {
            val normalized = value.trim().lowercase(Locale.ROOT)
            if (normalized.length > 254 || !EMAIL.matches(normalized)) {
                throw DomainRuleViolation("Invalid email address")
            }
            return EmailAddress(normalized)
        }
    }
}
