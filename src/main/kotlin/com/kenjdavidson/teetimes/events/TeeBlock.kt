package com.kenjdavidson.teetimes.events

import io.micronaut.data.annotation.Id
import io.micronaut.data.annotation.MappedEntity

@MappedEntity("tee_blocks")
data class TeeBlock(
    @field:Id val id: String,
    val eventId: String,
    val name: String,
    val date: String,
    val startTime: String,
    val endTime: String,
    val spacingInterval: Int,
)
