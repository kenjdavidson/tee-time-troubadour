package com.kenjdavidson.teetimes.users

import com.kenjdavidson.teetimes.domain.DomainRuleViolation
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class EmailAddressTest : DescribeSpec({
    describe("email address") {
        it("normalizes valid addresses") {
            EmailAddress.of(" Golfer@Example.com ").value shouldBe "golfer@example.com"
        }

        it("rejects malformed and overlong addresses") {
            shouldThrow<DomainRuleViolation> { EmailAddress.of("not-an-email") }
            shouldThrow<DomainRuleViolation> { EmailAddress.of("a".repeat(243) + "@example.com") }
        }
    }
})
