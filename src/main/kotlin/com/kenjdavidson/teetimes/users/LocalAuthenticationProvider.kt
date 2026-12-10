package com.kenjdavidson.teetimes.users

import io.micronaut.http.HttpRequest
import io.micronaut.security.authentication.AuthenticationRequest
import io.micronaut.security.authentication.AuthenticationResponse
import io.micronaut.security.authentication.provider.HttpRequestExecutorAuthenticationProvider
import jakarta.inject.Singleton

@Singleton
class LocalAuthenticationProvider(
    private val authenticateUserHandler: AuthenticateUserHandler,
) : HttpRequestExecutorAuthenticationProvider<Any> {
    override fun authenticate(
        requestContext: HttpRequest<Any>?,
        authRequest: AuthenticationRequest<String, String>,
    ): AuthenticationResponse {
        val profile = authenticateUserHandler.handle(AuthenticateUser(authRequest.identity, authRequest.secret))
            ?: return AuthenticationResponse.failure()
        return AuthenticationResponse.success(profile.id, listOf(profile.role))
    }
}
