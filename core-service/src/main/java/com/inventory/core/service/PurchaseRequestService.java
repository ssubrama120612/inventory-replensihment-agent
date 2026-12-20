package com.inventory.core.service;

import com.inventory.core.dto.common.PageResponse;
import com.inventory.core.dto.inventory.InventoryResponse;
import com.inventory.core.dto.purchase.*;
import com.inventory.core.entity.Inventory;
import com.inventory.core.entity.Product;
import com.inventory.core.entity.PurchaseRequest;
import com.inventory.core.entity.Supplier;
import com.inventory.core.entity.SupplierProduct;
import com.inventory.core.enums.ErrorCode;
import com.inventory.core.enums.PurchaseStatus;
import com.inventory.core.exception.BusinessException;
import com.inventory.core.exception.ErrorDetails;
import com.inventory.core.exception.ResourceNotFoundException;
import com.inventory.core.repository.InventoryRepository;
import com.inventory.core.repository.ProductRepository;
import com.inventory.core.repository.PurchaseRequestRepository;
import com.inventory.core.repository.SupplierProductRepository;
import com.inventory.core.repository.SupplierRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Purchase request lifecycle:
 * DRAFT -> SUBMITTED (manager approval, reserves supplier stock) -> RECEIVED (adds warehouse stock)
 * DRAFT / SUBMITTED -> CANCELLED (a cancelled SUBMITTED request releases the supplier reservation)
 *
 * Lock order is always: purchase request row, then supplier_products / inventory row.
 */
@Service
public class PurchaseRequestService {

    private static final Logger log = LoggerFactory.getLogger(PurchaseRequestService.class);

    private final PurchaseRequestRepository purchaseRequestRepository;
    private final ProductRepository productRepository;
    private final SupplierRepository supplierRepository;
    private final SupplierProductRepository supplierProductRepository;
    private final InventoryRepository inventoryRepository;
    private final InventoryService inventoryService;

    public PurchaseRequestService(PurchaseRequestRepository purchaseRequestRepository,
                                  ProductRepository productRepository,
                                  SupplierRepository supplierRepository,
                                  SupplierProductRepository supplierProductRepository,
                                  InventoryRepository inventoryRepository,
                                  InventoryService inventoryService) {
        this.purchaseRequestRepository = purchaseRequestRepository;
        this.productRepository = productRepository;
        this.supplierRepository = supplierRepository;
        this.supplierProductRepository = supplierProductRepository;
        this.inventoryRepository = inventoryRepository;
        this.inventoryService = inventoryService;
    }

    // ------------------------------------------------------------------ queries

    @Transactional(readOnly = true)
    public PageResponse<PurchaseRequestResponse> list(Long productId, PurchaseStatus status, Pageable pageable) {
        Specification<PurchaseRequest> spec = (root, query, cb) -> cb.conjunction();
        if (productId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("product").get("id"), productId));
        }
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        return PageResponse.of(purchaseRequestRepository.findAll(spec, pageable).map(PurchaseRequestResponse::from));
    }

    @Transactional(readOnly = true)
    public PurchaseRequestResponse getById(Long requestId) {
        return PurchaseRequestResponse.from(findRequest(requestId));
    }

    // ------------------------------------------------------------------ draft

    /** Saves a purchase proposal as DRAFT. Never touches warehouse inventory or supplier availability. */
    @Transactional
    public PurchaseRequestResponse createDraft(CreatePurchaseDraftRequest request) {
        Product product = loadActiveProduct(request.productId());
        Supplier supplier = loadActiveSupplier(request.supplierId());
        SupplierProduct supplierProduct = loadSupplierProduct(supplier, product);
        int quantity = request.quantity();
        assertSupplierCanFulfil(supplierProduct, quantity, null);

        purchaseRequestRepository.findFirstByProductIdAndStatusIn(product.getId(), PurchaseStatus.OPEN_STATUSES)
                .ifPresent(existing -> {
                    throw duplicateRequest(existing);
                });

        PurchaseRequest pr = new PurchaseRequest();
        pr.setRequestReference(generateReference());
        pr.setProduct(product);
        pr.setReason(request.reason().trim());
        pr.setStatus(PurchaseStatus.DRAFT);
        applySupplierTerms(pr, supplierProduct, quantity);
        pr = purchaseRequestRepository.save(pr);

        log.info("Created purchase draft {} for product {} from supplier {}, quantity {}",
                pr.getRequestReference(), product.getId(), supplier.getId(), quantity);
        return PurchaseRequestResponse.from(pr);
    }

    /**
     * Updates a DRAFT. Omitted fields keep their value. Costs are always recalculated from the
     * supplier's current data, so an empty body refreshes the draft after a price change.
     */
    @Transactional
    public PurchaseRequestResponse updateDraft(Long requestId, UpdatePurchaseDraftRequest request) {
        PurchaseRequest pr = findRequestForUpdate(requestId);
        if (pr.getStatus() != PurchaseStatus.DRAFT) {
            throw invalidStatus(pr, null);
        }
        Product product = pr.getProduct();
        if (!product.isActive()) {
            throw productInactive(product);
        }

        Supplier supplier = request.supplierId() != null ? loadActiveSupplier(request.supplierId()) : pr.getSupplier();
        if (!supplier.isActive()) {
            throw supplierInactive(supplier);
        }
        int quantity = request.quantity() != null ? request.quantity() : pr.getQuantity();

        SupplierProduct supplierProduct = loadSupplierProduct(supplier, product);
        assertSupplierCanFulfil(supplierProduct, quantity, pr);

        pr.setSupplier(supplier);
        applySupplierTerms(pr, supplierProduct, quantity);
        if (request.reason() != null && !request.reason().isBlank()) {
            pr.setReason(request.reason().trim());
        }
        pr = purchaseRequestRepository.saveAndFlush(pr);

        log.info("Updated purchase draft {}", pr.getRequestReference());
        return PurchaseRequestResponse.from(pr);
    }

    // ------------------------------------------------------------------ submit

    /**
     * Manager approved the draft: revalidate everything against CURRENT data, reserve the supplier
     * quantity and move to SUBMITTED. Quantities and costs are never changed silently: if the approved
     * terms can no longer be met a 409 is returned and the request stays in DRAFT.
     */
    @Transactional
    public PurchaseRequestResponse submit(Long requestId, SubmitApprovalRequest approval) {
        PurchaseRequest pr = findRequestForUpdate(requestId);
        requireTransition(pr, PurchaseStatus.SUBMITTED);

        if (approval == null || approval.approvedBy() == null || approval.approvedBy().isBlank()) {
            throw BusinessException.badRequest(ErrorCode.PURCHASE_APPROVAL_REQUIRED,
                    "Manager approval information (approvedBy) is required to submit a purchase request.",
                    ErrorDetails.of("requestId", pr.getId(), "status", pr.getStatus()));
        }

        Product product = pr.getProduct();
        Supplier supplier = pr.getSupplier();
        if (!product.isActive()) {
            throw productInactive(product);
        }
        if (!supplier.isActive()) {
            throw supplierInactive(supplier);
        }

        purchaseRequestRepository
                .findFirstByProductIdAndStatusInAndIdNot(product.getId(), PurchaseStatus.OPEN_STATUSES, pr.getId())
                .ifPresent(existing -> {
                    throw duplicateRequest(existing);
                });

        // Lock the supplier row: two submissions can never reserve the same units twice.
        SupplierProduct supplierProduct = supplierProductRepository
                .findForUpdate(supplier.getId(), product.getId())
                .orElseThrow(() -> supplierProductNotFound(supplier, product));

        assertSupplierCanFulfil(supplierProduct, pr.getQuantity(), pr);

        BigDecimal currentTotal = supplierProduct.getUnitCost().multiply(BigDecimal.valueOf(pr.getQuantity()));
        if (supplierProduct.getUnitCost().compareTo(pr.getUnitCost()) != 0
                || currentTotal.compareTo(pr.getTotalCost()) != 0) {
            throw BusinessException.conflict(ErrorCode.PURCHASE_COST_CHANGED,
                    "The supplier's unit cost changed from " + pr.getUnitCost() + " to "
                            + supplierProduct.getUnitCost() + ". The draft stays unchanged; update it and obtain a new approval.",
                    ErrorDetails.of("requestId", pr.getId(),
                            "requestStatus", pr.getStatus(),
                            "productId", product.getId(),
                            "supplierId", supplier.getId(),
                            "quantity", pr.getQuantity(),
                            "approvedUnitCost", pr.getUnitCost(),
                            "currentUnitCost", supplierProduct.getUnitCost(),
                            "approvedTotalCost", pr.getTotalCost(),
                            "currentTotalCost", currentTotal));
        }

        // Reserve the quantity at the supplier, then submit.
        supplierProduct.setAvailableQuantity(supplierProduct.getAvailableQuantity() - pr.getQuantity());
        supplierProductRepository.saveAndFlush(supplierProduct);

        pr.setStatus(PurchaseStatus.SUBMITTED);
        pr.setApprovedBy(approval.approvedBy().trim());
        pr.setApprovalNote(approval.approvalNote());
        pr.setApprovedAt(LocalDateTime.now());
        pr = purchaseRequestRepository.saveAndFlush(pr);

        log.info("Purchase request {} submitted, approved by {}, reserved {} units from supplier {}",
                pr.getRequestReference(), pr.getApprovedBy(), pr.getQuantity(), supplier.getId());
        return PurchaseRequestResponse.from(pr);
    }

    // ------------------------------------------------------------------ receive

    /** Goods arrived: add the whole ordered quantity to warehouse stock. Only possible once. */
    @Transactional
    public ReceiptResponse receive(Long requestId) {
        PurchaseRequest pr = findRequestForUpdate(requestId);

        if (pr.getStatus() == PurchaseStatus.RECEIVED) {
            throw BusinessException.conflict(ErrorCode.PURCHASE_ALREADY_RECEIVED,
                    "Purchase request " + pr.getRequestReference() + " was already received. Inventory was not changed.",
                    ErrorDetails.of("requestId", pr.getId(), "receivedAt", pr.getReceivedAt()));
        }
        requireTransition(pr, PurchaseStatus.RECEIVED);

        Inventory inventory = inventoryService.getInventoryForUpdate(pr.getProduct().getId());
        inventory.setAvailableQuantity(inventory.getAvailableQuantity() + pr.getQuantity());
        inventory = inventoryRepository.saveAndFlush(inventory);

        pr.setStatus(PurchaseStatus.RECEIVED);
        pr.setReceivedAt(LocalDateTime.now());
        pr = purchaseRequestRepository.saveAndFlush(pr);

        log.info("Purchase request {} received, product {} stock is now {}",
                pr.getRequestReference(), pr.getProduct().getId(), inventory.getAvailableQuantity());
        return new ReceiptResponse(PurchaseRequestResponse.from(pr), inventoryService.toResponse(inventory));
    }

    // ------------------------------------------------------------------ cancel

    /** Cancels a DRAFT or SUBMITTED request. Cancelling a SUBMITTED request releases the supplier reservation. */
    @Transactional
    public PurchaseRequestResponse cancel(Long requestId, CancellationRequest request) {
        PurchaseRequest pr = findRequestForUpdate(requestId);
        requireTransition(pr, PurchaseStatus.CANCELLED);

        if (pr.getStatus() == PurchaseStatus.SUBMITTED) {
            SupplierProduct supplierProduct = supplierProductRepository
                    .findForUpdate(pr.getSupplier().getId(), pr.getProduct().getId()).orElse(null);
            if (supplierProduct != null) {
                supplierProduct.setAvailableQuantity(supplierProduct.getAvailableQuantity() + pr.getQuantity());
                supplierProductRepository.saveAndFlush(supplierProduct);
            } else {
                log.warn("Supplier product link missing while cancelling request {}", pr.getRequestReference());
            }
        }

        pr.setStatus(PurchaseStatus.CANCELLED);
        pr.setCancelledAt(LocalDateTime.now());
        if (request != null && request.reason() != null && !request.reason().isBlank()) {
            pr.setCancellationReason(request.reason().trim());
        }
        pr = purchaseRequestRepository.saveAndFlush(pr);

        log.info("Purchase request {} cancelled", pr.getRequestReference());
        return PurchaseRequestResponse.from(pr);
    }

    // ------------------------------------------------------------------ helpers

    private void applySupplierTerms(PurchaseRequest pr, SupplierProduct sp, int quantity) {
        pr.setSupplier(sp.getSupplier());
        pr.setQuantity(quantity);
        pr.setUnitCost(sp.getUnitCost());
        pr.setTotalCost(sp.getUnitCost().multiply(BigDecimal.valueOf(quantity)));
        pr.setDeliveryDays(sp.getDeliveryDays());
    }

    private void requireTransition(PurchaseRequest pr, PurchaseStatus next) {
        if (!pr.getStatus().canTransitionTo(next)) {
            throw invalidStatus(pr, next);
        }
    }

    private void assertSupplierCanFulfil(SupplierProduct sp, int quantity, PurchaseRequest request) {
        if (sp.getAvailableQuantity() < quantity) {
            String productName = sp.getProduct().getName();
            var details = ErrorDetails.of(
                    "productId", sp.getProduct().getId(),
                    "supplierId", sp.getSupplier().getId(),
                    "requestedQuantity", quantity,
                    "availableQuantity", sp.getAvailableQuantity());
            if (request != null) {
                details.put("requestId", request.getId());
                details.put("requestStatus", request.getStatus());
            }
            throw BusinessException.conflict(ErrorCode.INSUFFICIENT_SUPPLIER_QUANTITY,
                    sp.getSupplier().getName() + " has only " + sp.getAvailableQuantity() + " "
                            + productName + " available; requested " + quantity + ".",
                    details);
        }
    }

    private BusinessException duplicateRequest(PurchaseRequest existing) {
        return BusinessException.conflict(ErrorCode.DUPLICATE_PURCHASE_REQUEST,
                "An open purchase request (" + existing.getRequestReference() + ", status "
                        + existing.getStatus() + ") already exists for this product.",
                ErrorDetails.of("productId", existing.getProduct().getId(),
                        "existingRequestId", existing.getId(),
                        "existingRequestReference", existing.getRequestReference(),
                        "existingStatus", existing.getStatus()));
    }

    private BusinessException invalidStatus(PurchaseRequest pr, PurchaseStatus requested) {
        String message = requested == null
                ? "Purchase request " + pr.getRequestReference() + " is " + pr.getStatus() + " and cannot be edited."
                : "Purchase request " + pr.getRequestReference() + " is " + pr.getStatus()
                + " and cannot move to " + requested + ".";
        return BusinessException.conflict(ErrorCode.INVALID_PURCHASE_STATUS, message,
                ErrorDetails.of("requestId", pr.getId(),
                        "currentStatus", pr.getStatus(),
                        "requestedStatus", requested,
                        "allowedTransitions", pr.getStatus().allowedNext()));
    }

    private BusinessException productInactive(Product product) {
        return BusinessException.conflict(ErrorCode.PRODUCT_INACTIVE,
                "Product " + product.getName() + " is not active.", ErrorDetails.of("productId", product.getId()));
    }

    private BusinessException supplierInactive(Supplier supplier) {
        return BusinessException.conflict(ErrorCode.SUPPLIER_INACTIVE,
                supplier.getName() + " is not active.", ErrorDetails.of("supplierId", supplier.getId()));
    }

    private ResourceNotFoundException supplierProductNotFound(Supplier supplier, Product product) {
        return new ResourceNotFoundException(ErrorCode.SUPPLIER_PRODUCT_NOT_FOUND,
                supplier.getName() + " does not supply " + product.getName() + ".",
                ErrorDetails.of("supplierId", supplier.getId(), "productId", product.getId()));
    }

    private Product loadActiveProduct(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.PRODUCT_NOT_FOUND,
                        "Product " + productId + " was not found.", ErrorDetails.of("productId", productId)));
        if (!product.isActive()) {
            throw productInactive(product);
        }
        return product;
    }

    private Supplier loadActiveSupplier(Long supplierId) {
        Supplier supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.SUPPLIER_NOT_FOUND,
                        "Supplier " + supplierId + " was not found.", ErrorDetails.of("supplierId", supplierId)));
        if (!supplier.isActive()) {
            throw supplierInactive(supplier);
        }
        return supplier;
    }

    private SupplierProduct loadSupplierProduct(Supplier supplier, Product product) {
        return supplierProductRepository.findBySupplierIdAndProductId(supplier.getId(), product.getId())
                .orElseThrow(() -> supplierProductNotFound(supplier, product));
    }

    private PurchaseRequest findRequest(Long requestId) {
        return purchaseRequestRepository.findById(requestId).orElseThrow(() -> requestNotFound(requestId));
    }

    private PurchaseRequest findRequestForUpdate(Long requestId) {
        return purchaseRequestRepository.findByIdForUpdate(requestId).orElseThrow(() -> requestNotFound(requestId));
    }

    private ResourceNotFoundException requestNotFound(Long requestId) {
        return new ResourceNotFoundException(ErrorCode.PURCHASE_REQUEST_NOT_FOUND,
                "Purchase request " + requestId + " was not found.", ErrorDetails.of("requestId", requestId));
    }

    private String generateReference() {
        return "PR-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
