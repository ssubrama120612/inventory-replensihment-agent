package com.inventory.core.dto.supplier;

import com.inventory.core.entity.Supplier;

import java.time.LocalDateTime;

public record SupplierResponse(
        Long id,
        String name,
        boolean active,
        LocalDateTime createdAt
) {
    public static SupplierResponse from(Supplier s) {
        return new SupplierResponse(s.getId(), s.getName(), s.isActive(), s.getCreatedAt());
    }
}
