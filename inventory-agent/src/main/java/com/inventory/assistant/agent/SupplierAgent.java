package com.inventory.assistant.agent;

import com.inventory.assistant.model.task.*;
import com.inventory.common.dto.common.PageResponse;
import com.inventory.common.dto.product.ProductResponse;
import com.inventory.common.dto.supplier.SupplierProductResponse;
import jakarta.annotation.Nullable;
import org.springframework.ai.agent.graph.ModelGraphAgent;
import org.springframework.ai.agent.graph.builtins.AgentNodes;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.graph.Graph;
import org.springframework.ai.graph.Node;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.*;

@Component
public class SupplierAgent {

    private static final String SYSTEM_PROMPT = """
        Your responsibility is to get the supplier details of the product.
        Based on supplier and user question, answer the query.
       """;
    private final Set<String> allowedTools = Set.of("get_product_by_name", "search_supplier");
    private final List<ToolCallback> tools;
    private final ChatModel chatModel;
    private final ObjectMapper objectMapper;

    public SupplierAgent(ChatModel chatModel, SyncMcpToolCallbackProvider toolCallbackProvider, ObjectMapper objectMapper) {
        this.chatModel = chatModel;
        this.tools = Arrays.stream(toolCallbackProvider.getToolCallbacks())
                .filter(it -> allowedTools.contains(it.getToolDefinition().name()))
                .map(SupplierAgent::withoutAgentContext)
                .toList();
        this.objectMapper = objectMapper;
    }

    public ModelGraphAgent<TaskInput<SupplierTask>, TaskExecutionResult<PageResponse<SupplierProductResponse>>> build() {
        Node<TaskInput<SupplierTask>, TaskExecutionResult<ProductResponse>> getProductNode = AgentNodes.builder("get-product")
                .inputType(new ParameterizedTypeReference<TaskInput<SupplierTask>>() {})
                .outputType(new ParameterizedTypeReference<TaskExecutionResult<ProductResponse>>() {})
                .action(taskInput -> {
                    var task = taskInput.task();
                    var productTool = getTool("get_product_by_name");
                    var productRequest = Map.of("productName", task.getProduct());
                    var productRequestAsString = objectMapper.writeValueAsString(productRequest);
                    var response = productTool.call(productRequestAsString);
                    var firstProduct = objectMapper.readTree(response).get(0).get("text").asString();
                    var product = objectMapper.readValue(firstProduct, new TypeReference<ProductResponse>() {
                    });
                    return new TaskExecutionResult<>(task, product);
                })
                .build();

        Node<TaskExecutionResult<ProductResponse>, TaskExecutionResult<PageResponse<SupplierProductResponse>>> getSupplier = AgentNodes.builder("get-supplier")
                .inputType(new ParameterizedTypeReference<TaskExecutionResult<ProductResponse>>() {})
                .outputType(new ParameterizedTypeReference<TaskExecutionResult<PageResponse<SupplierProductResponse>>>() {})
                .action(productResponse -> {
                    var task = productResponse.task();
                    var productId = productResponse.output().id();
                    var supplierTool = getTool("search_supplier");
                    var supplierRequest = Map.of("productId", productId);
                    var supplierRequestAsString = objectMapper.writeValueAsString(supplierRequest);
                    var response = supplierTool.call(supplierRequestAsString);
                    var SupplierProductResponseAsString = objectMapper.readTree(response).get(0).get("text").asString();
                    var suppliers = objectMapper.readValue(SupplierProductResponseAsString, new TypeReference<PageResponse<SupplierProductResponse>>() {
                    });
                    return new TaskExecutionResult<>(task, suppliers);
                })
                .build();

        Graph<TaskInput<SupplierTask>, TaskExecutionResult<PageResponse<SupplierProductResponse>>> graph = Graph.sequence()
                .inputType(new ParameterizedTypeReference<TaskInput<SupplierTask>>(){})
                .then(getProductNode)
                .then(getSupplier)
                .build();


        return ModelGraphAgent
                .builder(graph, chatModel)
                .instructions(SYSTEM_PROMPT)
                .toolCallbacks(tools)
                .build();
    }

    private ToolCallback getTool(String toolName) {
        return tools.stream().filter(it -> it.getToolDefinition().name().equalsIgnoreCase(toolName))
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
