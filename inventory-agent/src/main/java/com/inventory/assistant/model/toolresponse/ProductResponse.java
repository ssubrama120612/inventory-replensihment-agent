package com.inventory.assistant.model.toolresponse;

import com.inventory.assistant.model.agentresponse.AgentResponse;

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
