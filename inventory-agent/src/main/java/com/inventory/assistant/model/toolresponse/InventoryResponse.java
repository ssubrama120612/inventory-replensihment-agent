package com.inventory.assistant.model.toolresponse;

import com.inventory.assistant.model.agentresponse.AgentResponse;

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
