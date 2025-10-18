package com.pe.inventoryms.api.controller;

import com.pe.inventoryms.api.dto.ReservationResponse;
import com.pe.inventoryms.api.dto.ReserveRequest;
import com.pe.inventoryms.domain.ReservationStatus;
import com.pe.inventoryms.service.ReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RestController
@RequestMapping("/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService service;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ReservationResponse> reserve(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody ReserveRequest request) {
        return service.reserve(idempotencyKey, request);
    }

    @PostMapping("/{id}/confirm")
    public Mono<Void> confirm(@PathVariable UUID id) {
        return service.confirm(id);
    }

    @PostMapping("/{id}/cancel")
    public Mono<Void> cancel(@PathVariable UUID id) {
        return service.cancel(id, ReservationStatus.CANCELLED);
    }
}
