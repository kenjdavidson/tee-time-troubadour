package com.kenjdavidson.teetimes.events

import io.micronaut.data.annotation.Id
import io.micronaut.data.annotation.MappedEntity

@MappedEntity("events")
data class Event(
    @field:Id val id: String,
    val name: String,
    val description: String,
    val eventType: String,
    val startDate: String,
    val endDate: String,
)
