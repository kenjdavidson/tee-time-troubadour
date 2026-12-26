package com.kenjdavidson.teetimes.events

import java.util.Optional

interface TeeBlockRepository {
    fun findByEventId(eventId: String): List<TeeBlock>
    fun findByEventIdAndId(eventId: String, id: String): Optional<TeeBlock>
    fun save(block: TeeBlock): TeeBlock
    fun update(block: TeeBlock): TeeBlock
    fun delete(block: TeeBlock)
    fun deleteAll(blocks: Iterable<TeeBlock>)
}
