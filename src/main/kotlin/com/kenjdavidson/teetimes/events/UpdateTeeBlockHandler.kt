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
        val updated = current.copy(
            name = command.name ?: current.name,
            date = command.date ?: current.date,
            startTime = command.startTime ?: current.startTime,
            endTime = command.endTime ?: current.endTime,
            spacingInterval = command.spacingInterval ?: current.spacingInterval,
        )
        updated.validate()
        return repository.update(updated)
    }
}
