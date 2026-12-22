package com.inventory.assistant.orchestrator;

import com.inventory.assistant.orchestrator.task.Task;
import com.inventory.assistant.orchestrator.task.TaskService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
public class AgentOrchestrator {

    public final ChatClient chatClient;
    public final TaskService taskService;

    public AgentOrchestrator(ChatClient.Builder builder, TaskService taskService) {
        this.chatClient = builder.build();
        this.taskService = taskService;
    }

    public Map<String, List<Task>> process(String query) {
        List<Task> tasks = taskService.fetchTask(query);
        Map<String, List<Task>> groupByProduct = groupByProduct(tasks);
        groupByProduct.values().forEach(this::sortTask);
        return groupByProduct;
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
