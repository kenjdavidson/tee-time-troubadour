package com.kenjdavidson.teetimes.service

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class CommandHandlerTest : DescribeSpec({
    describe("a command handler") {
        it("returns the result of handling a command") {
            data class Greeting(val name: String) : Command

            val handler = CommandHandler<Greeting, String> { "Hello, ${it.name}" }

            handler.handle(Greeting("golfer")) shouldBe "Hello, golfer"
        }
    }
})
