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
        require(access.subject == profile.id || "ADMIN" in access.roles) { "Profile access denied" }
        val phone = crypto.decrypt(profile.contactPhone)
        val type = crypto.decrypt(profile.phoneType)
        return ApiUserProfile(
            UUID.fromString(profile.id), requireNotNull(crypto.decrypt(profile.email)), UserProfileRole.valueOf(profile.role),
            requireNotNull(crypto.decrypt(profile.givenName)), requireNotNull(crypto.decrypt(profile.surname)),
            crypto.decrypt(profile.dob)?.let(LocalDate::parse), crypto.decrypt(profile.displayName),
            if (phone == null && type == null) null else ContactInfo(phone, type?.let(ContactInfoPhoneType::fromValue)),
            crypto.decrypt(profile.handicap)?.toDouble(), crypto.decrypt(profile.lowHandicap)?.toDouble(),
            profile.handicapUpdatedAt?.let(ZonedDateTime::parse),
        )
    }
}
