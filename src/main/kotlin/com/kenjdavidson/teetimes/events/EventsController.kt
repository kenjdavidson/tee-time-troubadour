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
open class EventsController(private val service: EventService) : EventsApi {
    override fun createEvent(eventInput: EventInput): Mono<HttpResponse<ApiEvent>> =
        Mono.fromCallable<HttpResponse<ApiEvent>> { HttpResponse.created(service.create(eventInput).toApi()) }
            .subscribeOn(Schedulers.boundedElastic())

    override fun listEvents(): Flux<ApiEvent> =
        Mono.fromCallable { service.list().map { it.toApi() } }
            .subscribeOn(Schedulers.boundedElastic()).flatMapMany { Flux.fromIterable(it) }

    override fun getEvent(id: UUID): Mono<ApiEvent> =
        Mono.fromCallable { service.get(id).toApi() }.subscribeOn(Schedulers.boundedElastic())

    override fun updateEvent(id: UUID, eventPatch: EventPatch): Mono<ApiEvent> =
        Mono.fromCallable { service.update(id, eventPatch).toApi() }.subscribeOn(Schedulers.boundedElastic())

    override fun deleteEvent(id: UUID): Mono<HttpResponse<Void>> =
        Mono.fromCallable<HttpResponse<Void>> {
            service.delete(id)
            HttpResponse.noContent<Void>()
        }.subscribeOn(Schedulers.boundedElastic())

    private fun Event.toApi() = ApiEvent(
        UUID.fromString(id), name, description, EventType.fromValue(eventType),
        LocalDate.parse(startDate), LocalDate.parse(endDate),
    )
}
