package com.kenjdavidson.teetimes.events

import io.micronaut.http.HttpStatus
import io.micronaut.http.exceptions.HttpStatusException
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeParseException

internal fun TeeBlock.validate() {
    if (name.isBlank()) {
        throw HttpStatusException(HttpStatus.BAD_REQUEST, "Tee block name must not be blank")
    }

    try {
        LocalDate.parse(date)
        val start = LocalTime.parse(startTime)
        val end = LocalTime.parse(endTime)
        if (spacingInterval <= 0) {
            throw HttpStatusException(HttpStatus.BAD_REQUEST, "Tee block spacing interval must be greater than zero")
        }
        if (end.isBefore(start)) {
            throw HttpStatusException(HttpStatus.BAD_REQUEST, "Tee block end time cannot be before start time")
        }
    } catch (error: DateTimeParseException) {
        throw HttpStatusException(HttpStatus.BAD_REQUEST, "Tee block date and times must be valid ISO values")
    }
}
