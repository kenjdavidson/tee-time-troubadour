package com.kenjdavidson.teetimes.users

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.CrudRepository
import io.micronaut.transaction.annotation.Transactional
import java.util.Optional

@JdbcRepository(dialect = Dialect.ANSI)
interface UserProfileRepository : CrudRepository<UserProfile, String> {
    @Transactional(readOnly = false)
    override fun findById(id: String): Optional<UserProfile>
}
