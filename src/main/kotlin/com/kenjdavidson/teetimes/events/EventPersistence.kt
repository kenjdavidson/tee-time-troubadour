package com.kenjdavidson.teetimes.events

import io.micronaut.data.annotation.Id
import io.micronaut.data.annotation.MappedEntity
import io.micronaut.data.annotation.MappedProperty
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.CrudRepository
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton
import java.time.LocalDate
import java.util.Optional

@MappedEntity("events")
data class EventRecord(
    @field:Id val id: String,
    val name: String,
    val description: String,
    @field:MappedProperty("event_type") val eventType: String,
    @field:MappedProperty("start_date") val startDate: String,
    @field:MappedProperty("end_date") val endDate: String,
) {
    fun toDomain(): Event = Event.create(
        id,
        name,
        description,
        eventType,
        LocalDate.parse(startDate),
        LocalDate.parse(endDate),
    )

    companion object {
        fun fromDomain(event: Event): EventRecord = EventRecord(
            event.id,
            event.name.value,
            event.description,
            event.eventType.value,
            event.dateRange.start.toString(),
            event.dateRange.end.toString(),
        )
    }
}

@JdbcRepository(dialect = Dialect.ANSI)
interface EventRecordRepository : CrudRepository<EventRecord, String> {
    @Transactional(readOnly = false)
    override fun findById(id: String): Optional<EventRecord>

    @Transactional(readOnly = false)
    override fun findAll(): List<EventRecord>
}

@Singleton
class EventRepositoryAdapter(private val records: EventRecordRepository) : EventRepository {
    override fun findById(id: String): Optional<Event> = records.findById(id).map(EventRecord::toDomain)

    override fun findAll(): List<Event> = records.findAll().map(EventRecord::toDomain)

    override fun save(event: Event): Event = records.save(EventRecord.fromDomain(event)).toDomain()

    override fun update(event: Event): Event = records.update(EventRecord.fromDomain(event)).toDomain()

    override fun delete(event: Event) {
        records.delete(EventRecord.fromDomain(event))
    }
}
