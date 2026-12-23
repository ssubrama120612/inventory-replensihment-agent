package com.inventory.common.dto.purchase;

import com.inventory.common.dto.inventory.InventoryResponse;

public record ReceiptResponse(
        PurchaseRequestResponse purchaseRequest,
        InventoryResponse inventory
) {
}
