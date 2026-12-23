package com.inventory.assistant.model;

public record TaskExecutionResult(
        Task task,
        AgentResponse output
) {
}
