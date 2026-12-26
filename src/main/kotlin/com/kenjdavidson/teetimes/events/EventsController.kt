package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.api.model.Event as ApiEvent
import com.kenjdavidson.teetimes.api.model.EventInput
import com.kenjdavidson.teetimes.api.model.EventPatch
import com.kenjdavidson.teetimes.api.model.EventType
import com.kenjdavidson.teetimes.domain.DomainRuleViolation
import io.micronaut.http.HttpResponse
import io.micronaut.http.HttpStatus
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Delete
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.Patch
import io.micronaut.http.annotation.PathVariable
import io.micronaut.http.annotation.Post
import io.micronaut.http.exceptions.HttpStatusException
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
) {
    @Post("/api/events")
    open fun createEvent(@Body eventInput: EventInput): Mono<HttpResponse<ApiEvent>> =
        Mono.fromCallable<HttpResponse<ApiEvent>> {
            translateDomainRules {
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
        }
            .subscribeOn(Schedulers.boundedElastic())

    @Get("/api/events")
    open fun listEvents(): Flux<ApiEvent> =
        Mono.fromCallable { listEventsHandler.handle(ListEvents).map { it.toApi() } }
            .subscribeOn(Schedulers.boundedElastic()).flatMapMany { Flux.fromIterable(it) }

    @Get("/api/events/{id}")
    open fun getEvent(@PathVariable id: UUID): Mono<ApiEvent> =
        Mono.fromCallable { getEventHandler.handle(GetEvent(id)).toApi() }.subscribeOn(Schedulers.boundedElastic())

    @Patch("/api/events/{id}")
    open fun updateEvent(@PathVariable id: UUID, @Body eventPatch: EventPatch): Mono<ApiEvent> =
        Mono.fromCallable {
            translateDomainRules {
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
            }
        }.subscribeOn(Schedulers.boundedElastic())

    @Delete("/api/events/{id}")
    open fun deleteEvent(@PathVariable id: UUID): Mono<HttpResponse<Void>> =
        Mono.fromCallable<HttpResponse<Void>> {
            deleteEventHandler.handle(DeleteEvent(id))
            HttpResponse.noContent<Void>()
        }.subscribeOn(Schedulers.boundedElastic())

    private fun Event.toApi() = ApiEvent(
        UUID.fromString(id), name.value, description, EventType.fromValue(eventType.value),
        dateRange.start, dateRange.end,
    )
}

private inline fun <T> translateDomainRules(block: () -> T): T = try {
    block()
} catch (error: DomainRuleViolation) {
    throw HttpStatusException(HttpStatus.BAD_REQUEST, error.message)
}
