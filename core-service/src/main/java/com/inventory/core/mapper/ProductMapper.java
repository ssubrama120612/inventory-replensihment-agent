package com.inventory.core.mapper;

import com.inventory.common.dto.product.ProductResponse;
import com.inventory.core.entity.Product;

public class ProductMapper {

    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getSku(), p.getName(), p.getDescription(),
                p.getSellingPrice(), p.isActive(), p.getCreatedAt(), p.getUpdatedAt());
    }
}
