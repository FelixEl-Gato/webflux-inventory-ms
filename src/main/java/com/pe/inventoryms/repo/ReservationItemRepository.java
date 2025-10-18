package com.pe.inventoryms.repo;

import com.pe.inventoryms.domain.ReservationItem;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import java.util.UUID;

public interface ReservationItemRepository extends ReactiveCrudRepository<ReservationItem, UUID> {
    Flux<ReservationItem> findByReservationId(UUID reservationId);
}
