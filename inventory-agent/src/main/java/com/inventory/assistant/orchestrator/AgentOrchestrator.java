package com.inventory.assistant.orchestrator;

import com.inventory.assistant.agent.InventoryAgent;
import com.inventory.assistant.model.InventoryResponse;
import com.inventory.assistant.model.Task;
import com.inventory.assistant.model.TaskLookup;
import com.inventory.assistant.agent.TaskClassifyAgent;
import org.springframework.ai.agent.chatclient.ChatClientAgent;
import org.springframework.ai.agent.graph.ModelGraphAgent;
import org.springframework.ai.agent.graph.builtins.AgentNodes;
import org.springframework.ai.graph.Graph;
import org.springframework.ai.graph.Node;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
public class AgentOrchestrator {

    public final ChatClientAgent<String, TaskLookup> taskClassifyAgent;
    public final ModelGraphAgent<Task, InventoryResponse> inventoryAgent;

    public AgentOrchestrator(TaskClassifyAgent taskClassifyAgent, InventoryAgent inventoryAgent) {
        this.taskClassifyAgent = taskClassifyAgent.build();
        this.inventoryAgent = inventoryAgent.build();
    }

    public List<InventoryResponse> process(String query) {
        Node<String, TaskLookup> taskClassifyAgent = AgentNodes.subAgent("task-classify-agent", this.taskClassifyAgent);
        Node<Task, InventoryResponse> inventoryAgent = AgentNodes.subAgent("inventory-agent", this.inventoryAgent);


        Graph.sequence()
                .inputType(String.class)
                .then(taskClassifyAgent)
                .transform()
                .then(inventoryAgent)
                .build();

        Map<String, List<Task>> groupByProduct = groupByProduct(tasks);
        groupByProduct.values().forEach(this::sortTask);
        List<InventoryResponse> inventoryResponses = new ArrayList<>();
        groupByProduct.values().forEach(taskList -> taskList.forEach(task -> {
           var inventory = inventoryAgent.result(task).output();
            inventoryResponses.add(inventory);
        }));
        return inventoryResponses;
    }

    private Map<String, List<Task>> groupByProduct(List<Task> tasks) {
        return tasks.stream()
                .sorted(Comparator.comparingInt(t -> t.getType().getPriority()))
                .collect(Collectors.groupingBy(
                        t -> t.getProduct() == null ? "UNKNOWN" : t.getProduct().toLowerCase(),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));
    }

    private void sortTask(List<Task> task) {
        IntStream.range(0, task.size())
                .forEach(i -> task.get(i).setOrder(i + 1));
    }
}
