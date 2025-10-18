package com.pe.inventoryms.repo;

import com.pe.inventoryms.domain.InventoryItem;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;

public interface InventoryItemRepository extends ReactiveCrudRepository<InventoryItem, String> {
    Mono<InventoryItem> findBySku(String sku);
}
