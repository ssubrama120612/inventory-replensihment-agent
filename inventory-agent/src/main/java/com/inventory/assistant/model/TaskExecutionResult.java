package com.inventory.assistant.model;

public record TaskExecutionResult<T>(
        Task task,
        T output
) {
}
