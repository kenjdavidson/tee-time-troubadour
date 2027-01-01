package com.kenjdavidson.teetimes.events

import io.micronaut.data.annotation.Id
import io.micronaut.data.annotation.MappedEntity
import io.micronaut.data.annotation.MappedProperty
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.CrudRepository
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton
import java.util.Optional

@MappedEntity("tee_blocks")
data class TeeBlockRecord(
    @field:Id val id: String,
    @field:MappedProperty("event_id") val eventId: String,
    val name: String,
    val date: String,
    @field:MappedProperty("start_time") val startTime: String,
    @field:MappedProperty("end_time") val endTime: String,
    @field:MappedProperty("spacing_interval") val spacingInterval: Int,
) {
    fun toDomain(): TeeBlock = TeeBlock.create(id, eventId, name, date, startTime, endTime, spacingInterval)

    companion object {
        fun fromDomain(block: TeeBlock): TeeBlockRecord = TeeBlockRecord(
            block.id,
            block.eventId,
            block.name.value,
            block.schedule.date.toString(),
            block.schedule.start.toString(),
            block.schedule.end.toString(),
            block.spacingInterval.minutes,
        )
    }
}

@JdbcRepository(dialect = Dialect.ANSI)
interface TeeBlockRecordRepository : CrudRepository<TeeBlockRecord, String> {
    @Transactional(readOnly = false)
    fun findByEventId(eventId: String): List<TeeBlockRecord>

    @Transactional(readOnly = false)
    fun findByEventIdAndId(eventId: String, id: String): Optional<TeeBlockRecord>
}

@Singleton
class TeeBlockRepositoryAdapter(private val records: TeeBlockRecordRepository) : TeeBlockRepository {
    override fun findByEventId(eventId: String): List<TeeBlock> =
        records.findByEventId(eventId).map(TeeBlockRecord::toDomain)

    override fun findByEventIdAndId(eventId: String, id: String): Optional<TeeBlock> =
        records.findByEventIdAndId(eventId, id).map(TeeBlockRecord::toDomain)

    override fun save(block: TeeBlock): TeeBlock = records.save(TeeBlockRecord.fromDomain(block)).toDomain()

    override fun update(block: TeeBlock): TeeBlock = records.update(TeeBlockRecord.fromDomain(block)).toDomain()

    override fun delete(block: TeeBlock) {
        records.delete(TeeBlockRecord.fromDomain(block))
    }

    override fun deleteAll(blocks: Iterable<TeeBlock>) {
        records.deleteAll(blocks.map(TeeBlockRecord::fromDomain))
    }
}
