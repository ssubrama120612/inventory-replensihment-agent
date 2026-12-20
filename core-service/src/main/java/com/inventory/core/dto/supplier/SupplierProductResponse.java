package com.inventory.core.dto.supplier;

import com.inventory.core.entity.SupplierProduct;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** What one supplier can currently offer for one product. */
public record SupplierProductResponse(
        Long supplierId,
        String supplierName,
        boolean supplierActive,
        Long productId,
        String productName,
        int availableQuantity,
        BigDecimal unitCost,
        int deliveryDays,
        LocalDateTime updatedAt
) {
    public static SupplierProductResponse from(SupplierProduct sp) {
        return new SupplierProductResponse(
                sp.getSupplier().getId(), sp.getSupplier().getName(), sp.getSupplier().isActive(),
                sp.getProduct().getId(), sp.getProduct().getName(),
                sp.getAvailableQuantity(), sp.getUnitCost(), sp.getDeliveryDays(), sp.getUpdatedAt());
    }
}
