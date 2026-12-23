package com.inventory.core.controller;

import com.inventory.common.dto.common.PageResponse;
import com.inventory.common.dto.sales.CreateSaleRequest;
import com.inventory.common.dto.sales.CreateSaleResponse;
import com.inventory.common.dto.sales.SaleResponse;
import com.inventory.common.dto.sales.SalesSummaryResponse;
import com.inventory.core.exception.ErrorResponse;
import com.inventory.core.service.SalesService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/sales")
@Tag(name = "Sales", description = "Customer sales")
public class SalesController {

    private final SalesService salesService;

    public SalesController(SalesService salesService) {
        this.salesService = salesService;
    }

    @GetMapping
    @Operation(summary = "List sales", description = "Newest first. Filter by productId and/or days (sales from the last N days).")
    public PageResponse<SaleResponse> listSales(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) @Min(1) @Max(365) Integer days,
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return salesService.listSales(productId, days, pageable);
    }

    @GetMapping("/summary")
    @Operation(summary = "Get a sales summary for a product",
            description = "Total units, total amount and average units per day for the last N days (default 7).")
    @ApiResponse(responseCode = "404", description = "PRODUCT_NOT_FOUND",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public SalesSummaryResponse getSummary(
            @RequestParam Long productId,
            @RequestParam(defaultValue = "7") @Min(1) @Max(365) int days) {
        return salesService.getSummary(productId, days);
    }

    @GetMapping("/{saleId}")
    @Operation(summary = "Get sale details")
    @ApiResponse(responseCode = "404", description = "SALE_NOT_FOUND",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public SaleResponse getSale(@PathVariable Long saleId) {
        return salesService.getSale(saleId);
    }

    @PostMapping
    @Operation(summary = "Create a sale",
            description = """
                    Validates stock, creates the sale and reduces inventory in a single transaction. \
                    The price is taken from the product. The response contains the remaining stock and the replenishment flag. \
                    Retrying with the same saleReference and the same product/quantity returns the existing sale (200, replayed=true) \
                    without deducting stock again. The same reference with a different product or quantity returns 409 SALE_REFERENCE_CONFLICT. \
                    A sale never creates a purchase request.""")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Sale created"),
            @ApiResponse(responseCode = "200", description = "Sale reference already processed (idempotent replay)"),
            @ApiResponse(responseCode = "409", description = "INSUFFICIENT_STOCK, PRODUCT_INACTIVE or SALE_REFERENCE_CONFLICT",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<CreateSaleResponse> createSale(@Valid @RequestBody CreateSaleRequest request) {
        CreateSaleResponse response = salesService.createSale(request);
        HttpStatus status = response.replayed() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(response);
    }
}
