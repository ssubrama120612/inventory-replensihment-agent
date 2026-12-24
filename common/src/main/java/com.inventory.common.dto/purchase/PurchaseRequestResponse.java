package com.inventory.common.dto.purchase;

import com.inventory.common.dto.AgentResponse;
import com.inventory.common.enums.PurchaseStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PurchaseRequestResponse(
        Long id,
        String requestReference,
        ProductSummary product,
        SupplierSummary supplier,
        int quantity,
        BigDecimal unitCost,
        BigDecimal totalCost,
        int deliveryDays,
        PurchaseStatus status,
        String reason,
        String approvedBy,
        String approvalNote,
        LocalDateTime createdAt,
        LocalDateTime approvedAt,
        LocalDateTime receivedAt,
        LocalDateTime cancelledAt,
        String cancellationReason,
        LocalDateTime updatedAt
) implements AgentResponse {
    public record ProductSummary(Long id, String sku, String name) {
    }

    public record SupplierSummary(Long id, String name) {
    }
}
