package com.inventory.core.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.Map;

@Schema(description = "Standard error response returned for every failed request")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        @Schema(description = "Time the error occurred") LocalDateTime timestamp,
        @Schema(description = "HTTP status code", example = "409") int status,
        @Schema(description = "Machine readable error code", example = "INSUFFICIENT_SUPPLIER_QUANTITY") String errorCode,
        @Schema(description = "Human readable explanation") String message,
        @Schema(description = "Request path", example = "/api/v1/purchase-requests/1/submit") String path,
        @Schema(description = "Optional structured information about the error") Map<String, Object> details
) {
}
