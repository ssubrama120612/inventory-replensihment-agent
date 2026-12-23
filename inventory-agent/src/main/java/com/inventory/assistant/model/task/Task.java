package com.inventory.assistant.model.task;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.inventory.assistant.model.TaskType;
import lombok.Data;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.EXISTING_PROPERTY,
        property = "type",
        visible = true
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = InventoryTask.class, name = "INVENTORY_CHECK"),
        @JsonSubTypes.Type(value = SalesTask.class, name = "SALES"),
        @JsonSubTypes.Type(value = PurchaseTask.class, name = "PLACE_PURCHASE_ORDER"),
        @JsonSubTypes.Type(value = PurchaseTask.class, name = "APPROVE_PURCHASE_ORDER"),
        @JsonSubTypes.Type(value = SupplierTask.class, name = "APPROVE_PURCHASE_ORDER")
        // Note: Map SUPPLIER and OTHER to a concrete subclass (e.g., GeneralTask or DefaultTask)
        // so Jackson never tries to instantiate the abstract Task class.
})
@Data
public abstract class Task {
    private TaskType type;
    private String product;
    private String description;
    private int order;
}
