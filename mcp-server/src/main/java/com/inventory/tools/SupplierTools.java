package com.inventory.tools;

import com.inventory.common.dto.common.PageResponse;
import com.inventory.common.dto.supplier.SupplierProductResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
@RequiredArgsConstructor
public class SupplierTools {

    private final RestClient restClient;

    @McpTool(name="search-supplier", description = "search supplier by product id")
    public List<SupplierProductResponse> searchSupplier(
            @McpToolParam(description = "product id") long productId
    ) {
        PageResponse<SupplierProductResponse> body = restClient
                .get()
                .uri("/api/v1/suppliers?productId=" + productId)
                .retrieve()
                .body(new ParameterizedTypeReference<PageResponse<SupplierProductResponse>>() {
                });
        assert body != null;
        return body
                .content();
    }
}
