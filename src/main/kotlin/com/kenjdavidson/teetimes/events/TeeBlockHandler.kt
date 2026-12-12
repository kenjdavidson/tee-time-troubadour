package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.service.CommandHandler
import io.micronaut.http.HttpStatus
import io.micronaut.http.exceptions.HttpStatusException
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton
import java.util.UUID

@Singleton
open class ListTeeBlocksHandler(
    private val getEventHandler: GetEventHandler,
    private val repository: TeeBlockRepository,
) : CommandHandler<ListTeeBlocks, List<TeeBlock>> {
    override fun handle(command: ListTeeBlocks): List<TeeBlock> {
        getEventHandler.handle(GetEvent(command.eventId))
        return repository.findByEventId(command.eventId.toString())
    }
}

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

@Singleton
open class DeleteTeeBlockHandler(
    private val getTeeBlockHandler: GetTeeBlockHandler,
    private val repository: TeeBlockRepository,
) : CommandHandler<DeleteTeeBlock, Unit> {
    @Transactional
    override fun handle(command: DeleteTeeBlock) {
        val block = getTeeBlockHandler.handle(GetTeeBlock(command.eventId, command.id))
        repository.delete(block)
    }
}
