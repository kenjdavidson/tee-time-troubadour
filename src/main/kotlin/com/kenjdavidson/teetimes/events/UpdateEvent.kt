package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.service.Command
import java.time.LocalDate
import java.util.UUID

data class UpdateEvent(
    val id: UUID,
    val name: String? = null,
    val description: String? = null,
    val eventType: String? = null,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
) : Command
