package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.service.CommandHandler
import jakarta.inject.Singleton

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
