package com.kenjdavidson.teetimes.users

import io.micronaut.context.annotation.Value
import jakarta.inject.Singleton
import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.util.Base64
import java.util.HexFormat
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

@Singleton
class PiiCrypto(
    @Value("\${PII_ENCRYPTION_KEY}") secret: String,
) {
    private val encryptionKey: ByteArray
    private val lookupKey: ByteArray

    init {
        require(secret.matches(Regex("[0-9a-fA-F]{64}"))) {
            "PII_ENCRYPTION_KEY must be a stable 32-byte hex key"
        }
        val root = HexFormat.of().parseHex(secret)
        try {
            val derivation = Mac.getInstance("HmacSHA256")
            derivation.init(SecretKeySpec(root, "HmacSHA256"))
            encryptionKey = derivation.doFinal("tee-times:pii:aes:v1".toByteArray(StandardCharsets.UTF_8))
            lookupKey = derivation.doFinal("tee-times:email-index:hmac:v1".toByteArray(StandardCharsets.UTF_8))
        } catch (e: GeneralSecurityException) {
            throw IllegalStateException("Unable to derive profile keys", e)
        } finally {
            root.fill(0)
        }
    }

    fun encrypt(value: String): String {
        return encryptNullable(value)!!
    }

    fun encryptNullable(value: String?): String? {
        if (value == null) return null
        try {
            val nonce = ByteArray(NONCE_LENGTH).also(RANDOM::nextBytes)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(encryptionKey, "AES"), GCMParameterSpec(128, nonce))
            val encrypted = cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
            return Base64.getEncoder().encodeToString(nonce + encrypted)
        } catch (e: GeneralSecurityException) {
            throw IllegalStateException("Unable to encrypt profile data", e)
        }
    }

    fun decrypt(value: String?): String? {
        if (value == null) return null
        try {
            val bytes = Base64.getDecoder().decode(value)
            require(bytes.size > NONCE_LENGTH)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(encryptionKey, "AES"),
                GCMParameterSpec(128, bytes, 0, NONCE_LENGTH),
            )
            return String(cipher.doFinal(bytes, NONCE_LENGTH, bytes.size - NONCE_LENGTH), StandardCharsets.UTF_8)
        } catch (e: GeneralSecurityException) {
            throw IllegalStateException("Unable to decrypt profile data", e)
        } catch (e: IllegalArgumentException) {
            throw IllegalStateException("Unable to decrypt profile data", e)
        }
    }

    fun emailLookup(normalizedEmail: String): String {
        try {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(lookupKey, "HmacSHA256"))
            return HexFormat.of().formatHex(mac.doFinal(normalizedEmail.toByteArray(StandardCharsets.UTF_8)))
        } catch (e: GeneralSecurityException) {
            throw IllegalStateException("Unable to index email", e)
        }
    }

    companion object {
        private const val NONCE_LENGTH = 12
        private val RANDOM = SecureRandom()

        @JvmStatic
        fun forMigration(): PiiCrypto {
            val secret = System.getenv("PII_ENCRYPTION_KEY")
                ?: throw IllegalStateException("PII_ENCRYPTION_KEY must be configured")
            return PiiCrypto(secret)
        }
    }
}
