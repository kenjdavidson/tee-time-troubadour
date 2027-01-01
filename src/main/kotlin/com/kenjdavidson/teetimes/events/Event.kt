package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.domain.DomainRuleViolation
import java.time.LocalDate

@JvmInline
value class EventName private constructor(val value: String) {
    companion object {
        fun of(value: String): EventName {
            if (value.isBlank()) throw DomainRuleViolation("Event name must not be blank")
            return EventName(value)
        }
    }
}

data class EventDateRange(val start: LocalDate, val end: LocalDate) {
    init {
        if (end.isBefore(start)) throw DomainRuleViolation("Event end date cannot be before start date")
    }
}

enum class EventType(val value: String) {
    SEASON("season"),
    TOURNAMENT("tournament"),
    MATCH("match"),
    LEAGUE("league"),
    OUTING("outing"),
    OTHER("other"),
    ;

    companion object {
        fun of(value: String): EventType =
            entries.firstOrNull { it.value == value }
                ?: throw DomainRuleViolation("Invalid event type")
    }
}

@ConsistentCopyVisibility
data class Event private constructor(
    val id: String,
    val name: EventName,
    val description: String,
    val eventType: EventType,
    val dateRange: EventDateRange,
) {
    fun update(
        name: String? = null,
        description: String? = null,
        eventType: String? = null,
        startDate: LocalDate? = null,
        endDate: LocalDate? = null,
    ): Event = create(
        id,
        name ?: this.name.value,
        description ?: this.description,
        eventType ?: this.eventType.value,
        startDate ?: dateRange.start,
        endDate ?: dateRange.end,
    )

    companion object {
        fun create(
            id: String,
            name: String,
            description: String,
            eventType: String,
            startDate: LocalDate,
            endDate: LocalDate,
        ): Event = Event(
            id,
            EventName.of(name),
            description,
            EventType.of(eventType),
            EventDateRange(startDate, endDate),
        )
    }
}
