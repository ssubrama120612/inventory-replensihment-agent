package com.inventory.assistant.agent;

import com.inventory.assistant.model.task.InventoryTask;
import com.inventory.assistant.model.task.TaskExecutionResult;
import com.inventory.assistant.model.task.TaskInput;
import com.inventory.assistant.model.toolresponse.InventoryResponse;
import com.inventory.assistant.model.toolresponse.ProductLookup;
import com.inventory.assistant.model.toolresponse.ProductResponse;
import jakarta.annotation.Nullable;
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

import java.util.*;

@Service
public class InventoryAgent {

    private static final String SYSTEM_PROMPT = """
        Your responsibility is to get the inventory/stock details of product.
        1. If you know the product id then get the inventory detail
        2. If you know the product name then get all the products and find the the product by searching name and then get the inventory detail.
        Return only product and inventory that appear in the tool result. If there are none, return an empty. Never make up data.
    """;
    private final Set<String> allowedTools = Set.of("get_product_by_name", "get_inventory_by_product_id");
    private final List<ToolCallback> tools;
    private final ChatModel chatModel;

    public InventoryAgent(ChatModel chatModel, SyncMcpToolCallbackProvider toolCallbackProvider) {
        this.chatModel = chatModel;
        this.tools = Arrays.stream(toolCallbackProvider.getToolCallbacks())
                .filter(it -> allowedTools.contains(it.getToolDefinition().name()))
                .map(InventoryAgent::withoutAgentContext)
                .toList();
    }

    public ModelGraphAgent<TaskInput<InventoryTask>, TaskExecutionResult<InventoryResponse>> build() {
        Node<TaskInput<InventoryTask>, TaskExecutionResult<ProductResponse>> productNode = AgentNodes.builder("product-node")
                .inputType(new ParameterizedTypeReference<TaskInput<InventoryTask>>(){})
                .outputType(new ParameterizedTypeReference<TaskExecutionResult<ProductResponse>>(){})
                .actionWithModel((taskObj, ctx) -> {
                    InventoryTask task = taskObj.task();
                    String message = "Find the product named '" + task.getProduct() + "'. "
                            + "Return only a product that appears in the tool result. "
                            + "If there is none, return an empty matches list. Never make up data.";

                    var result = ctx.callStructured(new UserMessage(message), ProductLookup.class);
                    while (result.hasToolCalls()) {
                        var toolResults = ctx.executeToolCalls(result.getToolCalls());
                        result = ctx.callStructured(toolResults, ProductLookup.class);
                    }

                    var products = result.value().products();
                    if(products == null) {
                        throw new IllegalStateException("Product not found: " + task.getProduct());
                    }
                    ProductResponse productResponse = result.value().products().stream()
                            .findFirst()
                            .orElseThrow(() -> new IllegalStateException(
                                    "Product not found: " + task.getProduct()));
                    return new TaskExecutionResult<>(task, productResponse);
                })
                .build();

        Node<TaskExecutionResult<ProductResponse>, TaskExecutionResult<InventoryResponse>> inventoryNode = AgentNodes.builder("inventory-node")
                .inputType(new ParameterizedTypeReference<TaskExecutionResult<ProductResponse>>(){})
                .outputType(new ParameterizedTypeReference<TaskExecutionResult<InventoryResponse>>(){})
                .actionWithModel((previousTaskResult, ctx) -> {
                    String message = "Get the inventory details by product id : " + previousTaskResult.output().id()
                            + "Return only inventory that appear in the tool result. "
                            + "If there is none, return an empty matches list. Never make up data. ";
                    var result = ctx.callStructured(new UserMessage(message), InventoryResponse.class);
                    while (result.hasToolCalls()) {
                        var toolResults = ctx.executeToolCalls(result.getToolCalls());
                        result = ctx.callStructured(toolResults, InventoryResponse.class);
                    }
                    InventoryResponse inventory = result.value();
                    return new TaskExecutionResult<>(previousTaskResult.task(), inventory);
                })
                .build();

            Graph<TaskInput<InventoryTask>, TaskExecutionResult<InventoryResponse>> graph = Graph.sequence()
                    .inputType(new ParameterizedTypeReference<TaskInput<InventoryTask>>(){})
                    .then(productNode)
                    .then(inventoryNode)
                    .build();

            return ModelGraphAgent
                    .builder(graph, chatModel)
                    .instructions(SYSTEM_PROMPT)
                    .toolCallbacks(tools)
                    .build();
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
