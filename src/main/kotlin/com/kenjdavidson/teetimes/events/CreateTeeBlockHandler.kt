package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.service.CommandHandler
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton
import java.util.UUID

@Singleton
open class CreateTeeBlockHandler(
    private val getEventHandler: GetEventHandler,
    private val repository: TeeBlockRepository,
) : CommandHandler<CreateTeeBlock, TeeBlock> {
    @Transactional
    override fun handle(command: CreateTeeBlock): TeeBlock {
        getEventHandler.handle(GetEvent(command.eventId))
        val block = TeeBlock(
            UUID.randomUUID().toString(),
            command.eventId.toString(),
            command.name,
            command.date,
            command.startTime,
            command.endTime,
            command.spacingInterval,
        )
        block.validate()
        return repository.save(block)
    }
}
