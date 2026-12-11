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
        val updated = current.copy(
            name = command.name ?: current.name,
            description = command.description ?: current.description,
            eventType = command.eventType ?: current.eventType,
            startDate = command.startDate?.toString() ?: current.startDate,
            endDate = command.endDate?.toString() ?: current.endDate,
        )
        updated.validate()
        return repository.update(updated)
    }
}
