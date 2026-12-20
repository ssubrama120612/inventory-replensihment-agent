package com.inventory.core.dto.sales;

import com.inventory.core.entity.Sale;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SaleResponse(
        Long id,
        String saleReference,
        Long productId,
        String productName,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal totalAmount,
        LocalDateTime createdAt
) {
    public static SaleResponse from(Sale s) {
        return new SaleResponse(s.getId(), s.getSaleReference(), s.getProduct().getId(), s.getProduct().getName(),
                s.getQuantity(), s.getUnitPrice(), s.getTotalAmount(), s.getCreatedAt());
    }
}
