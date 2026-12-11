package com.kenjdavidson.teetimes.events

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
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
            result shouldBe Event(result.id, "Outing", "# Golf", "outing", "2026-04-01", "2026-04-01")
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
                shouldThrow<HttpStatusException> { handler.handle(command) }.status shouldBe HttpStatus.BAD_REQUEST
            }
            store.writes shouldBe 0
            store.events.isEmpty() shouldBe true
        }
    }

    describe("list and get events") {
        it("lists stored events and retrieves the requested event") {
            val store = EventRepositoryDouble()
            val first = Event(UUID.randomUUID().toString(), "One", "First", "match", start.toString(), end.toString())
            val second = first.copy(id = UUID.randomUUID().toString(), name = "Two")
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
            val original = Event(UUID.randomUUID().toString(), "Season", "Original", "season", start.toString(), end.toString())
            store.events[original.id] = original
            val handler = UpdateEventHandler(GetEventHandler(store.repository), store.repository)
            val id = UUID.fromString(original.id)

            val partial = handler.handle(UpdateEvent(id, name = "League"))
            partial shouldBe original.copy(name = "League")
            store.events[original.id] shouldBe partial

            val newStart = start.plusDays(2)
            val newEnd = end.plusDays(3)
            val all = handler.handle(UpdateEvent(id, "Match", "Updated", "match", newStart, newEnd))
            all shouldBe original.copy(
                name = "Match", description = "Updated", eventType = "match",
                startDate = newStart.toString(), endDate = newEnd.toString(),
            )
            store.events[original.id] shouldBe all
            handler.handle(UpdateEvent(id)) shouldBe all
            store.writes shouldBe 3
        }

        it("validates the merged state and leaves the stored event unchanged on failure") {
            val store = EventRepositoryDouble()
            val original = Event(UUID.randomUUID().toString(), "Season", "Original", "season", start.toString(), end.toString())
            store.events[original.id] = original
            val handler = UpdateEventHandler(GetEventHandler(store.repository), store.repository)
            val id = UUID.fromString(original.id)

            for (command in listOf(
                UpdateEvent(id, name = "\t"),
                UpdateEvent(id, endDate = start.minusDays(1)),
                UpdateEvent(id, startDate = end.plusDays(1)),
            )) {
                shouldThrow<HttpStatusException> { handler.handle(command) }.status shouldBe HttpStatus.BAD_REQUEST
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
            val event = Event(UUID.randomUUID().toString(), "Season", "Original", "season", start.toString(), end.toString())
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
    }
})
