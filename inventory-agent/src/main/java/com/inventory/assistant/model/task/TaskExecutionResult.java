package com.inventory.assistant.model.task;

import com.inventory.common.dto.AgentResponse;

public record TaskExecutionResult<T extends AgentResponse>(
        Task task,
        T output
) {
}
