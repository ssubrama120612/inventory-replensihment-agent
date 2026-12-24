package com.inventory.tools;

import com.inventory.common.dto.common.PageResponse;
import com.inventory.common.dto.purchase.PurchaseRequestResponse;
import com.inventory.common.enums.PurchaseStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Component
public class PurchaseTools {

    private final RestClient restClient;

    @McpTool(name = "search-purchase", description = "Search purchase request by product id and purchase request status")
    public List<PurchaseRequestResponse> searchPurchaseRequest(@McpToolParam(description = "productId") Long productId,
                                                                 @McpToolParam(description = "list of purchase request status to get the purchase request", required = false) List<PurchaseStatus> status) {
        String statusAsString = "";
        if(status != null && !status.isEmpty()) {
            statusAsString = status.stream().map(Enum::toString).collect(Collectors.joining(","));
        }
        PageResponse<PurchaseRequestResponse> body = restClient
                .get()
                .uri("/api/v1/purchase-requests?productId=" + productId + "&status=" + statusAsString)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
        assert body != null;
        return body
                .content();
    }


}
