package com.inventory.common.dto.purchase;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * All fields are optional; omitted fields keep their current value.
 * Unit cost, total cost and delivery days are always recalculated from the supplier's current data,
 * so an empty body simply refreshes the draft.
 */
public record UpdatePurchaseDraftRequest(
        @Schema(description = "Switch to another supplier of the same product") Long supplierId,
        @Min(1) Integer quantity,
        @Size(max = 500) String reason
) {
}
