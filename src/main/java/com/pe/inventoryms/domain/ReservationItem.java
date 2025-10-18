package com.pe.inventoryms.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.util.UUID;

@Table("reservation_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ReservationItem {
    @Id
    private UUID id;
    private UUID reservationId;
    private String sku;
    private Integer qty;
}