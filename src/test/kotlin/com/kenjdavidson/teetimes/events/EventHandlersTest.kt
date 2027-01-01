package com.kenjdavidson.teetimes.events

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import com.kenjdavidson.teetimes.domain.DomainRuleViolation
import io.micronaut.http.HttpStatus
import io.micronaut.http.exceptions.HttpStatusException
import java.lang.reflect.Proxy
import java.time.LocalDate
import java.util.Optional
import java.util.UUID

private class EventRepositoryDouble {
    val events = linkedMapOf<String, Event>()
    var writes = 0

    val repository = Proxy.newProxyInstance(
        EventRepository::class.java.classLoader,
        arrayOf(EventRepository::class.java),
    ) { _, method, args ->
        when (method.name) {
            "findAll" -> events.values.toList()
            "findById" -> Optional.ofNullable(events[args[0] as String])
            "save", "update" -> {
                val event = args[0] as Event
                writes++
                events[event.id] = event
                event
            }
            "delete" -> {
                writes++
                events.remove((args[0] as Event).id)
                null
            }
            else -> error("Unexpected repository call: ${method.name}")
        }
    } as EventRepository
}

private class TeeBlockRepositoryDouble {
    val blocks = linkedMapOf<String, TeeBlock>()
    var writes = 0

    val repository = Proxy.newProxyInstance(
        TeeBlockRepository::class.java.classLoader,
        arrayOf(TeeBlockRepository::class.java),
    ) { _, method, args ->
        when (method.name) {
            "findByEventId" -> blocks.values.filter { it.eventId == args[0] as String }.toList()
            "findByEventIdAndId" -> Optional.ofNullable(
                blocks[(args[1] as String)]?.takeIf { it.eventId == args[0] as String },
            )
            "save" -> {
                val block = args[0] as TeeBlock
                writes++
                blocks[block.id] = block
                block
            }
            "update" -> {
                val block = args[0] as TeeBlock
                writes++
                blocks[block.id] = block
                block
            }
            "delete" -> {
                writes++
                blocks.remove((args[0] as TeeBlock).id)
                null
            }
            "deleteAll" -> {
                writes += (args[0] as Iterable<TeeBlock>).count()
                val ids = (args[0] as Iterable<TeeBlock>).map { it.id }
                ids.forEach(blocks::remove)
                null
            }
            else -> error("Unexpected repository call: ${method.name}")
        }
    } as TeeBlockRepository
}

class EventHandlersTest : DescribeSpec({
    val start = LocalDate.parse("2026-04-01")
    val end = LocalDate.parse("2026-09-30")

    describe("create event") {
        it("saves all fields and allows a single-day event") {
            val store = EventRepositoryDouble()
            val result = CreateEventHandler(store.repository).handle(
                CreateEvent("Outing", "# Golf", "outing", start, start),
            )

            UUID.fromString(result.id).toString() shouldBe result.id
            result shouldBe Event.create(result.id, "Outing", "# Golf", "outing", start, start)
            store.events.values.toList() shouldBe listOf(result)
            store.writes shouldBe 1
        }

        it("rejects blank names and reversed dates without saving") {
            val store = EventRepositoryDouble()
            val handler = CreateEventHandler(store.repository)
            for (command in listOf(
                CreateEvent("  ", "Description", "season", start, end),
                CreateEvent("Season", "Description", "season", end, start),
            )) {
                shouldThrow<DomainRuleViolation> { handler.handle(command) }
            }
            store.writes shouldBe 0
            store.events.isEmpty() shouldBe true
        }
    }

    describe("persistence mapping") {
        it("maps event and tee block values to and from records") {
            val event = Event.create(UUID.randomUUID().toString(), "Season", "Description", "season", start, end)
            EventRecord.fromDomain(event).toDomain() shouldBe event

            val block = TeeBlock.create(
                UUID.randomUUID().toString(),
                event.id,
                "Morning",
                start.toString(),
                "08:00",
                "09:00",
                15,
            )
            TeeBlockRecord.fromDomain(block).toDomain() shouldBe block
        }
    }

    describe("list and get events") {
        it("lists stored events and retrieves the requested event") {
            val store = EventRepositoryDouble()
            val first = Event.create(UUID.randomUUID().toString(), "One", "First", "match", start, end)
            val second = Event.create(UUID.randomUUID().toString(), "Two", "First", "match", start, end)
            ListEventsHandler(store.repository).handle(ListEvents) shouldBe emptyList()
            store.events[first.id] = first
            store.events[second.id] = second

            ListEventsHandler(store.repository).handle(ListEvents) shouldBe listOf(first, second)
            GetEventHandler(store.repository).handle(GetEvent(UUID.fromString(second.id))) shouldBe second
        }

        it("returns not found for a missing event") {
            val handler = GetEventHandler(EventRepositoryDouble().repository)
            shouldThrow<HttpStatusException> {
                handler.handle(GetEvent(UUID.randomUUID()))
            }.status shouldBe HttpStatus.NOT_FOUND
        }
    }

    describe("update event") {
        it("merges partial changes and can update every field") {
            val store = EventRepositoryDouble()
            val original = Event.create(UUID.randomUUID().toString(), "Season", "Original", "season", start, end)
            store.events[original.id] = original
            val handler = UpdateEventHandler(GetEventHandler(store.repository), store.repository)
            val id = UUID.fromString(original.id)

            val partial = handler.handle(UpdateEvent(id, name = "League"))
            partial shouldBe original.update(name = "League")
            store.events[original.id] shouldBe partial

            val newStart = start.plusDays(2)
            val newEnd = end.plusDays(3)
            val all = handler.handle(UpdateEvent(id, "Match", "Updated", "match", newStart, newEnd))
            all shouldBe Event.create(original.id, "Match", "Updated", "match", newStart, newEnd)
            store.events[original.id] shouldBe all
            handler.handle(UpdateEvent(id)) shouldBe all
            store.writes shouldBe 3
        }

        it("validates the merged state and leaves the stored event unchanged on failure") {
            val store = EventRepositoryDouble()
            val original = Event.create(UUID.randomUUID().toString(), "Season", "Original", "season", start, end)
            store.events[original.id] = original
            val handler = UpdateEventHandler(GetEventHandler(store.repository), store.repository)
            val id = UUID.fromString(original.id)

            for (command in listOf(
                UpdateEvent(id, name = "\t"),
                UpdateEvent(id, endDate = start.minusDays(1)),
                UpdateEvent(id, startDate = end.plusDays(1)),
            )) {
                shouldThrow<DomainRuleViolation> { handler.handle(command) }
            }
            store.events[original.id] shouldBe original
            store.writes shouldBe 0
        }

        it("does not write when the event is missing") {
            val store = EventRepositoryDouble()
            val handler = UpdateEventHandler(GetEventHandler(store.repository), store.repository)
            shouldThrow<HttpStatusException> {
                handler.handle(UpdateEvent(UUID.randomUUID(), name = "New name"))
            }.status shouldBe HttpStatus.NOT_FOUND
            store.writes shouldBe 0
        }
    }

    describe("delete event") {
        it("deletes the requested event") {
            val store = EventRepositoryDouble()
            val event = Event.create(UUID.randomUUID().toString(), "Season", "Original", "season", start, end)
            store.events[event.id] = event
            DeleteEventHandler(GetEventHandler(store.repository), store.repository).handle(DeleteEvent(UUID.fromString(event.id)))
            store.events.isEmpty() shouldBe true
            store.writes shouldBe 1
        }

        it("does not write when the event is missing") {
            val store = EventRepositoryDouble()
            val handler = DeleteEventHandler(GetEventHandler(store.repository), store.repository)
            shouldThrow<HttpStatusException> {
                handler.handle(DeleteEvent(UUID.randomUUID()))
            }.status shouldBe HttpStatus.NOT_FOUND
            store.writes shouldBe 0
        }

        it("removes tee blocks when deleting an event") {
            val eventStore = EventRepositoryDouble()
            val blockStore = TeeBlockRepositoryDouble()
            val eventId = UUID.randomUUID()
            val event = Event.create(eventId.toString(), "Season", "Original", "season", start, end)
            eventStore.events[event.id] = event
            val block = TeeBlock.create(
                UUID.randomUUID().toString(),
                eventId.toString(),
                "Morning",
                start.toString(),
                "08:00:00",
                "09:00:00",
                15,
            )
            blockStore.blocks[block.id] = block

            DeleteEventHandler(GetEventHandler(eventStore.repository), eventStore.repository, blockStore.repository)
                .handle(DeleteEvent(eventId))

            eventStore.events.containsKey(event.id) shouldBe false
            blockStore.blocks.containsKey(block.id) shouldBe false
        }
    }

    describe("tee block operations") {
        it("creates and deletes a tee block in event context") {
            val eventStore = EventRepositoryDouble()
            val blockStore = TeeBlockRepositoryDouble()
            val eventId = UUID.randomUUID()
            eventStore.events[eventId.toString()] = Event.create(
                eventId.toString(),
                "Season",
                "Original",
                "season",
                start,
                end,
            )

            val created = CreateTeeBlockHandler(GetEventHandler(eventStore.repository), blockStore.repository)
                .handle(
                    CreateTeeBlock(
                        eventId,
                        "Morning",
                        start.toString(),
                        "08:00:00",
                        "09:00:00",
                        15,
                    ),
                )

            created.eventId shouldBe eventId.toString()
            created.name.value shouldBe "Morning"
            blockStore.blocks[created.id] shouldBe created

            DeleteTeeBlockHandler(GetTeeBlockHandler(GetEventHandler(eventStore.repository), blockStore.repository), blockStore.repository)
                .handle(DeleteTeeBlock(eventId, UUID.fromString(created.id)))

            blockStore.blocks.containsKey(created.id) shouldBe false
        }

        it("rejects invalid names, dates, times, and spacing without saving") {
            val eventStore = EventRepositoryDouble()
            val blockStore = TeeBlockRepositoryDouble()
            val eventId = UUID.randomUUID()
            eventStore.events[eventId.toString()] =
                Event.create(eventId.toString(), "Season", "Original", "season", start, end)
            val handler = CreateTeeBlockHandler(GetEventHandler(eventStore.repository), blockStore.repository)

            for (command in listOf(
                CreateTeeBlock(eventId, " ", start.toString(), "08:00", "09:00", 15),
                CreateTeeBlock(eventId, "Morning", "not-a-date", "08:00", "09:00", 15),
                CreateTeeBlock(eventId, "Morning", start.toString(), "10:00", "09:00", 15),
                CreateTeeBlock(eventId, "Morning", start.toString(), "08:00", "09:00", 0),
            )) {
                shouldThrow<DomainRuleViolation> { handler.handle(command) }
            }
            blockStore.writes shouldBe 0
            blockStore.blocks shouldBe emptyMap()
        }

        it("keeps equal start and end times valid") {
            val block = TeeBlock.create(
                UUID.randomUUID().toString(),
                UUID.randomUUID().toString(),
                "Morning",
                start.toString(),
                "08:00",
                "08:00",
                15,
            )

            block.schedule.start shouldBe block.schedule.end
        }
    }
})
