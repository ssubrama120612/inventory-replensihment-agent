package com.inventory.core.dto.purchase;

import com.inventory.core.entity.PurchaseRequest;
import com.inventory.core.enums.PurchaseStatus;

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
) {
    public record ProductSummary(Long id, String sku, String name) {
    }

    public record SupplierSummary(Long id, String name) {
    }

    public static PurchaseRequestResponse from(PurchaseRequest pr) {
        return new PurchaseRequestResponse(
                pr.getId(), pr.getRequestReference(),
                new ProductSummary(pr.getProduct().getId(), pr.getProduct().getSku(), pr.getProduct().getName()),
                new SupplierSummary(pr.getSupplier().getId(), pr.getSupplier().getName()),
                pr.getQuantity(), pr.getUnitCost(), pr.getTotalCost(), pr.getDeliveryDays(),
                pr.getStatus(), pr.getReason(), pr.getApprovedBy(), pr.getApprovalNote(),
                pr.getCreatedAt(), pr.getApprovedAt(), pr.getReceivedAt(), pr.getCancelledAt(),
                pr.getCancellationReason(), pr.getUpdatedAt());
    }
}
