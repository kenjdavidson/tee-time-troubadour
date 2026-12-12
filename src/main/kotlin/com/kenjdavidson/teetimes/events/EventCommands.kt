package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.service.Command
import java.time.LocalDate
import java.util.UUID

data object ListEvents : Command

data class GetEvent(val id: UUID) : Command

data class CreateEvent(
    val name: String,
    val description: String,
    val eventType: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
) : Command

data class UpdateEvent(
    val id: UUID,
    val name: String? = null,
    val description: String? = null,
    val eventType: String? = null,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
) : Command

data class DeleteEvent(val id: UUID) : Command
