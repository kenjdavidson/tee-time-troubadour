package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.api.model.EventInput
import com.kenjdavidson.teetimes.api.model.EventPatch
import io.micronaut.http.HttpStatus
import io.micronaut.http.exceptions.HttpStatusException
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton
import java.time.LocalDate
import java.util.UUID

@Singleton
open class EventService(private val repository: EventRepository) {
    fun list(): List<Event> = repository.findAll().toList()

    fun get(id: UUID): Event = repository.findById(id.toString()).orElseThrow {
        HttpStatusException(HttpStatus.NOT_FOUND, "Event not found")
    }

    fun create(input: EventInput): Event {
        val event = Event(
            UUID.randomUUID().toString(), input.name, input.description, input.eventType.value,
            input.startDate.toString(), input.endDate.toString(),
        )
        validate(event)
        return repository.save(event)
    }

    @Transactional
    open fun update(id: UUID, patch: EventPatch): Event {
        val current = get(id)
        val updated = current.copy(
            name = patch.name ?: current.name,
            description = patch.description ?: current.description,
            eventType = patch.eventType?.value ?: current.eventType,
            startDate = patch.startDate?.toString() ?: current.startDate,
            endDate = patch.endDate?.toString() ?: current.endDate,
        )
        validate(updated)
        return repository.update(updated)
    }

    @Transactional
    open fun delete(id: UUID) {
        repository.delete(get(id))
    }

    private fun validate(event: Event) {
        if (event.name.isBlank() || event.startDate.length != 10 || event.endDate.length != 10 ||
            LocalDate.parse(event.endDate).isBefore(LocalDate.parse(event.startDate))
        ) {
            throw HttpStatusException(HttpStatus.BAD_REQUEST, "Event name and date range must be valid")
        }
    }
}
