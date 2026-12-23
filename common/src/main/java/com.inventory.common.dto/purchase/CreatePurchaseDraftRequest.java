package com.inventory.common.dto.purchase;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record CreatePurchaseDraftRequest(
        @Schema(example = "1") @NotNull Long productId,
        @Schema(example = "1") @NotNull Long supplierId,
        @Schema(example = "80") @NotNull @Min(1) Integer quantity,
        @Schema(example = "Keyboard stock is below the minimum level") @NotBlank @Size(max = 500) String reason
) {
}
