package com.inventory.common.dto.supplier;

import com.inventory.common.dto.AgentResponse;

import java.time.LocalDateTime;

public record SupplierResponse(
        Long id,
        String name,
        boolean active,
        LocalDateTime createdAt
) implements AgentResponse {

}
