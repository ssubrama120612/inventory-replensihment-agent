package com.inventory.assistant.orchestrator.task;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import lombok.Data;

@Data
public class Task {

    @JsonPropertyDescription("The exact TaskType enum matching the action.")
    private TaskType type;

    @JsonPropertyDescription("Brief, clear summary of the specific sub-task, including any conditions (e.g., 'if inventory is below 30') or reference IDs.")
    private String description;

    @JsonPropertyDescription("Normalized singular name of the product (e.g., 'Pen', 'Laptop'). Null if not applicable.")
    private String product;

    private int order;

    @JsonPropertyDescription("Explicit numeric quantity requested for the action. Null if not specified in the query.")
    private Integer quantity;
}
