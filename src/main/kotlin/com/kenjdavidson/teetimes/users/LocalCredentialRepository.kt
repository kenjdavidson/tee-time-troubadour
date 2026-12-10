package com.kenjdavidson.teetimes.users

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.CrudRepository
import io.micronaut.transaction.annotation.Transactional

@JdbcRepository(dialect = Dialect.ANSI)
interface LocalCredentialRepository : CrudRepository<LocalCredential, String> {
    @Transactional(readOnly = false)
    fun findByEmail(email: String): LocalCredential?
}
