package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.service.CommandHandler
import io.micronaut.http.HttpStatus
import io.micronaut.http.exceptions.HttpStatusException
import jakarta.inject.Singleton

@Singleton
open class GetTeeBlockHandler(
    private val getEventHandler: GetEventHandler,
    private val repository: TeeBlockRepository,
) : CommandHandler<GetTeeBlock, TeeBlock> {
    override fun handle(command: GetTeeBlock): TeeBlock {
        getEventHandler.handle(GetEvent(command.eventId))
        return repository.findByEventIdAndId(command.eventId.toString(), command.id.toString()).orElseThrow {
            HttpStatusException(HttpStatus.NOT_FOUND, "Tee block not found")
        }
    }
}
