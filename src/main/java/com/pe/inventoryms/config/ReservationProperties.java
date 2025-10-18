package com.pe.inventoryms.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "reservations")
public record ReservationProperties(
        int ttlDefaultSeconds,
        int expireScanSeconds
) {}