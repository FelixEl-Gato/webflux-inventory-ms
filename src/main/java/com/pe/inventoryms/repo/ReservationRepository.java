package com.pe.inventoryms.repo;

import com.pe.inventoryms.domain.Reservation;
import com.pe.inventoryms.domain.ReservationStatus;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.time.Instant;
import java.util.UUID;

public interface ReservationRepository extends ReactiveCrudRepository<Reservation, UUID> {
    Mono<Reservation> findByIdempotencyKey(String idempotencyKey);
    Flux<Reservation> findByStatusAndExpiresAtBefore(ReservationStatus status, Instant before);
}
