package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.service.CommandHandler
import jakarta.inject.Singleton
import java.util.UUID

@Singleton
class CreateEventHandler(private val repository: EventRepository) : CommandHandler<CreateEvent, Event> {
    override fun handle(command: CreateEvent): Event {
        val event = Event.create(
            UUID.randomUUID().toString(),
            command.name,
            command.description,
            command.eventType,
            command.startDate,
            command.endDate,
        )
        return repository.save(event)
    }
}
