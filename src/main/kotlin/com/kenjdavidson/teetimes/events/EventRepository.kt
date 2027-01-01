package com.kenjdavidson.teetimes.events

import java.util.Optional

interface EventRepository {
    fun findById(id: String): Optional<Event>
    fun findAll(): List<Event>
    fun save(event: Event): Event
    fun update(event: Event): Event
    fun delete(event: Event)
}
