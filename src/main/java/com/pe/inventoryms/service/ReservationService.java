package com.pe.inventoryms.service;

// service/ReservationService.java
import com.pe.inventoryms.api.dto.ReservationResponse;
import com.pe.inventoryms.api.dto.ReserveRequest;
import com.pe.inventoryms.config.ReservationProperties;
import com.pe.inventoryms.domain.Reservation;
import com.pe.inventoryms.domain.ReservationItem;
import com.pe.inventoryms.domain.ReservationStatus;
import com.pe.inventoryms.repo.InventoryItemRepository;
import com.pe.inventoryms.repo.ReservationItemRepository;
import com.pe.inventoryms.repo.ReservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private final InventoryItemRepository inventoryRepo;
    private final ReservationRepository reservationRepo;
    private final ReservationItemRepository reservationItemRepo;
    private final TransactionalOperator tx;
    private final ReservationProperties props; // TTL default

    public Mono<ReservationResponse> reserve(String idempotencyKey, ReserveRequest req) {
        return reservationRepo.findByIdempotencyKey(idempotencyKey)
                .flatMap(existing -> buildResponse(existing))
                .switchIfEmpty(Mono.defer(() -> createReservation(idempotencyKey, req)));
    }

    private Mono<ReservationResponse> createReservation(String idempotencyKey, ReserveRequest req) {
        int ttl = (req.ttlSeconds() != null && req.ttlSeconds() > 0)
                ? req.ttlSeconds()
                : props.ttlDefaultSeconds();

        Instant expiresAt = Instant.now().plusSeconds(ttl);

        return tx.transactional(
                        Mono.defer(() -> {
                            Reservation toSave = Reservation.builder()
//                                    .id(UUID.randomUUID())
                                    .orderId(req.orderId())
                                    .status(ReservationStatus.PENDING)
                                    .idempotencyKey(idempotencyKey)
                                    .expiresAt(expiresAt)
                                    .build();

                            return reservationRepo.save(toSave)
                                    .flatMap(res -> Flux.fromIterable(req.items())
                                            .flatMap(it -> reserveOne(res.getId(), it.sku(), it.qty()))
                                            .thenMany(Flux.fromIterable(req.items())
                                                    .map(it -> ReservationItem.builder()
//                                                            .id(UUID.randomUUID())
                                                            .reservationId(res.getId())
                                                            .sku(it.sku())
                                                            .qty(it.qty())
                                                            .build()))
                                            .as(reservationItemRepo::saveAll)
                                            .then(Mono.just(res)));
                        })
                ).retryWhen(Retry.fixedDelay(5, Duration.ofMillis(50))
                        .filter(ex -> ex instanceof OptimisticLockingFailureException))
                .flatMap(this::buildResponse)
                .onErrorResume(ex -> {
                    // Si algo falla, intenta compensar (liberar lo que se alcanzó a tocar)
                    // Nota: al estar en transacción, si la excepción ocurrió antes del commit, no hay nada que compensar.
                    // Si quieres una compensación más agresiva, puedes rastrear ítems reservados parcialmente.
                    return Mono.error(ex);
                });
    }

    private Mono<Void> reserveOne(UUID reservationId, String sku, int qty) {
        return inventoryRepo.findById(sku)
                .switchIfEmpty(Mono.error(new IllegalArgumentException("SKU not found: " + sku)))
                .flatMap(item -> {
                    if (item.getAvailable() < qty) {
                        return Mono.error(new IllegalStateException("Insufficient stock for " + sku));
                    }
                    item.setAvailable(item.getAvailable() - qty);
                    item.setReserved(item.getReserved() + qty);
                    return inventoryRepo.save(item).then();
                });
    }

    public Mono<Void> confirm(UUID reservationId) {
        return tx.transactional(
                reservationRepo.findById(reservationId)
                        .switchIfEmpty(Mono.error(new IllegalArgumentException("Reservation not found")))
                        .flatMap(res -> {
                            if (res.getStatus() != ReservationStatus.PENDING) return Mono.empty();
                            res.setStatus(ReservationStatus.CONFIRMED);
                            return reservationRepo.save(res)
                                    .then(reservationItemRepo.findByReservationId(reservationId).collectList())
                                    .then(); // No modificamos available aquí (ya se descontó en PENDING); solo bajamos reserved
                        })
        ).then(reservationItemRepo.findByReservationId(reservationId)
                .flatMap(ri -> inventoryRepo.findById(ri.getSku())
                        .flatMap(it -> {
                            it.setReserved(it.getReserved() - ri.getQty());
                            return inventoryRepo.save(it);
                        })).then());
    }

    public Mono<Void> cancel(UUID reservationId, ReservationStatus terminal) {
        // terminal = CANCELLED o EXPIRED
        return tx.transactional(
                reservationRepo.findById(reservationId)
                        .switchIfEmpty(Mono.error(new IllegalArgumentException("Reservation not found")))
                        .flatMap(res -> {
                            if (res.getStatus() != ReservationStatus.PENDING) return Mono.empty();
                            res.setStatus(terminal);
                            return reservationRepo.save(res)
                                    .then(reservationItemRepo.findByReservationId(reservationId)
                                            .flatMap(ri -> inventoryRepo.findById(ri.getSku())
                                                    .flatMap(it -> {
                                                        it.setAvailable(it.getAvailable() + ri.getQty());
                                                        it.setReserved(it.getReserved() - ri.getQty());
                                                        return inventoryRepo.save(it);
                                                    }))
                                            .then());
                        })
        );
    }

    public Mono<ReservationResponse> buildResponse(Reservation res) {
        return reservationItemRepo.findByReservationId(res.getId())
                .map(ri -> new ReservationResponse.Item(ri.getSku(), ri.getQty()))
                .collectList()
                .map(list -> new ReservationResponse(res.getId(), res.getStatus().name(), res.getExpiresAt(), list));
    }
}
