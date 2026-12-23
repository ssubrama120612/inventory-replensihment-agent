package com.inventory.assistant.orchestrator;

import com.inventory.assistant.agent.InventoryAgent;
import com.inventory.assistant.model.InventoryResponse;
import com.inventory.assistant.orchestrator.task.Task;
import com.inventory.assistant.orchestrator.task.TaskService;
import org.springframework.ai.agent.graph.ModelGraphAgent;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
public class AgentOrchestrator {

    public final ChatClient chatClient;
    public final TaskService taskService;
    public final ModelGraphAgent<Task, InventoryResponse> inventoryAgent;

    public AgentOrchestrator(ChatClient.Builder builder, TaskService taskService, InventoryAgent inventoryAgent) {
        this.chatClient = builder.build();
        this.taskService = taskService;
        this.inventoryAgent = inventoryAgent.build();
    }

    public List<InventoryResponse> process(String query) {
        List<Task> tasks = taskService.fetchTask(query);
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
