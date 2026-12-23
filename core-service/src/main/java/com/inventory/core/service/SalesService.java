package com.inventory.core.service;

import com.inventory.common.dto.common.PageResponse;
import com.inventory.common.dto.sales.CreateSaleRequest;
import com.inventory.common.dto.sales.CreateSaleResponse;
import com.inventory.common.dto.sales.SaleResponse;
import com.inventory.common.dto.sales.SalesSummaryResponse;
import com.inventory.core.entity.Inventory;
import com.inventory.core.entity.Product;
import com.inventory.core.entity.Sale;
import com.inventory.core.enums.ErrorCode;
import com.inventory.core.exception.BusinessException;
import com.inventory.core.exception.ErrorDetails;
import com.inventory.core.exception.ResourceNotFoundException;
import com.inventory.core.mapper.SalesMapper;
import com.inventory.core.repository.InventoryRepository;
import com.inventory.core.repository.ProductRepository;
import com.inventory.core.repository.SalesRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class SalesService {

    private static final Logger log = LoggerFactory.getLogger(SalesService.class);

    private final SalesRepository salesRepository;
    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final InventoryService inventoryService;

    public SalesService(SalesRepository salesRepository, ProductRepository productRepository,
                        InventoryRepository inventoryRepository, InventoryService inventoryService) {
        this.salesRepository = salesRepository;
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.inventoryService = inventoryService;
    }

    /**
     * Creates a sale and reduces stock in ONE transaction.
     * The inventory row is locked first (SELECT ... FOR UPDATE), so concurrent sales of the same product
     * are processed one after another and can never push stock below zero.
     * The sale reference makes retries safe (idempotency).
     */
    @Transactional
    public CreateSaleResponse createSale(CreateSaleRequest request) {
        String reference = request.saleReference().trim();
        int quantity = request.quantity();

        Product product = findProduct(request.productId());
        Inventory inventory = inventoryService.getInventoryForUpdate(product.getId());

        // Idempotency: the same reference must never deduct stock twice.
        Optional<Sale> existing = salesRepository.findBySaleReference(reference);
        if (existing.isPresent()) {
            Sale sale = existing.get();
            boolean identical = sale.getProduct().getId().equals(product.getId()) && sale.getQuantity() == quantity;
            if (!identical) {
                throw BusinessException.conflict(ErrorCode.SALE_REFERENCE_CONFLICT,
                        "Sale reference " + reference + " was already used for a different sale.",
                        ErrorDetails.of("saleReference", reference,
                                "existingProductId", sale.getProduct().getId(),
                                "existingQuantity", sale.getQuantity(),
                                "requestedProductId", product.getId(),
                                "requestedQuantity", quantity));
            }
            log.info("Sale reference {} already processed, returning the existing result", reference);
            return toCreateResponse(sale, product, inventory, true);
        }

        if (!product.isActive()) {
            throw BusinessException.conflict(ErrorCode.PRODUCT_INACTIVE,
                    "Product " + product.getName() + " is not active and cannot be sold.",
                    ErrorDetails.of("productId", product.getId()));
        }

        if (inventory.getAvailableQuantity() < quantity) {
            throw BusinessException.conflict(ErrorCode.INSUFFICIENT_STOCK,
                    "Only " + inventory.getAvailableQuantity() + " units of " + product.getName()
                            + " are available; requested " + quantity + ".",
                    ErrorDetails.of("productId", product.getId(),
                            "requestedQuantity", quantity,
                            "availableQuantity", inventory.getAvailableQuantity()));
        }

        Sale sale = new Sale();
        sale.setSaleReference(reference);
        sale.setProduct(product);
        sale.setQuantity(quantity);
        sale.setUnitPrice(product.getSellingPrice());                       // price comes from the server
        sale.setTotalAmount(product.getSellingPrice().multiply(BigDecimal.valueOf(quantity)));
        sale = salesRepository.save(sale);

        inventory.setAvailableQuantity(inventory.getAvailableQuantity() - quantity);
        inventory = inventoryRepository.saveAndFlush(inventory);

        log.info("Sale {} created: product={} quantity={} remainingStock={}",
                reference, product.getId(), quantity, inventory.getAvailableQuantity());
        return toCreateResponse(sale, product, inventory, false);
    }

    @Transactional(readOnly = true)
    public PageResponse<SaleResponse> listSales(Long productId, Integer days, Pageable pageable) {
        if (productId != null) {
            findProduct(productId);
        }
        Specification<Sale> spec = (root, query, cb) -> cb.conjunction();
        if (productId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("product").get("id"), productId));
        }
        if (days != null) {
            LocalDateTime since = LocalDateTime.now().minusDays(days);
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.<LocalDateTime>get("createdAt"), since));
        }
        return PageResponse.of(salesRepository.findAll(spec, pageable).map(SalesMapper::from));
    }

    @Transactional(readOnly = true)
    public SaleResponse getSale(Long saleId) {
        return salesRepository.findById(saleId)
                .map(SalesMapper::from)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.SALE_NOT_FOUND,
                        "Sale " + saleId + " was not found.", ErrorDetails.of("saleId", saleId)));
    }

    @Transactional(readOnly = true)
    public SalesSummaryResponse getSummary(Long productId, int days) {
        Product product = findProduct(productId);
        LocalDateTime since = LocalDateTime.now().minusDays(days);

        Long units = salesRepository.sumQuantitySince(productId, since);
        BigDecimal amount = salesRepository.sumAmountSince(productId, since);

        long totalUnits = units == null ? 0L : units;
        BigDecimal totalAmount = amount == null ? BigDecimal.ZERO.setScale(2) : amount;
        BigDecimal averagePerDay = BigDecimal.valueOf(totalUnits)
                .divide(BigDecimal.valueOf(days), 2, RoundingMode.HALF_UP);

        return new SalesSummaryResponse(product.getId(), product.getName(), days, totalUnits, totalAmount, averagePerDay);
    }

    private CreateSaleResponse toCreateResponse(Sale sale, Product product, Inventory inventory, boolean replayed) {
        return new CreateSaleResponse(sale.getId(), sale.getSaleReference(), product.getId(), product.getName(),
                sale.getQuantity(), sale.getUnitPrice(), sale.getTotalAmount(),
                inventory.getAvailableQuantity(), inventory.getMinimumStockLevel(),
                inventoryService.isReplenishmentRequired(inventory), sale.getCreatedAt(), replayed);
    }

    private Product findProduct(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PRODUCT_NOT_FOUND,
                        "Product " + productId + " was not found.", ErrorDetails.of("productId", productId)));
    }
}
