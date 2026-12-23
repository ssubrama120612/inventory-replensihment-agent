package com.inventory.core.mapper;

import com.inventory.common.dto.purchase.PurchaseRequestResponse;
import com.inventory.core.entity.PurchaseRequest;

public class PurchaseMapper {

    public static PurchaseRequestResponse from(PurchaseRequest pr) {
        return new PurchaseRequestResponse(
                pr.getId(), pr.getRequestReference(),
                new PurchaseRequestResponse.ProductSummary(pr.getProduct().getId(), pr.getProduct().getSku(), pr.getProduct().getName()),
                new PurchaseRequestResponse.SupplierSummary(pr.getSupplier().getId(), pr.getSupplier().getName()),
                pr.getQuantity(), pr.getUnitCost(), pr.getTotalCost(), pr.getDeliveryDays(),
                pr.getStatus(), pr.getReason(), pr.getApprovedBy(), pr.getApprovalNote(),
                pr.getCreatedAt(), pr.getApprovedAt(), pr.getReceivedAt(), pr.getCancelledAt(),
                pr.getCancellationReason(), pr.getUpdatedAt());
    }
}
