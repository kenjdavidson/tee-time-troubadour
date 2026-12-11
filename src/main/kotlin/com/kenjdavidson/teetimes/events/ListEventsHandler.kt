package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.service.CommandHandler
import jakarta.inject.Singleton

@Singleton
class ListEventsHandler(private val repository: EventRepository) : CommandHandler<ListEvents, List<Event>> {
    override fun handle(command: ListEvents): List<Event> = repository.findAll()
}
