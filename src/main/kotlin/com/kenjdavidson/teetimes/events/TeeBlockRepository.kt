package com.kenjdavidson.teetimes.events

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.CrudRepository
import java.util.Optional

@JdbcRepository(dialect = Dialect.ANSI)
interface TeeBlockRepository : CrudRepository<TeeBlock, String> {
    fun findByEventId(eventId: String): List<TeeBlock>
    fun findByEventIdAndId(eventId: String, id: String): Optional<TeeBlock>
}
