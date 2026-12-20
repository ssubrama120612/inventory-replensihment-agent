package com.inventory.core.dto.purchase;

import com.inventory.core.dto.inventory.InventoryResponse;

public record ReceiptResponse(
        PurchaseRequestResponse purchaseRequest,
        InventoryResponse inventory
) {
}
