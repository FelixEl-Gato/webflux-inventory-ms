package com.pe.inventoryms.api.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public record ReserveRequest(
        @NotBlank String orderId,
        @NotNull @Size(min=1) List<Item> items,
        Integer ttlSeconds
) {
    public record Item(@NotBlank String sku, @Positive int qty) {}
}