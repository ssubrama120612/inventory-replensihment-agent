package com.inventory.common.dto.sales;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CreateSaleResponse(
        Long saleId,
        String saleReference,
        Long productId,
        String productName,
        int soldQuantity,
        BigDecimal unitPrice,
        BigDecimal totalAmount,
        @Schema(description = "Stock currently available after the sale") int remainingStock,
        int minimumStockLevel,
        boolean replenishmentRequired,
        LocalDateTime saleTimestamp,
        @Schema(description = "true when this sale reference was already processed; inventory was NOT deducted again")
        boolean replayed
) {
}
