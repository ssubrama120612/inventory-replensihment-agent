package com.inventory.common.dto.product;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/** The SKU is immutable and therefore cannot be updated. */
public record UpdateProductRequest(
        @NotBlank @Size(max = 200) String name,
        @Size(max = 1000) String description,
        @NotNull @DecimalMin(value = "0.00", inclusive = false) @Digits(integer = 10, fraction = 2) BigDecimal sellingPrice,
        @NotNull Boolean active
) {
}
