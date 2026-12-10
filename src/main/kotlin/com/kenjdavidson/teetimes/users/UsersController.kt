package com.kenjdavidson.teetimes.users

import com.kenjdavidson.teetimes.api.UsersApi
import com.kenjdavidson.teetimes.api.model.Registration
import com.kenjdavidson.teetimes.api.model.UserProfile as ApiUserProfile
import com.kenjdavidson.teetimes.api.model.UserProfileRole
import io.micronaut.http.HttpResponse
import io.micronaut.http.HttpStatus
import io.micronaut.http.annotation.Controller
import io.micronaut.http.exceptions.HttpStatusException
import io.micronaut.security.annotation.Secured
import io.micronaut.security.rules.SecurityRule
import io.micronaut.security.utils.SecurityService
import reactor.core.publisher.Mono
import reactor.core.scheduler.Schedulers
import java.util.UUID

@Controller
open class UsersController(
    private val registerUserHandler: RegisterUserHandler,
    private val getUserProfileHandler: GetUserProfileHandler,
    private val security: SecurityService,
) : UsersApi {
    @Secured(SecurityRule.IS_ANONYMOUS)
    override fun registerUser(registration: Registration): Mono<HttpResponse<ApiUserProfile>> =
        Mono.fromCallable<HttpResponse<ApiUserProfile>> {
            try {
                val command = RegisterUser(registration.email, registration.password)
                HttpResponse.created(registerUserHandler.handle(command).toApi())
            } catch (e: EmailAlreadyRegistered) {
                throw HttpStatusException(HttpStatus.CONFLICT, "Email already registered")
            } catch (e: IllegalArgumentException) {
                throw HttpStatusException(HttpStatus.BAD_REQUEST, e.message)
            }
        }.subscribeOn(Schedulers.boundedElastic())

    @Secured(SecurityRule.IS_AUTHENTICATED)
    override fun currentUser(): Mono<ApiUserProfile> {
        val id = security.authentication.orElseThrow {
            HttpStatusException(HttpStatus.UNAUTHORIZED, "Authentication required")
        }.name
        return Mono.fromCallable {
            getUserProfileHandler.handle(GetUserProfile(id))?.toApi()
                ?: throw HttpStatusException(HttpStatus.UNAUTHORIZED, "Authentication required")
        }.subscribeOn(Schedulers.boundedElastic())
    }

    private fun UserProfile.toApi() = ApiUserProfile(UUID.fromString(id), email, UserProfileRole.valueOf(role))
}
