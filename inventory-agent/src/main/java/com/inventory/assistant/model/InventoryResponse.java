package com.inventory.assistant.model;

import java.time.LocalDateTime;

public record InventoryResponse(
        Long productId,
        String productSku,
        String productName,
        int availableQuantity,
        int minimumStockLevel,
        LocalDateTime updatedAt
) implements AgentResponse {
}
