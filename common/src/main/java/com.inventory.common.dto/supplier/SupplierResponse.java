package com.inventory.common.dto.supplier;

import java.time.LocalDateTime;

public record SupplierResponse(
        Long id,
        String name,
        boolean active,
        LocalDateTime createdAt
) {

}
