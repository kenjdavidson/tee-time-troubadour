package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.service.CommandHandler
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

@Singleton
open class UpdateEventHandler(
    private val getEventHandler: GetEventHandler,
    private val repository: EventRepository,
) : CommandHandler<UpdateEvent, Event> {
    @Transactional
    override open fun handle(command: UpdateEvent): Event {
        val current = getEventHandler.handle(GetEvent(command.id))
        val updated = current.update(
            command.name,
            command.description,
            command.eventType,
            command.startDate,
            command.endDate,
        )
        return repository.update(updated)
    }
}
