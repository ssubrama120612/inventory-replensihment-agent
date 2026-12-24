package com.inventory.assistant.agent;

import com.inventory.assistant.model.task.PurchaseTask;
import com.inventory.assistant.model.task.TaskExecutionResult;
import com.inventory.assistant.model.task.TaskInput;
import com.inventory.common.dto.StringAgentResponse;
import com.inventory.common.dto.common.PageResponse;
import com.inventory.common.dto.product.ProductResponse;
import com.inventory.common.dto.purchase.PurchaseRequestResponse;
import com.inventory.common.dto.supplier.SupplierProductResponse;
import com.inventory.common.enums.PurchaseStatus;
import jakarta.annotation.Nullable;
import org.springframework.ai.agent.AttributeKey;
import org.springframework.ai.agent.graph.ModelGraphAgent;
import org.springframework.ai.agent.graph.builtins.AgentNodes;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.graph.Graph;
import org.springframework.ai.graph.Node;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PurchaseAgent {

    private static final String SYSTEM_PROMPT = """
                Your responsibility is to prepare the purchase request by following below things.
                1. Get the product from the task.
                2. Check is there any purchase request is already in place to avoid duplicate request.
                3. Identify the right supplier for this product.
                4. Create purchase request in DRAFT status if everything is fine.
                5. Inform user about the purchase request and ask for approval to submit.
                6. If there are duplicate request in place, you need to inform user without raising purchase request.
                7. If there are multiple supplier available, you need to inform user to choose the supplier.
                8. If supplier does not have enough quanity, you need to inform user that available supplier does not have enough quantity.
            """;
    private final List<String> PURCHASE_TOOLS = List.of("get_product_by_name", "search_purchase", "search_supplier", "create_purchase_request");
    private final List<ToolCallback> purchaseTools;
    private final ObjectMapper objectMapper;
    private final ChatModel chatModel;


    public PurchaseAgent(ChatModel chatModel, SyncMcpToolCallbackProvider toolCallbackProvider, ObjectMapper objectMapper) {
        this.purchaseTools = Arrays.stream(toolCallbackProvider.getToolCallbacks())
                .filter(it -> {
                    return PURCHASE_TOOLS.contains(it.getToolDefinition().name());
                })
                .map(PurchaseAgent::withoutAgentContext)
                .toList();
        this.objectMapper = objectMapper;
        this.chatModel = chatModel;
    }

    public ModelGraphAgent<TaskInput<PurchaseTask>, StringAgentResponse> build() {
        Node<TaskInput<PurchaseTask>, TaskExecutionResult<ProductResponse>> getProductNode = AgentNodes.builder("get-product")
                .inputType(new ParameterizedTypeReference<TaskInput<PurchaseTask>>(){})
                .outputType(new ParameterizedTypeReference<TaskExecutionResult<ProductResponse>>(){})
                .action(taskInput -> {
                    var task = taskInput.task();
                    var productTool = getTool("get_product_by_name");
                    var productRequest = Map.of("productName", task.getProduct());
                    var productRequestAsString = objectMapper.writeValueAsString(productRequest);
                    var response = productTool.call(productRequestAsString);
                    var firstProduct = objectMapper.readTree(response).get(0).get("text").asString();
                    var product = objectMapper.readValue(firstProduct, new TypeReference<ProductResponse>(){});
                    return new TaskExecutionResult<>(task, product);
                })
                .build();

        Node<TaskExecutionResult<ProductResponse>, TaskExecutionResult<PageResponse<PurchaseRequestResponse>>> getExistingPurchaseRequest = AgentNodes.builder("get-existing-purchase-request")
                .inputType(new ParameterizedTypeReference<TaskExecutionResult<ProductResponse>>() {})
                .outputType(new ParameterizedTypeReference<TaskExecutionResult<PageResponse<PurchaseRequestResponse>>>() {})
                .action((productResponse, ctx) -> {
                    var productId = productResponse.output().id();
                    ctx.setAttribute(AttributeKey.of("productId", Long.class), productId);
                    var purchaseTool = getTool("search_purchase");
                    Map<String, Object> requestMap = Map.of(
                            "productId", productId,
                            "status", List.of(PurchaseStatus.DRAFT, PurchaseStatus.SUBMITTED)
                    );
                    var requestAsString = objectMapper.writeValueAsString(requestMap);
                    var existingPurchaseRequestResponse = purchaseTool.call(requestAsString);
                    var existingPurchaseRequestAsString = objectMapper.readTree(existingPurchaseRequestResponse).get(0).get("text").asString();
                    var existingPurchaseRequest = objectMapper.readValue(existingPurchaseRequestAsString, new TypeReference<PageResponse<PurchaseRequestResponse>>(){});
                    return new TaskExecutionResult<>(productResponse.task(), existingPurchaseRequest);
                })
                .build();

        Node<TaskExecutionResult<PageResponse<PurchaseRequestResponse>>, TaskExecutionResult<PageResponse<SupplierProductResponse>>> getSupplierNode = AgentNodes.builder("get-supplier")
                .inputType(new ParameterizedTypeReference<TaskExecutionResult<PageResponse<PurchaseRequestResponse>>>() {})
                .outputType(new ParameterizedTypeReference<TaskExecutionResult<PageResponse<SupplierProductResponse>>>() {})
                .action((task, ctx) -> {
                    var productId = ctx.getAttribute(AttributeKey.of("productId", Long.class));
                    var supplierTool = getTool("search_supplier");
                    var requestAsJson = Map.of("productId", productId);
                    var requestAsString = objectMapper.writeValueAsString(requestAsJson);
                    var response = supplierTool.call(requestAsString);
                    var responseAsString = objectMapper.readTree(response).get(0).get("text").asString();
                    var suppliers = objectMapper.readValue(responseAsString, new TypeReference<PageResponse<SupplierProductResponse>>(){});
                    return new TaskExecutionResult<>(task.task(), suppliers);
                })
                .build();

        Node<TaskExecutionResult<PageResponse<SupplierProductResponse>>, StringAgentResponse> findSupplier = AgentNodes.builder("find-supplier")
                .inputType(new ParameterizedTypeReference<TaskExecutionResult<PageResponse<SupplierProductResponse>>>() {})
                .outputType(StringAgentResponse.class)
                .actionWithModel((supplierResult, ctx) -> {
                    var suppliers = supplierResult.output().content();
                    var requiredQuantity = ((PurchaseTask) supplierResult.task()).getQuantity();
                    String userMessage = "";

                    if(suppliers == null || suppliers.isEmpty()) {
                        userMessage = "You need inform user that no supplier found for this product id";
                    }
                    else if(suppliers.size() > 1) {
                        userMessage = """
                                You need to inform user that there are multiple suppliers are available for the product and share supplier details.
                                Supplier: %s
                                """.formatted(suppliers);
                    }
                    else if(suppliers.getFirst().availableQuantity() < requiredQuantity) {
                        userMessage = """
                                You need to inform user that you have find suppliers but these suppliers does not have quantity you required.
                                It is very important to share them the details of supplier and how many quantity they can support.
                                
                                Suppliers: %s
                                """.formatted(suppliers);
                    }
                    else {
                        userMessage = """
                                 You need to inform user that you have find right supplier for the product and prepare the purchase request and get confirmation from
                                 user to proceed for approval.
                                 Suppliers: %s
                                """.formatted(suppliers);
                    }
                    String text = ctx.call(new UserMessage(userMessage)).getText();
                    assert text != null;
                    return new StringAgentResponse(text);
                })
                .build();

        Graph<TaskInput<PurchaseTask>, StringAgentResponse> graph = Graph.builder()
                .inputType(new ParameterizedTypeReference<TaskInput<PurchaseTask>>(){})
                .outputType(StringAgentResponse.class)
                .build(g -> g
                        .edge(g.start, getProductNode)
                        .conditionalEdge(getProductNode, getExistingPurchaseRequest, product -> product.output() != null)
                        .edge(getExistingPurchaseRequest, getSupplierNode)
                        .edge(getSupplierNode, findSupplier)
                        .edge(findSupplier, g.end)
                );

        return ModelGraphAgent
                .builder(graph, chatModel)
                .instructions(SYSTEM_PROMPT)
                .build();
    }

    private ToolCallback getTool(String toolName) {
        return purchaseTools.stream().filter(it -> it.getToolDefinition().name().equalsIgnoreCase(toolName))
                .findAny()
                .orElse(null);
    }

    private static ToolCallback withoutAgentContext(ToolCallback delegate) {
        return new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return delegate.getToolDefinition();
            }

            @Override
            public ToolMetadata getToolMetadata() {
                return delegate.getToolMetadata();
            }

            @Override
            public String call(String toolInput) {
                return delegate.call(toolInput);
            }

            @Override
            public String call(String toolInput, @Nullable ToolContext toolContext) {
                if (toolContext == null) {
                    return delegate.call(toolInput);
                }
                Map<String, Object> filtered = new HashMap<>(toolContext.getContext());
                filtered.remove("spring-ai-agent-execution-context");
                return delegate.call(toolInput, new ToolContext(filtered));
            }
        };
    }
}
