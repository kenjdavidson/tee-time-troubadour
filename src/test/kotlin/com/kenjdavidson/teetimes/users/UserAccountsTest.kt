package com.kenjdavidson.teetimes.users

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.micronaut.context.ApplicationContext
import java.nio.file.Files
import java.sql.DriverManager

class UserAccountsTest : DescribeSpec({
    describe("local accounts") {
        it("stores separate credentials, reconciles the profile on login and rejects invalid credentials") {
            Files.createDirectories(java.nio.file.Path.of(".local-data"))
            val database = Files.createTempFile(java.nio.file.Path.of(".local-data"), "accounts", ".db")
            val url = "jdbc:sqlite:$database"
            val properties = mapOf(
                "datasources.default.url" to url,
                "flyway.datasources.default.url" to url,
                "micronaut.security.token.jwt.signatures.secret.generator.secret" to "a".repeat(64),
            )
            try {
                ApplicationContext.run(properties, "local").use { context ->
                    val registerUser = context.getBean(RegisterUserHandler::class.java)
                    val authenticateUser = context.getBean(AuthenticateUserHandler::class.java)
                    val getUserProfile = context.getBean(GetUserProfileHandler::class.java)
                    val privacy = context.getBean(ProfilePrivacyService::class.java)
                    val profile = registerUser.handle(RegisterUser(" Golfer@Example.com ", "long-enough-password"))

                    (profile.email == "golfer@example.com") shouldBe false
                    profile.role shouldBe "USER"
                    authenticateUser.handle(AuthenticateUser("GOLFER@example.com", "long-enough-password")) shouldBe profile
                    authenticateUser.handle(AuthenticateUser("golfer@example.com", "wrong-password")).shouldBeNull()
                    authenticateUser.handle(AuthenticateUser("missing@example.com", "long-enough-password")).shouldBeNull()
                    getUserProfile.handle(GetUserProfile(profile.id)) shouldBe profile
                    context.getBean(UpdateProfileService::class.java).update(
                        profile.id,
                        ProfilePatch.fromRequest(mapOf(
                            "dob" to "1980-01-02",
                            "display_name" to "Fairway Golfer",
                            "contact_info" to mapOf("phone" to "555-0100", "phone_type" to "mobile"),
                            "handicap" to 12.5,
                        )),
                    )
                    val updatedProfile = getUserProfile.handle(GetUserProfile(profile.id))!!
                    val masked = privacy.unmask(updatedProfile, ProfileAccess("another-user", emptySet()))
                    masked.email shouldBe "********"
                    masked.givenName shouldBe "********"
                    masked.surname shouldBe "********"
                    masked.dob.shouldBeNull()
                    masked.displayName shouldBe "********"
                    masked.contactInfo?.phone shouldBe "********"
                    masked.contactInfo?.phoneType.shouldBeNull()
                    masked.handicap shouldBe 12.5
                    privacy.unmask(profile, ProfileAccess("another-user", setOf("ADMIN"))).email shouldBe "golfer@example.com"
                    privacy.unmask(updatedProfile, ProfileAccess(profile.id, emptySet())).email shouldBe "golfer@example.com"

                    shouldThrow<EmailAlreadyRegistered> {
                        registerUser.handle(RegisterUser("golfer@example.com", "another-long-password"))
                    }
                    shouldThrow<IllegalArgumentException> {
                        registerUser.handle(RegisterUser("other@example.com", "short"))
                    }
                    shouldThrow<IllegalArgumentException> {
                        registerUser.handle(RegisterUser("other@example.com", "a".repeat(73)))
                    }
                    DriverManager.getConnection(url).use { connection ->
                        connection.createStatement().use { statement ->
                            statement.executeQuery("SELECT count(*) FROM user_profiles").use { rows ->
                                rows.next()
                                rows.getInt(1) shouldBe 1
                            }
                            statement.executeQuery("SELECT password_hash FROM local_credentials").use { rows ->
                                rows.next()
                                (rows.getString(1) == "long-enough-password") shouldBe false
                            }
                            statement.executeUpdate("UPDATE user_profiles SET role = 'ADMIN'")
                        }
                    }
                    authenticateUser.handle(AuthenticateUser("golfer@example.com", "long-enough-password"))?.role shouldBe "ADMIN"
                }
            } finally {
                Files.deleteIfExists(database)
            }
        }
    }
})
