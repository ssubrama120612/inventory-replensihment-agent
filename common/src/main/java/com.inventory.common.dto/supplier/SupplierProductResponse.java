package com.inventory.common.dto.supplier;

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
}
