package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.service.CommandHandler
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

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
