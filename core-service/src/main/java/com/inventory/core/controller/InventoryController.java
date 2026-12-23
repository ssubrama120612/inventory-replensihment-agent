package com.inventory.core.controller;

import com.inventory.common.dto.common.PageResponse;
import com.inventory.common.dto.inventory.InventoryResponse;
import com.inventory.common.dto.inventory.UpdateMinimumStockRequest;
import com.inventory.core.exception.ErrorResponse;
import com.inventory.core.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/inventory")
@Tag(name = "Inventory", description = "Warehouse stock levels")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    @Operation(summary = "List all inventory", description = "Stock, minimum level and replenishment flag for every product.")
    public PageResponse<InventoryResponse> listInventory(
            @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return inventoryService.listAll(pageable);
    }

    @GetMapping("/low-stock")
    @Operation(summary = "List products below minimum stock",
            description = "Active products where availableQuantity < minimumStockLevel. Read only, never changes data.")
    public PageResponse<InventoryResponse> listLowStock(
            @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return inventoryService.listLowStock(pageable);
    }

    @GetMapping("/{productId}")
    @Operation(summary = "Get inventory for a product")
    @ApiResponse(responseCode = "404", description = "PRODUCT_NOT_FOUND or INVENTORY_NOT_FOUND",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public InventoryResponse getInventory(@PathVariable Long productId) {
        return inventoryService.getByProductId(productId);
    }

    @PutMapping("/{productId}/minimum-stock")
    @Operation(summary = "Update the minimum stock level", description = "Changes the replenishment threshold of a product.")
    @ApiResponse(responseCode = "404", description = "PRODUCT_NOT_FOUND or INVENTORY_NOT_FOUND",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public InventoryResponse updateMinimumStock(@PathVariable Long productId,
                                                @Valid @RequestBody UpdateMinimumStockRequest request) {
        return inventoryService.updateMinimumStock(productId, request.minimumStockLevel());
    }
}
