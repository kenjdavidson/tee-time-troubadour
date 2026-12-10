package com.kenjdavidson.teetimes

import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.http.server.types.files.StreamedFile
import io.micronaut.security.annotation.Secured
import io.micronaut.security.rules.SecurityRule

@Controller
@Secured(SecurityRule.IS_ANONYMOUS)
class SpaController {
    @Get("/login", produces = [MediaType.TEXT_HTML])
    fun login(): StreamedFile? = index()

    @Get("/profile", produces = [MediaType.TEXT_HTML])
    fun profile(): StreamedFile? = index()

    private fun index(): StreamedFile? =
        javaClass.classLoader.getResourceAsStream("public/index.html")?.let {
            StreamedFile(it, MediaType.TEXT_HTML_TYPE)
        }
}
