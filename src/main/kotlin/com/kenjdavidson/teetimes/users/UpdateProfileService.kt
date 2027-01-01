package com.kenjdavidson.teetimes.users

import jakarta.inject.Singleton
import io.micronaut.transaction.annotation.Transactional
import java.time.Instant

@Singleton
open class UpdateProfileService(
    private val repository: ProfileUpdateRepository,
    private val crypto: PiiCrypto,
) {
    @Transactional
    open fun update(id: String, patch: ProfilePatch) {
        val encrypted = linkedMapOf<ProfileField, String?>()
        for ((field, change) in patch.changes) {
            encrypted[field] = when (change) {
                is ProfileChange.Text -> crypto.encryptNullable(change.value)
                is ProfileChange.NumberValue -> crypto.encryptNullable(change.value?.toString())
                is ProfileChange.Timestamp -> change.value?.toString()
            }
        }
        if (encrypted.isEmpty()) return
        if (
            (ProfileField.HANDICAP in patch.changes || ProfileField.LOW_HANDICAP in patch.changes) &&
            ProfileField.HANDICAP_UPDATED_AT !in patch.changes
        ) {
            encrypted[ProfileField.HANDICAP_UPDATED_AT] = Instant.now().toString()
        }
        repository.update(id, encrypted)
    }
}
