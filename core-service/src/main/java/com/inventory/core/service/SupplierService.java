package com.inventory.core.service;

import com.inventory.common.dto.common.PageResponse;
import com.inventory.common.dto.supplier.*;
import com.inventory.core.entity.Product;
import com.inventory.core.entity.Supplier;
import com.inventory.core.entity.SupplierProduct;
import com.inventory.core.enums.ErrorCode;
import com.inventory.core.exception.BusinessException;
import com.inventory.core.exception.ErrorDetails;
import com.inventory.core.exception.ResourceNotFoundException;
import com.inventory.core.mapper.SupplierMapper;
import com.inventory.core.repository.ProductRepository;
import com.inventory.core.repository.SupplierProductRepository;
import com.inventory.core.repository.SupplierRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class SupplierService {

    private static final Logger log = LoggerFactory.getLogger(SupplierService.class);

    private final SupplierRepository supplierRepository;
    private final SupplierProductRepository supplierProductRepository;
    private final ProductRepository productRepository;

    public SupplierService(SupplierRepository supplierRepository,
                           SupplierProductRepository supplierProductRepository,
                           ProductRepository productRepository) {
        this.supplierRepository = supplierRepository;
        this.supplierProductRepository = supplierProductRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public SupplierDetailResponse getSupplier(Long supplierId) {
        Supplier supplier = findSupplier(supplierId);
        List<SupplierProductResponse> products = supplierProductRepository.findBySupplierId(supplierId).stream()
                .map(SupplierMapper::from)
                .sorted(Comparator.comparing(SupplierProductResponse::productId))
                .toList();
        return new SupplierDetailResponse(supplier.getId(), supplier.getName(), supplier.isActive(),
                supplier.getCreatedAt(), products);
    }

    @Transactional(readOnly = true)
    public PageResponse<SupplierProductResponse> searchSuppliers(Long productId, Integer minQuantity,
                                                                 Integer maxDeliveryDays, boolean activeOnly,
                                                                 Pageable pageable) {
        if (productId != null && !productRepository.existsById(productId)) {
            throw new ResourceNotFoundException(ErrorCode.PRODUCT_NOT_FOUND,
                    "Product " + productId + " was not found.", ErrorDetails.of("productId", productId));
        }

        Specification<SupplierProduct> spec = (root, query, cb) -> cb.conjunction();
        if (activeOnly) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("supplier").get("active"), true));
        }
        if (productId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("product").get("id"), productId));
        }
        if (minQuantity != null) {
            int min = minQuantity;
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.<Integer>get("availableQuantity"), min));
        }
        if (maxDeliveryDays != null) {
            int max = maxDeliveryDays;
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.<Integer>get("deliveryDays"), max));
        }

        return PageResponse.of(supplierProductRepository.findAll(spec, pageable)
                .map(SupplierMapper::from));
    }

    @Transactional
    public SupplierResponse createSupplier(CreateSupplierRequest request) {
        String name = request.name().trim();
        if (supplierRepository.existsByNameIgnoreCase(name)) {
            throw BusinessException.conflict(ErrorCode.DUPLICATE_SUPPLIER_NAME,
                    "A supplier named '" + name + "' already exists.", ErrorDetails.of("name", name));
        }
        Supplier supplier = new Supplier();
        supplier.setName(name);
        supplier.setActive(request.active() == null || request.active());
        supplier = supplierRepository.save(supplier);
        log.info("Created supplier id={} name={}", supplier.getId(), supplier.getName());
        return SupplierMapper.from(supplier);
    }

    /**
     * Updates (or creates, when the link does not exist yet) the availability of a product at a supplier.
     */
    @Transactional
    public SupplierProductResponse updateAvailability(Long supplierId, Long productId,
                                                      UpdateSupplierAvailabilityRequest request) {
        Supplier supplier = findSupplier(supplierId);
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PRODUCT_NOT_FOUND,
                        "Product " + productId + " was not found.", ErrorDetails.of("productId", productId)));

        SupplierProduct sp = supplierProductRepository.findForUpdate(supplierId, productId).orElse(null);
        if (sp == null) {
            if (request.unitCost() == null || request.deliveryDays() == null) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                        "unitCost and deliveryDays are required when the supplier does not supply this product yet.",
                        ErrorDetails.of("supplierId", supplierId, "productId", productId));
            }
            sp = new SupplierProduct();
            sp.setSupplier(supplier);
            sp.setProduct(product);
        }

        sp.setAvailableQuantity(request.availableQuantity());
        if (request.unitCost() != null) {
            sp.setUnitCost(request.unitCost());
        }
        if (request.deliveryDays() != null) {
            sp.setDeliveryDays(request.deliveryDays());
        }
        sp = supplierProductRepository.saveAndFlush(sp);
        log.info("Supplier {} availability for product {} set to {}", supplierId, productId, sp.getAvailableQuantity());
        return SupplierMapper.from(sp);
    }

    private Supplier findSupplier(Long supplierId) {
        return supplierRepository.findById(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.SUPPLIER_NOT_FOUND,
                        "Supplier " + supplierId + " was not found.", ErrorDetails.of("supplierId", supplierId)));
    }
}
