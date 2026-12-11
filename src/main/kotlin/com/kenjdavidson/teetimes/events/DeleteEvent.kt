package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.service.Command
import java.util.UUID

data class DeleteEvent(val id: UUID) : Command
