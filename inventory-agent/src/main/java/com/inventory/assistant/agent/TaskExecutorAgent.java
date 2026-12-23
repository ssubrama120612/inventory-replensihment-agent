package com.inventory.assistant.agent;

import com.inventory.assistant.model.*;
import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.graph.GraphAgent;
import org.springframework.ai.agent.graph.ModelGraphAgent;
import org.springframework.ai.agent.graph.builtins.AgentNodes;
import org.springframework.ai.graph.Graph;
import org.springframework.ai.graph.Node;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

@Component
public class TaskExecutorAgent {

    private final ModelGraphAgent<TaskInput, TaskExecutionResult<InventoryResponse>> inventoryAgent;

    public TaskExecutorAgent(InventoryAgent inventoryAgent) {
        this.inventoryAgent = inventoryAgent.build();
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
                            TaskInput taskInput = new TaskInput(task);
                            Agent<TaskInput, ? extends TaskExecutionResult<? extends AgentResponse>> agent = getAgent(task.getType());
                            var result = agent.result(taskInput).output().output();
                            var executionResult = new TaskExecutionResult<>(task, result);
                            taskExecutionResults.add(executionResult);
                        }
                    }
                    return taskExecutionResults;
                })
                .build();
        var graph = Graph.sequence(executeNode).build();
        return GraphAgent.builder(graph).build();
    }

    private Agent<TaskInput, ? extends TaskExecutionResult<? extends AgentResponse>> getAgent(TaskType taskType) {
        if(taskType.equals(TaskType.INVENTORY_CHECK)) {
            return inventoryAgent;
        }
        return inventoryAgent;
    }

    private void sortTask(List<Task> tasks) {
        IntStream.range(0, tasks.size())
                .forEach(i -> tasks.get(i).setOrder(i + 1));
    }
}
