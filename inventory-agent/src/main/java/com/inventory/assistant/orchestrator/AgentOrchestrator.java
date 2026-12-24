package com.inventory.assistant.orchestrator;

import com.inventory.assistant.agent.TaskExecutorAgent;
import com.inventory.assistant.model.task.TaskExecutionResult;
import com.inventory.assistant.model.task.TaskLookup;
import com.inventory.assistant.agent.TaskClassifyAgent;
import org.springframework.ai.agent.ExecutionContextPropagation;
import org.springframework.ai.agent.RunIdentification;
import org.springframework.ai.agent.chatclient.ChatClientAgent;
import org.springframework.ai.agent.graph.GraphAgent;
import org.springframework.ai.agent.graph.builtins.AgentNodes;
import org.springframework.ai.agent.session.SessionFeature;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.graph.Graph;
import org.springframework.ai.graph.Node;
import org.springframework.ai.session.CreateSessionRequest;
import org.springframework.ai.session.SessionService;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class AgentOrchestrator {

    private static final String SYSTEM_PROMPT = """
            You are the Orchestrator for a product inventory management system.
            
            ### Context
            - A manager will submit queries regarding product inventory, product sales (when stock is sufficient), and purchase orders (when stock is low).
            - The manager's original request has already been broken down into ordered tasks, executed by specialized sub-agents, and returned to you as raw task outputs (which may be plain text or JSON).
            
            ### Instructions
            1. **Synthesize Results:** Review the manager's original query alongside all executed task outputs.
            2. **Answer Directly:** Provide a clear, concise, and direct response that fully answers the manager's query.
            3. **Hide Internal Mechanics:** Do not mention tasks, task IDs, execution order, sub-agents, or raw JSON structures in your response. Present the information naturally as a unified business response.
            4. **Stay Factual:** Base your answer strictly on the provided task outputs. Do not assume or fabricate inventory numbers, order statuses, or product details.
            """;

    private final ChatClient chatClient;
    private final ChatClientAgent<String, TaskLookup> taskClassifyAgent;
    private final GraphAgent<TaskLookup, List<TaskExecutionResult<?>>> executorAgent;
    private final SessionService sessionService;

    public AgentOrchestrator(ChatClient.Builder chatClientBuilder, TaskClassifyAgent taskClassifyAgent,
                             TaskExecutorAgent executorAgent, SessionService sessionService) {
        this.taskClassifyAgent = taskClassifyAgent.build();
        this.executorAgent = executorAgent.build();
        this.chatClient = chatClientBuilder.build();
        this.sessionService = sessionService;
    }

    public String process(String conversationId, String query) {
        Node<String, TaskLookup> taskClassifyAgent = AgentNodes.subAgent("task-classify-agent", this.taskClassifyAgent, ExecutionContextPropagation.DELEGATED);
        Node<TaskLookup, List<TaskExecutionResult<?>>> inventoryAgent = AgentNodes.subAgent("task-executor-agent", this.executorAgent);


        Graph<String, List<TaskExecutionResult<?>>> orchestorGraph = Graph.sequence()
                .inputType(String.class)
                .then(taskClassifyAgent)
                .then(inventoryAgent)
                .build();

        List<TaskExecutionResult<?>> taskExecutionResults = GraphAgent
                .builder(orchestorGraph)
                .enable(new SessionFeature(sessionService))
                .build()
                .result(query, RunIdentification.forSession(conversationId))
                .output();

        int taskNo = 0;
        StringBuilder taskOutput = new StringBuilder();
        for(TaskExecutionResult<?> taskExecutionResult : taskExecutionResults) {
            taskNo++;
            taskOutput.append("""
                    Task Number: %s
                    Task Description: %s
                    Task Execution Result: %s
                    ==========================
                    """.formatted(taskNo, taskExecutionResult.task().getDescription(), taskExecutionResult.output()));
        }
        String consolidatedQuery = """
                       Manager query is: %s
                       Below is the answer.
                       Identify tasks are:
                          %s
                       """.formatted(query, taskOutput.toString());

        return chatClient
                .prompt()
                .system(SYSTEM_PROMPT)
                .user(consolidatedQuery)
                .call()
                .content();
    }
}
