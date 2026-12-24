package com.inventory.assistant.agent;

import com.inventory.common.dto.AgentResponse;
import com.inventory.assistant.model.task.*;
import com.inventory.common.dto.StringAgentResponse;
import com.inventory.common.dto.common.PageResponse;
import com.inventory.common.dto.inventory.InventoryResponse;
import com.inventory.common.dto.supplier.SupplierProductResponse;
import org.springframework.ai.agent.graph.GraphAgent;
import org.springframework.ai.agent.graph.ModelGraphAgent;
import org.springframework.ai.agent.graph.builtins.AgentNodes;
import org.springframework.ai.graph.Graph;
import org.springframework.ai.graph.Node;
import org.springframework.boot.Banner;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

@Component
public class TaskExecutorAgent {

    private final ModelGraphAgent<TaskInput<InventoryTask>, TaskExecutionResult<InventoryResponse>> inventoryAgent;
    private final ModelGraphAgent<TaskInput<PurchaseTask>, StringAgentResponse> purchaseAgent;
    private final ModelGraphAgent<TaskInput<SupplierTask>, TaskExecutionResult<PageResponse<SupplierProductResponse>>> supplierAgent;

    public TaskExecutorAgent(InventoryAgent inventoryAgent, PurchaseAgent purchaseAgent, SupplierAgent supplierAgent) {
        this.inventoryAgent = inventoryAgent.build();
        this.purchaseAgent = purchaseAgent.build();
        this.supplierAgent = supplierAgent.build();
    }

    public GraphAgent<TaskLookup, List<TaskExecutionResult<?>>> build() {
        Node<TaskLookup, List<TaskExecutionResult<?>>> executeNode = AgentNodes.builder("execute-tasks-node")
                .inputType(TaskLookup.class)
                .outputType(new ParameterizedTypeReference<List<TaskExecutionResult<?>>>(){})
                .action(taskLookup -> {
                    var taskExecutionResults = new ArrayList<TaskExecutionResult<?>>();
                    Map<String, List<Task>> groupByProduct = taskLookup.groupByProduct();
                    groupByProduct.values().forEach(this::sortTask);
                    for(Map.Entry<String, List<Task>> entrySet : groupByProduct.entrySet()) {
                        for (Task task : entrySet.getValue()) {
                            AgentResponse response = switch (task) {
                                case InventoryTask invTask -> inventoryAgent.result(new TaskInput<>(invTask)).output().output();
                                case PurchaseTask purchaseTask -> purchaseAgent.result(new TaskInput<>(purchaseTask)).output();
                                case SupplierTask supplierTask -> supplierAgent.result(new TaskInput<>(supplierTask)).output().output();
                                default -> throw new IllegalArgumentException("Unsupported task: " + task);
                            };
                            var executionResult = new TaskExecutionResult<>(task, response);
                            taskExecutionResults.add(executionResult);
                        }
                    }
                    return taskExecutionResults;
                })
                .build();
        var graph = Graph.sequence(executeNode).build();
        return GraphAgent.builder(graph).build();
    }

    private void sortTask(List<Task> tasks) {
        IntStream.range(0, tasks.size())
                .forEach(i -> tasks.get(i).setOrder(i + 1));
    }
}
