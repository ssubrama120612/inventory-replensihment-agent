package com.inventory.assistant.model.task;

import com.inventory.assistant.model.agentresponse.AgentResponse;

public record TaskExecutionResult<T extends AgentResponse>(
        Task task,
        T output
) {
}
