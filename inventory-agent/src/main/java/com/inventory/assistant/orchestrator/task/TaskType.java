package com.inventory.assistant.orchestrator.task;

import lombok.Getter;

@Getter
public enum TaskType {
    INVENTORY_CHECK(1),
    SALES(2),
    PLACE_PURCHASE_ORDER(3),
    APPROVE_PURCHASE_ORDER(4),
    SUPPLIER(1),
    OTHER(5);


    private final int priority;
    TaskType(int priority) {
        this.priority = priority;
    }
}
