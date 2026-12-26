package com.kenjdavidson.teetimes.events

import com.kenjdavidson.teetimes.api.model.TeeBlock as ApiTeeBlock
import com.kenjdavidson.teetimes.api.model.TeeBlockInput
import com.kenjdavidson.teetimes.api.model.TeeBlockPatch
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
import java.util.UUID

@Controller
@Secured(SecurityRule.IS_AUTHENTICATED)
open class TeeBlockController(
    private val getEventHandler: GetEventHandler,
    private val listTeeBlocksHandler: ListTeeBlocksHandler,
    private val getTeeBlockHandler: GetTeeBlockHandler,
    private val createTeeBlockHandler: CreateTeeBlockHandler,
    private val updateTeeBlockHandler: UpdateTeeBlockHandler,
    private val deleteTeeBlockHandler: DeleteTeeBlockHandler,
) {
    @Post("/api/events/{event_id}/tee-blocks")
    open fun createTeeBlock(@PathVariable("event_id") eventId: UUID, @Body teeBlockInput: TeeBlockInput): Mono<HttpResponse<ApiTeeBlock>> =
        Mono.fromCallable<HttpResponse<ApiTeeBlock>> {
            getEventHandler.handle(GetEvent(eventId))
            translateDomainRules {
                HttpResponse.created(
                    createTeeBlockHandler.handle(
                        CreateTeeBlock(
                            eventId,
                            teeBlockInput.name,
                            teeBlockInput.date.toString(),
                            teeBlockInput.startTime,
                            teeBlockInput.endTime,
                            teeBlockInput.spacingInterval,
                        ),
                    ).toApi(),
                )
            }
        }.subscribeOn(Schedulers.boundedElastic())

    @Get("/api/events/{event_id}/tee-blocks")
    open fun listTeeBlocks(@PathVariable("event_id") eventId: UUID): Flux<ApiTeeBlock> =
        Mono.fromCallable { getEventHandler.handle(GetEvent(eventId)); listTeeBlocksHandler.handle(ListTeeBlocks(eventId)).map { it.toApi() } }
            .subscribeOn(Schedulers.boundedElastic()).flatMapMany { Flux.fromIterable(it) }

    @Get("/api/events/{event_id}/tee-blocks/{id}")
    open fun getTeeBlock(@PathVariable("event_id") eventId: UUID, @PathVariable id: UUID): Mono<ApiTeeBlock> =
        Mono.fromCallable { getTeeBlockHandler.handle(GetTeeBlock(eventId, id)).toApi() }
            .subscribeOn(Schedulers.boundedElastic())

    @Patch("/api/events/{event_id}/tee-blocks/{id}")
    open fun updateTeeBlock(@PathVariable("event_id") eventId: UUID, @PathVariable id: UUID, @Body teeBlockPatch: TeeBlockPatch): Mono<ApiTeeBlock> =
        Mono.fromCallable {
            getEventHandler.handle(GetEvent(eventId))
            translateDomainRules {
                updateTeeBlockHandler.handle(
                    UpdateTeeBlock(
                        eventId,
                        id,
                        teeBlockPatch.name,
                        teeBlockPatch.date?.toString(),
                        teeBlockPatch.startTime,
                        teeBlockPatch.endTime,
                        teeBlockPatch.spacingInterval,
                    ),
                ).toApi()
            }
        }.subscribeOn(Schedulers.boundedElastic())

    @Delete("/api/events/{event_id}/tee-blocks/{id}")
    open fun deleteTeeBlock(@PathVariable("event_id") eventId: UUID, @PathVariable id: UUID): Mono<HttpResponse<Void>> =
        Mono.fromCallable<HttpResponse<Void>> {
            getEventHandler.handle(GetEvent(eventId))
            deleteTeeBlockHandler.handle(DeleteTeeBlock(eventId, id))
            HttpResponse.noContent<Void>()
        }.subscribeOn(Schedulers.boundedElastic())

    private fun TeeBlock.toApi() = ApiTeeBlock(
        UUID.fromString(id),
        UUID.fromString(eventId),
        name.value,
        schedule.date,
        schedule.start.toString(),
        schedule.end.toString(),
        spacingInterval.minutes,
    )
}

private inline fun <T> translateDomainRules(block: () -> T): T = try {
    block()
} catch (error: DomainRuleViolation) {
    throw HttpStatusException(HttpStatus.BAD_REQUEST, error.message)
}
