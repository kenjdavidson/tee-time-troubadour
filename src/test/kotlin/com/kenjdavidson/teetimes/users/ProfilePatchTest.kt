package com.kenjdavidson.teetimes.users

import com.kenjdavidson.teetimes.domain.DomainRuleViolation
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class ProfilePatchTest : DescribeSpec({
    describe("profile patch") {
        it("keeps omitted values distinct from explicit nulls") {
            val patch = ProfilePatch.fromRequest(mapOf("display_name" to null, "contact_info" to null))

            patch.changes[ProfileField.DISPLAY_NAME] shouldBe ProfileChange.Text(null)
            patch.changes[ProfileField.CONTACT_PHONE] shouldBe ProfileChange.Text(null)
            patch.changes[ProfileField.PHONE_TYPE] shouldBe ProfileChange.Text(null)
            (ProfileField.GIVEN_NAME in patch.changes) shouldBe false
        }

        it("validates typed values before persistence") {
            shouldThrow<DomainRuleViolation> {
                ProfilePatch.fromRequest(mapOf("given_name" to " "))
            }
            shouldThrow<DomainRuleViolation> {
                ProfilePatch.fromRequest(mapOf("handicap" to Double.NaN))
            }
            shouldThrow<DomainRuleViolation> {
                ProfilePatch.fromRequest(mapOf("contact_info" to mapOf("phone_type" to "work")))
            }
        }
    }
})
