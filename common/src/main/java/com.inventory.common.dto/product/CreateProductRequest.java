package com.inventory.common.dto.product;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CreateProductRequest(
        @Schema(example = "KB002") @NotBlank @Size(max = 50) String sku,
        @Schema(example = "Gaming Keyboard") @NotBlank @Size(max = 200) String name,
        @Size(max = 1000) String description,
        @Schema(example = "2200.00") @NotNull @DecimalMin(value = "0.00", inclusive = false) @Digits(integer = 10, fraction = 2) BigDecimal sellingPrice,
        @Schema(description = "Defaults to true") Boolean active,
        @Schema(description = "Opening stock, defaults to 0") @Min(0) Integer initialQuantity,
        @Schema(description = "Replenishment threshold, defaults to 0") @Min(0) Integer minimumStockLevel
) {
}
