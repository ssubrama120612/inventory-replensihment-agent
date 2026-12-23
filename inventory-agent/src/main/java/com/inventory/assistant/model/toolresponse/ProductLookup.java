package com.inventory.assistant.model.toolresponse;

import com.inventory.common.dto.product.ProductResponse;

import java.util.List;

public record ProductLookup(List<ProductResponse> products) {
}
