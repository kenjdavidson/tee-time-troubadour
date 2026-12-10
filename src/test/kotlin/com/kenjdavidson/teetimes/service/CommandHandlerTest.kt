package com.kenjdavidson.teetimes.service

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class CommandHandlerTest : StringSpec({
    "a command handler returns the result of handling a command" {
        data class Greeting(val name: String) : Command

        val handler = CommandHandler<Greeting, String> { "Hello, ${it.name}" }

        handler.handle(Greeting("golfer")) shouldBe "Hello, golfer"
    }
})
