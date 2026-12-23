package com.inventory.common.dto.inventory;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateMinimumStockRequest(
        @NotNull @Min(0) Integer minimumStockLevel
) {
}
