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
            val database = Files.createTempFile("authentication", ".db")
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
                    fun request(path: String, body: String? = null, token: String? = null): HttpResponse<String> {
                        val builder = HttpRequest.newBuilder(URI.create("${server.url}$path"))
                        if (token != null) builder.header("Authorization", listOf("Bearer", token).joinToString(" "))
                        if (body != null) {
                            builder.header("Content-Type", "application/json")
                            builder.POST(HttpRequest.BodyPublishers.ofString(body))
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
                    request("/api/users", registration).statusCode() shouldBe 409
                    request("/api/login", """{"username":"golfer@example.com","password":"incorrect"}""").statusCode() shouldBe 401
                    val login = request("/api/login", """{"username":"golfer@example.com","password":"long-enough-password"}""")
                    login.statusCode() shouldBe 200
                    val token = json.readTree(login.body())["access_token"].asText()
                    val current = request("/api/users/me", token = token)
                    current.statusCode() shouldBe 200
                    json.readTree(current.body()) shouldBe profile
                    request("/api/users/me", token = "invalid").statusCode() shouldBe 401
                }
            } finally {
                Files.deleteIfExists(database)
            }
        }
    }
})
