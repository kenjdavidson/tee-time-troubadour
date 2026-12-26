package com.kenjdavidson.teetimes.users

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.core.type.TypeReference
import com.kenjdavidson.teetimes.api.model.Registration
import com.kenjdavidson.teetimes.api.model.UserProfile as ApiUserProfile
import com.kenjdavidson.teetimes.api.model.UserProfileRole
import io.micronaut.http.HttpResponse
import io.micronaut.http.HttpStatus
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.Post
import io.micronaut.http.annotation.Patch
import io.micronaut.http.exceptions.HttpStatusException
import io.micronaut.security.annotation.Secured
import io.micronaut.security.rules.SecurityRule
import io.micronaut.security.utils.SecurityService
import jakarta.validation.Valid
import reactor.core.publisher.Mono
import reactor.core.scheduler.Schedulers
import java.util.UUID

@Controller
open class UsersController(
    private val registerUserHandler: RegisterUserHandler,
    private val getUserProfileHandler: GetUserProfileHandler,
    private val privacy: ProfilePrivacyService,
    private val updateProfile: UpdateProfileService,
    private val security: SecurityService,
    private val objectMapper: ObjectMapper,
) {
    @Secured(SecurityRule.IS_ANONYMOUS)
    @Post("/api/users")
    open fun registerUser(@Body @Valid registration: Registration): Mono<HttpResponse<ApiUserProfile>> =
        Mono.fromCallable<HttpResponse<ApiUserProfile>> {
            try {
                val command = RegisterUser(registration.email, registration.password)
                val profile = registerUserHandler.handle(command)
                val email = EmailAddress.of(registration.email).value
                HttpResponse.created(ApiUserProfile(UUID.fromString(profile.id), email, UserProfileRole.valueOf(profile.role), email, email))
            } catch (e: EmailAlreadyRegistered) {
                throw HttpStatusException(HttpStatus.CONFLICT, "Email already registered")
            } catch (e: IllegalArgumentException) {
                throw HttpStatusException(HttpStatus.BAD_REQUEST, e.message)
            }
        }.subscribeOn(Schedulers.boundedElastic())

    @Secured(SecurityRule.IS_AUTHENTICATED)
    @Get("/api/users/me")
    open fun currentUser(): Mono<ApiUserProfile> {
        val access = access()
        return Mono.fromCallable {
            getUserProfileHandler.handle(GetUserProfile(access.subject))?.let { privacy.unmask(it, access) }
                ?: throw HttpStatusException(HttpStatus.UNAUTHORIZED, "Authentication required")
        }.subscribeOn(Schedulers.boundedElastic())
    }

    @Secured(SecurityRule.IS_AUTHENTICATED)
    @Patch("/api/users/me")
    open fun updateCurrentUser(@Body requestBody: String): Mono<ApiUserProfile> {
        val access = access()
        return Mono.fromCallable {
            try {
                val changes: Map<String, Any?> = try {
                    objectMapper.readValue(requestBody, object : TypeReference<Map<String, Any?>>() {})
                        ?: throw IllegalArgumentException("Invalid update")
                } catch (_: com.fasterxml.jackson.core.JsonProcessingException) {
                    throw IllegalArgumentException("Invalid update")
                }
                updateProfile.update(access.subject, ProfilePatch.fromRequest(changes))
                getUserProfileHandler.handle(GetUserProfile(access.subject))?.let { privacy.unmask(it, access) }
                    ?: throw HttpStatusException(HttpStatus.UNAUTHORIZED, "Authentication required")
            } catch (e: IllegalArgumentException) {
                throw HttpStatusException(HttpStatus.BAD_REQUEST, e.message)
            }
        }.subscribeOn(Schedulers.boundedElastic())
    }

    private fun access(): ProfileAccess {
        val authentication = security.authentication.orElseThrow {
            HttpStatusException(HttpStatus.UNAUTHORIZED, "Authentication required")
        }
        return ProfileAccess(authentication.name, authentication.roles.toSet())
    }
}
