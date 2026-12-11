package com.kenjdavidson.teetimes.users

import com.kenjdavidson.teetimes.api.model.ContactInfo
import com.kenjdavidson.teetimes.api.model.ContactInfoPhoneType
import com.kenjdavidson.teetimes.api.model.UserProfile as ApiUserProfile
import com.kenjdavidson.teetimes.api.model.UserProfileRole
import io.micronaut.context.annotation.Context
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.UUID

data class ProfileAccess(val subject: String, val roles: Set<String>)

@Context
class ProfilePrivacyService(private val crypto: PiiCrypto) {

    fun unmask(profile: UserProfile, access: ProfileAccess): ApiUserProfile {
        val canUnmask = access.subject == profile.id || "ADMIN" in access.roles
        fun pii(value: String?): String? = if (canUnmask) crypto.decrypt(value) else MASKED
        val phone = pii(profile.contactPhone)
        val type = if (canUnmask) crypto.decrypt(profile.phoneType) else null
        return ApiUserProfile(
            UUID.fromString(profile.id), requireNotNull(pii(profile.email)), UserProfileRole.valueOf(profile.role),
            requireNotNull(pii(profile.givenName)), requireNotNull(pii(profile.surname)),
            if (canUnmask) crypto.decrypt(profile.dob)?.let(LocalDate::parse) else null, pii(profile.displayName),
            if (phone == null && type == null) null else ContactInfo(phone, type?.let(ContactInfoPhoneType::fromValue)),
            crypto.decrypt(profile.handicap)?.toDouble(), crypto.decrypt(profile.lowHandicap)?.toDouble(),
            profile.handicapUpdatedAt?.let(ZonedDateTime::parse),
        )
    }

    private companion object {
        const val MASKED = "********"
    }
}
