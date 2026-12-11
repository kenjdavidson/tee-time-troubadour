package com.kenjdavidson.teetimes.events

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.CrudRepository
import io.micronaut.transaction.annotation.Transactional
import java.util.Optional

@JdbcRepository(dialect = Dialect.ANSI)
interface EventRepository : CrudRepository<Event, String> {
    @Transactional(readOnly = false)
    override fun findById(id: String): Optional<Event>

    @Transactional(readOnly = false)
    override fun findAll(): List<Event>
}
