package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.service.CommandHandler
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

@Singleton
open class DeleteEventHandler(
    private val getEventHandler: GetEventHandler,
    private val repository: EventRepository,
) : CommandHandler<DeleteEvent, Unit> {
    @Transactional
    override open fun handle(command: DeleteEvent) {
        repository.delete(getEventHandler.handle(GetEvent(command.id)))
    }
}
