package com.inventory.core.controller;

import com.inventory.common.dto.common.PageResponse;
import com.inventory.common.dto.purchase.*;
import com.inventory.common.enums.PurchaseStatus;
import com.inventory.core.exception.ErrorResponse;
import com.inventory.core.service.PurchaseRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/purchase-requests")
@Tag(name = "Purchase Requests", description = "Replenishment workflow: DRAFT -> SUBMITTED -> RECEIVED, or CANCELLED")
public class PurchaseRequestController {

    private final PurchaseRequestService purchaseRequestService;

    public PurchaseRequestController(PurchaseRequestService purchaseRequestService) {
        this.purchaseRequestService = purchaseRequestService;
    }

    @GetMapping
    @Operation(summary = "List purchase requests", description = "Newest first. Filter by productId and/or status.")
    public PageResponse<PurchaseRequestResponse> listPurchaseRequests(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) List<PurchaseStatus> status,
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return purchaseRequestService.list(productId, status, pageable);
    }

    @GetMapping("/{requestId}")
    @Operation(summary = "Get purchase request details")
    @ApiResponse(responseCode = "404", description = "PURCHASE_REQUEST_NOT_FOUND",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public PurchaseRequestResponse getPurchaseRequest(@PathVariable Long requestId) {
        return purchaseRequestService.getById(requestId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a draft purchase request",
            description = "Saves a purchase proposal awaiting manager approval. Unit cost, total cost and delivery days "
                    + "come from the supplier. Does not submit the purchase and does not change any stock. "
                    + "Only one open (DRAFT or SUBMITTED) request is allowed per product.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Draft created"),
            @ApiResponse(responseCode = "409",
                    description = "DUPLICATE_PURCHASE_REQUEST, INSUFFICIENT_SUPPLIER_QUANTITY, PRODUCT_INACTIVE or SUPPLIER_INACTIVE",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public PurchaseRequestResponse createDraft(@Valid @RequestBody CreatePurchaseDraftRequest request) {
        return purchaseRequestService.createDraft(request);
    }

    @PutMapping("/{requestId}")
    @Operation(summary = "Update a draft",
            description = "Changes supplier, quantity and/or reason of a DRAFT. Costs are recalculated from current supplier data; "
                    + "an empty body just refreshes the draft. The revised draft needs a new manager approval before submission.")
    @ApiResponse(responseCode = "409", description = "INVALID_PURCHASE_STATUS or INSUFFICIENT_SUPPLIER_QUANTITY",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public PurchaseRequestResponse updateDraft(@PathVariable Long requestId,
                                               @Valid @RequestBody UpdatePurchaseDraftRequest request) {
        return purchaseRequestService.updateDraft(requestId, request);
    }

    @PostMapping("/{requestId}/submit")
    @Operation(summary = "Submit an approved draft",
            description = "Requires approvedBy. Rechecks product, supplier, duplicate requests, supplier availability and cost, "
                    + "reserves the quantity at the supplier and sets the status to SUBMITTED. "
                    + "If the approved quantity or cost can no longer be met, returns 409 and the request stays DRAFT.")
    @ApiResponses({
            @ApiResponse(responseCode = "400", description = "PURCHASE_APPROVAL_REQUIRED",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409",
                    description = "INSUFFICIENT_SUPPLIER_QUANTITY, PURCHASE_COST_CHANGED, DUPLICATE_PURCHASE_REQUEST or INVALID_PURCHASE_STATUS",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public PurchaseRequestResponse submit(@PathVariable Long requestId,
                                          @Valid @RequestBody(required = false) SubmitApprovalRequest approval) {
        return purchaseRequestService.submit(requestId, approval);
    }

    @PostMapping("/{requestId}/receive")
    @Operation(summary = "Mark goods as received",
            description = "Adds the whole ordered quantity to warehouse stock and sets the status to RECEIVED, in one transaction. "
                    + "Receiving twice returns 409 PURCHASE_ALREADY_RECEIVED and does not change stock.")
    @ApiResponse(responseCode = "409", description = "PURCHASE_ALREADY_RECEIVED or INVALID_PURCHASE_STATUS",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ReceiptResponse receive(@PathVariable Long requestId) {
        return purchaseRequestService.receive(requestId);
    }

    @PostMapping("/{requestId}/cancel")
    @Operation(summary = "Cancel a purchase request",
            description = "Allowed for DRAFT and SUBMITTED requests. Cancelling a SUBMITTED request restores the supplier quantity it reserved.")
    @ApiResponse(responseCode = "409", description = "INVALID_PURCHASE_STATUS",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public PurchaseRequestResponse cancel(@PathVariable Long requestId,
                                          @Valid @RequestBody(required = false) CancellationRequest request) {
        return purchaseRequestService.cancel(requestId, request);
    }
}
