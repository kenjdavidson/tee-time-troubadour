package com.kenjdavidson.teetimes.events

import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class TeeBlockInput(
    val name: String,
    val date: String,
    @JsonProperty("start_time") val startTime: String,
    @JsonProperty("end_time") val endTime: String,
    @JsonProperty("spacing_interval") val spacingInterval: Int,
)

data class TeeBlockPatch(
    val name: String? = null,
    val date: String? = null,
    @JsonProperty("start_time") val startTime: String? = null,
    @JsonProperty("end_time") val endTime: String? = null,
    @JsonProperty("spacing_interval") val spacingInterval: Int? = null,
)

data class TeeBlockResponse(
    val id: UUID,
    @JsonProperty("event_id") val eventId: UUID,
    val name: String,
    val date: LocalDate,
    @JsonProperty("start_time") val startTime: LocalTime,
    @JsonProperty("end_time") val endTime: LocalTime,
    @JsonProperty("spacing_interval") val spacingInterval: Int,
)

internal fun TeeBlock.toApi(): TeeBlockResponse = TeeBlockResponse(
    UUID.fromString(id),
    UUID.fromString(eventId),
    name,
    LocalDate.parse(date),
    LocalTime.parse(startTime),
    LocalTime.parse(endTime),
    spacingInterval,
)
