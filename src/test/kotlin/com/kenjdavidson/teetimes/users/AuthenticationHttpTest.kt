package com.kenjdavidson.teetimes.users

import com.fasterxml.jackson.databind.ObjectMapper
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.micronaut.context.ApplicationContext
import io.micronaut.runtime.server.EmbeddedServer
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files

class AuthenticationHttpTest : DescribeSpec({
    describe("authentication endpoints") {
        it("registers and authenticates a user and protects the profile") {
            Files.createDirectories(java.nio.file.Path.of(".local-data"))
            val database = Files.createTempFile(java.nio.file.Path.of(".local-data"), "authentication", ".db")
            val url = "jdbc:sqlite:$database"
            val properties = mapOf(
                "datasources.default.url" to url,
                "flyway.datasources.default.url" to url,
                "micronaut.server.port" to -1,
                "micronaut.security.token.jwt.signatures.secret.generator.secret" to "a".repeat(64),
            )
            try {
                ApplicationContext.run(EmbeddedServer::class.java, properties, "local").use { server ->
                    val client = HttpClient.newHttpClient()
                    val json = ObjectMapper()
                    fun request(path: String, body: String? = null, token: String? = null, method: String = "POST"): HttpResponse<String> {
                        val builder = HttpRequest.newBuilder(URI.create("${server.url}$path"))
                        if (token != null) builder.header("Authorization", listOf("Bearer", token).joinToString(" "))
                        if (body != null) {
                            builder.header("Content-Type", "application/json")
                            builder.method(method, HttpRequest.BodyPublishers.ofString(body))
                        }
                        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString())
                    }

                    val shell = request("/")
                    shell.statusCode() shouldBe 200
                    for (path in listOf("/login", "/profile")) {
                        val page = request(path)
                        page.statusCode() shouldBe 200
                        page.headers().firstValue("Content-Type").orElse("").startsWith("text/html") shouldBe true
                        page.body() shouldBe shell.body()
                    }
                    request("/assets/missing.js").statusCode() shouldBe 404
                    request("/api/users/me").statusCode() shouldBe 401
                    val registration = """{"email":"golfer@example.com","password":"long-enough-password"}"""
                    val created = request("/api/users", registration)
                    created.statusCode() shouldBe 201
                    val profile = json.readTree(created.body())
                    profile["role"].asText() shouldBe "USER"
                    profile["given_name"].asText() shouldBe "golfer@example.com"
                    profile["surname"].asText() shouldBe "golfer@example.com"
                    request("/api/users", registration).statusCode() shouldBe 409
                    request("/api/login", """{"username":"golfer@example.com","password":"incorrect"}""").statusCode() shouldBe 401
                    val login = request("/api/login", """{"username":"golfer@example.com","password":"long-enough-password"}""")
                    login.statusCode() shouldBe 200
                    val token = json.readTree(login.body())["access_token"].asText()
                    val current = request("/api/users/me", token = token)
                    current.statusCode() shouldBe 200
                    json.readTree(current.body()) shouldBe profile
                    request("/api/users/me", token = "invalid").statusCode() shouldBe 401
                    val changes = """{"given_name":"Jane","surname":"Doe","dob":"1990-02-03","display_name":"Golfer","contact_info":{"phone":"123456789","phone_type":"mobile"},"handicap":12.5,"low_handicap":10.2}"""
                    request("/api/users/me", changes, method = "PATCH").statusCode() shouldBe 401
                    val updated = request("/api/users/me", changes, token, "PATCH")
                    updated.statusCode() shouldBe 200
                    val updatedProfile = json.readTree(updated.body())
                    updatedProfile["given_name"].asText() shouldBe "Jane"
                    updatedProfile["dob"].asText() shouldBe "1990-02-03"
                    updatedProfile["contact_info"]["phone_type"].asText() shouldBe "mobile"
                    updatedProfile["handicap"].asDouble() shouldBe 12.5
                    val handicapTime = updatedProfile["handicap_updated_at"].asText()
                    handicapTime.isNotEmpty() shouldBe true
                    val partial = request("/api/users/me", """{"contact_info":{"phone":null},"display_name":null}""", token, "PATCH")
                    partial.statusCode() shouldBe 200
                    val partialProfile = json.readTree(partial.body())
                    partialProfile["contact_info"].path("phone").isMissingNode shouldBe true
                    partialProfile["contact_info"]["phone_type"].asText() shouldBe "mobile"
                    (partialProfile.path("display_name").isMissingNode || partialProfile.path("display_name").isNull) shouldBe true
                    partialProfile["handicap_updated_at"].asText() shouldBe handicapTime
                    val manual = request("/api/users/me", """{"handicap_updated_at":"2020-01-02T03:04:05Z"}""", token, "PATCH")
                    json.readTree(manual.body())["handicap_updated_at"].asText() shouldBe "2020-01-02T03:04:05Z"
                    request("/api/users/me", """{"surname":null}""", token, "PATCH").statusCode() shouldBe 400
                    request("/api/users/me", """{"contact_info":{"phone_type":"work"}}""", token, "PATCH").statusCode() shouldBe 400
                    request("/api/users/me", """{"role":"ADMIN"}""", token, "PATCH").statusCode() shouldBe 400
                    val cleared = request("/api/users/me", """{"contact_info":null}""", token, "PATCH")
                    val clearedContact = json.readTree(cleared.body()).path("contact_info")
                    (clearedContact.isNull || clearedContact.isMissingNode) shouldBe true
                    java.sql.DriverManager.getConnection(url).use { connection ->
                        connection.createStatement().use { statement ->
                            statement.executeQuery("SELECT email,given_name,surname,dob,handicap FROM user_profiles").use { rows ->
                                rows.next()
                                listOf("golfer@example.com", "Jane", "Doe", "1990-02-03", "12.5").forEachIndexed { index, plain ->
                                    (rows.getString(index + 1) == plain) shouldBe false
                                }
                            }
                            statement.executeQuery("SELECT email FROM local_credentials").use { rows ->
                                rows.next()
                                (rows.getString(1) == "golfer@example.com") shouldBe false
                            }
                        }
                    }
                }
            } finally {
                Files.deleteIfExists(database)
            }
        }
    }
})
