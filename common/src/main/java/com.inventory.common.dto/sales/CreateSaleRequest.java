package com.inventory.common.dto.sales;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record CreateSaleRequest(
        @Schema(example = "1") @NotNull Long productId,
        @Schema(example = "30") @NotNull @Min(1) Integer quantity,
        @Schema(description = "Caller supplied unique reference, used to make retries safe", example = "SALE-2026-0001")
        @NotBlank @Size(max = 100) String saleReference
) {
}
