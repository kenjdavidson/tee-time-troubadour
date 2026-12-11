package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.service.CommandHandler
import io.micronaut.http.HttpStatus
import io.micronaut.http.exceptions.HttpStatusException
import jakarta.inject.Singleton
@Singleton
class GetEventHandler(private val repository: EventRepository) : CommandHandler<GetEvent, Event> {
    override fun handle(command: GetEvent): Event = repository.findById(command.id.toString()).orElseThrow {
        HttpStatusException(HttpStatus.NOT_FOUND, "Event not found")
    }
}
