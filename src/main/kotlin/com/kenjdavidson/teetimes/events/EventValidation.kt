package com.kenjdavidson.teetimes.events

import io.micronaut.http.HttpStatus
import io.micronaut.http.exceptions.HttpStatusException
import java.time.LocalDate

internal fun Event.validate() {
    if (name.isBlank() || LocalDate.parse(endDate).isBefore(LocalDate.parse(startDate))) {
        throw HttpStatusException(HttpStatus.BAD_REQUEST, "Event name and date range must be valid")
    }
}
