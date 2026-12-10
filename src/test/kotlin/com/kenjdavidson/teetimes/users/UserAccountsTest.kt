package com.kenjdavidson.teetimes.users

import com.zaxxer.hikari.HikariDataSource
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.micronaut.context.event.ApplicationEventPublisher
import java.nio.file.Files

class UserAccountsTest : DescribeSpec({
    describe("local accounts") {
        it("stores separate credentials, reconciles the profile on login and rejects invalid credentials") {
            val database = Files.createTempFile("accounts", ".db")
            try {
                HikariDataSource().use { dataSource ->
                    dataSource.jdbcUrl = "jdbc:sqlite:$database"
                    dataSource.connection.use { connection ->
                        val schema = javaClass.getResource("/db/migration/V2__users.sql")!!.readText()
                        schema.split(';').filter { it.isNotBlank() }.forEach { sql ->
                            connection.createStatement().use { it.execute(sql) }
                        }
                    }
                    val events = mutableListOf<UserRegistered>()
                    val repository = JdbcUserAccountRepository(dataSource)
                    val registerUser = RegisterUserHandler(repository, ApplicationEventPublisher { events.add(it) })
                    val authenticateUser = AuthenticateUserHandler(repository)
                    val getUserProfile = GetUserProfileHandler(repository)
                    val profile = registerUser.handle(RegisterUser(" Golfer@Example.com ", "long-enough-password"))

                    profile.email shouldBe "golfer@example.com"
                    profile.role shouldBe "USER"
                    authenticateUser.handle(AuthenticateUser("GOLFER@example.com", "long-enough-password")) shouldBe profile
                    authenticateUser.handle(AuthenticateUser("golfer@example.com", "wrong-password")).shouldBeNull()
                    authenticateUser.handle(AuthenticateUser("missing@example.com", "long-enough-password")).shouldBeNull()
                    getUserProfile.handle(GetUserProfile(profile.id)) shouldBe profile
                    events shouldHaveSize 1
                    events.single().profileId shouldBe profile.id

                    shouldThrow<EmailAlreadyRegistered> {
                        registerUser.handle(RegisterUser("golfer@example.com", "another-long-password"))
                    }
                    shouldThrow<IllegalArgumentException> {
                        registerUser.handle(RegisterUser("other@example.com", "short"))
                    }
                    shouldThrow<IllegalArgumentException> {
                        registerUser.handle(RegisterUser("other@example.com", "a".repeat(73)))
                    }
                    dataSource.connection.use { connection ->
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
                    events shouldHaveSize 1
                }
            } finally {
                Files.deleteIfExists(database)
            }
        }
    }
})
