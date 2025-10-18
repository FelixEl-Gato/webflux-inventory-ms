package com.pe.inventoryms.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

@Table("reservations")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Reservation {
    @Id
    private UUID id;
    private String orderId;
    private ReservationStatus status;
    private String idempotencyKey;
    private Instant expiresAt;
}
