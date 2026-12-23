package com.inventory.tools;

import com.inventory.common.dto.inventory.InventoryResponse;
import com.inventory.model.InventoryResponseWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@RequiredArgsConstructor
@Component
public class InventoryTools {

    private final RestClient restClient;

    @McpTool(name = "list-inventory", description = "list all inventory details")
    public List<InventoryResponse> listInventory() {
        InventoryResponseWrapper body = restClient
                .get()
                .uri("/api/v1/inventory")
                .retrieve()
                .body(new ParameterizedTypeReference<InventoryResponseWrapper>() {
                });
        assert body != null;
        return body.content();
    }

    @McpTool(name = "get-inventory-by-product-id", description = "get inventory by product id")
    public InventoryResponse getInventoryByProductId(@McpToolParam(description = "id of the product where inventory needs to be fetched") int productId) {
        return restClient
                .get()
                .uri("/api/v1/inventory/{id}", productId)
                .exchange((request, response) -> {
                    if (response.getStatusCode().isSameCodeAs(HttpStatus.NOT_FOUND)) {
                        return null;
                    }
                    return response.bodyTo(InventoryResponse.class);
                });
    }
}
