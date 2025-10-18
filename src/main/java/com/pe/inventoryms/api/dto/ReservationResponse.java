package com.pe.inventoryms.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReservationResponse(
        UUID reservationId,
        String status,
        Instant expiresAt,
        List<Item> items
) {
    public record Item(String sku, int qty) {}
}