package com.inventory.core.mapper;

import com.inventory.common.dto.sales.SaleResponse;
import com.inventory.core.entity.Sale;

public class SalesMapper {

    public static SaleResponse from(Sale s) {
        return new SaleResponse(s.getId(), s.getSaleReference(), s.getProduct().getId(), s.getProduct().getName(),
                s.getQuantity(), s.getUnitPrice(), s.getTotalAmount(), s.getCreatedAt());
    }
}
