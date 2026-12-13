package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.service.CommandHandler
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

@Singleton
open class DeleteEventHandler(
    private val getEventHandler: GetEventHandler,
    private val repository: EventRepository,
    private val teeBlockRepository: TeeBlockRepository? = null,
) : CommandHandler<DeleteEvent, Unit> {
    @Transactional
    override open fun handle(command: DeleteEvent) {
        val event = getEventHandler.handle(GetEvent(command.id))
        if (teeBlockRepository != null) {
            val blocks = teeBlockRepository.findByEventId(event.id)
            if (blocks.isNotEmpty()) {
                teeBlockRepository.deleteAll(blocks)
            }
        }
        repository.delete(event)
    }
}
