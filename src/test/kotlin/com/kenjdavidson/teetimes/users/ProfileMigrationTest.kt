package com.kenjdavidson.teetimes.users

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.micronaut.context.ApplicationContext
import org.flywaydb.core.Flyway
import java.nio.file.Files
import java.nio.file.Path
import java.sql.DriverManager

class ProfileMigrationTest : DescribeSpec({
    listOf("2", "3").forEach { version ->
        it("migrates accounts from version $version on application startup without breaking login") {
            Files.createDirectories(Path.of(".local-data"))
            val database = Files.createTempFile(Path.of(".local-data"), "migration", ".db")
            val url = "jdbc:sqlite:$database"
            try {
                Flyway.configure().dataSource(url, "", "").locations("classpath:db/migration").target(version).load().migrate()
                val id = "e9c9b23c-3949-4395-92c7-8fa72c31871f"
                val hash = org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("long-enough-password")
                DriverManager.getConnection(url).use { c ->
                    c.prepareStatement("INSERT INTO user_profiles VALUES (?,?,?)").use { s ->
                        s.setString(1, id); s.setString(2, "golfer@example.com"); s.setString(3, "USER"); s.executeUpdate()
                    }
                    c.prepareStatement("INSERT INTO local_credentials VALUES (?,?,?)").use { s ->
                        s.setString(1, id); s.setString(2, "golfer@example.com"); s.setString(3, hash); s.executeUpdate()
                    }
                    if (version == "3") {
                        c.createStatement().executeUpdate(
                            "INSERT INTO events VALUES ('event-id', 'Tournament', 'Description', 'STROKE_PLAY', '2026-01-01', '2026-01-02')",
                        )
                    }
                }
                val properties = mapOf(
                    "datasources.default.url" to url,
                    "flyway.datasources.default.url" to url,
                    "micronaut.security.token.jwt.signatures.secret.generator.secret" to "a".repeat(64),
                )
                ApplicationContext.run(properties, "local").use { context ->
                    val profile = context.getBean(AuthenticateUserHandler::class.java)
                        .handle(AuthenticateUser(" GOLFER@example.com ", "long-enough-password"))!!
                    val unmasked = context.getBean(ProfilePrivacyService::class.java).unmask(profile, ProfileAccess(id, emptySet()))
                    unmasked.email shouldBe "golfer@example.com"
                    unmasked.givenName shouldBe "golfer@example.com"
                    unmasked.surname shouldBe "golfer@example.com"
                    DriverManager.getConnection(url).use { c ->
                        c.createStatement().executeQuery("SELECT (SELECT email FROM user_profiles), (SELECT email FROM local_credentials)").use { r ->
                            r.next()
                            r.getString(1).contains("golfer@example.com") shouldBe false
                            r.getString(2).contains("golfer@example.com") shouldBe false
                        }
                        c.createStatement().executeQuery("SELECT COUNT(*) FROM events").use { r ->
                            r.next()
                            r.getInt(1) shouldBe if (version == "3") 1 else 0
                        }
                    }
                }
                String(Files.readAllBytes(database), Charsets.ISO_8859_1).contains("golfer@example.com") shouldBe false
            } finally {
                Files.deleteIfExists(database)
            }
        }
    }
})
