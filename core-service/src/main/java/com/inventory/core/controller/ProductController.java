package com.inventory.core.controller;

import com.inventory.common.dto.common.PageResponse;
import com.inventory.common.dto.product.CreateProductRequest;
import com.inventory.common.dto.product.ProductResponse;
import com.inventory.common.dto.product.UpdateProductRequest;
import com.inventory.core.exception.ErrorResponse;
import com.inventory.core.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/products")
@Tag(name = "Products", description = "Product catalogue")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    @Operation(summary = "List or search products",
            description = "Lists products. Use name for a case-insensitive partial match (for example name=keyboard) "
                    + "and active=true/false to filter by status.")
    public PageResponse<ProductResponse> listProducts(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Boolean active,
            @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return productService.search(name, active, pageable);
    }

    @GetMapping("/{productId}")
    @Operation(summary = "Get a product by ID")
    @ApiResponse(responseCode = "404", description = "PRODUCT_NOT_FOUND",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ProductResponse getProduct(@PathVariable Long productId) {
        return productService.getById(productId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a product",
            description = "Creates the product and its inventory record. initialQuantity and minimumStockLevel default to 0.")
    @ApiResponse(responseCode = "409", description = "DUPLICATE_SKU",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ProductResponse createProduct(@Valid @RequestBody CreateProductRequest request) {
        return productService.create(request);
    }

    @PutMapping("/{productId}")
    @Operation(summary = "Update a product", description = "Updates name, description, selling price and active flag. The SKU cannot change.")
    @ApiResponse(responseCode = "404", description = "PRODUCT_NOT_FOUND",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ProductResponse updateProduct(@PathVariable Long productId, @Valid @RequestBody UpdateProductRequest request) {
        return productService.update(productId, request);
    }
}
