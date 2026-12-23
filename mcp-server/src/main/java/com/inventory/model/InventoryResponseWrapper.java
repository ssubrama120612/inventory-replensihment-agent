package com.inventory.model;

import com.inventory.common.dto.inventory.InventoryResponse;

import java.util.List;

public record InventoryResponseWrapper (List<InventoryResponse> content){
}
