package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.service.Command
import java.util.UUID

data class ListTeeBlocks(val eventId: UUID) : Command
data class GetTeeBlock(val eventId: UUID, val id: UUID) : Command
data class CreateTeeBlock(
    val eventId: UUID,
    val name: String,
    val date: String,
    val startTime: String,
    val endTime: String,
    val spacingInterval: Int,
) : Command

data class UpdateTeeBlock(
    val eventId: UUID,
    val id: UUID,
    val name: String? = null,
    val date: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val spacingInterval: Int? = null,
) : Command

data class DeleteTeeBlock(val eventId: UUID, val id: UUID) : Command
