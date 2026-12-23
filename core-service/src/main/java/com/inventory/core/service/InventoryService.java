package com.inventory.core.service;

import com.inventory.common.dto.common.PageResponse;
import com.inventory.common.dto.inventory.InventoryResponse;
import com.inventory.core.entity.Inventory;
import com.inventory.core.entity.Product;
import com.inventory.core.enums.ErrorCode;
import com.inventory.core.exception.ErrorDetails;
import com.inventory.core.exception.ResourceNotFoundException;
import com.inventory.core.repository.InventoryRepository;
import com.inventory.core.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final InventoryRepository inventoryRepository;
    private final ProductRepository productRepository;

    public InventoryService(InventoryRepository inventoryRepository, ProductRepository productRepository) {
        this.inventoryRepository = inventoryRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<InventoryResponse> listAll(Pageable pageable) {
        return PageResponse.of(inventoryRepository.findAll(pageable).map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public InventoryResponse getByProductId(Long productId) {
        return toResponse(getInventory(productId));
    }

    @Transactional(readOnly = true)
    public PageResponse<InventoryResponse> listLowStock(Pageable pageable) {
        return PageResponse.of(inventoryRepository.findLowStock(pageable).map(this::toResponse));
    }

    @Transactional
    public InventoryResponse updateMinimumStock(Long productId, int minimumStockLevel) {
        Inventory inventory = getInventoryForUpdate(productId);
        inventory.setMinimumStockLevel(minimumStockLevel);
        inventory = inventoryRepository.saveAndFlush(inventory);
        log.info("Minimum stock level of product {} set to {}", productId, minimumStockLevel);
        return toResponse(inventory);
    }

    /** Business rule: replenishment is required when availableQuantity &lt; minimumStockLevel. */
    public boolean isReplenishmentRequired(Inventory inventory) {
        return inventory.getAvailableQuantity() < inventory.getMinimumStockLevel();
    }

    public InventoryResponse toResponse(Inventory inventory) {
        Product product = inventory.getProduct();
        return new InventoryResponse(product.getId(), product.getSku(), product.getName(),
                inventory.getAvailableQuantity(), inventory.getMinimumStockLevel(),
                isReplenishmentRequired(inventory), inventory.getUpdatedAt());
    }

    /** Plain read. */
    public Inventory getInventory(Long productId) {
        return inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> notFound(productId));
    }

    /** Reads with a pessimistic lock. Must be called inside a transaction. */
    public Inventory getInventoryForUpdate(Long productId) {
        return inventoryRepository.findByProductIdForUpdate(productId)
                .orElseThrow(() -> notFound(productId));
    }

    private ResourceNotFoundException notFound(Long productId) {
        if (!productRepository.existsById(productId)) {
            return new ResourceNotFoundException(ErrorCode.PRODUCT_NOT_FOUND,
                    "Product " + productId + " was not found.", ErrorDetails.of("productId", productId));
        }
        return new ResourceNotFoundException(ErrorCode.INVENTORY_NOT_FOUND,
                "No inventory record exists for product " + productId + ".", ErrorDetails.of("productId", productId));
    }
}
