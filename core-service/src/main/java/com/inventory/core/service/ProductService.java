package com.inventory.core.service;

import com.inventory.common.dto.common.PageResponse;
import com.inventory.common.dto.product.CreateProductRequest;
import com.inventory.common.dto.product.ProductResponse;
import com.inventory.common.dto.product.UpdateProductRequest;
import com.inventory.core.entity.Inventory;
import com.inventory.core.entity.Product;
import com.inventory.core.enums.ErrorCode;
import com.inventory.core.exception.BusinessException;
import com.inventory.core.exception.ErrorDetails;
import com.inventory.core.exception.ResourceNotFoundException;
import com.inventory.core.mapper.ProductMapper;
import com.inventory.core.repository.InventoryRepository;
import com.inventory.core.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;

    public ProductService(ProductRepository productRepository, InventoryRepository inventoryRepository) {
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> search(String name, Boolean active, Pageable pageable) {
        Specification<Product> spec = (root, query, cb) -> cb.conjunction();
        if (name != null && !name.isBlank()) {
            String pattern = "%" + name.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(root.get("name")), pattern));
        }
        if (active != null) {
            boolean activeValue = active;
            spec = spec.and((root, query, cb) -> cb.equal(root.get("active"), activeValue));
        }
        return PageResponse.of(productRepository.findAll(spec, pageable).map(ProductMapper::from));
    }

    @Transactional(readOnly = true)
    public ProductResponse getById(Long productId) {
        return ProductMapper.from(findProduct(productId));
    }

    @Transactional
    public ProductResponse create(CreateProductRequest request) {
        String sku = request.sku().trim().toUpperCase();
        if (productRepository.existsBySku(sku)) {
            throw BusinessException.conflict(ErrorCode.DUPLICATE_SKU,
                    "A product with SKU " + sku + " already exists.", ErrorDetails.of("sku", sku));
        }

        Product product = new Product();
        product.setSku(sku);
        product.setName(request.name().trim());
        product.setDescription(request.description());
        product.setSellingPrice(request.sellingPrice());
        product.setActive(request.active() == null || request.active());
        product = productRepository.save(product);

        // Every product has exactly one inventory record.
        Inventory inventory = new Inventory();
        inventory.setProduct(product);
        inventory.setAvailableQuantity(request.initialQuantity() == null ? 0 : request.initialQuantity());
        inventory.setMinimumStockLevel(request.minimumStockLevel() == null ? 0 : request.minimumStockLevel());
        inventoryRepository.save(inventory);

        log.info("Created product id={} sku={}", product.getId(), product.getSku());
        return ProductMapper.from(product);
    }

    @Transactional
    public ProductResponse update(Long productId, UpdateProductRequest request) {
        Product product = findProduct(productId);
        product.setName(request.name().trim());
        product.setDescription(request.description());
        product.setSellingPrice(request.sellingPrice());
        product.setActive(request.active());
        product = productRepository.saveAndFlush(product);
        log.info("Updated product id={}", productId);
        return ProductMapper.from(product);
    }

    private Product findProduct(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PRODUCT_NOT_FOUND,
                        "Product " + productId + " was not found.", ErrorDetails.of("productId", productId)));
    }
}
