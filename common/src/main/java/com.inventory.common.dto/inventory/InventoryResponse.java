package com.inventory.common.dto.inventory;

import com.inventory.common.dto.AgentResponse;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record InventoryResponse(
        Long productId,
        String productSku,
        String productName,
        Integer availableQuantity,
        Integer minimumStockLevel,
        @Schema(description = "true when availableQuantity < minimumStockLevel") boolean replenishmentRequired,
        LocalDateTime updatedAt
) implements AgentResponse {
}
