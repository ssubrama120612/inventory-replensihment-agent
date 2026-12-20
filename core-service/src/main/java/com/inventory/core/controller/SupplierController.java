package com.inventory.core.controller;

import com.inventory.core.dto.common.PageResponse;
import com.inventory.core.dto.supplier.CreateSupplierRequest;
import com.inventory.core.dto.supplier.SupplierDetailResponse;
import com.inventory.core.dto.supplier.SupplierProductResponse;
import com.inventory.core.dto.supplier.SupplierResponse;
import com.inventory.core.dto.supplier.UpdateSupplierAvailabilityRequest;
import com.inventory.core.enums.ErrorCode;
import com.inventory.core.exception.BusinessException;
import com.inventory.core.exception.ErrorDetails;
import com.inventory.core.exception.ErrorResponse;
import com.inventory.core.service.SupplierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/suppliers")
@Tag(name = "Suppliers", description = "Suppliers and their product availability")
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @GetMapping
    @Operation(summary = "Search supplier offers",
            description = """
                Always returns a page of SupplierProductResponse: supplier, product, availableQuantity, unitCost and deliveryDays. \
                All filters are optional and can be combined: productId, minQuantity, maxDeliveryDays. \
                By default only ACTIVE suppliers are returned (set activeOnly=false to include inactive ones). \
                The service does not pick a supplier; it only returns the facts needed to decide.""")
    public PageResponse<SupplierProductResponse> listSuppliers(
            @RequestParam(name = "productId", required = false) Long productId,
            @RequestParam(name = "minQuantity", required = false) @Min(0) Integer minQuantity,
            @RequestParam(name = "maxDeliveryDays", required = false) @Min(1) Integer maxDeliveryDays,
            @RequestParam(name = "activeOnly", defaultValue = "true") boolean activeOnly,
            @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return supplierService.searchSuppliers(productId, minQuantity, maxDeliveryDays, activeOnly, pageable);
    }

    @GetMapping("/{supplierId}")
    @Operation(summary = "Get supplier details", description = "Supplier information with every product it supplies.")
    @ApiResponse(responseCode = "404", description = "SUPPLIER_NOT_FOUND",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public SupplierDetailResponse getSupplier(@PathVariable Long supplierId) {
        return supplierService.getSupplier(supplierId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a supplier")
    @ApiResponse(responseCode = "409", description = "DUPLICATE_SUPPLIER_NAME",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public SupplierResponse createSupplier(@Valid @RequestBody CreateSupplierRequest request) {
        return supplierService.createSupplier(request);
    }

    @PutMapping("/{supplierId}/products/{productId}/availability")
    @Operation(summary = "Update supplier availability for a product",
            description = "Sets the available quantity (and optionally unit cost and delivery days). "
                    + "If the supplier does not supply the product yet, the link is created and unitCost and deliveryDays are required.")
    @ApiResponse(responseCode = "404", description = "SUPPLIER_NOT_FOUND or PRODUCT_NOT_FOUND",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public SupplierProductResponse updateAvailability(@PathVariable Long supplierId, @PathVariable Long productId,
                                                      @Valid @RequestBody UpdateSupplierAvailabilityRequest request) {
        return supplierService.updateAvailability(supplierId, productId, request);
    }
}
