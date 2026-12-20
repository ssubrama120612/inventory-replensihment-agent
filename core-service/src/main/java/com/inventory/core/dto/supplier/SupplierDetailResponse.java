package com.inventory.core.dto.supplier;

import java.time.LocalDateTime;
import java.util.List;

public record SupplierDetailResponse(
        Long id,
        String name,
        boolean active,
        LocalDateTime createdAt,
        List<SupplierProductResponse> products
) {
}
