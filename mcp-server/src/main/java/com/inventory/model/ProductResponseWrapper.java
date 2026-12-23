package com.inventory.model;

import com.inventory.common.dto.product.ProductResponse;

import java.util.List;

public record ProductResponseWrapper(List<ProductResponse> content) {
}
