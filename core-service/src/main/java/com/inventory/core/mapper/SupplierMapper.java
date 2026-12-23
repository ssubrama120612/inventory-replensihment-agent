package com.inventory.core.mapper;

import com.inventory.common.dto.supplier.SupplierProductResponse;
import com.inventory.common.dto.supplier.SupplierResponse;
import com.inventory.core.entity.Supplier;
import com.inventory.core.entity.SupplierProduct;

public class SupplierMapper {

    public static SupplierProductResponse from(SupplierProduct sp) {
        return new SupplierProductResponse(
                sp.getSupplier().getId(), sp.getSupplier().getName(), sp.getSupplier().isActive(),
                sp.getProduct().getId(), sp.getProduct().getName(),
                sp.getAvailableQuantity(), sp.getUnitCost(), sp.getDeliveryDays(), sp.getUpdatedAt());
    }

    public static SupplierResponse from(Supplier s) {
        return new SupplierResponse(s.getId(), s.getName(), s.isActive(), s.getCreatedAt());
    }
}
