package com.inventory.common.dto.product;

import com.inventory.common.dto.AgentResponse;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        String description,
        BigDecimal sellingPrice,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) implements AgentResponse {

}
