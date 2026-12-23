package com.inventory.common.dto.purchase;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

/** Manager approval information supplied by the calling application. */
public record SubmitApprovalRequest(
        @Schema(description = "Who approved the purchase. Required to submit.", example = "jane.manager")
        @Size(max = 100) String approvedBy,
        @Schema(example = "Approved as proposed") @Size(max = 500) String approvalNote
) {
}
