package com.kenjdavidson.teetimes.events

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
import java.util.UUID

class EventsHttpTest : DescribeSpec({
    describe("event endpoints") {
        it("requires authentication and supports event CRUD with partial updates") {
            val database = Files.createTempFile("events", ".db")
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
                    fun request(method: String, path: String, body: String? = null, token: String? = null): HttpResponse<String> {
                        val builder = HttpRequest.newBuilder(URI.create("${server.url}$path"))
                        if (token != null) builder.header("Authorization", listOf("Bearer", token).joinToString(" "))
                        if (body != null) builder.header("Content-Type", "application/json")
                        builder.method(method, body?.let { HttpRequest.BodyPublishers.ofString(it) } ?: HttpRequest.BodyPublishers.noBody())
                        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString())
                    }

                    val input = """{"name":"Club season","description":"# Welcome\n**Golf**","event_type":"season","start_date":"2026-04-01","end_date":"2026-09-30"}"""
                    val missing = "/api/events/${UUID.randomUUID()}"
                    for ((method, path) in listOf("GET" to "/api/events", "POST" to "/api/events", "GET" to missing, "PATCH" to missing, "DELETE" to missing)) {
                        request(method, path, if (method == "POST") input else if (method == "PATCH") "{}" else null).statusCode() shouldBe 401
                    }
                    request("POST", "/api/users", """{"email":"golfer@example.com","password":"long-enough-password"}""").statusCode() shouldBe 201
                    val login = request("POST", "/api/login", """{"username":"golfer@example.com","password":"long-enough-password"}""")
                    val token = json.readTree(login.body())["access_token"].asText()
                    request("GET", "/api/events", token = token).let {
                        it.statusCode() shouldBe 200
                        json.readTree(it.body()).size() shouldBe 0
                    }
                    val created = request("POST", "/api/events", input, token)
                    created.statusCode() shouldBe 201
                    val event = json.readTree(created.body())
                    event["description"].asText() shouldBe "# Welcome\n**Golf**"
                    event["event_type"].asText() shouldBe "season"
                    event["start_date"].asText() shouldBe "2026-04-01"
                    event["end_date"].asText() shouldBe "2026-09-30"
                    val path = "/api/events/${event["id"].asText()}"
                    json.readTree(request("GET", path, token = token).body()) shouldBe event
                    json.readTree(request("GET", "/api/events", token = token).body())[0] shouldBe event
                    val patched = request("PATCH", path, """{"name":"New name","event_type":"league"}""", token)
                    patched.statusCode() shouldBe 200
                    val updated = json.readTree(patched.body())
                    updated["name"].asText() shouldBe "New name"
                    updated["event_type"].asText() shouldBe "league"
                    updated["description"] shouldBe event["description"]
                    updated["start_date"] shouldBe event["start_date"]
                    updated["end_date"] shouldBe event["end_date"]
                    request("PATCH", path, """{"end_date":"2026-03-31"}""", token).statusCode() shouldBe 400
                    request("PATCH", path, """{"name":" "}""", token).statusCode() shouldBe 400
                    json.readTree(request("GET", path, token = token).body()) shouldBe updated
                    request("POST", "/api/events", input.replace("2026-09-30", "2026-03-31"), token).statusCode() shouldBe 400
                    request("POST", "/api/events", input.replace("season", "unknown"), token).statusCode() shouldBe 400
                    request("POST", "/api/events", """{"name":"Incomplete"}""", token).statusCode() shouldBe 400

                    val teeBlocksPath = "/api/events/${event["id"].asText()}/tee-blocks"
                    val blockInput = """{"name":"Morning","date":"2026-04-01","start_time":"08:00","end_time":"09:00","spacing_interval":15}"""
                    val blockResponse = request("POST", teeBlocksPath, blockInput, token)
                    blockResponse.statusCode() shouldBe 201
                    val block = json.readTree(blockResponse.body())
                    block["name"].asText() shouldBe "Morning"
                    block["spacing_interval"].asInt() shouldBe 15
                    json.readTree(request("GET", teeBlocksPath, token = token).body())[0] shouldBe block
                    val blockPath = "$teeBlocksPath/${block["id"].asText()}"
                    request("PATCH", blockPath, """{"end_time":"07:00"}""", token).statusCode() shouldBe 400
                    request("PATCH", blockPath, """{"name":"Afternoon"}""", token).statusCode() shouldBe 200
                    request("DELETE", blockPath, token = token).statusCode() shouldBe 204
                    request("DELETE", path, token = token).statusCode() shouldBe 204
                    for (method in listOf("GET", "PATCH", "DELETE")) {
                        request(method, path, if (method == "PATCH") "{}" else null, token).statusCode() shouldBe 404
                    }
                }
            } finally {
                Files.deleteIfExists(database)
            }
        }
    }
})
