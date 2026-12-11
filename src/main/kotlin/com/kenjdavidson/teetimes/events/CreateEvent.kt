package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.service.Command
import java.time.LocalDate

data class CreateEvent(
    val name: String,
    val description: String,
    val eventType: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
) : Command
