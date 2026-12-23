package com.inventory.common.dto.sales;

import java.math.BigDecimal;

public record SalesSummaryResponse(
        Long productId,
        String productName,
        int periodDays,
        long totalUnitsSold,
        BigDecimal totalSalesAmount,
        BigDecimal averageUnitsPerDay
) {
}
