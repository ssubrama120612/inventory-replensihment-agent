package com.inventory.tools;

import com.inventory.common.dto.product.ProductResponse;
import com.inventory.model.ProductResponseWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@RequiredArgsConstructor
public class ProductTools {

    private final RestClient restClient;

    @McpTool(name = "get-product-by-name", description = "Get all the products")
    public ProductResponse getProductByName(@McpToolParam(description = "product name") String productName) {
        ProductResponseWrapper body = restClient
                .get()
                .uri("/api/v1/products")
                .retrieve()
                .body(ProductResponseWrapper.class);
        assert body != null;
        return body
                .content()
                .stream().filter(it -> it.name().equalsIgnoreCase(productName))
                .findFirst()
                .orElse(null);
    }
}
