package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.domain.DomainRuleViolation
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeParseException

@JvmInline
value class TeeBlockName private constructor(val value: String) {
    companion object {
        fun of(value: String): TeeBlockName {
            if (value.isBlank()) throw DomainRuleViolation("Tee block name must not be blank")
            return TeeBlockName(value)
        }
    }
}

data class TeeBlockSchedule(val date: LocalDate, val start: LocalTime, val end: LocalTime) {
    init {
        if (end.isBefore(start)) throw DomainRuleViolation("Tee block end time cannot be before start time")
    }

    companion object {
        fun of(date: String, start: String, end: String): TeeBlockSchedule = try {
            TeeBlockSchedule(LocalDate.parse(date), LocalTime.parse(start), LocalTime.parse(end))
        } catch (_: DateTimeParseException) {
            throw DomainRuleViolation("Tee block date and times must be valid ISO values")
        }
    }
}

@JvmInline
value class SpacingInterval private constructor(val minutes: Int) {
    companion object {
        fun of(minutes: Int): SpacingInterval {
            if (minutes <= 0) {
                throw DomainRuleViolation("Tee block spacing interval must be greater than zero")
            }
            return SpacingInterval(minutes)
        }
    }
}

@ConsistentCopyVisibility
data class TeeBlock private constructor(
    val id: String,
    val eventId: String,
    val name: TeeBlockName,
    val schedule: TeeBlockSchedule,
    val spacingInterval: SpacingInterval,
) {
    fun update(
        name: String? = null,
        date: String? = null,
        startTime: String? = null,
        endTime: String? = null,
        spacingInterval: Int? = null,
    ): TeeBlock {
        val currentSchedule = schedule
        return create(
            id,
            eventId,
            name ?: this.name.value,
            date ?: currentSchedule.date.toString(),
            startTime ?: currentSchedule.start.toString(),
            endTime ?: currentSchedule.end.toString(),
            spacingInterval ?: this.spacingInterval.minutes,
        )
    }

    companion object {
        fun create(
            id: String,
            eventId: String,
            name: String,
            date: String,
            startTime: String,
            endTime: String,
            spacingInterval: Int,
        ): TeeBlock = TeeBlock(
            id,
            eventId,
            TeeBlockName.of(name),
            TeeBlockSchedule.of(date, startTime, endTime),
            SpacingInterval.of(spacingInterval),
        )
    }
}
