package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.service.CommandHandler
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

@Singleton
open class UpdateTeeBlockHandler(
    private val getTeeBlockHandler: GetTeeBlockHandler,
    private val repository: TeeBlockRepository,
) : CommandHandler<UpdateTeeBlock, TeeBlock> {
    @Transactional
    override fun handle(command: UpdateTeeBlock): TeeBlock {
        val current = getTeeBlockHandler.handle(GetTeeBlock(command.eventId, command.id))
        val updated = current.update(
            command.name,
            command.date,
            command.startTime,
            command.endTime,
            command.spacingInterval,
        )
        return repository.update(updated)
    }
}
