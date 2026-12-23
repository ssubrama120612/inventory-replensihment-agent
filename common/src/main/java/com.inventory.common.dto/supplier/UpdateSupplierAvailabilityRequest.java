package com.inventory.common.dto.supplier;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record UpdateSupplierAvailabilityRequest(
        @NotNull @Min(0) Integer availableQuantity,
        @Schema(description = "Optional when the supplier already supplies the product; required when creating the link")
        @DecimalMin(value = "0.00", inclusive = false) @Digits(integer = 10, fraction = 2) BigDecimal unitCost,
        @Schema(description = "Optional when the supplier already supplies the product; required when creating the link")
        @Min(1) Integer deliveryDays
) {
}
