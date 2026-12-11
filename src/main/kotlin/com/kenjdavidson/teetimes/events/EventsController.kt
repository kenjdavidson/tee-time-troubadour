package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.api.EventsApi
import com.kenjdavidson.teetimes.api.model.Event as ApiEvent
import com.kenjdavidson.teetimes.api.model.EventInput
import com.kenjdavidson.teetimes.api.model.EventPatch
import com.kenjdavidson.teetimes.api.model.EventType
import io.micronaut.http.HttpResponse
import io.micronaut.http.annotation.Controller
import io.micronaut.security.annotation.Secured
import io.micronaut.security.rules.SecurityRule
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
import reactor.core.scheduler.Schedulers
import java.time.LocalDate
import java.util.UUID

@Controller
@Secured(SecurityRule.IS_AUTHENTICATED)
open class EventsController(
    private val createEventHandler: CreateEventHandler,
    private val listEventsHandler: ListEventsHandler,
    private val getEventHandler: GetEventHandler,
    private val updateEventHandler: UpdateEventHandler,
    private val deleteEventHandler: DeleteEventHandler,
) : EventsApi {
    override fun createEvent(eventInput: EventInput): Mono<HttpResponse<ApiEvent>> =
        Mono.fromCallable<HttpResponse<ApiEvent>> {
            HttpResponse.created(
                createEventHandler.handle(
                    CreateEvent(
                        eventInput.name,
                        eventInput.description,
                        eventInput.eventType.value,
                        eventInput.startDate,
                        eventInput.endDate,
                    ),
                ).toApi(),
            )
        }
            .subscribeOn(Schedulers.boundedElastic())

    override fun listEvents(): Flux<ApiEvent> =
        Mono.fromCallable { listEventsHandler.handle(ListEvents).map { it.toApi() } }
            .subscribeOn(Schedulers.boundedElastic()).flatMapMany { Flux.fromIterable(it) }

    override fun getEvent(id: UUID): Mono<ApiEvent> =
        Mono.fromCallable { getEventHandler.handle(GetEvent(id)).toApi() }.subscribeOn(Schedulers.boundedElastic())

    override fun updateEvent(id: UUID, eventPatch: EventPatch): Mono<ApiEvent> =
        Mono.fromCallable {
            updateEventHandler.handle(
                UpdateEvent(
                    id,
                    eventPatch.name,
                    eventPatch.description,
                    eventPatch.eventType?.value,
                    eventPatch.startDate,
                    eventPatch.endDate,
                ),
            ).toApi()
        }.subscribeOn(Schedulers.boundedElastic())

    override fun deleteEvent(id: UUID): Mono<HttpResponse<Void>> =
        Mono.fromCallable<HttpResponse<Void>> {
            deleteEventHandler.handle(DeleteEvent(id))
            HttpResponse.noContent<Void>()
        }.subscribeOn(Schedulers.boundedElastic())

    private fun Event.toApi() = ApiEvent(
        UUID.fromString(id), name, description, EventType.fromValue(eventType),
        LocalDate.parse(startDate), LocalDate.parse(endDate),
    )
}
